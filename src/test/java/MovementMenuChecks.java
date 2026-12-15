import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import ultrafps.pulse.combat.*;
import ultrafps.pulse.combat.mixin.BlockSearchMenuMixin;
import ultrafps.pulse.Setting;
import ultrafps.pulse.mods.CameraMods;
import ultrafps.pulse.screen.PulseMenuScreen;
import static org.mockito.Mockito.*;

/** Movement behavior at the menu/camera boundary, using real game value types. */
public class MovementMenuChecks {
    private static int checks;
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        System.out.println("PASS " + message); checks++;
    }
    private static void field(Object owner, Class<?> type, String name, Object value) throws Exception {
        Field field = type.getDeclaredField(name); field.setAccessible(true); field.set(owner, value);
    }
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); CombatModules.register();
        Minecraft mc = mock(Minecraft.class);
        mc.player = mock(LocalPlayer.class);
        mc.player.input = new ClientInput();
        mc.player.tickCount = 5; // Avoid the intentional anti-kick pulse on tick multiples of 20.
        mc.level = mock(ClientLevel.class); mc.gameMode = mock(MultiPlayerGameMode.class);
        Gui gui = mock(Gui.class); Options options = mock(Options.class);
        field(mc, Minecraft.class, "gui", gui); field(mc, Minecraft.class, "options", options);
        KeyMapping up = mock(KeyMapping.class), jump = mock(KeyMapping.class), shift = mock(KeyMapping.class), sprint = mock(KeyMapping.class);
        field(options, Options.class, "keyUp", up); field(options, Options.class, "keyJump", jump);
        field(options, Options.class, "keyShift", shift); field(options, Options.class, "keySprint", sprint);
        Abilities abilities = new Abilities(); when(mc.player.getAbilities()).thenReturn(abilities);
        when(mc.player.isAlive()).thenReturn(true); when(mc.isWindowActive()).thenReturn(true);
        var menu = mock(PulseMenuScreen.class);
        var capture = mock(BlockSearchMenuMixin.class, CALLS_REAL_METHODS);
        var inventory = mock(InventoryScreen.class); var chest = mock(ContainerScreen.class);
        Input forward = new Input(true, false, false, false, false, false, false);
        try (var minecraft = mockStatic(Minecraft.class); var camera = mockStatic(CameraMods.class)) {
            minecraft.when(Minecraft::getInstance).thenReturn(mc);
            when(gui.screen()).thenReturn(menu);
            check(MovementModules.available(mc, mc.player), "Movement remains available in the Pulse menu");
            check(!CombatActions.playing(mc), "Combat keeps its separate menu restriction");
            check(InventoryMovement.readMenuInput(mc, k -> k == up) == null, "No movement module enabled leaves menu input alone");

            UtilityModules.menuCrouch.enabled = true;
            Input crouch = InventoryMovement.readMenuInput(mc, k -> true);
            check(crouch.shift() && !crouch.forward() && !crouch.jump(), "Menu Crouch works independently without enabling movement keys");
            when(gui.screen()).thenReturn(inventory);
            check(InventoryMovement.readMenuInput(mc, k -> false).shift(), "Menu Crouch holds crouch in the player inventory");
            when(gui.screen()).thenReturn(chest);
            when(chest.isInputCaptured()).thenReturn(true);
            check(InventoryMovement.readMenuInput(mc, k -> false).shift(), "Menu Crouch remains held while a container captures typing");
            when(chest.isInputCaptured()).thenReturn(false);
            when(gui.screen()).thenReturn(mock(ChatScreen.class));
            check(InventoryMovement.readMenuInput(mc, k -> true).shift(), "Menu Crouch works in chat without reading typed movement keys");
            when(gui.screen()).thenReturn(null);
            check(InventoryMovement.readMenuInput(mc, k -> true) == null, "Closing a menu restores vanilla crouch input");
            when(gui.screen()).thenReturn(menu);
            when(mc.isWindowActive()).thenReturn(false);
            check(InventoryMovement.readMenuInput(mc, k -> true) == null, "Menu Crouch pauses when the window loses focus");
            when(mc.isWindowActive()).thenReturn(true);
            camera.when(CameraMods::blockInteraction).thenReturn(true);
            check(InventoryMovement.readMenuInput(mc, k -> true) == null, "Menu Crouch respects camera body input blocking");
            camera.when(CameraMods::blockInteraction).thenReturn(false);
            UtilityModules.menuCrouch.enabled = false;
            check(InventoryMovement.readMenuInput(mc, k -> true) == null, "Disabling Menu Crouch releases its input immediately");

            MovementModules.flight.enabled = true;
            Input keys = InventoryMovement.readMenuInput(mc, k -> k == up || k == jump || k == sprint);
            check(keys.forward() && keys.jump() && keys.sprint(), "Flight reads held menu keys with Inventory Move disabled");
            mc.player.input.keyPresses = keys;
            Vec3 flight = MovementModules.movement(mc.player, MoverType.SELF, new Vec3(0, -.3, 0));
            check(Math.abs(flight.z - .4) < 1e-8 && Math.abs(flight.y - .3) < 1e-8, "Flight retains configured horizontal and vertical speed in menus");
            keys = InventoryMovement.readMenuInput(mc, k -> k == shift);
            check(keys.shift(), "Sneak still controls flight descent in the Pulse menu");
            mc.player.input.keyPresses = Input.EMPTY; mc.player.tickCount = 5;
            check(MovementModules.movement(mc.player, MoverType.SELF, new Vec3(0, -.3, 0)).equals(Vec3.ZERO), "Opening a menu preserves flight hover instead of dropping the player");

            field(capture, BlockSearchMenuMixin.class, "searchFocus", true);
            check(capture.pulse$capturesMovementInput(), "Pulse search reports captured movement input");
            field(capture, BlockSearchMenuMixin.class, "searchFocus", false);
            field(capture, BlockSearchMenuMixin.class, "editing", mock(Setting.Text.class));
            check(capture.pulse$capturesMovementInput(), "Pulse text editing reports captured movement input");
            field(capture, BlockSearchMenuMixin.class, "editing", null);
            field(capture, BlockSearchMenuMixin.class, "capturing", mock(Setting.Key.class));
            check(capture.pulse$capturesMovementInput(), "Pulse keybind capture reports captured movement input");
            field(capture, BlockSearchMenuMixin.class, "capturing", null);
            check(!capture.pulse$capturesMovementInput(), "Leaving Pulse editing releases movement input");
            when(mc.isWindowActive()).thenReturn(false);
            check(InventoryMovement.readMenuInput(mc, k -> true).equals(Input.EMPTY), "Losing window focus clears menu movement keys");
            when(mc.isWindowActive()).thenReturn(true);
            when(gui.screen()).thenReturn(chest);
            keys = InventoryMovement.readMenuInput(mc, k -> k == up || k == shift);
            check(keys.forward() && !keys.shift(), "Container movement preserves shift-click for moving stacks");
            UtilityModules.menuCrouch.enabled = true;
            keys = InventoryMovement.readMenuInput(mc, k -> k == up);
            check(keys.forward() && keys.shift(), "Menu Crouch combines with container movement without requiring physical Shift");
            UtilityModules.menuCrouch.enabled = false;
            when(chest.isInputCaptured()).thenReturn(true);
            check(InventoryMovement.readMenuInput(mc, k -> true).equals(Input.EMPTY), "Captured container input cannot move the player");
            when(chest.isInputCaptured()).thenReturn(false);
            EditBox text = mock(EditBox.class); when(text.isFocused()).thenReturn(true);
            when(chest.children()).thenReturn((List) List.of(text));
            check(InventoryMovement.readMenuInput(mc, k -> true).equals(Input.EMPTY), "Focused container text fields cannot move the player");
            when(gui.screen()).thenReturn(inventory);
            check(InventoryMovement.readMenuInput(mc, k -> k == up).forward(), "Enabled movement also accepts keys in the player inventory");
            when(gui.screen()).thenReturn(mock(ChatScreen.class));
            check(InventoryMovement.readMenuInput(mc, k -> true) == null, "Chat keeps its ordinary text input handling");

            MovementModules.flight.enabled = false; MovementModules.speed.enabled = true;
            when(gui.screen()).thenReturn(menu); mc.player.input.keyPresses = forward;
            check(Math.abs(MovementModules.movement(mc.player, MoverType.SELF, new Vec3(0, -.1, 0)).z - .35) < 1e-8, "Speed remains applied in menus");
            when(gui.screen()).thenReturn(null); camera.when(CameraMods::freelookActive).thenReturn(true);
            check(MovementModules.available(mc, mc.player) && !CombatActions.playing(mc), "Freelook allows movement while preserving combat aim restrictions");
            check(Math.abs(MovementModules.movement(mc.player, MoverType.SELF, Vec3.ZERO).z - .35) < 1e-8, "Speed stays applied during Freelook");
            check(InventoryMovement.readMenuInput(mc, k -> true) == null, "Freelook without a menu keeps vanilla game input");
            MovementModules.speed.enabled = false; MovementModules.flight.enabled = true;
            check(Math.abs(MovementModules.movement(mc.player, MoverType.SELF, Vec3.ZERO).z - .4) < 1e-8, "Flight stays applied during Freelook");
            MovementModules.flight.enabled = false; MovementModules.jesus.enabled = true;
            // Fluid tags are bound when a world loads; supply that world state in this unit check.
            var water = mock(BlockState.class); var fluid = mock(FluidState.class);
            when(water.getFluidState()).thenReturn(fluid);
            when(fluid.is(FluidTags.WATER)).thenReturn(true); when(fluid.isSource()).thenReturn(true);
            BlockPos pos = BlockPos.ZERO;
            var collision = mock(EntityCollisionContext.class);
            when(collision.getEntity()).thenReturn(mc.player);
            when(collision.isAbove(Shapes.block(), pos, true)).thenReturn(true);
            when(mc.level.getFluidState(pos.above())).thenReturn(Fluids.EMPTY.defaultFluidState());
            check(MovementModules.waterShape(water, mc.level, pos, collision) == Shapes.block(), "Jesus retains water collision during Freelook");
            when(gui.screen()).thenReturn(menu);
            check(MovementModules.waterShape(water, mc.level, pos, collision) == Shapes.block(), "Jesus retains water collision with a menu open");
            MovementModules.jesus.enabled = false; FunModules.step.enabled = true;
            check(FunModules.stepHeight(mc.player, .6f) > .6f, "Related movement features retain their shared menu eligibility");

            camera.when(CameraMods::blockInteraction).thenReturn(true);
            check(!MovementModules.available(mc, mc.player), "Freecam and cinematic paths still freeze body movement features");
            check(InventoryMovement.readMenuInput(mc, k -> true).equals(Input.EMPTY), "Freecam cannot receive menu movement keys");
            camera.when(CameraMods::blockInteraction).thenReturn(false);
            when(mc.player.isPassenger()).thenReturn(true);
            check(!MovementModules.available(mc, mc.player), "Riding still excludes movement overrides");
            when(mc.player.isPassenger()).thenReturn(false); abilities.flying = true;
            check(!MovementModules.available(mc, mc.player), "Vanilla flying retains control of its own movement");
            abilities.flying = false; when(mc.player.isAlive()).thenReturn(false);
            check(!MovementModules.available(mc, mc.player), "Dead players cannot use movement overrides");
            check(!MovementModules.available(mc, null), "A missing player is handled safely");
        }
        System.out.println("ALL " + checks + " MOVEMENT MENU CHECKS PASSED");
    }
}
