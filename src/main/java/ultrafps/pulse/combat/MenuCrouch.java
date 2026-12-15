package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.mods.CameraMods;

public final class MenuCrouch extends Module {
    public MenuCrouch() {
        super("menucrouch", "Menu Crouch", "Automatically hold crouch while an inventory or any other menu is open, including chat and the Pulse menu. Works while typing and keeps Shift available for moving stacks. Returns to normal crouch input when the menu closes. Paused worlds resume crouching when game ticks resume.", Items.LEATHER_LEGGINGS, false, -1, Cat.SURVIVAL, Cat.PVP);
    }
    public static Input apply(Minecraft mc, Input keys) {
        MenuCrouch module = UtilityModules.menuCrouch;
        if (module == null || !module.active() || mc.gui.screen() == null || mc.level == null
            || mc.player == null || !mc.player.isAlive() || mc.player.isSpectator()
            || !mc.isWindowActive() || CameraMods.blockInteraction()) return keys;
        if (keys == null) keys = Input.EMPTY;
        return new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), true, keys.sprint());
    }
}
