package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.*;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.mods.CameraMods;

/** Local movement only; collisions and the server's movement authority remain intact. */
public final class MovementModules {
    public static Flight flight;
    public static AirJump airJump;
    public static Speed speed;
    public static Jesus jesus;
    private MovementModules() {}
    public static void register() {
        flight = Pulse.add(new Flight()); airJump = Pulse.add(new AirJump());
        speed = Pulse.add(new Speed()); jesus = Pulse.add(new Jesus());
    }
    public static boolean available(Minecraft mc, LocalPlayer player) {
        // Menus and Freelook do not change the player's movement or collision rules.
        return player != null && player == mc.player && mc.level != null && mc.gameMode != null
            && player.isAlive() && !player.isSpectator() && !CameraMods.blockInteraction() && !player.isPassenger()
            && !player.isFallFlying() && !player.isSleeping() && !player.getAbilities().flying;
    }
    public static boolean menuMovementEnabled() {
        return anyActive(flight, airJump, speed, jesus, FunModules.tactical, FunModules.bunny,
            FunModules.curve, FunModules.step, FunModules.dolphin, FunModules.parkour,
            FunExtras.dash, FunExtras.wall, FunExtras.glide, FunExtras.leap, FunExtras.orbit, Spider.instance);
    }
    private static boolean anyActive(Module... modules) {
        for (Module module : modules) if (module != null && module.active()) return true;
        return false;
    }
    public static Vec3 horizontal(Input keys, float yaw, double speed) {
        double forward = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
        double side = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
        double length = Math.hypot(forward, side);
        if (length == 0) return Vec3.ZERO;
        double angle = Math.toRadians(yaw), scale = speed / length;
        return new Vec3((side * Math.cos(angle) - forward * Math.sin(angle)) * scale, 0,
            (forward * Math.cos(angle) + side * Math.sin(angle)) * scale);
    }
    public static Vec3 movement(LocalPlayer player, MoverType type, Vec3 original) {
        Minecraft mc = Minecraft.getInstance();
        if (type != MoverType.SELF || !available(mc, player)) return original;
        Input keys = player.input.keyPresses;
        if (flight != null && flight.active()) {
            Vec3 flat = horizontal(keys, player.getYRot(), flight.horizontal.v / 20);
            double y = ((keys.jump() ? 1 : 0) - (keys.shift() ? 1 : 0)) * flight.vertical.v / 20;
            if(flight.antiKick.v&&!player.onGround()&&!player.isInWater()&&!player.isInLava()&&!player.onClimbable()){
                // A real downward step resets vanilla's floating timer. Never moves through collision.
                int phase=Math.floorMod(player.tickCount,20);
                if(phase==0&&y>=0)y=-.04;
                else if(phase==1&&y==0)y=.04;
            }
            Vec3 result = new Vec3(flat.x, y, flat.z);
            player.setDeltaMovement(result);
            return result;
        }
        if (FunModules.tactical != null && FunModules.tactical.active()) return FunModules.movement(player, original);
        if (speed != null && speed.active() && (player.onGround() || speed.air.v)
            && !player.isInWater() && !player.isInLava() && !player.onClimbable()
            && !keys.shift() && !player.isUsingItem()) {
            Vec3 flat = horizontal(keys, player.getYRot(), speed.rate.v / 20);
            if (flat.lengthSqr() > 0) {
                Vec3 result = new Vec3(flat.x, original.y, flat.z);
                player.setDeltaMovement(result);
                return result;
            }
        }
        return FunModules.movement(player, original);
    }
    public static void inputTick(LocalPlayer player) {
        boolean wallKicked=FunExtras.inputTick(player);
        FunModules.inputTick(player);
        if (airJump == null) return;
        boolean down = player.input.keyPresses.jump();
        if (airJump.owner != player) { airJump.owner = player; airJump.wasJump = down; airJump.nextJump = 0; return; }
        boolean pressed = down && !airJump.wasJump;
        airJump.wasJump = down;
        if (wallKicked || !airJump.active() || !available(Minecraft.getInstance(), player) || flight.active()) return;
        if (pressed && player.tickCount >= airJump.nextJump && !player.onGround()
            && !player.isInWater() && !player.isInLava() && !player.onClimbable()) {
            // Vanilla jump strength includes Jump Boost and other attributes, without claiming on-ground.
            player.jumpFromGround();
            airJump.nextJump = player.tickCount + airJump.delay.i();
        }
    }
    public static VoxelShape waterShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (jesus == null || !jesus.active() || !(context instanceof EntityCollisionContext entity)
            || !(entity.getEntity() instanceof LocalPlayer player) || context.isPlacement()
            || !available(Minecraft.getInstance(), player) || flight.active()
            || player.input.keyPresses.shift() || !state.getFluidState().is(FluidTags.WATER)
            || !state.getFluidState().isSource() || level.getFluidState(pos.above()).is(FluidTags.WATER)) return null;
        return context.isAbove(Shapes.block(), pos, true) ? Shapes.block() : null;
    }
    public static final class Flight extends Module {
        public final Setting.Num horizontal = num("horizontal", "Horizontal speed", "WASD flight speed; diagonal movement is normalized.", 8, 1, 100, .5, " blocks/s");
        public final Setting.Num vertical = num("vertical", "Vertical speed", "Hold Jump to rise or Sneak to descend. Release both to hover.", 6, 1, 60, .5, " blocks/s");
        public final Setting.Bool antiKick = bool("antiKick", "Anti-kick", "A tiny downward step each second addresses vanilla's floating timeout. This does not bypass server movement checks.", true);
        Flight() { super("flight", "Flight", "Controlled flight with normal block collisions. Takes priority over Speed, Air Jump and Jesus. Servers may correct or reject this movement.", Items.ELYTRA, false, -1, Cat.SURVIVAL); }
    }
    public static final class AirJump extends Module {
        public final Setting.Num delay = num("delay", "Jump interval", "Minimum interval between midair jumps. Release and press Jump again for each jump.", 3, 1, 20, 1, " ticks");
        private LocalPlayer owner; private boolean wasJump; private int nextJump;
        AirJump() { super("airjump", "Air Jump", "Jump again in midair by pressing Jump again. Uses normal jump strength; servers may reject midair jumps.", Items.RABBIT_FOOT, false, -1, Cat.SURVIVAL); }
    }
    public static final class Speed extends Module {
        public final Setting.Num rate = num("rate", "Movement speed", "Target horizontal speed while moving. Pauses while sneaking, using an item, swimming or climbing.", 7, 1, 100, .5, " blocks/s");
        public final Setting.Bool air = bool("air", "Air control", "Apply the selected speed while airborne too.", true);
        Speed() { super("movespeed", "Speed", "Faster WASD movement with normalized diagonals and normal collisions. Servers may correct or reject it.", Items.SUGAR, false, -1, Cat.SURVIVAL); }
    }
    public static final class Jesus extends Module {
        Jesus() { super("jesus", "Jesus", "Walk across source-water surfaces from shore. Hold Sneak to sink; release after returning to the surface. Does not support lava or flowing water. Servers may correct this movement.", Items.WATER_BUCKET, false, -1, Cat.SURVIVAL); }
    }
}
