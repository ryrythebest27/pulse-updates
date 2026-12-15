package ultrafps.pulse.combat;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

public final class Friends extends Module {
    public final Setting.Text name = text("name", "Player name", "Enter the exact Minecraft username, then press Add player.", "", 16);
    public final Setting.Color color = color("color", "Friend ESP color", "Color for friends in Player ESP and tracers.", 0xff55ffbb);
    public final Setting.Text saved = text("saved", "Saved friends", "Persistent player names and known UUIDs.", "", 16384);
    private String cached;
    private List<Friend> entries = List.of();
    public record Friend(String name, String uuid) {}

    public Friends() {
        super("friends", "Friends", "Exclude friends from assisted targeting, Auto Trap, Anti Mace and explosive targeting. Miss Guard can also protect them from manual attacks. Enable to apply the list.", Items.PLAYER_HEAD, false, -1, Cat.PVP);
        saved.when(() -> false);
        action("add", "Add player", "Saves this name; online players are also identified by UUID.", () -> "ADD PLAYER", () -> {
            if (add(name.v, Minecraft.getInstance())) { name.v = ""; Pulse.toast("Friend added", true); }
            else Pulse.toast("Enter a valid player name (1-16 letters, numbers or _)", false);
        });
        settings.add(new Setting.Listing("list", "Saved friends", "Click X to remove a friend.", this::listing));
    }
    private void sync() {
        if (Objects.equals(cached, saved.v)) return;
        cached = saved.v;
        List<Friend> next = new ArrayList<>();
        for (String record : saved.v.split(";")) {
            String[] parts = record.split("\\|", -1);
            if (parts.length == 2 && validName(parts[0]) && (parts[1].isEmpty() || validUuid(parts[1]))) next.add(new Friend(parts[0], parts[1]));
        }
        entries = List.copyOf(next);
    }
    public static boolean validName(String name) { return name != null && name.matches("[A-Za-z0-9_]{1,16}"); }
    private static boolean validUuid(String value) { try { UUID.fromString(value); return true; } catch (IllegalArgumentException ignored) { return false; } }
    public boolean add(String value, Minecraft mc) {
        String clean = value.strip();
        if (!validName(clean)) return false;
        sync();
        String uuid = "";
        if (mc != null && mc.level != null) for (Player p : mc.level.players()) {
            if (p.getGameProfile().name().equalsIgnoreCase(clean)) { uuid = p.getUUID().toString(); clean = p.getGameProfile().name(); break; }
        }
        List<Friend> next = new ArrayList<>();
        for (Friend old : entries) if (!old.name().equalsIgnoreCase(clean) && (uuid.isEmpty() || !old.uuid().equals(uuid))) next.add(old);
        next.add(new Friend(clean, uuid)); write(next); return true;
    }
    public void remove(String value) { sync(); write(entries.stream().filter(f -> !f.name().equalsIgnoreCase(value)).toList()); }
    private void write(List<Friend> list) {
        saved.v = String.join(";", list.stream().map(f -> f.name() + "|" + f.uuid()).toList());
        sync(); Pulse.markDirty();
    }
    public boolean contains(Player player) {
        sync();
        for (Friend f : entries) {
            if (!f.uuid().isEmpty() && player.getUUID() != null && f.uuid().equals(player.getUUID().toString())) return true;
            if (player.getGameProfile() != null && f.name().equalsIgnoreCase(player.getGameProfile().name())) return true;
        }
        return false;
    }
    public static boolean isFriend(Entity entity) {
        return entity instanceof Player player && UtilityModules.friends != null && UtilityModules.friends.active() && UtilityModules.friends.contains(player);
    }
    private List<Setting.Listing.Entry> listing() {
        sync();
        return entries.stream().map(f -> new Setting.Listing.Entry(f.name(), f.uuid().isEmpty() ? "name" : "UUID saved", color.get(), true, () -> {}, () -> remove(f.name()))).toList();
    }
}
