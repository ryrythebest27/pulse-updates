package ultrafps.pulse.phone.apps;

import java.util.*;
import net.minecraft.client.Minecraft;
import ultrafps.pulse.cosmetics.CosmeticsLook;
import ultrafps.pulse.social.PulseSocial;

/** Account-scoped sharing preferences; phone calls keep their separate connection. */
public final class PhoneSocialHooks {
    private static UUID account;
    private static Set<String> applied=Set.of();
    private static boolean enabled;
    private PhoneSocialHooks(){}
    public static void tick(Minecraft mc){
        var save=PhoneGameStore.get();var id=mc.getUser().getProfileId();
        boolean on=save.networkEnabled&&!PhoneGameStore.blocked&&!Boolean.getBoolean("pulse.social.disabled");
        if(!id.equals(account)||enabled!=on||!applied.equals(save.socialBlocked)){
            for(UUID old:PulseSocial.blocked())PulseSocial.setBlocked(old,false);
            for(String blocked:save.socialBlocked)PulseSocial.setBlocked(UUID.fromString(blocked),true);
            PulseSocial.setEnabled(on);account=id;enabled=on;applied=Set.copyOf(save.socialBlocked);
        }
        PulseSocial.publishLook(save.cosmetics.showOwn?save.cosmetics.look():CosmeticsLook.EMPTY);
        PulseSocial.tick(mc);
    }
}
