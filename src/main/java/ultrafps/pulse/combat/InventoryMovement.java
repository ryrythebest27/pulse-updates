package ultrafps.pulse.combat;

import java.util.function.Predicate;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;
import ultrafps.pulse.mods.CameraMods;
import ultrafps.pulse.screen.PulseMenuScreen;

public final class InventoryMovement extends Module {
    public final Setting.Bool storage = bool("storage", "Storage and container screens", "Also move while chests, barrels, shulkers, hoppers and other containers are open. The server can close them when you move too far away.", true);
    public final Setting.Bool jump = bool("jump", "Allow jumping", "Use your jump key while an inventory or storage screen is open.", true);
    public final Setting.Bool sprint = bool("sprint", "Allow sprint key", "Use your sprint key while an inventory or storage screen is open.", false);
    public InventoryMovement() { super("inventorymove", "Inventory Move", "Move with your bound keyboard keys in the Pulse menu, inventories and storage containers. Pauses for typing, keybind capture and an unfocused window. Shift remains available for moving stacks.", Items.LEATHER_BOOTS, false, -1, Cat.SURVIVAL, Cat.PVP); }
    public boolean supports(Screen screen) { return screen instanceof PulseMenuScreen || screen instanceof InventoryScreen || storage.v && screen instanceof AbstractContainerScreen<?>; }
    public static Input readMenuInput(Minecraft mc, Predicate<KeyMapping> down) {
        return MenuCrouch.apply(mc, readMenuMovement(mc, down));
    }
    private static Input readMenuMovement(Minecraft mc, Predicate<KeyMapping> down) {
        Screen screen = mc.gui.screen();
        if (screen == null) return null; // Leave ordinary game input to vanilla.
        InventoryMovement module = UtilityModules.inventoryMove;
        if (module != null && module.active() && module.supports(screen)) return module.read(mc, down);
        if (!MovementModules.menuMovementEnabled()
            || !(screen instanceof PulseMenuScreen || screen instanceof AbstractContainerScreen<?>)) return null;
        // Enabled movement features remain controllable without a second module toggle.
        return readKeys(mc, down, true, true);
    }
    public static boolean typing(GuiEventListener control) {
        if (control instanceof EditBox edit && edit.isFocused()) return true;
        if (control instanceof ContainerEventHandler parent) for (GuiEventListener child : parent.children()) if (typing(child)) return true;
        return false;
    }
    public Input read(Minecraft mc, Predicate<KeyMapping> down) {
        if (!supports(mc.gui.screen())) return Input.EMPTY;
        return readKeys(mc, down, jump.v, sprint.v);
    }
    private static Input readKeys(Minecraft mc, Predicate<KeyMapping> down, boolean jump, boolean sprint) {
        Screen screen = mc.gui.screen();
        if (!mc.isWindowActive() || mc.player == null || !mc.player.isAlive() || mc.player.isSpectator()
            || CameraMods.blockInteraction() || screen == null || screen.isInputCaptured() || typing(screen)
            || screen instanceof MenuInputCapture capture && capture.pulse$capturesMovementInput()) return Input.EMPTY;
        return new Input(down.test(mc.options.keyUp), down.test(mc.options.keyDown), down.test(mc.options.keyLeft), down.test(mc.options.keyRight), jump && down.test(mc.options.keyJump), !(screen instanceof AbstractContainerScreen<?>) && down.test(mc.options.keyShift), sprint && down.test(mc.options.keySprint));
    }
    public static boolean physical(KeyMapping mapping) {
        InputConstants.Key key = InputConstants.getKey(mapping.saveString());
        return key.getType() == InputConstants.Type.KEYBOARD && key.getValue() > 0 && InputConstants.isKeyDown(key.getValue());
    }
}
