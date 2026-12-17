package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

/** Modules use Pulse's existing menu, persistence and per-module error handling. */
public final class CombatModules {
    public static AimAssist aim;
    public static SilentAim silentAim;
    public static AutoHit autoHit;
    public static BackSlap backSlap;
    public static ShieldBreaker shield;
    public static AutoTrap trap;
    public static AutoTotem totem;
    public static Scaffold scaffold;
    public static Reach reach;
    public static LootBeams lootBeams;
    public static StashFinder stashFinder;
    public static Nuker nuker;
    public static CriticalMass criticalMass;

    private CombatModules() {}

    public static void register() {
        if (aim != null) return;
        aim = Pulse.add(new AimAssist());
        silentAim = Pulse.add(new SilentAim());
        autoHit = Pulse.add(new AutoHit());
        SpinAssistModule.instance = Pulse.add(new SpinAssistModule());
        ComboAssist.instance = Pulse.add(new ComboAssist());
        AttributeSwap.instance = Pulse.add(new AttributeSwap());
        backSlap = Pulse.add(new BackSlap());
        shield = Pulse.add(new ShieldBreaker());
        trap = Pulse.add(new AutoTrap());
        totem = Pulse.add(new AutoTotem());
        scaffold = Pulse.add(new Scaffold());
        reach = Pulse.add(new Reach());
        lootBeams = Pulse.add(new LootBeams());
        stashFinder = Pulse.add(new StashFinder());
        nuker = Pulse.add(new Nuker());
        criticalMass = Pulse.add(new CriticalMass());
        AutoHitActions.register();
        ultrafps.pulse.chess.ChessClient.register();
        ultrafps.pulse.phone.PhoneHook.register();
        ultrafps.pulse.phone.clips.ClipsModule.register();
        ultrafps.pulse.update.UpdatesModule.register();
        UtilityModules.register();
    }

    public static final class AimAssist extends Module {
        public final Setting.Bool realistic = bool("realistic", "Realistic Aim Assist", "Weighted head/body/legs tracking, confirmed-hit streaks and smooth correlated corrections. Starts at 25% / 50% / 25%; a repeated successful region gains 10 percentage points up to 85%.", false);
        public final Setting.Bool allowSpin = bool("allowSpin", "Allow manual spins", "Yield to a sudden deliberate turn away. Rejoin smoothly when you finish the turn or return to the opponent; never fight your 360.", true);
        public final Setting.Bool assist360 = bool("assist360", "360 Assist", "Keep the start of a manual full turn free, then brake near the locked opponent and settle onto their body. Works with either regular or realistic tracking.", false);
        public final Setting.Num catchStrength = num("catchStrength", "360 catch strength", "How much mouse motion is slowed near the end of the turn.",75,20,100,5,"%");
        public final Setting.Num catchWindow = num("catchWindow", "360 catch window", "Begin slowing this many degrees before returning to the opponent.",45,15,90,5," deg");
        public final Setting.Bool customRange = bool("customRange", "Custom aim distance", "Choose how far an attack click can acquire a visible target. This changes camera assistance only; Auto Hit and Reach control attack distance.", false);
        public final Setting.Num acquireRange = num("acquireRange", "Acquire distance", "Maximum distance for selecting a target when Custom aim distance is enabled.", 3, 1, 16, .1, " blocks");
        public final Setting.Choice targets = choice("targets", "Target types", "Players selects other players. Mobs includes hostile mobs and animals. Both includes all of those. Teammates are skipped.", 0, "Players", "Mobs", "Both");
        public final Setting.Num fov = num("fov", "Targeting cone", "Total angle around your crosshair. 60 degrees means 30 degrees to either side. Requires a clear view and a target within attack range, including Reach when enabled.", 60, 5, 180, 5, " deg");
        public final Setting.Num speed = num("speed", "Tracking speed", "Maximum camera turn per second after your first attack click. Higher values follow the locked target faster.", 120, 20, 540, 10, " deg/s");
        public final Setting.Num lockRange = num("lockRange", "Follow distance", "Keep following the clicked target up to this distance, or the custom acquisition distance if larger. Attack range stays separate. Losing sight or leaving range clears the lock.", 6, 3, 16, 0.5, " blocks");
        public final Setting.Bool pitch = bool("pitch", "Vertical tracking", "Also track the opponent vertically.", true);
        public final Setting.Bool lead = bool("lead", "Predict movement", "Lead the locked opponent slightly using their smoothed movement.", true);
        public final Setting.Num leadTime = num("leadTime", "Aim look-ahead", "How far ahead of the opponent's movement to aim. Sudden direction changes can still need correction.",80,0,250,10," ms");
        public final Setting.Bool bow = bool("bow", "Bow aimbot", "Automatically aim while drawing a bow, compensating for arrow gravity, drag and your movement. You choose when to release. Honors Friends, teams and target types.", false);
        public final Setting.Num bowRange = num("bowRange", "Bow range", "Maximum bow target distance. Unreachable or obstructed trajectories are ignored.", 64, 8, 128, 4, " blocks");
        public final Setting.Num bowFov = num("bowFov", "Bow targeting cone", "Select bow targets within this cone around your view. Bow aiming does not require a melee click first.", 120, 10, 360, 5, " degrees");
        public final Setting.Bool bowLead = bool("bowLead", "Lead bow targets", "Predict a moving target continuing at its current velocity. Sudden direction changes can still miss.", true);
        private long lastFrame;

