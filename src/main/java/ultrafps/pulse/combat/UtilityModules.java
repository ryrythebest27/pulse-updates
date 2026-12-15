package ultrafps.pulse.combat;

import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

public final class UtilityModules {
    public static AutoTool autoTool;
    public static HotbarRefill refill;
    public static ProjectilePreview projectiles;
    public static Friends friends;
    public static MissGuard missGuard;
    public static InventoryMovement inventoryMove;
    public static MenuCrouch menuCrouch;
    public static FallDefense fallDefense;
    private UtilityModules() {}
    public static void register() {
        if (autoTool != null) return;
        autoTool = Pulse.add(new AutoTool());
        refill = Pulse.add(new HotbarRefill());
        projectiles = Pulse.add(new ProjectilePreview());
        friends = Pulse.add(new Friends());
        missGuard = Pulse.add(new MissGuard());
        inventoryMove = Pulse.add(new InventoryMovement());
        menuCrouch = Pulse.add(new MenuCrouch());
        Logouts.instance = Pulse.add(new Logouts());
        ClearScreen.instance = Pulse.add(new ClearScreen());
        ultrafps.pulse.ascension.EmeraldAscension.register();
        fallDefense = Pulse.add(new FallDefense());
        MovementModules.register();
        FunModules.register();
        FunExtras.register();
        EndCombatModules.register();
        Spider.instance = Pulse.add(new Spider());
        Schematics.instance = Pulse.add(new Schematics());
        Macros.instance = Pulse.add(new Macros());
        NoFall.instance = Pulse.add(new NoFall());
        ProjectileBoosts.register();
        SuperSpear.instance = Pulse.add(new SuperSpear());
        SeedFinder.instance = Pulse.add(new SeedFinder());
        AntiAntiXray.instance = Pulse.add(new AntiAntiXray());
        MapPerformance.instance = Pulse.add(new MapPerformance());
        VanillaIdentity.instance = Pulse.add(new VanillaIdentity());
        ExplosiveModules.register();
    }
    public static final class MissGuard extends Module {
        public final Setting.Bool misses = bool("misses", "Prevent empty swings", "Ignore attack clicks that target empty space. Block mining still works.", true);
        public final Setting.Bool protectFriends = bool("friends", "Protect friends", "Block manual attacks against players saved in the enabled Friends module.", true);
        MissGuard() { super("missguard", "Miss Guard", "Filters your manual clicks after Aim Assist, Silent Aim and Reach choose a target. Never attacks automatically.", Items.SHIELD, false, -1, Cat.PVP); }
    }
}
