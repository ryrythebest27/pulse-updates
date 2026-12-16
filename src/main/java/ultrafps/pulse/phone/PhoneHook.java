package ultrafps.pulse.phone;

import fr.zeffut.mcphone.client.PhoneState;
import fr.zeffut.mcphone.client.data.PhoneData;
import fr.zeffut.mcphone.client.net.Calls;
import fr.zeffut.mcphone.client.ui.PhoneOS;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

/** Pulse controls for Zeffut's separately installed, client-only MC Phone. */
public final class PhoneHook extends Module {
    public static PhoneHook instance;
    public static int worldInput;
    private static String callId="";
    private static boolean oldMuted,oldDisabled,initialized;
    public final Setting.Bool avatar=bool("avatar","Front camera","Show your character and surroundings from in front of you. Your look angle tilts the camera; the character keeps its normal head and body pose. Turn off for your game view.",true);
    public final Setting.Bool direct=bool("direct","Direct calls","Use a direct connection with a friend when possible. Both people can see each other's IP address. Off uses the phone relay.",false);
    public final Setting.Bool gameMotion=bool("gameMotion","Game animations","Show card movement, hit reactions and impact effects. Turn off for reduced motion; action notices remain visible.",true);
    public final Setting.Key accept=keySetting("accept","Accept call key","Answer and pull out your held phone.",com.mojang.blaze3d.platform.InputConstants.KEY_F8);
    public final Setting.Key decline=keySetting("decline","Decline / end key","Decline an invitation or end your current call.",com.mojang.blaze3d.platform.InputConstants.KEY_F9);
    public PhoneHook(){super("phone","Phone","A real held 3D phone by Zeffut. Add a friend in Contacts, then call them across Minecraft servers. Both players need MC Phone; the Minecraft server needs no phone plugin.",Items.SPYGLASS,true,-1);action("open","Pull out phone","When Phone is on, Z opens it and Down arrow focuses it. Turn this card off to disable phone opening.",()->"OPEN",()->open(Minecraft.getInstance()));}
    public static boolean installed(){return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("mcphone");}
    public static boolean leftPhone(){var player=Minecraft.getInstance().player;return player==null||player.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT;}
    @Override public boolean toggleable(){return true;}
    @Override protected void onDisable(){if(!installed())return;PhoneState.setOpen(false);var mc=Minecraft.getInstance();var screen=mc.gui.screen();if(screen!=null&&screen.getClass().getName().equals("fr.zeffut.mcphone.client.PhoneScreen"))mc.gui.setScreen(null);}
    @Override public String keyLabel(){return "Pull out phone key";}
    @Override public void onKey(Minecraft mc){if(installed()&&PhoneState.isOpen())PhoneState.setOpen(false);else open(mc);}
    @Override public void open(Minecraft mc){if(!active())return;if(!installed()){Pulse.toast("Run the Pulse installer to add MC Phone",false);return;}if(mc.player==null){Pulse.toast("Join a world to pull out your phone",false);return;}mc.gui.setScreen(null);PhoneState.setOpen(true);PhoneState.setFocused(false);if(inCall())PhoneOS.get().restoreCall();}
    public static boolean inCall(){return installed()&&Calls.get().current()!=null&&Calls.get().current().connected();}
    public static boolean callMic(){return inCall()&&!Calls.get().voice().muted();}
    public static boolean key(int key){if(!installed()||instance==null)return false;Calls c=Calls.get();if(key==instance.accept.v&&c.incoming()!=null){c.answer();instance.open(Minecraft.getInstance());PhoneOS.get().restoreCall();return true;}if(key==instance.decline.v&&c.state()!=Calls.State.NONE){if(c.incoming()!=null)c.decline();else c.hangup();return true;}return false;}
    public static void register(){instance=Pulse.add(new PhoneHook());VoiceModule.instance=Pulse.add(new VoiceModule());ClientTickEvents.END_CLIENT_TICK.register(mc->{if(installed()){if(!initialized){initialized=true;PhoneData.get().settings.autoUpdate=false;}PhoneData.get().settings.directCalls=instance.direct.v;syncCall();ultrafps.pulse.phone.apps.GameFeedback.reducedMotion=!instance.gameMotion.v;ultrafps.pulse.phone.apps.PhoneGameServices.tick(mc);}VoiceModule.update();});net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(mc->{if(installed()){ultrafps.pulse.phone.apps.RedstoneRushApp.shutdown();ultrafps.pulse.phone.apps.web.PhoneWebApp.shutdown();ultrafps.pulse.phone.audio.PcMusicReceiver.shutdown();ultrafps.pulse.cosmetics.CosmeticsClient.clear();ultrafps.pulse.social.PulseSocial.shutdown();ultrafps.pulse.phone.apps.PhoneGameStore.save();}restore();VoiceModule.update();});}
    /** Called before MC Phone starts capture, so proximity voice cannot leak a call. */
    public static void syncCall(){if(!installed()||instance==null)return;Calls calls=Calls.get();boolean active=inCall();if(active){String id=calls.current().id;if(!id.equals(callId)){restore();callId=id;if(VoiceModule.available()){var state=de.maxhenkel.voicechat.voice.client.ClientManager.getPlayerStateManager();oldMuted=state.isMuted();oldDisabled=(Boolean)de.maxhenkel.voicechat.VoicechatClient.CLIENT_CONFIG.disabled.get();}calls.voice().setMuted(false);instance.open(Minecraft.getInstance());}if(VoiceModule.available()){var state=de.maxhenkel.voicechat.voice.client.ClientManager.getPlayerStateManager();if(!state.isMuted())state.setMuted(true);if(!(Boolean)de.maxhenkel.voicechat.VoicechatClient.CLIENT_CONFIG.disabled.get())state.setDisabled(true);}}else restore();}
    private static void restore(){if(!callId.isEmpty()&&VoiceModule.available()){var state=de.maxhenkel.voicechat.voice.client.ClientManager.getPlayerStateManager();state.setMuted(oldMuted);state.setDisabled(oldDisabled);}callId="";}
    public static void overlay(GuiGraphicsExtractor g){if(!installed()||Calls.get().incoming()==null)return;var font=Minecraft.getInstance().font;int w=Math.min(250,g.guiWidth()-16),x=g.guiWidth()-w-8,y=8;g.fill(x,y,x+w,y+63,0xed17232e);g.text(font,"Incoming call • "+Calls.get().incoming().title(),x+9,y+9,0xffedc6d0,false);g.fill(x+8,y+29,x+w/2-3,y+55,0xff3d765d);g.fill(x+w/2+3,y+29,x+w-8,y+55,0xff7e4254);g.text(font,"Accept call",x+13,y+39,0xffffffff,false);g.text(font,"Decline",x+w/2+9,y+39,0xffffffff,false);}
    public static boolean click(double x,double y){if(!installed()||Calls.get().incoming()==null||Minecraft.getInstance().gui.screen()==null||y<37||y>63)return false;int w=Math.min(250,Minecraft.getInstance().getWindow().getGuiScaledWidth()-16),left=Minecraft.getInstance().getWindow().getGuiScaledWidth()-w-8;if(x>=left+8&&x<left+w/2-3)return key(instance.accept.v);if(x>=left+w/2+3&&x<left+w-8)return key(instance.decline.v);return false;}
}