        AimAssist() {
            super("aimassist", "Aim Assist", "Your first attack click locks onto a visible target. Keeps following after you release attack. Click another target to switch. Toggle off to release. Works alongside Silent Aim.", Items.BOW, false, -1, Cat.PVP);
            assist360.when(()->false);allowSpin.when(()->realistic.v);acquireRange.when(()->customRange.v);catchStrength.when(()->true);catchWindow.when(()->true);leadTime.when(()->lead.v);
        }

        @Override protected void onEnable(){ComboAssist.syncPart(0,true);}

        @Override public void frame(Minecraft mc) {
            long now = System.nanoTime();
            double elapsed = lastFrame == 0 ? 0 : Math.min(0.05, (now - lastFrame) / 1e9);
            lastFrame = now;
            CombatActions.assist(mc, elapsed);
        }
        @Override protected void onDisable() { lastFrame = 0; CombatActions.clearAimLock();ComboAssist.syncPart(0,false); }
    }

    public static final class AutoHit extends Module {
        public final Setting.Choice targets=choice("targets","Target types","Honors Friends and teams. Select players, mobs or both.",0,"Players","Mobs","Both");
        public Setting.Num range=num("range","Hit distance","Maximum eye-to-hitbox distance. The slider maximum follows enabled Reach; with Reach off it uses normal melee range.",2.9,1,3,.05," blocks");
        public final Setting.Bool crosshair=bool("crosshair","Only on crosshair","Attack only the first target intersected by your crosshair. Off selects a visible target in the targeting cone.",true);
        public final Setting.Bool natural=bool("natural","Semi-realistic hits","Wait for the inner body area instead of instantly striking an outer hitbox edge, with a small reaction delay and timing variation. Centering applies in crosshair mode.",true);
        public final Setting.Num tolerance=num("tolerance","Center tolerance","Size of the accepted central body area. Smaller values wait for more centered aim; 100% accepts the whole hitbox. May wait while Aim Assist aims at the head or legs.",65,15,100,5,"%");
        public final Setting.Num reaction=num("reaction","Reaction delay","Approximate delay after acquiring a valid target. Small timing variation is applied when Semi-realistic hits is on.",100,0,350,10," ms");
        public final Setting.Choice criticals=choice("criticals","Critical hits","Auto jump makes a normal jump and attacks while falling. Falling only waits for your own jump. Off allows charged grounded hits. Spear thrusts keep their normal stab mechanics.",2,"Off","Falling only","Auto jump");
        public final Setting.Num fov=num("fov","Targeting cone","Applies when Only on crosshair is off. A clear view is always required.",90,10,180,5," deg");
        public final Setting.Bool spacing=bool("spacing","Predictive movement","Walk back during weapon recovery, then close in when fully charged. Uses normal movement and stops at walls or ledges.",true);
        public final Setting.Num spacingDistance=num("spacingDistance","Recovery distance","Desired horizontal gap to the opponent's hitbox while the weapon recharges.",3.1,3,6,.05," blocks");
        public final Setting.Bool predict=bool("predict","Predict closing speed","React earlier when the opponent or your own movement closes the gap.",true);
        public final Setting.Num lookAhead=num("lookAhead","Movement look-ahead","Time ahead used to estimate the closing gap. Extra safety buffer is capped at two blocks.",350,100,800,25," ms");
        AutoHit(){super("autohit","Auto Hit","Waits for a completely full attack bar. Can make normal jump criticals, or wait for your own falling critical window. Adjustable range is capped by Reach; crosshair and centering settings stay independent of Aim Assist.",Items.IRON_SWORD,false,-1,Cat.PVP);
            tolerance.when(()->natural.v&&crosshair.v);reaction.when(()->natural.v);fov.when(()->!crosshair.v);
            spacingDistance.when(()->spacing.v);predict.when(()->spacing.v);lookAhead.when(()->spacing.v&&predict.v);
            action("status","Attack status","Live attack readiness. Full weapon charge is always required.",()->active()?AutoHitActions.status:"Disabled",()->{});
        }
        @Override protected void onEnable(){ComboAssist.syncPart(2,true);}
        public void refreshRange(Minecraft mc){
            double limit=Math.max(1,AutoHitActions.reachLimit(mc));if(Math.abs(limit-range.max)<.0001)return;
            Setting.Num next=new Setting.Num(range.id,range.name,range.desc,Math.min(2.9,limit),1,limit,.05," blocks");next.set(range.v);
            int index=settings.indexOf(range);if(index>=0)settings.set(index,next);range=next;
        }
        @Override public void tick(Minecraft mc){AutoHitActions.tick(mc);}
        @Override protected void onDisable(){AutoHitActions.reset();ComboAssist.syncPart(2,false);}
    }

