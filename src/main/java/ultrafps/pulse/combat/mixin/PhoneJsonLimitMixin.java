package ultrafps.pulse.combat.mixin;

import java.net.http.WebSocket;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.apps.BoundedJson;

/** Reject deeply nested relay data before parsing or dispatching any of its fields. */
@Pseudo @Mixin(targets="fr.zeffut.mcphone.client.net.PhoneNet",remap=false)
public abstract class PhoneJsonLimitMixin {
    @Inject(method="handle",at=@At("HEAD"),cancellable=true)
    private static void pulse$boundedJson(WebSocket socket,String text,CallbackInfo ci){
        try{if(text==null||text.length()>2*1024*1024){ci.cancel();return;}BoundedJson.check(text);}
        catch(IllegalArgumentException invalid){ci.cancel();}
    }
}
