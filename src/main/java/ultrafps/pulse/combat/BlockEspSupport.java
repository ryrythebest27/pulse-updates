package ultrafps.pulse.combat;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;
import ultrafps.pulse.mods.EspMods;

/** Extends the existing Block ESP entry, keeping its ID, presets and saved settings. */
public final class BlockEspSupport {
    public final Setting.Text search = new Setting.Text("blockSearch", "Search any block", "Type a block name or ID, then toggle its lamp in Search results. Search updates while typing.", "", 80);
    public final Setting.Text selected = new Setting.Text("selectedBlocks", "Selected block IDs", "Saved custom block selections.", "", 65535);
    public final Setting.Choice filter = new Setting.Choice("filter", "Highlight selection", "Selected only hides preset ore groups so you can find exactly the blocks you choose.", 0, "Presets + selected", "Selected only");
    public final Setting.Color customColor = new Setting.Color("customColor", "Selected block color", "Outline color for blocks chosen through search.", 0xFF55E6FF);
    private final Module module;
    private final Map<String, Setting> settings = new HashMap<>();
    private final IdentityHashMap<BlockState, Match> memo = new IdentityHashMap<>();
    private Set<String> selectedIds = Set.of();
    private String selectedText = "\u0000", scanKey = "", resultKey = "\u0000";
    private List<Block> results = List.of();
    private ClientLevel owner;
    private List<Section> plan = List.of();
    private int cursor;
    private BlockPos origin = BlockPos.ZERO;
    private final Comparator<Found> order = Comparator.comparingInt(Found::priority).thenComparingDouble(Found::distance);
    private final PriorityQueue<Found> nearest = new PriorityQueue<>(order.reversed());
    private List<Found> visible = List.of();
    private String status = "Enable to scan";

    public BlockEspSupport(Module module) {
        this.module = module;
        for (Setting setting : module.settings) settings.put(setting.id, setting);
        selected.when(() -> false);
        List<Setting> added = List.of(
            new Setting.Action("rescan", "Scan status / rescan", "Enable Block ESP or restart its scan. Only blocks sent by the server can be shown.", () -> status,
                () -> { module.setEnabled(true); reset(); }),
            search,
            new Setting.Listing("searchResults", "Search results (toggle the lamp)", "Click a lamp to enable or disable an exact block.", this::searchEntries),
            new Setting.Listing("customBlocks", "Selected blocks", "Enabled custom blocks. X removes a selection.", this::selectedEntries),
            filter, customColor, selected);
        module.settings.addAll(0, added);
    }

    private void syncIds() {
        if (selected.v.equals(selectedText)) return;
        selectedText = selected.v;
        Set<String> ids = new HashSet<>();
        for (String id : selected.v.split(",")) if (!id.isBlank()) ids.add(id.trim());
        selectedIds = Set.copyOf(ids);
    }

    public void toggle(String id) {
        syncIds();
        TreeSet<String> ids = new TreeSet<>(selectedIds);
        if (!ids.remove(id)) ids.add(id);
        selected.v = String.join(",", ids);
        syncIds();
        Pulse.markDirty();
    }

    private void remove(String id) {
        syncIds();
        if (selectedIds.contains(id)) toggle(id);
    }

