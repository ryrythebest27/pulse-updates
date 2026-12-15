package ultrafps.pulse.phone;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import de.maxhenkel.voicechat.voice.client.ClientManager;
import ultrafps.pulse.Module;
/** One microphone toggle, with independent private-call and proximity transports. */
public final class VoiceModule extends Module {
    public static VoiceModule instance;
    public VoiceModule(){super("pulsevoice","Voice Chat","Set a key to mute/unmute. Phone calls automatically enable private voice and pause proximity voice until the call ends. Outside calls, Simple Voice Chat keeps its normal push-to-talk settings.",Items.NOTE_BLOCK,false,-1,Cat.SURVIVAL);action("settings","Voice settings","Configure your proximity microphone, speakers and push-to-talk.",()->"OPEN",()->{if(available()&&Minecraft.getInstance().player!=null)Minecraft.getInstance().gui.setScreen(new de.maxhenkel.voicechat.gui.VoiceChatSettingsScreen());});}
    public static boolean available(){return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("voicechat");}
    @Override protected void onEnable(){mute(false);if(!PhoneHook.inCall()&&available())ClientManager.getPlayerStateManager().setDisabled(false);}
    @Override protected void onDisable(){mute(true);}
    public static void update(){if(instance==null)return;if(PhoneHook.inCall())instance.enabled=!fr.zeffut.mcphone.client.net.Calls.get().voice().muted();else if(available())instance.enabled=!ClientManager.getPlayerStateManager().isMuted();}
    public static void mute(boolean muted){if(PhoneHook.inCall())fr.zeffut.mcphone.client.net.Calls.get().voice().setMuted(muted);else if(available())ClientManager.getPlayerStateManager().setMuted(muted);if(instance!=null)instance.enabled=!muted;}
}
