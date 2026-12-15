import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.LinkedHashMap;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import org.mockito.ArgumentCaptor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import ultrafps.pulse.combat.BackSlapDial;
import ultrafps.pulse.combat.CombatActions;
import ultrafps.pulse.combat.CombatModules;
import ultrafps.pulse.combat.ReachActions;
import ultrafps.pulse.combat.LootBeams;
import ultrafps.pulse.combat.StashFinder;
import ultrafps.pulse.combat.SprintStateAccess;
import ultrafps.pulse.combat.BlockEspSupport;
import ultrafps.pulse.combat.Nuker;
import ultrafps.pulse.combat.MiningStateAccess;
import ultrafps.pulse.combat.UtilityModules;
import ultrafps.pulse.combat.Friends;
import ultrafps.pulse.combat.AutoTool;
import ultrafps.pulse.combat.HotbarRefill;
import ultrafps.pulse.combat.ProjectilePreview;
import ultrafps.pulse.combat.FallDefense;
import ultrafps.pulse.combat.MiningSelectionAccess;
import ultrafps.pulse.combat.MovementModules;
import ultrafps.pulse.combat.VanillaIdentity;
import ultrafps.pulse.combat.ExplosionSafety;
import ultrafps.pulse.combat.ExplosiveModules;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.Difficulty;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.BrandPayload;
import net.minecraft.network.protocol.common.custom.DiscardedPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.KnownPack;
import ultrafps.pulse.Setting;
import ultrafps.pulse.mods.EspMods;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.border.WorldBorder;
import ultrafps.pulse.Pulse;
import org.mockito.MockedStatic;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

