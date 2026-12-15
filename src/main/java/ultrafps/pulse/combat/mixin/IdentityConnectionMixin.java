package ultrafps.pulse.combat.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import ultrafps.pulse.combat.VanillaIdentity;
@Mixin(Connection.class)
public class IdentityConnectionMixin {
    @Shadow private Channel channel;
    @WrapMethod(method="send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V")
    private void pulse$identity(Packet<?> packet, ChannelFutureListener listener, boolean flush, Operation<Void> original) {
        Packet<?> adjusted = ultrafps.pulse.combat.NoFall.outgoing(packet);
        // Local configuration may send replies before a play listener exists.
        // Identify that connection directly as well as checking the local server.
        Packet<?> filtered = ((Connection)(Object)this).isMemoryConnection() ? adjusted : VanillaIdentity.outgoing(adjusted);
        boolean writeNow=flush&&!ultrafps.pulse.combat.AttributeSwap.batching((Connection)(Object)this);
        if (filtered != null) original.call(filtered, listener, writeNow);
        else if (channel != null) {
            if (listener != null) channel.newSucceededFuture().addListener(listener);
            if (writeNow) ((Connection)(Object)this).flushChannel();
        }
    }
}
