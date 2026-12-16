package ultrafps.pulse.phone.apps;

import java.util.UUID;
import net.minecraft.client.Minecraft;

/** One coordinator for account saves, modest idle income, fitness and peer traffic. */
public final class PhoneGameServices {
    private static UUID account;
    private static Object world;
    private static double x,z;
    private static long lastGrow,lastWalk;
    private PhoneGameServices(){}
    public static void tick(Minecraft mc){
        boolean first=!mc.getUser().getProfileId().equals(account);
        if(first){account=mc.getUser().getProfileId();world=null;lastGrow=0;}
        PhoneGameState s=PhoneGameStore.get();long now=System.currentTimeMillis();
        if(!PhoneGameStore.blocked&&(first||now-lastGrow>=1000)){
            lastGrow=now;
            if(first)PhoneGameStore.transaction(v->{int earned=v.grower.update(now,EMRewards.today(),true);if(earned>0&&v.wallet.balance<=WalletState.LIMIT-earned){v.wallet.balance+=earned;v.wallet.log("Offline emerald garden",earned);}return true;});
            else{int earned=s.grower.update(now,EMRewards.today(),false);if(earned>0&&s.wallet.balance<=WalletState.LIMIT-earned){s.wallet.balance+=earned;s.wallet.log("Emerald garden",earned);PhoneGameStore.save();}}
        }
        s=PhoneGameStore.get();
        if(!PhoneGameStore.blocked&&mc.player!=null&&mc.level!=null){
            double nextX=mc.player.getX(),nextZ=mc.player.getZ();
            if(world==mc.level&&now>lastWalk&&now-lastWalk<250&&!mc.player.isPassenger()&&!mc.player.isFallFlying()&&!mc.player.getAbilities().flying&&mc.player.onGround()){
                double distance=Math.hypot(nextX-x,nextZ-z);
                if(distance>0&&distance<1.2)s.fitness.walk(distance,(now-lastWalk)/1000.0,EMRewards.today());
            }
            world=mc.level;x=nextX;z=nextZ;lastWalk=now;
        }else world=null;
        PhonePeers.tick();FriendBoardClient.tick();
        ultrafps.pulse.phone.bank.BankClient.tick();
        ultrafps.pulse.phone.apps.autopets.AutoPetsFriends.tick();
        ultrafps.pulse.phone.apps.blockymon.BlockymonContacts.tick();
        ultrafps.pulse.phone.apps.rhythm.RhythmFriends.tick();
        ultrafps.pulse.phone.apps.geo.GeoFriends.tick();
        ultrafps.pulse.phone.apps.party.PartyClient.tick();
        ultrafps.pulse.phone.spotify.SpotifyContacts.tick();
        ultrafps.pulse.cosmetics.CosmeticsClient.tick(mc);
        PhoneSocialHooks.tick(mc);
        ultrafps.pulse.ascension.FriendBadges.tick(mc);PhoneGameStore.tick();
    }
}