    public static final class SilentAim extends Module {
        public final Setting.Choice targets = choice("targets", "Target types", "Choose players, mobs (including animals), or both. Teammates are skipped.", 0, "Players", "Mobs", "Both");
        public final Setting.Num fov = num("fov", "Targeting cone", "Total angle around your crosshair. 60 degrees means 30 degrees to either side. Selects a visible target within attack range, including Reach when enabled.", 45, 5, 180, 5, " deg");
        SilentAim() {
            super("silentaim", "Silent Aim", "Your manual attack click targets the selected types within attack range and clear view. Uses Reach's distance when enabled, and Aim Assist's locked target when eligible. Its attack rotation keeps the camera steady.", Items.ENDER_EYE, false, -1, Cat.PVP);
        }
    }

    public static final class BackSlap extends Module {
        public final Setting.Num angle = num("angle", "Knockback direction", "0 forward, -90 left, 90 right, 180 back relative to your view. Extra knockback depends on the hit.", 180, -180, 180, 1, " deg");
        public final Setting.Bool dial = bool("dial", "Inventory direction dial", "Show the draggable direction ball beside the bottom-right of your inventory.", true);
        public final Setting.Bool sprintSync = bool("sprintSync", "Prepare sprint knockback", "Briefly prepares sprint state for each fully charged manual hit, including while standing or walking, then restores it. Uses sprint-hit behavior.", true);
        BackSlap() {
            super("backslap", "Silent BackSlap", "Directs extra knockback on charged manual hits against players. Can prepare sprint-hit state while standing or walking. Drag the inventory ball to choose direction. Camera stays steady.", Items.STICK, false, -1, Cat.PVP);
        }
    }

    public static final class Reach extends Module {
        public final Setting.Num distance = num("distance", "Attack distance", "Maximum distance from your eyes to the target hitbox on a manual hit. Default 5 blocks. Higher values only work when the server accepts them.", 5, 3, 12, 0.1, " blocks");
        Reach() {
            super("attackreach", "Attack Reach", "Extends manual melee hits against players and mobs, including Aim Assist and Silent Aim targeting. Requires a clear view. The server controls whether distant hits deal damage.", Items.DIAMOND_SWORD, false, -1, Cat.PVP);
        }
    }

    public static final class ShieldBreaker extends Module {
        public final Setting.Bool restore = bool("restore", "Restore held item", "Return to your selected hotbar item after the hit.", true);
        ShieldBreaker() {
            super("shieldbreaker", "Auto Shield Breaker", "On your manual hit against a player actively using a shield, selects an axe from hotbar slots 1-9. Requires an axe in your hotbar.", Items.DIAMOND_AXE, false, -1, Cat.PVP);
        }
    }

    public static final class AutoTotem extends Module {
        public final Setting.Num health = num("health", "Health threshold", "Equip when health plus absorption is at or below this many hearts.", 6, 1, 20, 0.5, " hearts");
        public final Setting.Bool always = bool("always", "Keep a totem equipped", "Maintain a totem in your offhand whenever one is in your inventory.", false);
        AutoTotem() {
            super("autototem", "Auto Totem", "Equips your offhand at the health threshold, using a totem in your inventory. Default: 6 hearts including absorption. Pauses in containers and while an item is on your cursor.", Items.TOTEM_OF_UNDYING, false, -1, Cat.PVP, Cat.SURVIVAL);
        }
        @Override public void tick(Minecraft mc) { CombatActions.equipTotem(mc); }
    }

    public static final class Scaffold extends Module {
        public final Setting.Num delay = num("delay", "Placement interval", "Minimum time between block placement attempts.", 2, 1, 10, 1, " ticks");
        Scaffold() {
            super("scaffold", "Scaffold", "While enabled, places solid hotbar blocks under your feet. Needs a visible, reachable supporting block face. Pauses in menus and while using an item.", Items.OAK_PLANKS, false, -1, Cat.SURVIVAL, Cat.PVP);
        }
        @Override public void tick(Minecraft mc) { PlacementActions.scaffold(mc); }
    }

    public static final class AutoTrap extends Module {
        public final Setting.Num range = num("range", "Player range", "Maximum distance from your eyes to the player to surround. Selects visible players in any direction; teammates are skipped.", 3, 1, 4.5, 0.5, " blocks");
        public final Setting.Num delay = num("delay", "Placement interval", "Minimum time between block placement attempts.", 3, 1, 10, 1, " ticks");
        public final Setting.Bool roof = bool("roof", "Roof", "Also attempt a block above the opponent.", true);
        AutoTrap() {
            super("autotrap", "Silent Auto Trap", "While enabled, surrounds a nearby visible player using solid hotbar blocks. Players only. Needs reachable supporting faces. Keeps your camera steady.", Items.OBSIDIAN, false, -1, Cat.PVP);
        }
        @Override public void tick(Minecraft mc) { PlacementActions.trap(mc); }
    }
}
