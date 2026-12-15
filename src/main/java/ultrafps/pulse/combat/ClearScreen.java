package ultrafps.pulse.combat;

import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;

/** Render-only suppression; effects and equipment remain intact. */
public final class ClearScreen extends Module {
    public static ClearScreen instance;
    public final Setting.Bool nausea = bool("nausea", "Block nausea", "Remove nausea's screen wobble and colored overlay.", true);
    public final Setting.Bool darkness = bool("darkness", "Block darkness", "Remove the Darkness effect's dimming, pulsing and short-distance fog.", true);
    public final Setting.Bool damageTilt = bool("damageTilt", "Block damage tilt", "Keep the camera and held item steady when taking damage.", true);
    public final Setting.Bool pumpkin = bool("pumpkin", "Block pumpkin overlay", "Hide the carved-pumpkin screen overlay while keeping the pumpkin equipped.", true);

    public ClearScreen() {
        super("clearscreen", "Clear Screen", "Block nausea distortion, Darkness dimming and fog, damage tilt, and the carved-pumpkin overlay. Choose which visuals to block below.", Items.GLASS, false, -1, Cat.CAMERA, Cat.SURVIVAL);
    }
    public static boolean nauseaBlocked() { return instance != null && instance.active() && instance.nausea.v; }
    public static boolean darknessBlocked() { return instance != null && instance.active() && instance.darkness.v; }
    public static boolean damageTiltBlocked() { return instance != null && instance.active() && instance.damageTilt.v; }
    public static boolean pumpkinBlocked() { return instance != null && instance.active() && instance.pumpkin.v; }
}
