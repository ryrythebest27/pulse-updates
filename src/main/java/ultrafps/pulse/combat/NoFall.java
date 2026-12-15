package ultrafps.pulse.combat;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;

/** Changes only the ground bit of this client's ordinary movement packets. */
public final class NoFall extends Module {
    public static NoFall instance;
    public final Setting.Bool mace=bool("mace","Pause while holding mace","Keep normal fall distance for mace smash attacks while a mace is in your main hand.",true);
    public NoFall(){super("nofall","No Fall","Attempts to prevent fall damage by reporting grounded movement while falling. Servers can reject it. Does not protect from the void; pauses for elytra and, by default, maces.",Items.FEATHER,false,-1,Cat.SURVIVAL);}
    public static Packet<?> outgoing(Packet<?> original){
        if(instance==null||!instance.active()||!(original instanceof ServerboundMovePlayerPacket p)||p.isOnGround())return original;
        var mc=Minecraft.getInstance();var player=mc.player;
        if(player==null||mc.level==null||player.isPassenger()||player.isSpectator()||player.getAbilities().instabuild||player.isFallFlying()||player.isInWater()||player.isInLava()||player.onClimbable()||player.getDeltaMovement().y>=0||instance.mace.v&&player.getMainHandItem().is(Items.MACE))return original;
        if(player.fallDistance<1&&player.getDeltaMovement().y>-.45)return original;
        boolean collision=p.horizontalCollision();
        if(p.hasPosition()&&p.hasRotation())return new ServerboundMovePlayerPacket.PosRot(p.getX(0),p.getY(0),p.getZ(0),p.getYRot(0),p.getXRot(0),true,collision);
        if(p.hasPosition())return new ServerboundMovePlayerPacket.Pos(p.getX(0),p.getY(0),p.getZ(0),true,collision);
        if(p.hasRotation())return new ServerboundMovePlayerPacket.Rot(p.getYRot(0),p.getXRot(0),true,collision);
        return new ServerboundMovePlayerPacket.StatusOnly(true,collision);
    }
}
