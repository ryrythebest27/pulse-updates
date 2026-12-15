package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;

/** An explicit mace packet test. Damage remains entirely server-authoritative. */
public final class CriticalMass extends Module {
    public final Setting.Num height = num("heightV2", "Claimed fall height",
            "Reported fall before a mace hit. Default 19 worked in the local Paper test. Larger values can be corrected by Minecraft and give no bonus; anticheats may block the attempt.", 19, 2, 150, 1, " blocks");
    public final Setting.Num interval = num("interval", "Test interval",
            "Minimum time between packet tests. Only runs while holding a mace, grounded or barely falling, against a living target.", 1, 0.5, 5, 0.5, " s");
    private long nextAttempt;
    private Object connection;
    private int attempts;

    public CriticalMass() {
        super("criticalmass", "Critical Mass", "Attempts extra mace damage from a reported fall while keeping your camera steady. Uses Minecraft 26.3 tick boundaries. Off by default. Server movement rules and anticheats still apply. Players and mobs; no automatic targeting.", Items.MACE, false, -1, Cat.PVP);
    }

    public void beforeAttack(Minecraft mc, Entity target) {
        if (!active() || !CombatActions.playing(mc) || !(target instanceof LivingEntity) || !target.isAlive()
                || !mc.player.getMainHandItem().is(Items.MACE) || mc.player.isPassenger()
                || mc.player.isFallFlying() || mc.player.isInWater() || mc.player.isInLava()
                || mc.player.fallDistance > 3 || mc.player.distanceToSqr(target) > 36) return;
        if (connection != mc.player.connection) { connection = mc.player.connection; nextAttempt = 0; }
        long now = System.nanoTime();
        if (now < nextAttempt) return;
        nextAttempt = now + (long) (interval.v * 1_000_000_000L);
        var p = mc.player;
        double rise = Math.max(2, Math.min(150, Double.isFinite(height.v) ? height.v : 80));
        // 26.3 permits one position per client tick. Close the current tick and
        // delimit every position, including the return before vanilla moves again.
        p.connection.send(ServerboundClientTickEndPacket.INSTANCE);
        p.connection.send(new ServerboundMovePlayerPacket.Pos(p.getX(), p.getY(), p.getZ(), false, p.horizontalCollision));
        p.connection.send(ServerboundClientTickEndPacket.INSTANCE);
        p.connection.send(new ServerboundMovePlayerPacket.Pos(p.getX(), p.getY() + rise, p.getZ(), false, p.horizontalCollision));
        p.connection.send(ServerboundClientTickEndPacket.INSTANCE);
        p.connection.send(new ServerboundMovePlayerPacket.Pos(p.getX(), p.getY(), p.getZ(), false, p.horizontalCollision));
        p.connection.send(ServerboundClientTickEndPacket.INSTANCE);
        attempts++;
    }

    public int attempts() { return attempts; }
    @Override protected void onDisable() { nextAttempt = 0; connection = null; }
}
