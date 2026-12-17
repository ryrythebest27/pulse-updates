package ultrafps.pulse.phone.clips;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;

/** Standard Pulse action card. The coordinator alone owns capture and lifecycle. */
public final class ClipsModule extends Module {
    public static ClipsModule instance;
    public final Setting.Choice duration=choice("duration","Recording limit","Stop automatically after this many seconds. A shorter limit uses less disk space. You can stop sooner with the record key or Clips phone app.",1,"15 seconds","30 seconds","60 seconds","120 seconds");
    public final Setting.Bool audio=bool("audio","Game audio","Include Minecraft's game sounds when supported. This does not record your microphone, browser music or other desktop apps. Turn off for a silent video.",true);
    public ClipsModule(){
        super("clips","Clips","Record Minecraft gameplay locally, trim it in your phone, and export an MP4. The record key starts, stops or cancels a recording. Nothing is posted automatically.",Items.SPYGLASS,true,InputConstants.KEY_F10,Cat.CAMERA);
        action("record","Record / stop","Start a local recording using the selected limit and game-audio setting. While starting or counting down, this cancels; while recording, it saves the clip.",()->switch(ClipsUi.service().snapshot().capture()){case STARTING,COUNTDOWN->"CANCEL";case RECORDING->"STOP";case FINALIZING->"SAVING";default->"RECORD";},this::record);
        action("open","Open Clips","Open the phone's local recording library and editor. Saved clips stay on this computer until you choose to share them.",()->"OPEN",ClipsClient::open);
    }
    public int durationSeconds(){return switch(Math.clamp(duration.v,0,3)){case 0->15;case 1->30;case 2->60;default->120;};}
    @Override public String keyLabel(){return "Record / stop key";}
    @Override public boolean toggleable(){return false;}
    private void record(){var client=ClipsClient.INSTANCE;if(client.snapshot().busy())client.stop();else{client.gameAudio(audio.v);client.start(durationSeconds());}}
    @Override public void onKey(Minecraft mc){record();}
    @Override public void open(Minecraft mc){mc.gui.setScreen(new ultrafps.pulse.screen.PulseMenuScreen(mc.gui.screen(),this));}
    public static void register(){
        if(instance!=null)return;
        instance=Pulse.add(new ClipsModule());
        ClipsUi.install(ClipsClient.INSTANCE);
        ClientTickEvents.END_CLIENT_TICK.register(ClipsClient::tick);
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc->ClipsClient.shutdown());
    }
}
