package ultrafps.pulse.combat.mixin;
import com.google.gson.JsonObject;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.chess.FriendChess;
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.net.Online",remap=false)
public abstract class FriendChessRelayMixin {
    @Inject(method="handle",at=@At("HEAD"),cancellable=true)
    private void pulse$friendChess(String type,JsonObject body,CallbackInfo ci){
        if(!type.equals("dsig")||!body.has("from")||!body.has("d")||!body.get("d").isJsonObject())return;
        try{String from=body.get("from").getAsString();JsonObject data=body.getAsJsonObject("d");if(ultrafps.pulse.phone.apps.PhonePeers.receive(from,data)||FriendChess.receive(from,data))ci.cancel();}
        catch(RuntimeException invalid){ultrafps.pulse.Pulse.LOG.debug("Malformed phone friend message ignored");ci.cancel();}
    }
}