/** Exercises production methods against the real game classes with controlled world/network doubles. */
public class TargetingChecks {
    private static int checks;

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++;
        System.out.println("PASS " + message);
    }

    private static void field(Object owner, Class<?> type, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name);
        field.setAccessible(true);
        field.set(owner, value);
    }

    private static <T extends LivingEntity> T entity(Class<T> type, double x, double z) {
        T entity = mock(type);
        when(entity.isAlive()).thenReturn(true);
        when(entity.getBoundingBox()).thenReturn(new AABB(x - 0.3, 0.7, z - 0.3, x + 0.3, 1.3, z + 0.3));
        return entity;
    }

    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        CombatModules.register();
        Minecraft mc = mock(Minecraft.class);
        mc.player = mock(LocalPlayer.class, withSettings().extraInterfaces(SprintStateAccess.class));
        java.util.concurrent.atomic.AtomicBoolean sentSprint = new java.util.concurrent.atomic.AtomicBoolean();
        SprintStateAccess sprintState = (SprintStateAccess) mc.player;
        when(sprintState.pulse$sentSprint()).thenAnswer(inv -> sentSprint.get());
        doAnswer(inv -> { sentSprint.set(inv.getArgument(0)); return null; }).when(sprintState).pulse$sentSprint(anyBoolean());
        mc.level = mock(ClientLevel.class);
        mc.gameMode = mock(MultiPlayerGameMode.class);
        Gui gui = mock(Gui.class);
        Options options = mock(Options.class);
        KeyMapping attack = mock(KeyMapping.class);
        field(mc, Minecraft.class, "gui", gui);
        field(mc, Minecraft.class, "options", options);
        field(options, Options.class, "keyAttack", attack);
        when(mc.player.isAlive()).thenReturn(true);
        when(mc.player.getEyePosition()).thenReturn(new Vec3(0, 1, 0));
        when(mc.player.getViewVector(1)).thenReturn(new Vec3(0, 0, 1));
        when(mc.player.getBoundingBox()).thenReturn(new AABB(-0.3, 0, -0.3, 0.3, 1.8, 0.3));
        when(mc.player.entityInteractionRange()).thenReturn(3.0);
        when(mc.level.clip(any(ClipContext.class))).thenReturn(BlockHitResult.miss(new Vec3(0, 1, 2), Direction.NORTH, BlockPos.ZERO));
        Player player = entity(Player.class, 0.6, 2);
        Mob mob = entity(Mob.class, 0, 2);
        LivingEntity other = entity(LivingEntity.class, 0, 1);
        when(mc.level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class), any())).thenReturn(List.of(player, mob, other));

        check(CombatActions.target(mc, 3, 60, 0) == player, "Players mode excludes mobs");
        check(CombatActions.target(mc, 3, 60, 1) == mob, "Mobs mode excludes players");
        check(CombatActions.target(mc, 3, 60, 2) == mob, "Both mode chooses the closest crosshair angle");
        when(mc.player.isAlliedTo(player)).thenReturn(true);
        check(CombatActions.target(mc, 3, 60, 0) == null, "Allied players are excluded");
        when(mc.player.isAlliedTo(player)).thenReturn(false);
        when(player.isSpectator()).thenReturn(true);
        check(CombatActions.target(mc, 3, 60, 0) == null, "Spectators are excluded");
        when(player.isSpectator()).thenReturn(false);
        when(player.isAlive()).thenReturn(false);
        check(CombatActions.target(mc, 3, 60, 0) == null, "Dead targets are excluded");
        when(player.isAlive()).thenReturn(true);
        when(player.isRemoved()).thenReturn(true);
        check(CombatActions.target(mc, 3, 60, 0) == null, "Removed targets are excluded");
        when(player.isRemoved()).thenReturn(false);
        check(CombatActions.target(mc, 1, 60, 0) == null, "Targets beyond range are excluded");
        check(CombatActions.target(mc, 3, 10, 0) == null, "Targets outside the selected cone are excluded");
        when(mc.level.clip(any(ClipContext.class))).thenReturn(new BlockHitResult(new Vec3(0, 1, 1), Direction.NORTH, BlockPos.ZERO, false));
        check(CombatActions.target(mc, 3, 60, 2) == null, "Walls block target selection");
        when(mc.level.clip(any(ClipContext.class))).thenReturn(BlockHitResult.miss(new Vec3(0, 1, 2), Direction.NORTH, BlockPos.ZERO));
        when(mc.player.entityInteractionRange()).thenReturn(8.0);
        check(CombatActions.meleeRange(mc) == 3, "Targeting stays capped at three blocks");
        when(mc.player.entityInteractionRange()).thenReturn(2.0);
        check(CombatActions.meleeRange(mc) == 2, "Lower game interaction range is respected");
        when(mc.player.entityInteractionRange()).thenReturn(3.0);

        check(!CombatModules.aim.enabled && !CombatModules.silentAim.enabled, "New aiming modules default off");
        check(CombatModules.aim.targets.current().equals("Players"), "Existing configs default to Players");
        CombatModules.aim.targets.load("Mobs");
        check(CombatModules.aim.targets.save().equals("Mobs"), "Target choice survives settings serialization");
        CombatModules.aim.targets.load("Players");
        CombatModules.aim.enabled = true;
        when(attack.isDown()).thenReturn(false);
        CombatActions.assist(mc, 0.05);
        verify(mc.player, never()).setYRot(anyFloat());
        check(true, "Aim Assist waits for the first click");
        mc.hitResult = new EntityHitResult(player, CombatActions.aimPoint(player));
        CombatActions.prepareManualClick(mc);
        CombatActions.assist(mc, 0.05);
        verify(mc.player).setYRot(-6f);
        check(true, "Aim Assist keeps tracking after attack is released");
        clearInvocations(mc.player);
        CombatModules.silentAim.enabled = true;
        CombatActions.assist(mc, 0.05);
        verify(mc.player).setYRot(-6f);
        check(true, "Aim Assist lock works while Silent Aim is enabled");
        clearInvocations(mc.player);
        Player closerToCrosshair = entity(Player.class, 0, 1.5);
        when(mc.level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class), any())).thenReturn(List.of(closerToCrosshair, player, mob));
        CombatActions.assist(mc, 0.05);
        verify(mc.player).setYRot(-6f);
        check(true, "Lock stays on the clicked player when another crosses the crosshair");
        clearInvocations(mc.player);
        when(player.getBoundingBox()).thenReturn(new AABB(1.7, 0.7, 3.7, 2.3, 1.3, 4.3));
        CombatActions.assist(mc, 0.05);
        verify(mc.player).setYRot(-6f);
        check(true, "Camera follows knockback beyond melee range");
        when(player.getBoundingBox()).thenReturn(new AABB(0.3, 0.7, 1.7, 0.9, 1.3, 2.3));
        clearInvocations(mc.player);
        when(mc.level.clip(any(ClipContext.class))).thenReturn(new BlockHitResult(Vec3.ZERO, Direction.NORTH, BlockPos.ZERO, false));
        CombatActions.assist(mc, 0.05);
        verify(mc.player, never()).setYRot(anyFloat());
        check(true, "Lost line of sight clears the lock");
        when(mc.level.clip(any(ClipContext.class))).thenReturn(BlockHitResult.miss(Vec3.ZERO, Direction.NORTH, BlockPos.ZERO));
        CombatActions.assist(mc, 0.05);
        verify(mc.player, never()).setYRot(anyFloat());
        check(true, "Cleared lock requires a new click");
        when(mc.level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class), any())).thenReturn(List.of(player, mob, other));
        CombatModules.silentAim.targets.load("Mobs");
        HitResult original = BlockHitResult.miss(Vec3.ZERO, Direction.UP, BlockPos.ZERO);
        mc.hitResult = original;
        mc.crosshairPickEntity = player;
        CombatActions.prepareManualClick(mc);
        check(mc.crosshairPickEntity == mob, "Silent Aim selects configured mobs on manual click");
        verifyNoInteractions(mc.gameMode);
        check(true, "Target selection generates no automatic attack");
        CombatActions.finishManualClick(mc);
        check(mc.hitResult == original && mc.crosshairPickEntity == player, "Manual-click targeting is restored afterwards");
        when(gui.screen()).thenReturn(mock(Screen.class));
        check(!CombatActions.playing(mc), "Menus pause combat assistance");
        when(gui.screen()).thenReturn(null);

        ClientPacketListener connection = mock(ClientPacketListener.class);
        field(mc.player, LocalPlayer.class, "connection", connection);
        when(mc.player.getYRot()).thenReturn(25f);
        when(mc.player.getXRot()).thenReturn(10f);
        try (CombatActions.Rotation rotation = new CombatActions.Rotation(mc.player, 205, 0)) {
            verify(mc.player).setYRot(-155f);
        }
        verify(mc.player).setYRot(25f);
        verify(mc.player).setXRot(10f);
        verify(connection, times(2)).send(any());
        check(true, "Silent interaction sends rotation and restores original orientation");
        clearInvocations(connection, mc.player);
        CombatModules.backSlap.enabled = true;
        CombatModules.backSlap.angle.set(180);
        when(mc.player.isSprinting()).thenReturn(false);
        when(mc.player.getAttackStrengthScale(0.5f)).thenReturn(1f);
        CombatActions.beforeAttack(mc, player);
        verify(mc.player).setSprinting(true);
        verify(mc.player).setYRot(-155f);
        CombatActions.afterAttack(mc);
        verify(mc.player).setSprinting(false);
        verify(mc.player).setYRot(25f);
        ArgumentCaptor<net.minecraft.network.protocol.Packet<?>> packets = ArgumentCaptor.forClass(net.minecraft.network.protocol.Packet.class);
        verify(connection, times(4)).send(packets.capture());
        List<net.minecraft.network.protocol.Packet<?>> sent = packets.getAllValues();
        check(((ServerboundPlayerCommandPacket) sent.get(0)).getAction() == ServerboundPlayerCommandPacket.Action.START_SPRINTING,
            "BackSlap starts sprint without a duplicate stop while standing");
        check(((ServerboundPlayerCommandPacket) sent.get(3)).getAction() == ServerboundPlayerCommandPacket.Action.STOP_SPRINTING,
            "BackSlap restores the previous non-sprinting state");
        clearInvocations(connection, mc.player);
        CombatActions.beforeAttack(mc, player);
        CombatActions.afterAttack(mc);
        verify(connection, times(4)).send(any());
        check(true, "Each charged BackSlap hit gets fresh sprint state");
        clearInvocations(connection, mc.player);
        when(mc.player.isSprinting()).thenReturn(true);
        sentSprint.set(true);
        CombatActions.beforeAttack(mc, player);
        CombatActions.afterAttack(mc);
        ArgumentCaptor<net.minecraft.network.protocol.Packet<?>> sprintPackets = ArgumentCaptor.forClass(net.minecraft.network.protocol.Packet.class);
        verify(connection,times(6)).send(sprintPackets.capture());
        boolean state=true;
        for (var packet : sprintPackets.getAllValues()) {
            if (!(packet instanceof ServerboundPlayerCommandPacket command)) continue;
            boolean desired=command.getAction()==ServerboundPlayerCommandPacket.Action.START_SPRINTING;
            check(state!=desired,"BackSlap sprint commands alternate without duplicate states");
            state=desired;
        }
        check(sentSprint.get() && state,"BackSlap keeps vanilla's sent-sprint tracker synchronized after a sprinting hit");
        when(mc.player.isSprinting()).thenReturn(false);
        sentSprint.set(false);
        clearInvocations(connection, mc.player);
        when(mc.player.getAttackStrengthScale(0.5f)).thenReturn(0.5f);
        CombatActions.beforeAttack(mc, player);
        CombatActions.afterAttack(mc);
        verify(mc.player, never()).setSprinting(anyBoolean());
        check(true, "Uncharged hits do not prepare sprint state");
        when(mc.player.getAttackStrengthScale(0.5f)).thenReturn(1f);
        CombatModules.backSlap.sprintSync.v = false;
        CombatActions.beforeAttack(mc, player);
        CombatActions.afterAttack(mc);
        verify(mc.player, never()).setSprinting(anyBoolean());
        check(true, "Manual sprint option leaves sprint state alone");
        CombatModules.backSlap.sprintSync.v = true;

        Inventory inventory = mock(Inventory.class);
        InventoryMenu menu = mock(InventoryMenu.class);
        field(mc.player, Player.class, "inventoryMenu", menu);
        mc.player.containerMenu = menu;
        when(mc.player.getInventory()).thenReturn(inventory);
        when(inventory.getItem(anyInt())).thenReturn(ItemStack.EMPTY);
        ItemStack totem = mock(ItemStack.class);
        when(totem.is(Items.TOTEM_OF_UNDYING)).thenReturn(true);
        when(inventory.getItem(4)).thenReturn(totem);
        when(menu.getCarried()).thenReturn(ItemStack.EMPTY);
        when(mc.player.getOffhandItem()).thenReturn(ItemStack.EMPTY);
        when(mc.player.getHealth()).thenReturn(10f);
        mc.player.tickCount = 100;
        CombatActions.equipTotem(mc);
        verify(mc.gameMode).handleContainerInput(0, 40, 40, ContainerInput.SWAP, mc.player);
        check(true, "Auto Totem uses an offhand swap from the correct hotbar slot");
        clearInvocations(mc.gameMode);
        CombatActions.equipTotem(mc);
        verifyNoInteractions(mc.gameMode);
        check(true, "Auto Totem respects its retry interval");
        mc.player.tickCount = 110;
        when(mc.player.getHealth()).thenReturn(20f);
        CombatActions.equipTotem(mc);
        verifyNoInteractions(mc.gameMode);
        check(true, "Auto Totem respects the health threshold");
        CombatModules.totem.always.v = true;
        when(menu.getCarried()).thenReturn(mock(ItemStack.class));
        CombatActions.equipTotem(mc);
        verifyNoInteractions(mc.gameMode);
        check(true, "Auto Totem pauses while an item is on the cursor");

        BackSlapDial dial = new BackSlapDial();
        dial.layout(480, 270, 152, 52, 176, 166);
        check(dial.click(412, 150, 1), "Inventory dial accepts left mouse input");
        check(CombatModules.backSlap.angle.v == 90, "Dial right selects positive 90 degrees");
        dial.drag(362, 150);
        check(CombatModules.backSlap.angle.v == -90, "Dial left selects negative 90 degrees");
        dial.drag(387, 150);
        check(CombatModules.backSlap.angle.v == 0, "Dial center resets direction");
        dial.release(387, 150);
        check(!dial.click(200, 100, 1), "Inventory clicks outside the dial pass through");
        reachChecks(mc);
        lootChecks(mc);
        stashChecks(mc);
        blockSearchChecks(mc);
        nukerChecks(mc);
        utilityChecks();
        expansionChecks();
        funAndLocatorChecks();
        endAndFunChecks();
        System.out.println("ALL " + checks + " CHECKS PASSED");
    }

    private static void reachChecks(Minecraft mc) {
        CombatActions.clearAimLock();
        CombatModules.aim.enabled = false;
        CombatModules.silentAim.enabled = false;
        clearInvocations(mc.gameMode);
        Player near = entity(Player.class, 0, 4.5);
        Player far = entity(Player.class, 0, 5.8);
        Player offAxis = entity(Player.class, 1, 4);
        for (Player entity : List.of(near, far, offAxis)) {
            when(entity.isPickable()).thenReturn(true);
            when(entity.isAttackable()).thenReturn(true);
        }
        when(mc.level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class), any())).thenReturn(List.of(far, offAxis, near));
        HitResult miss = BlockHitResult.miss(new Vec3(0, 1, 4.5), Direction.NORTH, BlockPos.ZERO);
        mc.hitResult = miss;
        mc.crosshairPickEntity = null;
        when(mc.level.clip(any(ClipContext.class))).thenReturn((BlockHitResult) miss);
        check(ReachActions.pick(mc) == null, "Disabled Reach preserves vanilla targeting");
        CombatModules.reach.enabled = true;
        check(CombatActions.meleeRange(mc) == 5, "Reach defaults to five blocks and extends aim targeting");
        EntityHitResult picked = ReachActions.pick(mc);
        check(picked != null && picked.getEntity() == near && Math.abs(picked.getLocation().z - 4.2) < 0.001,
            "Reach hits the nearest intersecting hitbox, ignoring off-axis targets");
        when(near.isRemoved()).thenReturn(true);
        check(ReachActions.pick(mc) == null, "Removed and out-of-range targets are skipped");
        CombatModules.reach.distance.set(6);
        check(ReachActions.pick(mc).getEntity() == far, "Increasing Reach selects a target beyond five blocks");
        when(near.isRemoved()).thenReturn(false);
        BlockHitResult wall = new BlockHitResult(new Vec3(0, 1, 4), Direction.NORTH, BlockPos.ZERO, false);
        when(mc.level.clip(any(ClipContext.class))).thenReturn(wall);
        check(ReachActions.pick(mc) == null, "Terrain blocks extended hits");
        when(mc.level.clip(any(ClipContext.class))).thenReturn((BlockHitResult) miss);
        mc.hitResult = wall;
        check(ReachActions.pick(mc) == null, "A closer vanilla block selection retains mining priority");
        mc.hitResult = new EntityHitResult(offAxis, new Vec3(0, 1, 2));
        check(ReachActions.pick(mc) == null, "A closer vanilla entity retains attack priority");
        mc.hitResult = miss;
        CombatActions.prepareManualClick(mc);
        check(mc.crosshairPickEntity == near, "Reach replaces targeting during the manual click");
        verifyNoInteractions(mc.gameMode);
        CombatActions.finishManualClick(mc);
        check(mc.hitResult == miss && mc.crosshairPickEntity == null, "Reach restores selection before right-click use and the next frame");
        CombatModules.aim.enabled = true;
        CombatModules.silentAim.enabled = true;
        CombatModules.silentAim.targets.load("Players");
        CombatActions.prepareManualClick(mc);
        check(mc.crosshairPickEntity == near, "Reach and both aiming modules share the extended target");
        CombatActions.finishManualClick(mc);
        check(mc.hitResult == miss, "Combined Reach and Silent Aim restore the original selection once");
        CombatModules.reach.enabled = false;
        CombatModules.aim.enabled = false;
        CombatModules.silentAim.enabled = false;
        CombatActions.clearAimLock();
    }

    private static ItemEntity loot(Rarity rarity, double distance) {
        ItemStack stack = mock(ItemStack.class);
        when(stack.getRarity()).thenReturn(rarity);
        ItemEntity item = mock(ItemEntity.class);
        when(item.getItem()).thenReturn(stack);
        when(item.position()).thenReturn(new Vec3(0, 1, distance));
        return item;
    }

    @SuppressWarnings("unchecked")
    private static void lootChecks(Minecraft mc) throws Exception {
        LootBeams beams = CombatModules.lootBeams;
        check(!beams.enabled, "Loot beams default off for existing configurations");
        for (Rarity rarity : Rarity.values()) {
            ItemStack stack = mock(ItemStack.class);
            when(stack.getRarity()).thenReturn(rarity);
            check(LootBeams.tier(stack) == rarity.ordinal(), "Loot tier recognizes " + rarity);
        }
        check(beams.colorFor(Rarity.RARE) == 0xFF55E6FF && beams.colorFor(Rarity.EPIC) == 0xFFCF80FF,
            "Rare and epic drops have distinct cyan and purple beams");
        Field cache = LootBeams.class.getDeclaredField("items");
        cache.setAccessible(true);
        ItemEntity common = loot(Rarity.COMMON, 2);
        ItemEntity epic = loot(Rarity.EPIC, 40);
        ItemEntity rare = loot(Rarity.RARE, 10);
        ItemEntity far = loot(Rarity.EPIC, 100);
        ItemEntity gone = loot(Rarity.EPIC, 1);
        when(gone.isRemoved()).thenReturn(true);
        ItemEntity empty = loot(Rarity.EPIC, 1);
        when(empty.getItem().isEmpty()).thenReturn(true);
        when(mc.level.getEntitiesOfClass(eq(ItemEntity.class), any(AABB.class), any()))
            .thenReturn(List.of(common, far, rare, epic, gone, empty));
        beams.tick(mc);
        check(((List<ItemEntity>) cache.get(beams)).equals(List.of(epic, rare, common)),
            "Loot scan prioritizes rarity and excludes distant, removed and empty drops");
        beams.minimum.load("Rare");
        beams.tick(mc);
        check(((List<ItemEntity>) cache.get(beams)).equals(List.of(epic, rare)), "Minimum rarity hides common drops");
        ClientLevel previousLevel = mc.level;
        mc.level = null;
        beams.tick(mc);
        check(((List<ItemEntity>) cache.get(beams)).isEmpty(), "Leaving a world clears loot references");
        mc.level = previousLevel;
        beams.minimum.load("Common");
    }

    private static void stashChecks(Minecraft mc) throws Exception {
        StashFinder finder = new StashFinder();
        check(finder.wanted(Blocks.CHEST.defaultBlockState()) && finder.wanted(Blocks.TRAPPED_CHEST.defaultBlockState()),
            "Stash Finder includes normal and trapped chests");
        check(!finder.wanted(Blocks.ENDER_CHEST.defaultBlockState()) && !finder.wanted(Blocks.BARREL.defaultBlockState()),
            "Ender chests and optional barrels are excluded by default");
        finder.barrels.v = true;
        check(finder.wanted(Blocks.BARREL.defaultBlockState()), "Barrels can be included");
        finder.barrels.v = false;
        Set<BlockPos> positions = Set.of(new BlockPos(-1,0,0),new BlockPos(0,0,0),new BlockPos(8,0,0),new BlockPos(40,0,0));
        List<StashFinder.Cluster> groups = StashFinder.clusters(positions, Vec3.ZERO, 3);
        check(groups.size() == 1 && groups.getFirst().members().size() == 3,
            "Nearby chests group across negative coordinates and bucket boundaries");
        check(StashFinder.clusters(positions, Vec3.ZERO, 1).size() == 2,
            "Distant chests form separate stashes and lone chests can be enabled");
        check(StashFinder.clusters(positions, Vec3.ZERO, 4).isEmpty(), "Minimum chest count suppresses smaller groups");
        check(!StashFinder.near(Vec3.ZERO, new BlockPos(0,80,0),64), "Search radius includes vertical distance");

        finder.chat.v = false;
        finder.sound.v = false;
        when(mc.player.position()).thenReturn(new Vec3(0,1,0));
        ClientChunkCache chunks = mock(ClientChunkCache.class);
        LevelChunk chunk = mock(LevelChunk.class);
        when(mc.level.getChunkSource()).thenReturn(chunks);
        when(chunks.getChunk(0,0,ChunkStatus.FULL,false)).thenReturn(chunk);
        Map<BlockPos, BlockEntity> storage = new LinkedHashMap<>();
        for (int x=1; x<=3; x++) {
            BlockPos pos = new BlockPos(x,1,3);
            BlockEntity chest = mock(BlockEntity.class);
            when(chest.getBlockPos()).thenReturn(pos);
            when(chest.getBlockState()).thenReturn(Blocks.CHEST.defaultBlockState());
            storage.put(pos, chest);
        }
        when(chunk.getBlockEntities()).thenReturn(storage);
        when(mc.level.hasChunkAt(any(BlockPos.class))).thenReturn(true);
        when(mc.level.getBlockState(any(BlockPos.class))).thenAnswer(inv -> storage.containsKey(inv.getArgument(0))
            ? Blocks.CHEST.defaultBlockState() : Blocks.AIR.defaultBlockState());
        try (MockedStatic<Pulse> pulse = mockStatic(Pulse.class)) {
            finder.tick(mc);
            verify(chunks, times(4)).getChunk(anyInt(), anyInt(), eq(ChunkStatus.FULL), eq(false));
            check(true, "Stash scanning visits only four loaded chunks per tick");
            for (int i=0; i<61; i++) finder.tick(mc);
            pulse.verify(() -> Pulse.toast(contains("Possible stash: 3"), eq(true)), times(1));
            check(true, "Chest discovery emits one alert across repeated scans");
            verify(chunks, never()).getChunk(anyInt(), anyInt(), any(), eq(true));
            check(true, "Stash scanning never requests unloaded chunks");
            storage.clear();
            for (int i=0; i<31; i++) finder.tick(mc);
            Field found = StashFinder.class.getDeclaredField("found");
            found.setAccessible(true);
            check(((List<?>) found.get(finder)).isEmpty(), "Removed chest clusters disappear on the next scan");
            ClientLevel originalLevel = mc.level;
            mc.level = null;
            finder.tick(mc);
            Field announced = StashFinder.class.getDeclaredField("announced");
            announced.setAccessible(true);
            check(((Map<?,?>) announced.get(finder)).isEmpty(), "Changing worlds clears previous stash notifications");
            mc.level = originalLevel;
        }
    }

    private static void blockSearchChecks(Minecraft mc) throws Exception {
        ultrafps.pulse.Module module=new ultrafps.pulse.Module("blockesp-test","Block ESP","Test",Items.DIAMOND,false,-1,ultrafps.pulse.Module.Cat.SURVIVAL) {};
        module.settings.add(new Setting.Bool("diamond","Diamond","",true));
        module.settings.add(new Setting.Num("range","Range","",16,16,96,8,""));
        module.settings.add(new Setting.Num("max","Maximum","",50,50,1000,50,""));
        BlockEspSupport support=new BlockEspSupport(module);
        check(support.searchBlocks("diamond block").contains(Blocks.DIAMOND_BLOCK),"Block search accepts readable names with spaces");
        check(support.searchBlocks("minecraft:oak_log").getFirst()==Blocks.OAK_LOG,"Exact registry IDs rank first in block search");
        check(support.searchBlocks("not-a-real-block-xyz").isEmpty(),"Unknown block searches return no false matches");
        check(support.colorFor(Blocks.DIAMOND_ORE.defaultBlockState())!=0,"Existing Block ESP presets remain effective");
        support.toggle("minecraft:oak_log");
        check(support.colorFor(Blocks.OAK_LOG.defaultBlockState())!=0,"Search selection highlights blocks outside the original preset list");
        support.filter.load("Selected only");
        check(support.colorFor(Blocks.DIAMOND_ORE.defaultBlockState())==0,"Selected-only mode hides preset ores");
        String saved=support.selected.save();
        support.selected.v="";
        check(support.colorFor(Blocks.OAK_LOG.defaultBlockState())==0,"Removing a custom selection stops its highlight");
        support.selected.load(saved);
        check(support.colorFor(Blocks.OAK_LOG.defaultBlockState())!=0,"Custom block selections survive settings serialization");
        support.search.v="oak_log";
        check(support.searchEntries().getFirst().shown(),"Search result lamp reflects the saved selection");

        ClientChunkCache chunks=mock(ClientChunkCache.class);
        LevelChunk chunk=mock(LevelChunk.class);
        LevelChunkSection section=mock(LevelChunkSection.class);
        when(mc.level.getChunkSource()).thenReturn(chunks);
        when(chunks.getChunk(0,0,ChunkStatus.FULL,false)).thenReturn(chunk);
        when(chunk.getSection(0)).thenReturn(section);
        when(mc.level.getSectionsCount()).thenReturn(1);
        when(mc.level.getSectionYFromSectionIndex(0)).thenReturn(0);
        when(mc.player.blockPosition()).thenReturn(new BlockPos(1,1,1));
        when(section.maybeHas(any())).thenReturn(true);
        when(section.getBlockState(anyInt(),anyInt(),anyInt())).thenAnswer(inv -> (int)inv.getArgument(0)==2 && (int)inv.getArgument(1)==1 && (int)inv.getArgument(2)==2
            ? Blocks.OAK_LOG.defaultBlockState() : Blocks.AIR.defaultBlockState());
        try(MockedStatic<EspMods> esp=mockStatic(EspMods.class)) {
            esp.when(() -> EspMods.allowed(mc)).thenReturn(true);
            support.tick(mc);
            Field visible=BlockEspSupport.class.getDeclaredField("visible"); visible.setAccessible(true);
            check(((List<?>)visible.get(support)).size()==1,"Block ESP publishes nearby selected blocks during the first scan tick");
            verify(chunks,never()).getChunk(anyInt(),anyInt(),any(),eq(true));
            check(true,"Block ESP scans only already-loaded chunks");
            support.toggle("minecraft:oak_log");
            support.tick(mc);
            check(((List<?>)visible.get(support)).isEmpty(),"Changing selected blocks invalidates old scan results immediately");
        }
    }

    private static void utilityChecks() throws Exception {
        Minecraft mc=mock(Minecraft.class);
        mc.player=mock(LocalPlayer.class); mc.level=mock(ClientLevel.class);
        mc.gameMode=mock(MultiPlayerGameMode.class,withSettings().extraInterfaces(MiningSelectionAccess.class));
        Gui gui=mock(Gui.class); Options options=mock(Options.class);
        field(mc,Minecraft.class,"gui",gui); field(mc,Minecraft.class,"options",options);
        when(mc.player.isAlive()).thenReturn(true); when(mc.player.getAbilities()).thenReturn(new net.minecraft.world.entity.player.Abilities());
        when(mc.player.position()).thenReturn(Vec3.ZERO); when(mc.player.getEyePosition()).thenReturn(new Vec3(0,1.62,0));
        when(mc.player.getBoundingBox()).thenReturn(new AABB(-.3,0,-.3,.3,1.8,.3));
        when(mc.player.getViewVector(1)).thenReturn(new Vec3(0,0,1));
        Inventory inventory=mock(Inventory.class); when(mc.player.getInventory()).thenReturn(inventory);
        InventoryMenu menu=mock(InventoryMenu.class); field(mc.player,Player.class,"inventoryMenu",menu); mc.player.containerMenu=menu;
        when(menu.getCarried()).thenReturn(ItemStack.EMPTY);
        ItemStack[] items=new ItemStack[36]; java.util.Arrays.fill(items,ItemStack.EMPTY);
        java.util.concurrent.atomic.AtomicInteger selected=new java.util.concurrent.atomic.AtomicInteger(0);
        when(inventory.getSelectedSlot()).thenAnswer(i->selected.get());
        doAnswer(i->{selected.set(i.getArgument(0)); return null;}).when(inventory).setSelectedSlot(anyInt());
        when(inventory.getItem(anyInt())).thenAnswer(i->items[(int)i.getArgument(0)]);
        when(mc.player.getMainHandItem()).thenAnswer(i->items[selected.get()]);
        when(mc.level.getBlockState(any(BlockPos.class))).thenReturn(Blocks.STONE.defaultBlockState());
        when(mc.level.clip(any())).thenReturn(BlockHitResult.miss(new Vec3(0,1,3),Direction.NORTH,BlockPos.ZERO));
        check(!UtilityModules.autoTool.active() && !UtilityModules.refill.active() && !UtilityModules.projectiles.active() && !UtilityModules.friends.active()
            && !UtilityModules.missGuard.active() && !UtilityModules.inventoryMove.active() && !UtilityModules.fallDefense.active(),"All seven additions start disabled");

        Player friend=entity(Player.class,0,2);
        var uuid=java.util.UUID.fromString("00000000-0000-0000-0000-000000000022");
        when(friend.getUUID()).thenReturn(uuid); when(friend.getGameProfile()).thenReturn(new com.mojang.authlib.GameProfile(uuid,"Friendly"));
        when(mc.level.players()).thenReturn((List)List.of(friend));
        Friends friends=UtilityModules.friends;
        check(!friends.add("bad name!",mc),"Friends rejects malformed names");
        check(friends.add("Friendly",mc),"Friends adds online players by name"); friends.enabled=true;
        check(Friends.isFriend(friend),"Saved friends are recognized by UUID");
        String saved=friends.saved.save(); friends.saved.v="";
        check(!Friends.isFriend(friend),"Removing saved entries immediately releases protection");
        friends.saved.load(saved); check(Friends.isFriend(friend),"Friend entries survive settings serialization");
        when(friend.getGameProfile()).thenReturn(new com.mojang.authlib.GameProfile(uuid,"Renamed"));
        check(Friends.isFriend(friend),"A known friend's UUID survives a name change");
        when(mc.level.getEntitiesOfClass(eq(LivingEntity.class),any(AABB.class),any())).thenReturn(List.of(friend));
        check(CombatActions.target(mc,3,180,0)==null,"Assisted targeting and Auto Trap skip friends");
        UtilityModules.missGuard.enabled=true;
        mc.hitResult=new EntityHitResult(friend); check(CombatActions.blockManualClick(mc),"Miss Guard blocks a manual hit on a friend");
        mc.hitResult=BlockHitResult.miss(Vec3.ZERO,Direction.NORTH,BlockPos.ZERO); check(CombatActions.blockManualClick(mc),"Miss Guard blocks empty swings");
        mc.hitResult=new BlockHitResult(Vec3.ZERO,Direction.UP,BlockPos.ZERO,false); check(!CombatActions.blockManualClick(mc),"Miss Guard leaves block mining intact");
        friends.remove("Friendly"); mc.hitResult=new EntityHitResult(friend); check(!CombatActions.blockManualClick(mc),"Removing a friend allows ordinary manual attacks");
        friends.enabled=false; UtilityModules.missGuard.enabled=false;

        items[0]=testStack(Items.STICK,1); items[1]=testStack(Items.DIAMOND_PICKAXE,1); items[2]=testStack(Items.DIAMOND_AXE,1);
        check(UtilityModules.autoTool.bestSlot(mc,Blocks.STONE.defaultBlockState())==1,"Auto Tool chooses a pickaxe for stone");
        check(UtilityModules.autoTool.bestSlot(mc,Blocks.OAK_LOG.defaultBlockState())==2,"Auto Tool chooses an axe for logs");
        items[1].setDamageValue(items[1].getMaxDamage()-2);
        check(UtilityModules.autoTool.bestSlot(mc,Blocks.STONE.defaultBlockState())!=1,"Auto Tool protects almost-broken tools");
        items[1]=testStack(Items.DIAMOND_PICKAXE,1); UtilityModules.autoTool.enabled=true;
        try(AutoTool.Selection scope=AutoTool.select(mc,BlockPos.ZERO)) { check(selected.get()==1,"Auto Tool selects its tool only inside the mining action"); }
        check(selected.get()==0,"Auto Tool restores the original visible selection");
        try(AutoTool.Selection scope=AutoTool.select(mc,BlockPos.ZERO)) { throw new IllegalStateException("probe"); } catch(IllegalStateException expected) {}
        check(selected.get()==0,"Auto Tool also restores selection when mining throws");
        verify((MiningSelectionAccess)mc.gameMode,times(4)).pulse$syncSelected();
        check(true,"Tool entry and exit both synchronize vanilla's held-slot tracker");
        when(mc.player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MINING_EFFICIENCY)).thenReturn(26d);
        try(AutoTool.Selection scope=AutoTool.select(mc,BlockPos.ZERO)) { check(Math.abs(AutoTool.adjustSpeed(mc.player,Blocks.STONE.defaultBlockState(),34)-8)<.001,"Silent tool prediction does not assume a cached enchantment bonus is synchronized"); }
        check(AutoTool.adjustSpeed(mc.player,Blocks.STONE.defaultBlockState(),34)==34,"Normally held tools retain their full enchantment speed");
        UtilityModules.autoTool.enabled=false;

        java.util.Arrays.fill(items,ItemStack.EMPTY); items[0]=testStack(Items.ENDER_PEARL,1); items[10]=testStack(Items.ENDER_PEARL,8); items[11]=testStack(Items.SNOWBALL,16);
        HotbarRefill refill=new HotbarRefill();
        doAnswer(i->{int source=i.getArgument(1),dest=i.getArgument(2); ItemStack old=items[dest];items[dest]=items[source];items[source]=old;return null;})
            .when(mc.gameMode).handleContainerInput(anyInt(),anyInt(),anyInt(),eq(ContainerInput.SWAP),eq(mc.player));
        refill.tick(mc); items[0]=ItemStack.EMPTY; mc.player.tickCount=10; refill.tick(mc);
        check(items[0].is(Items.ENDER_PEARL) && items[0].getCount()==8 && items[10].isEmpty(),"Hotbar Refill swaps matching stock into the depleted slot");
        check(items[11].is(Items.SNOWBALL) && selected.get()==0,"Refill preserves other items and selection");
        var inventoryScreen=mock(net.minecraft.client.gui.screens.inventory.InventoryScreen.class);
        when(gui.screen()).thenReturn(inventoryScreen); refill.tick(mc); items[0]=ItemStack.EMPTY;
        items[10]=testStack(Items.ENDER_PEARL,4); when(gui.screen()).thenReturn(null); mc.player.tickCount=20; refill.tick(mc);
        check(items[0].isEmpty(),"Manual inventory removals are not immediately refilled");
        items[0]=testStack(Items.ENDER_PEARL,1); refill.tick(mc); items[0]=ItemStack.EMPTY;
        ItemStack carried=testStack(Items.DIAMOND,1); when(menu.getCarried()).thenReturn(carried); mc.player.tickCount=30; refill.tick(mc);
        check(items[0].isEmpty(),"Refill pauses while an item is on the cursor"); when(menu.getCarried()).thenReturn(ItemStack.EMPTY);

        KeyMapping up=mock(KeyMapping.class),down=mock(KeyMapping.class),left=mock(KeyMapping.class),right=mock(KeyMapping.class),jump=mock(KeyMapping.class),sprint=mock(KeyMapping.class);
        field(options,Options.class,"keyUp",up); field(options,Options.class,"keyDown",down); field(options,Options.class,"keyLeft",left);
        field(options,Options.class,"keyRight",right); field(options,Options.class,"keyJump",jump); field(options,Options.class,"keySprint",sprint);
        when(mc.isWindowActive()).thenReturn(true); when(gui.screen()).thenReturn(inventoryScreen);
        var input=UtilityModules.inventoryMove.read(mc,k->k==up || k==jump);
        check(input.forward() && input.jump() && !input.shift(),"Inventory Move reads movement and jump without consuming shift-click");
        when(inventoryScreen.isInputCaptured()).thenReturn(true);
        check(UtilityModules.inventoryMove.read(mc,k->true).equals(net.minecraft.world.entity.player.Input.EMPTY),"Recipe search captures typing without moving the player");
        when(inventoryScreen.isInputCaptured()).thenReturn(false); when(mc.isWindowActive()).thenReturn(false);
        check(UtilityModules.inventoryMove.read(mc,k->true).equals(net.minecraft.world.entity.player.Input.EMPTY),"Inventory movement stops when the window loses focus");
        when(mc.isWindowActive()).thenReturn(true); when(gui.screen()).thenReturn(null);
        var chestScreen=mock(net.minecraft.client.gui.screens.inventory.ContainerScreen.class);
        when(gui.screen()).thenReturn(chestScreen);
        check(UtilityModules.inventoryMove.read(mc,k->k==up).forward(), "Inventory Move supports chest screens");
        UtilityModules.inventoryMove.storage.v=false;
        check(UtilityModules.inventoryMove.read(mc,k->true).equals(Input.EMPTY), "Storage movement can be disabled separately");
        UtilityModules.inventoryMove.storage.v=true;
        var renameBox=mock(net.minecraft.client.gui.components.EditBox.class);when(renameBox.isFocused()).thenReturn(true);
        when(chestScreen.children()).thenReturn((List)List.of(renameBox));
        check(UtilityModules.inventoryMove.read(mc,k->true).equals(Input.EMPTY), "Focused container text fields suppress movement");
        when(gui.screen()).thenReturn(null);

        var pearl=ProjectilePreview.profile(mc,testStack(Items.ENDER_PEARL,1));
        var potion=ProjectilePreview.profile(mc,testStack(Items.SPLASH_POTION,1));
        check(pearl.speed()==1.5 && pearl.gravity()==.03 && potion.pitchOffset()==-20,"Projectile profiles use the game's pearl and potion parameters");
        Vec3 velocity=ProjectilePreview.launch(0,0,pearl,new Vec3(.2,.4,0),true);
        check(Math.abs(velocity.z-1.5)<.0001 && Math.abs(velocity.x-.2)<.0001 && velocity.y==0,"Projectile launch inherits horizontal movement but not grounded vertical movement");
        var crossbowProfile=new ProjectilePreview.Profile(3.15,.05,0,false,false,1);
        check(ProjectilePreview.launch(0,0,crossbowProfile,new Vec3(.4,.2,0),false).equals(new Vec3(0,0,3.15)),"Crossbow shots do not inherit the shooter's movement");
        check(ProjectilePreview.advanceVelocity(new Vec3(0,0,1),pearl,false).y<0,"Gravity bends thrown trajectories downward");
        check(ProjectilePreview.advanceVelocity(new Vec3(0,0,1),pearl,true).z < ProjectilePreview.advanceVelocity(new Vec3(0,0,1),pearl,false).z,"Water adds projectile drag");
        when(mc.level.hasChunkAt(any())).thenReturn(true); when(mc.level.getFluidState(any())).thenReturn(net.minecraft.world.level.material.Fluids.EMPTY.defaultFluidState());
        when(mc.level.clip(any())).thenReturn(new BlockHitResult(new Vec3(0,1,2),Direction.NORTH,new BlockPos(0,1,2),false));
        var path=UtilityModules.projectiles.simulate(mc,new Vec3(0,1,0),new Vec3(0,0,3),pearl,List.of());
        check(path.hit() && !path.entity() && path.points().getLast().z==2,"Projectile prediction stops at the terrain collision");
        when(mc.level.hasChunkAt(any())).thenReturn(false);
        path=UtilityModules.projectiles.simulate(mc,new Vec3(0,1,0),new Vec3(0,0,3),pearl,List.of());
        check(!path.hit() && path.points().size()==1,"Projectile prediction stops at unloaded terrain");

        check(FallDefense.approach(Vec3.ZERO,new Vec3(0,20,0),new Vec3(0,-1,0),20,12,3.5)>=0,"Fall Defense detects a fast player at the adjustable height limit");
        check(FallDefense.approach(Vec3.ZERO,new Vec3(0,21,0),new Vec3(0,-1,0),20,12,3.5)<0,"Fall Defense respects the height limit");
        check(FallDefense.approach(Vec3.ZERO,new Vec3(0,10,0),new Vec3(0,-.2,0),20,12,3.5)<0,"Slow falls do not trigger Fall Defense");
        check(FallDefense.approach(Vec3.ZERO,new Vec3(0,10,0),new Vec3(0,1,0),20,12,3.5)<0,"Rising players do not trigger Fall Defense");
        check(FallDefense.approach(Vec3.ZERO,new Vec3(15,10,0),new Vec3(0,-1,0),20,12,3.5)<0,"Distant falling players are outside the approach corridor");
        check(FallDefense.approach(Vec3.ZERO,new Vec3(5,10,0),new Vec3(-.5,-1,0),20,12,3.5)>=0,"Fall Defense predicts a player moving horizontally toward you");
        check(!UtilityModules.fallDefense.maceOnly.v && UtilityModules.fallDefense.web.v,"Fall Defense covers last-second mace swaps and enables double-web mode");
        UtilityModules.fallDefense.sound.v=false; UtilityModules.fallDefense.web.v=false;
        when(friend.position()).thenReturn(new Vec3(0,20,0)); mc.player.tickCount=40; UtilityModules.fallDefense.tick(mc);
        when(friend.position()).thenReturn(new Vec3(0,18.8,0)); mc.player.tickCount=41; UtilityModules.fallDefense.tick(mc);
        check(UtilityModules.fallDefense.threat()!=null,"Observed falling movement triggers without holding a mace");
        when(mc.player.isAlliedTo(friend)).thenReturn(true); mc.player.tickCount=42; UtilityModules.fallDefense.tick(mc);
        check(UtilityModules.fallDefense.threat()==null,"Fall Defense ignores teammates");
        UtilityModules.fallDefense.sound.v=true; UtilityModules.fallDefense.web.v=true;
    }

    private static void expansionChecks() throws Exception {
        check(!MovementModules.flight.active() && !MovementModules.airJump.active() && !MovementModules.speed.active() && !MovementModules.jesus.active(), "Movement modules start disabled");
        Input forward = new Input(true,false,false,false,false,false,false);
        Input diagonal = new Input(true,false,true,false,false,false,false);
        check(Math.abs(MovementModules.horizontal(diagonal,0,.4).length()-.4)<1e-8, "Diagonal movement does not exceed configured speed");
        check(MovementModules.horizontal(Input.EMPTY,0,.4).equals(Vec3.ZERO), "No direction input creates no horizontal flight movement");
        check(MovementModules.horizontal(forward,90,.4).x < -.399, "Movement follows rotated player yaw");
        check(MovementModules.horizontal(new Input(true,true,true,true,false,false,false),0,.4).equals(Vec3.ZERO), "Opposing direction keys cancel each other");
        check(UtilityModules.fallDefense.name.equals("Anti Mace") && UtilityModules.fallDefense.id.equals("falldefense"), "Anti Mace rename preserves previous config ID");
        check(UtilityModules.fallDefense.mode.v == 1, "Existing Fall Defense behavior defaults to double web");
        check(UtilityModules.fallDefense.addIgnored("Friendly") && UtilityModules.fallDefense.ignores("friendly"), "Anti Mace ignore names are case insensitive");
        check(!UtilityModules.fallDefense.addIgnored("bad name!"), "Anti Mace rejects invalid ignored names");
        String saved=UtilityModules.fallDefense.ignored.save(); UtilityModules.fallDefense.ignored.v="";UtilityModules.fallDefense.ignored.load(saved);
        check(UtilityModules.fallDefense.ignores("Friendly"), "Anti Mace ignore list survives serialization independently of Friends");
        UtilityModules.fallDefense.removeIgnored("friendly");check(!UtilityModules.fallDefense.ignores("Friendly"), "Removing an Anti Mace exclusion takes effect");
        check(FallDefense.aimedOrNear(Vec3.ZERO,new Vec3(1,20,0),new Vec3(1,21.6,0),new Vec3(1,0,0),2.5,35), "A nearby horizontal faller triggers even when looking elsewhere");
        check(!FallDefense.aimedOrNear(Vec3.ZERO,new Vec3(4,20,0),new Vec3(4,21.6,0),new Vec3(1,0,0),2.5,35), "A distant faller looking away is filtered");
        check(FallDefense.aimedOrNear(Vec3.ZERO,new Vec3(4,20,0),new Vec3(4,21.6,0),new Vec3(-4,-20.7,0).normalize(),2.5,35), "A faller aiming at the player passes the intent filter");
        check(VanillaIdentity.enabledNow(), "Vanilla Identity is enabled by default");
        var brand = new ServerboundCustomPayloadPacket(new BrandPayload("fabric,pulse"));
        check(((BrandPayload)((ServerboundCustomPayloadPacket)VanillaIdentity.outgoing(brand)).payload()).brand().equals("vanilla"), "Outgoing custom brand is rewritten to vanilla");
        check(VanillaIdentity.outgoing(new ServerboundCustomPayloadPacket(new DiscardedPayload(Identifier.parse("fabric:register")))) == null, "Fabric channel announcement is suppressed");
        check(VanillaIdentity.outgoing(new ServerboundCustomPayloadPacket(new DiscardedPayload(Identifier.parse("minecraft:register")))) == null, "Minecraft register payload cannot expose mod channels");
        check(VanillaIdentity.outgoing(new ServerboundCustomPayloadPacket(new DiscardedPayload(Identifier.parse("pulse:hello")))) == null, "Mod-specific custom payload is suppressed");
        var normal = net.minecraft.network.protocol.game.ServerboundPunchPacket.INSTANCE;
        check(VanillaIdentity.outgoing(normal)==normal, "Normal vanilla gameplay packets pass unchanged");
        List<KnownPack> packs=List.of(new KnownPack("minecraft","core","26.3"),new KnownPack("pulse","extra","1"));
        check(VanillaIdentity.packs(packs).equals(List.of(packs.getFirst())), "Known-pack negotiation retains vanilla and removes mod packs");
        VanillaIdentity.instance.enabled=false;
        check(VanillaIdentity.outgoing(brand)==brand && VanillaIdentity.packs(packs)==packs && VanillaIdentity.brand("fabric").equals("fabric"), "Disabling identity filtering preserves original communication");
        VanillaIdentity.instance.enabled=true;
        check(!ExplosiveModules.autoCrystal.active() && !ExplosiveModules.antiCrystal.active() && !ExplosiveModules.autoAnchor.active(), "All explosive modules start disabled");
        check(ExplosionSafety.rawDamage(0,6,1,Difficulty.NORMAL)==85, "Crystal explosion uses the vanilla raw damage formula");
        check(ExplosionSafety.rawDamage(0,5,1,Difficulty.NORMAL)==71, "Anchor explosion uses its smaller vanilla radius");
        check(ExplosionSafety.rawDamage(13,6,1,Difficulty.NORMAL)==0, "Crystals do not damage outside their blast radius");
        check(ExplosionSafety.rawDamage(0,6,1,Difficulty.HARD)==127.5, "Damage budget accounts for hard difficulty scaling");
        check(!ExplosionSafety.withinBudget(6,10,6,8), "A configured health floor blocks otherwise allowed self damage");
        check(!ExplosionSafety.withinBudget(7,20,6,8), "Self damage limit independently blocks detonation");
        check(ExplosionSafety.withinBudget(5,20,6,8), "Damage under both limits is allowed");
        check(ExplosionSafety.afterArmor(10,20,8)<4 && ExplosionSafety.afterArmor(10,0,0)==10, "Known armor reduces the budget while unarmored damage stays unchanged");
        check(!ExplosionSafety.withinBudget(Double.NaN,20,6,8), "Invalid damage estimates fail closed");
        Minecraft blast=mock(Minecraft.class);blast.level=mock(ClientLevel.class);blast.player=mock(LocalPlayer.class);
        when(blast.level.getDifficulty()).thenReturn(Difficulty.NORMAL);
        when(blast.player.position()).thenReturn(new Vec3(.5,0,.5));when(blast.player.getBoundingBox()).thenReturn(new AABB(.2,0,.2,.8,1.8,.8));
        when(blast.player.getHealth()).thenReturn(20f);when(blast.player.getMainHandItem()).thenReturn(ItemStack.EMPTY);
        BlockPos anchor=new BlockPos(0,1,2);Vec3 explosion=Vec3.atCenterOf(anchor);
        when(blast.level.getBlockState(any(BlockPos.class))).thenAnswer(i->anchor.equals(i.getArgument(0))?Blocks.RESPAWN_ANCHOR.defaultBlockState():Blocks.AIR.defaultBlockState());
        double falseCover=ExplosionSafety.damage(blast,explosion,5,blast.player,null);
        double actual=ExplosionSafety.damage(blast,explosion,5,blast.player,anchor);
        check(actual>falseCover+10,"Anchor damage excludes the anchor itself from cover");
        when(blast.level.players()).thenReturn(List.of());
        check(!ExplosionSafety.safe(blast,explosion,5,anchor,6,8),"Self damage is checked even if the world's player list omits the local player");
        var attributes=mock(net.minecraft.world.attribute.EnvironmentAttributeSystem.class);
        when(blast.level.environmentAttributes()).thenReturn(attributes);
        when(attributes.getValue(eq(net.minecraft.world.attribute.EnvironmentAttributes.RESPAWN_ANCHOR_WORKS),any(BlockPos.class))).thenReturn(true);
        check(!ExplosiveModules.anchorExplodes(blast,anchor),"Auto Anchor refuses respawn-enabled dimensions or regions");
        when(attributes.getValue(eq(net.minecraft.world.attribute.EnvironmentAttributes.RESPAWN_ANCHOR_WORKS),any(BlockPos.class))).thenReturn(false);
        check(ExplosiveModules.anchorExplodes(blast,anchor),"Anchor eligibility follows the actual environment attribute");
    }

    private static ItemStack testStack(net.minecraft.world.item.Item item,int count) {
        ItemStack stack=mock(ItemStack.class);
        when(stack.getItem()).thenReturn(item); when(stack.getCount()).thenReturn(count);
        when(stack.is(any(net.minecraft.world.item.Item.class))).thenAnswer(i->i.getArgument(0)==item);
        when(stack.getMaxStackSize()).thenReturn(64);
        when(stack.copy()).thenAnswer(i->testStack(item,count));
        when(stack.getOrDefault(any(),any())).thenAnswer(i->i.getArgument(1));
        boolean tool=item==Items.DIAMOND_PICKAXE || item==Items.DIAMOND_AXE;
        when(stack.isDamageableItem()).thenReturn(tool); when(stack.getMaxDamage()).thenReturn(100);
        var damage=new java.util.concurrent.atomic.AtomicInteger();
        when(stack.getDamageValue()).thenAnswer(i->damage.get());
        doAnswer(i->{damage.set(i.getArgument(0));return null;}).when(stack).setDamageValue(anyInt());
        when(stack.getDestroySpeed(any())).thenAnswer(i->{BlockState state=i.getArgument(0);return item==Items.DIAMOND_PICKAXE && state.is(Blocks.STONE) || item==Items.DIAMOND_AXE && state.is(Blocks.OAK_LOG) ? 8f : 1f;});
        when(stack.isCorrectToolForDrops(any())).thenAnswer(i->item==Items.DIAMOND_PICKAXE);
        return stack;
    }

    private static void funAndLocatorChecks() {
        var tactical=ultrafps.pulse.combat.FunModules.tactical;
        check(ultrafps.pulse.combat.PanelCatalog.includes(5,tactical)&&ultrafps.pulse.combat.PanelCatalog.includes(6,tactical)&&ultrafps.pulse.combat.PanelCatalog.includes(7,tactical),"Shared movement module belongs to all three new panels");
        check(!ultrafps.pulse.combat.PanelCatalog.includes(7,CombatModules.aim),"Fun panel excludes unrelated combat modules");
        check(ultrafps.pulse.combat.PanelCatalog.matches(5,tactical," vALORANT "),"Panel search is case insensitive and trims spaces");
        check(!ultrafps.pulse.combat.PanelCatalog.matches(7,tactical,"aim assist"),"Panel search excludes nonmatching modules");
        check(ultrafps.pulse.combat.PanelCatalog.includes(6,Pulse.byId("seedfinder")),"Seed Finder is discoverable in Cheats");
        var x=ultrafps.pulse.combat.FunModules.accelerate(Vec3.ZERO,new Vec3(0,0,1),.3,.1);
        check(Math.abs(x.z-.1)<1e-9,"Air acceleration limits velocity added per tick");
        x=ultrafps.pulse.combat.FunModules.accelerate(new Vec3(.2,0,.29),new Vec3(0,0,1),.3,.1);
        check(Math.abs(x.z-.3)<1e-9&&Math.abs(x.x-.2)<1e-9,"Acceleration preserves perpendicular momentum and caps projected speed");
        x=ultrafps.pulse.combat.FunModules.accelerate(new Vec3(0,0,.5),new Vec3(0,0,1),.3,.1);
        check(Math.abs(x.z-.5)<1e-9,"Air acceleration does not abruptly remove existing momentum");
        x=ultrafps.pulse.combat.FunModules.cap(new Vec3(3,0,4),2);
        check(Math.abs(x.length()-2)<1e-9&&Math.abs(x.x/x.z-.75)<1e-9,"Air speed cap preserves travel direction");
        check(ultrafps.pulse.combat.FunModules.cap(Vec3.ZERO,2).equals(Vec3.ZERO),"Zero velocity remains finite under speed cap");
        check(ultrafps.pulse.combat.SeedFinder.owns(" .LOCATE biome plains "),"Local locate detection handles case and surrounding whitespace");
        check(!ultrafps.pulse.combat.SeedFinder.owns(".locater")&&!ultrafps.pulse.combat.SeedFinder.owns("hello .locate biome plains"),"Normal chat is not intercepted as locate commands");
        check(ultrafps.pulse.combat.SeedFinder.mappedCommand("biome","minecraft:cherry_grove").equals("sm:locate biome cherry_grove"),"Namespaced biome maps to local client command");
        check(ultrafps.pulse.combat.SeedFinder.mappedCommand("structure","#minecraft:village").equals("sm:locate feature village"),"Vanilla structure-family syntax maps to local prediction");
        check(ultrafps.pulse.combat.SeedFinder.mappedCommand("structure","stronghold").equals("sm:locate feature stronghold"),"Stronghold uses specialized mapper search");
        boolean rejected=false;try{ultrafps.pulse.combat.SeedFinder.mappedCommand("structure","village;op");}catch(IllegalArgumentException e){rejected=true;}
        check(rejected,"Malformed names cannot inject extra commands");
        rejected=false;try{ultrafps.pulse.combat.SeedFinder.mappedCommand("anything","plains");}catch(IllegalArgumentException e){rejected=true;}
        check(rejected,"Unsupported locate type produces a clear error");
    }

    private static void endAndFunChecks() throws Exception {
        var box=new AABB(-.3,0,-.3,.3,1.8,.3);
        check(ultrafps.pulse.combat.EndCombatModules.collisionTick(new Vec3(0,1,8),new Vec3(0,.15,-1),box,12)>=0,"Incoming ballistic arrow intersects the future player box");
        check(ultrafps.pulse.combat.EndCombatModules.collisionTick(new Vec3(0,1,8),new Vec3(0,0,1),box,12)<0,"Projectile travelling away does not trigger guard");
        check(ultrafps.pulse.combat.EndCombatModules.collisionTick(new Vec3(4,1,8),new Vec3(0,.15,-1),box,12)<0,"Passing projectile outside the player box is ignored");
        check(ultrafps.pulse.combat.EndCombatModules.collisionTick(new Vec3(0,1,8),new Vec3(0,.15,-1),box,2)<0,"Projectile prediction respects the selected time horizon");
        check(ultrafps.pulse.combat.EndCombatModules.gemRisk("Gravity Gem").contains("Launch"),"Gravity gem hint identifies launch/pull risk");
        check(ultrafps.pulse.combat.EndCombatModules.gemRisk("Sonic Gem").contains("shield"),"Sonic hint does not promise shield protection");
        check(ultrafps.pulse.combat.EndCombatModules.gemRisk("Metal Gem").contains("backup"),"Metal hint recommends a backup weapon");
        check(ultrafps.pulse.combat.EndCombatModules.gemRisk("Diamond Sword")==null,"Ordinary named items do not expose a hidden gem");
        check(ultrafps.pulse.combat.EndCombatModules.gemRisk("Unknown Gem").contains("unconfirmed"),"Unrecognized gems are explicitly uncertain");
        var orbit=ultrafps.pulse.combat.FunExtras.orbitVelocity(new Vec3(0,0,-3.5),Vec3.ZERO,3.5,.25,1);
        check(orbit.x>0&&Math.abs(orbit.z)<1e-9,"Orbit follows a tangent at the requested radius");
        var reversed=ultrafps.pulse.combat.FunExtras.orbitVelocity(new Vec3(0,0,-3.5),Vec3.ZERO,3.5,.25,-1);
        check(reversed.x<0&&Math.abs(reversed.length()-.25)<1e-9,"Reversing orbit direction retains its speed cap");
        check(ultrafps.pulse.combat.FunExtras.orbitVelocity(Vec3.ZERO,Vec3.ZERO,3.5,.25,1).equals(Vec3.ZERO),"Overlapping orbit target cannot produce NaN motion");
        check(ultrafps.pulse.combat.FunExtras.orbitVelocity(new Vec3(0,0,-6),Vec3.ZERO,3.5,.25,1).z>0,"Orbit corrects inward from excessive distance");
        for(String id:List.of("dash","wallkick","glider","chargedleap"))check(ultrafps.pulse.combat.PanelCatalog.includes(7,Pulse.byId(id)),id+" is discoverable in Fun");
        check(!ultrafps.pulse.combat.PanelCatalog.includes(7,Pulse.byId("orbitstrafe")),"Removed Orbit Strafe is absent from Fun");
        check(!CombatModules.criticalMass.active(),"Critical Mass defaults off");
        check(ultrafps.pulse.combat.PanelCatalog.matches(3,CombatModules.criticalMass,"critical mass"),"Critical Mass is searchable in PvP");
        check(ultrafps.pulse.combat.PanelCatalog.matches(6,CombatModules.criticalMass,"critical mass"),"Critical Mass is searchable in Cheats");
        check(ultrafps.pulse.combat.EndCombatModules.cleanse.preserve.v&&!ultrafps.pulse.combat.EndCombatModules.cleanse.levitation.v,"Milk defaults preserve useful buffs and avoid stripping levitation over void");
        var p=java.nio.file.Files.createTempFile("pulse-migrate-",".properties");
        try {
            java.nio.file.Files.writeString(p,"speed.enabled=true\nspeed.rate=9.5\nspeed.air=false\nspeed.key=-1\n");
            ultrafps.pulse.combat.SettingsMigration.migrate(p);
            check(MovementModules.speed.enabled&&MovementModules.speed.rate.v==9.5&&!MovementModules.speed.air.v,"Legacy movement Speed settings migrate without losing user choices");
            java.nio.file.Files.writeString(p,"movespeed.enabled=false\nspeed.enabled=true\nspeed.rate=20\n");
            MovementModules.speed.enabled=false;MovementModules.speed.rate.set(7);
            ultrafps.pulse.combat.SettingsMigration.migrate(p);
            check(!MovementModules.speed.enabled&&MovementModules.speed.rate.v==7,"Existing independent Speed settings are not overwritten by migration");
        } finally {java.nio.file.Files.deleteIfExists(p);}
    }

    private static void nukerChecks(Minecraft mc) throws Exception {
        Nuker nuker=new Nuker();
        check(!nuker.active() && nuker.hold.v,"Nuker starts off and requires holding attack by default");
        nuker.enabled=true;
        when(mc.options.keyAttack.isDown()).thenReturn(false);
        mc.hitResult=BlockHitResult.miss(Vec3.ZERO,Direction.NORTH,BlockPos.ZERO);
        check(!nuker.controlling(mc),"Releasing attack pauses Nuker");
        nuker.hold.v=false;
        check(nuker.controlling(mc) && !nuker.ownsMiningInput(mc),"Enabled Nuker leaves ordinary mining alone until it owns a target");
        when(mc.player.blockInteractionRange()).thenReturn(4.5);
        when(mc.player.getBlockY()).thenReturn(1);
        WorldBorder border=mock(WorldBorder.class);
        when(mc.level.getWorldBorder()).thenReturn(border);
        when(border.isWithinBounds(any(BlockPos.class))).thenReturn(true);
        when(mc.level.hasChunkAt(any(BlockPos.class))).thenReturn(true);
        BlockPos stone=new BlockPos(0,1,2),floor=new BlockPos(0,0,1),chest=new BlockPos(1,1,1),bedrock=new BlockPos(1,1,2);
        Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
        blocks.put(stone,Blocks.STONE.defaultBlockState()); blocks.put(floor,Blocks.STONE.defaultBlockState());
        blocks.put(chest,Blocks.CHEST.defaultBlockState()); blocks.put(bedrock,Blocks.BEDROCK.defaultBlockState());
        when(mc.level.getBlockState(any(BlockPos.class))).thenAnswer(inv -> blocks.getOrDefault(inv.getArgument(0),Blocks.AIR.defaultBlockState()));
        BlockHitResult hit=new BlockHitResult(new Vec3(0.5,1.5,2),Direction.NORTH,stone,false);
        when(mc.level.clip(any(ClipContext.class))).thenReturn(hit);
        check(nuker.reachable(mc,stone)!=null,"Nuker selects a visible reachable block");
        check(nuker.reachable(mc,floor)==null,"Nuker preserves the floor by default");
        check(nuker.reachable(mc,chest)==null && nuker.reachable(mc,bedrock)==null,"Nuker skips protected storage and unbreakable blocks");
        nuker.radius.set(1);
        check(nuker.reachable(mc,stone)==null,"Nuker enforces its mining radius");
        nuker.radius.set(3);
        when(mc.level.clip(any(ClipContext.class))).thenReturn(new BlockHitResult(Vec3.ZERO,Direction.NORTH,BlockPos.ZERO,false));
        check(nuker.reachable(mc,stone)==null,"Nuker does not select blocks behind an obstruction");
        when(mc.level.clip(any(ClipContext.class))).thenReturn(hit);
        mc.gameMode=mock(MultiPlayerGameMode.class,withSettings().extraInterfaces(MiningStateAccess.class));
        when(mc.gameMode.startDestroyBlock(stone,Direction.NORTH)).thenReturn(true);
        when(mc.gameMode.continueDestroyBlock(stone,Direction.NORTH)).thenAnswer(inv -> { blocks.remove(stone); return true; });
        when(mc.player.getMainHandItem()).thenReturn(mock(ItemStack.class));
        nuker.tick(mc);
        check(nuker.ownsMiningInput(mc),"Nuker preserves ongoing progress only for its own mining target");
        nuker.tick(mc);
        verify(mc.gameMode,times(1)).startDestroyBlock(stone,Direction.NORTH);
        verify(mc.gameMode,times(1)).continueDestroyBlock(stone,Direction.NORTH);
        check(true,"Nuker keeps hard-block progress instead of restarting its target each tick");
        check(!nuker.ownsMiningInput(mc),"Nuker releases normal mining input after its target breaks");
        blocks.put(stone,Blocks.STONE.defaultBlockState());
        nuker.tick(mc);
        nuker.hold.v=true;
        nuker.tick(mc);
        verify(mc.gameMode).stopDestroyBlock();
        check(true,"Nuker aborts its in-progress mining when attack is released");
    }
}