    public List<Block> searchBlocks(String query) {
        String key = query.strip().toLowerCase(Locale.ROOT).replace(' ', '_');
        if (key.equals(resultKey)) return results;
        resultKey = key;
        if (key.isEmpty()) return results = List.of();
        List<Block> matches = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (block.defaultBlockState().isAir()) continue;
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            String name = block.getName().getString().toLowerCase(Locale.ROOT).replace(' ', '_');
            if (id.contains(key) || name.contains(key)) matches.add(block);
        }
        matches.sort(Comparator.comparingInt((Block b) -> {
            String id = BuiltInRegistries.BLOCK.getKey(b).toString();
            return id.equals(key) || id.equals("minecraft:"+key) ? 0 : 1;
        }).thenComparing(b -> BuiltInRegistries.BLOCK.getKey(b).toString()));
        return results = List.copyOf(matches);
    }

    public List<Setting.Listing.Entry> searchEntries() {
        syncIds();
        return searchBlocks(search.v).stream().limit(32).map(block -> entry(BuiltInRegistries.BLOCK.getKey(block).toString())).toList();
    }

    private List<Setting.Listing.Entry> selectedEntries() {
        syncIds();
        return selectedIds.stream().sorted().map(this::entry).toList();
    }

    private Setting.Listing.Entry entry(String id) {
        return new Setting.Listing.Entry(id, "", customColor.get(), selectedIds.contains(id), () -> toggle(id), () -> remove(id));
    }

    private boolean on(String key) { return settings.get(key) instanceof Setting.Bool b && b.v; }
    private double number(String key, double fallback) { return settings.get(key) instanceof Setting.Num n ? n.v : fallback; }
    public int colorFor(BlockState state) { syncIds(); return classify(state).color(); }

    private Match classify(BlockState state) {
        if (state.isAir()) return Match.NONE;
        if (selectedIds.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString())) return new Match(customColor.get(), 0);
        if (filter.v == 1) return Match.NONE;
        if (on("chest") && (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.BARREL) || state.is(Blocks.ENDER_CHEST))) return new Match(0xFFFFA040, 1);
        if (on("shulker") && state.is(BlockTags.SHULKER_BOXES)) return new Match(0xFFC876FF, 1);
        if (on("spawner") && (state.is(Blocks.SPAWNER) || state.is(Blocks.TRIAL_SPAWNER))) return new Match(0xFFFF5AD8, 1);
        if (on("diamond") && (state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE))) return new Match(0xFF55E6FF, 2);
        if (on("debris") && state.is(Blocks.ANCIENT_DEBRIS)) return new Match(0xFFBC927D, 2);
        if (on("emerald") && (state.is(Blocks.EMERALD_ORE) || state.is(Blocks.DEEPSLATE_EMERALD_ORE))) return new Match(0xFF4EE69B, 2);
        if (on("gold") && state.is(BlockTags.GOLD_ORES)) return new Match(0xFFFFD65A, 3);
        if (on("iron") && state.is(BlockTags.IRON_ORES)) return new Match(0xFFE0C8B0, 3);
        if (on("redstone") && (state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE))) return new Match(0xFFFF5555, 3);
        if (on("lapis") && (state.is(Blocks.LAPIS_ORE) || state.is(Blocks.DEEPSLATE_LAPIS_ORE))) return new Match(0xFF557DFF, 3);
        return Match.NONE;
    }

    public void reset() { owner = null; cursor = 0; plan = List.of(); nearest.clear(); visible = List.of(); memo.clear(); }

    public void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { reset(); status = "Join a world"; return; }
        if (!EspMods.allowed(mc)) { reset(); status = "Allow server below"; return; }
        syncIds();
        String key = selected.v + ":" + filter.v + ":" + customColor.v + ":" + number("range",48) + ":" + number("max",300);
        for (String id : List.of("diamond","debris","emerald","gold","iron","redstone","lapis","chest","shulker","spawner")) key += ":" + on(id);
        if (owner != mc.level || !key.equals(scanKey) || mc.player.blockPosition().distSqr(origin) > 256) {
            reset(); owner = mc.level; scanKey = key;
        }
        if (cursor >= plan.size()) startScan(mc);
        double radius = number("range",48);
        int limit = (int) number("max",300);
        int inspected = 0, fullSections = 0;
        while (cursor < plan.size() && inspected++ < 128 && fullSections < 6) {
            Section section = plan.get(cursor++);
            LevelChunk chunk = mc.level.getChunkSource().getChunk(section.x(), section.z(), ChunkStatus.FULL, false);
            if (chunk == null) continue;
            LevelChunkSection blocks = chunk.getSection(section.index());
            if (blocks == null || blocks.hasOnlyAir() || !blocks.maybeHas(state -> memo.computeIfAbsent(state, this::classify).color() != 0)) continue;
            fullSections++;
            int yBase = mc.level.getSectionYFromSectionIndex(section.index()) << 4;
            for (int y=0;y<16;y++) for (int z=0;z<16;z++) for (int x=0;x<16;x++) {
                BlockState state = blocks.getBlockState(x,y,z);
                Match match = memo.computeIfAbsent(state, this::classify);
                if (match.color() == 0) continue;
                BlockPos pos = new BlockPos((section.x()<<4)+x,yBase+y,(section.z()<<4)+z);
                double dx=pos.getX()-origin.getX(), dz=pos.getZ()-origin.getZ();
                if (dx*dx+dz*dz > radius*radius) continue;
                Found found = new Found(pos, match.color(), match.priority(), pos.distSqr(origin));
                if (nearest.size() < limit) nearest.add(found);
                else if (order.compare(found,nearest.peek()) < 0) { nearest.poll(); nearest.add(found); }
            }
        }
        if (!nearest.isEmpty() || cursor >= plan.size()) visible = nearest.stream().sorted(order).toList();
        status = visible.size() + " shown" + (cursor < plan.size() ? " / scanning" : " / rescan");
    }

    private void startScan(Minecraft mc) {
        origin = mc.player.blockPosition();
        nearest.clear(); cursor = 0;
        List<Section> sections = new ArrayList<>();
        int r = ((int) number("range",48) >> 4) + 1;
        int cx=origin.getX()>>4, cz=origin.getZ()>>4;
        for (int dx=-r;dx<=r;dx++) for(int dz=-r;dz<=r;dz++) for(int i=0;i<mc.level.getSectionsCount();i++) {
            double dy=(mc.level.getSectionYFromSectionIndex(i)<<4)+8-origin.getY();
            double distance=dx*dx*256+dz*dz*256+dy*dy;
            sections.add(new Section(cx+dx,cz+dz,i,distance));
        }
        sections.sort(Comparator.comparingDouble(Section::distance));
        plan=sections;
    }

    public void overlay(Draw draw, Minecraft mc) {
        if (owner != mc.level || mc.player == null || mc.gui.hud.isHidden() || !EspMods.allowed(mc)) return;
        float[][] points = new float[8][3];
        boolean[] valid = new boolean[8];
        int[][] edges={{0,1},{2,3},{4,5},{6,7},{0,2},{1,3},{4,6},{5,7},{0,4},{1,5},{2,6},{3,7}};
        for (Found found : visible) {
            BlockPos p=found.pos();
            if (!mc.level.hasChunkAt(p)) continue;
            int color=colorFor(mc.level.getBlockState(p));
            if(color==0) continue;
            for(int i=0;i<8;i++) valid[i]=Projector.project(p.getX()+((i&1)==0?.02:.98),p.getY()+((i&2)==0?.02:.98),p.getZ()+((i&4)==0?.02:.98),points[i]);
            for(int[] edge:edges) if(valid[edge[0]] && valid[edge[1]]) {
                float[] a=points[edge[0]], b=points[edge[1]];
                draw.line(a[0],a[1],b[0],b[1],1.5f,color);
            }
        }
    }
    private record Match(int color,int priority) { static final Match NONE=new Match(0,99); }
    private record Found(BlockPos pos,int color,int priority,double distance) {}
    private record Section(int x,int z,int index,double distance) {}
}
