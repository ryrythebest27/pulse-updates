package ultrafps.pulse.combat.mixin;
import java.util.*;
import fr.zeffut.mcphone.client.ui.PhoneOS;
import fr.zeffut.mcphone.client.data.PhoneData;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.phone.apps.*;
@Pseudo @Mixin(value=PhoneOS.class,remap=false)
public abstract class PhoneAppsMixin {
    @Shadow @Final private List<String> grid;
    @Inject(method="<init>",at=@At("TAIL"))
    private void pulse$installApps(CallbackInfo ci){
        PhoneApps.install((PhoneOS)(Object)this);
        List<String> defaults=new ArrayList<>(grid);defaults.addAll(PhoneApps.HOME);
        List<String> merged=HomeLayout.merge(PhoneData.get().settings.homeOrder,defaults,id->((PhoneOS)(Object)this).app(id)!=null);
        grid.clear();grid.addAll(merged);
        if(!merged.equals(PhoneData.get().settings.homeOrder)){PhoneData.get().settings.homeOrder=new ArrayList<>(merged);PhoneData.save();}
    }
}
