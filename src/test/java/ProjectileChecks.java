import java.lang.reflect.Field;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.combat.*;
import static org.mockito.Mockito.*;

public class ProjectileChecks {
    private static int checks;
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        checks++; System.out.println("PASS " + message);
    }
    private static void field(Object owner, Class<?> type, String name, Object value) throws Exception {
        Field f = type.getDeclaredField(name); f.setAccessible(true); f.set(owner, value);
    }
    private static ItemStack stack(Item item) {
        ItemStack stack = mock(ItemStack.class);
        when(stack.is(item)).thenReturn(true); when(stack.getItem()).thenReturn(item);
        return stack;
    }
    private static Vec3 simulate(Vec3 initial, double time) {
        Vec3 position = Vec3.ZERO, velocity = initial;
        int ticks = (int)time;
        for (int i = 0; i < ticks; i++) {
            position = position.add(velocity); velocity = velocity.scale(.99).add(0, -.05, 0);
        }
        return position.add(velocity.scale(time - ticks));
    }
    private static void intercept(Vec3 target, Vec3 targetVelocity, Vec3 inherited, double speed, String message) {
        var shot = BowAim.solve(Vec3.ZERO, target, targetVelocity, inherited, speed);
        check(shot != null && simulate(shot.velocity(), shot.ticks()).distanceTo(target.add(targetVelocity.scale(shot.ticks()))) < 1e-5, message);
        check(Math.abs(shot.velocity().subtract(inherited).length() - speed) < 1e-7, "Interception retains the real bow launch speed");
    }
    public static void main(String[] args) throws Exception {
        SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); CombatModules.register();
        check(!ProjectileBoosts.railgun.active() && !ProjectileBoosts.superPearl.active() && !CombatModules.aim.bow.v, "Projectile additions and bow aimbot start disabled");
        check(ProjectileBoosts.railgun.speed.v == 160 && ProjectileBoosts.superPearl.speed.v == 80, "Railgun defaults to a stronger dash without changing Super Pearl's default");
        ProjectileBoosts.railgun.speed.set(1000);
        check(ProjectileBoosts.railgun.speed.v == 1000, "Railgun exposes the requested experimental high-speed adjustment");
        ProjectileBoosts.railgun.speed.reset();
        ProjectileBoosts.superPearl.speed.set(5000);
        check(ProjectileBoosts.superPearl.speed.v == 5000, "Super Pearl exposes the expanded experimental speed ceiling");
        ProjectileBoosts.superPearl.speed.reset();
        check(ProjectileBoosts.railgun.stop.v && ProjectileBoosts.railgun.gap.v == 3, "Railgun enables target stopping with an adjustable three-block gap");
        check(PanelCatalog.includes(3, ProjectileBoosts.railgun) && PanelCatalog.includes(6, ProjectileBoosts.superPearl) && PanelCatalog.includes(7, ProjectileBoosts.railgun), "Projectile boosts appear in PvP, Cheats and Fun");
        intercept(new Vec3(0, 0, 30), Vec3.ZERO, Vec3.ZERO, 3, "Bow solution compensates drag and gravity for a stationary target");
        intercept(new Vec3(0, 4, 40), new Vec3(.2, 0, 0), Vec3.ZERO, 3, "Bow solution leads a strafing elevated target");
        intercept(new Vec3(2, -3, 24), new Vec3(-.1, .05, .1), new Vec3(.7, 0, 4), 3, "Bow solution compensates Railgun momentum and target motion together");
        intercept(new Vec3(0, 0, 1), Vec3.ZERO, Vec3.ZERO, 3, "Sub-tick interceptions remain accurate at close range");
        check(BowAim.solve(Vec3.ZERO, new Vec3(0, 40, 100), Vec3.ZERO, Vec3.ZERO, .3) == null, "Unreachable bow shots produce no aim solution");
        check(BowAim.solve(Vec3.ZERO, new Vec3(Double.NaN, 0, 1), Vec3.ZERO, Vec3.ZERO, 3) == null, "Non-finite target coordinates are rejected");
        check(Math.abs(ProjectileBoosts.dash(0, 80).length() - 4) < 1e-8 && ProjectileBoosts.dash(90, 80).x < -3.99, "Dash uses configured speed and the player's facing direction");

        Minecraft mc = mock(Minecraft.class); mc.player = mock(LocalPlayer.class);
        mc.level = mock(ClientLevel.class); mc.gameMode = mock(MultiPlayerGameMode.class);
        Gui gui = mock(Gui.class); field(mc, Minecraft.class, "gui", gui);
        mc.player.input = new ClientInput();
        when(mc.player.isAlive()).thenReturn(true); when(mc.isWindowActive()).thenReturn(true);
        when(mc.player.getAbilities()).thenReturn(new Abilities());
        when(mc.player.getEyePosition()).thenReturn(new Vec3(0,1.6,0));
        when(mc.player.getViewVector(1)).thenReturn(new Vec3(0,0,1));
        when(mc.player.getBoundingBox()).thenReturn(new AABB(-.3,0,-.3,.3,1.8,.3));
        Inventory inventory = mock(Inventory.class); when(mc.player.getInventory()).thenReturn(inventory);
        when(mc.player.getCooldowns()).thenReturn(mock(ItemCooldowns.class));
        AtomicReference<Vec3> position = new AtomicReference<>(Vec3.ZERO), velocity = new AtomicReference<>(new Vec3(.1, -.1, 0));
        when(mc.player.position()).thenAnswer(i -> position.get());
        when(mc.player.getDeltaMovement()).thenAnswer(i -> velocity.get());
        when(mc.player.getKnownMovement()).thenAnswer(i -> velocity.get());
        doAnswer(i -> { velocity.set(i.getArgument(0)); return null; }).when(mc.player).setDeltaMovement(any(Vec3.class));
        doAnswer(i -> { velocity.set(new Vec3(i.getArgument(0), i.getArgument(1), i.getArgument(2))); return null; }).when(mc.player).setDeltaMovement(anyDouble(), anyDouble(), anyDouble());
        ItemStack pearl = stack(Items.ENDER_PEARL), bow = stack(Items.BOW);
        when(mc.player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(pearl);
        try (var minecraft = mockStatic(Minecraft.class)) {
            minecraft.when(Minecraft::getInstance).thenReturn(mc);
            check(!ProjectileBoosts.deferPearl(mc.player, InteractionHand.MAIN_HAND), "Disabled Super Pearl leaves ordinary throws untouched");
            ProjectileBoosts.superPearl.enabled = true;
            check(ProjectileBoosts.deferPearl(mc.player, InteractionHand.MAIN_HAND), "Super Pearl queues a manual throw");
            check(ProjectileBoosts.deferPearl(mc.player, InteractionHand.MAIN_HAND), "Repeated callbacks share the same pending throw");
            verify(mc.gameMode, never()).useItem(any(), any());
            Vec3 dash = ProjectileBoosts.movement(mc.player, new Vec3(0, -.1, 0)); position.set(position.get().add(dash));
            check(Math.abs(dash.z - 4) < 1e-8 && dash.y == -.1, "Projectile dash lasts one movement step and retains normal vertical movement");
            check(ProjectileBoosts.launchMovement(mc.player).distanceTo(dash) < 1e-9, "Launch prediction uses actual displacement rather than claimed velocity");
            ProjectileBoosts.afterSendChanges(mc.player); ProjectileBoosts.afterSendChanges(mc.player);
            verify(mc.gameMode, times(1)).useItem(mc.player, InteractionHand.MAIN_HAND);
            check(Math.abs(velocity.get().x - .1) < 1e-8 && velocity.get().z == 0, "Finishing a boost restores previous horizontal motion");
            check(!ProjectileBoosts.deferPearl(mc.player, InteractionHand.MAIN_HAND), "Boost recharge allows the normal item path instead of repeating dashes");
            mc.player.tickCount = 30;
            check(ProjectileBoosts.deferPearl(mc.player, InteractionHand.MAIN_HAND), "Super Pearl recharges after its configured interval");
            when(mc.player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(ItemStack.EMPTY);
            ProjectileBoosts.afterSendChanges(mc.player);
            verify(mc.gameMode, times(1)).useItem(mc.player, InteractionHand.MAIN_HAND);
            check(ProjectileBoosts.superPearl.status.equals("Cancelled"), "Switching or losing the held item cancels a queued throw");
            when(mc.player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(pearl); mc.player.tickCount = 60;
            when(gui.screen()).thenReturn(mock(Screen.class));
            check(!ProjectileBoosts.deferPearl(mc.player, InteractionHand.MAIN_HAND), "Menus cannot start a projectile dash");
            when(gui.screen()).thenReturn(null);
            when(mc.player.getItemInHand(InteractionHand.MAIN_HAND)).thenReturn(bow);
            when(mc.player.getUseItem()).thenReturn(bow); when(mc.player.isUsingItem()).thenReturn(true);
            when(mc.player.getUsedItemHand()).thenReturn(InteractionHand.MAIN_HAND);
            ItemStack arrow = stack(Items.ARROW);
            when(mc.player.getProjectile(bow)).thenReturn(arrow);
            when(mc.player.getTicksUsingItem()).thenReturn(2); ProjectileBoosts.railgun.enabled = true;
            check(!ProjectileBoosts.deferBow(mc.player), "Short bow taps are not boosted");
            when(mc.player.getTicksUsingItem()).thenReturn(20);
            check(ProjectileBoosts.deferBow(mc.player), "Railgun can queue a charged bow while the item is in use");
            Vec3 bowDash = ProjectileBoosts.movement(mc.player, Vec3.ZERO); position.set(position.get().add(bowDash));
            ProjectileBoosts.afterSendChanges(mc.player);
            verify(mc.gameMode, times(1)).releaseUsingItem(mc.player);
            check(!ProjectileBoosts.deferBow(mc.player), "Repeated bow release during recharge cannot duplicate a boosted shot");

            CombatModules.aim.enabled = true; CombatModules.aim.bow.v = true;
            when(mc.player.getEyePosition()).thenReturn(new Vec3(0, 1.6, 0));
            when(mc.player.getViewVector(1)).thenReturn(new Vec3(0, 0, 1));
            when(mc.player.getBoundingBox()).thenReturn(new AABB(-.3, 0, -.3, .3, 1.8, .3));
            Mob target = mock(Mob.class); when(target.isAlive()).thenReturn(true);
            when(target.getBoundingBox()).thenReturn(new AABB(-.4, 0, 29.6, .4, 1.8, 30.4));
            when(target.getKnownMovement()).thenReturn(new Vec3(.2, 0, 0));
            when(mc.level.getEntitiesOfClass(eq(LivingEntity.class), any(AABB.class), any())).thenReturn(List.of(target));
            when(mc.level.hasChunkAt(any())).thenReturn(true);
            when(mc.level.clip(any())).thenReturn(BlockHitResult.miss(new Vec3(0, 1, 30), Direction.NORTH, BlockPos.ZERO));
            CombatModules.aim.targets.v = 0;
            check(!BowAim.eligible(mc, target), "Bow targeting honors Players-only selection");
            CombatModules.aim.targets.v = 1;
            check(BowAim.eligible(mc, target), "Bow targeting can select mobs beyond melee range");
            clearInvocations(mc.player); BowAim.apply(mc);
            verify(mc.player).setYRot(floatThat(yaw -> yaw < 0));
            check(true, "Bow aimbot leads a moving target without a preceding melee click");
            ProjectileBoosts.railgun.enabled = false;
            check(ProjectileBoosts.deferBow(mc.player), "Bow-only aiming queues release for the normal movement synchronization");
            Vec3 ordinary = new Vec3(.2, 0, .3);
            position.set(position.get().add(ordinary)); velocity.set(ordinary);
            check(ProjectileBoosts.launchMovement(mc.player).distanceTo(ordinary) < 1e-9, "Bow-only launch retains ordinary shooter movement");
            ProjectileBoosts.afterSendChanges(mc.player);
            verify(mc.gameMode, times(2)).releaseUsingItem(mc.player);
            check(velocity.get().equals(ordinary), "Bow-only release adds no dash and does not overwrite movement");
            ProjectileBoosts.deferBow(mc.player); CombatModules.aim.bow.v = false;
            ProjectileBoosts.afterSendChanges(mc.player);
            verify(mc.gameMode, times(2)).releaseUsingItem(mc.player);
            check(true, "Disabling bow mode cancels a pending aimed release");
            CombatModules.aim.bow.v = true;
            var close = mock(Mob.class);
            when(close.getBoundingBox()).thenReturn(new AABB(-.3,0,4.7,.3,2,5.3));
            double preferred = DashTargeting.limit(mc,mc.player,8,3,close);
            check(preferred > 1.5 && preferred < 1.7, "Bow target stopping leaves its selected target in front of the player");
            check(DashTargeting.limit(mc,mc.player,8,5,close) == 0, "Increasing the bow target gap can suppress an unnecessary dash");
            when(mc.player.isAlliedTo(target)).thenReturn(true);
            check(!BowAim.eligible(mc, target), "Bow aimbot excludes teammates");
            when(mc.player.isAlliedTo(target)).thenReturn(false);
            when(mc.level.clip(any())).thenReturn(new BlockHitResult(new Vec3(0, 1, 5), Direction.NORTH, new BlockPos(0, 1, 5), false));
            check(!BowAim.eligible(mc, target), "Walls exclude bow targets");
            ItemStack crossbow = stack(Items.CROSSBOW);
            when(mc.player.getUseItem()).thenReturn(crossbow);
            check(!BowAim.drawing(mc), "Bow mode leaves crossbow behavior unchanged");
            when(mc.player.getUseItem()).thenReturn(bow); CombatModules.aim.bow.v = false;
            check(!BowAim.drawing(mc), "Disabling the bow setting restores ordinary Aim Assist behavior");
        }
        System.out.println("ALL " + checks + " PROJECTILE CHECKS PASSED");
    }
}
