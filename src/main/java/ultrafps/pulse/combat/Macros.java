package ultrafps.pulse.combat;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.input.*;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.screen.PulseMenuScreen;

public final class Macros extends Module implements Pulse.Overlay {
    public static Macros instance;
    public final Setting.Key recordKey=keySetting("recordKey","Record / stop key","Press to record, press again to save. Default F6. Choose an unused key.",InputConstants.KEY_F6);
    public final Setting.Key playKey=keySetting("playKey","Play / stop key","Play the selected slot; press again or Escape to stop. Default F7.",InputConstants.KEY_F7);
    public final Setting.Choice slot=choice("slot","Recording slot","Four independent locally saved recordings.",0,"Slot 1","Slot 2","Slot 3","Slot 4");
    public final Setting.Num maximum=num("maximum","Recording limit","Automatically stop and save after this time.",120,5,300,5," seconds");
    public final Setting.Bool mouse=bool("mouse","Mouse movement","Record cursor movement and camera turns, including inventory dragging.",true);
    public final Setting.Bool text=bool("text","Typed text / paste","Record Minecraft text entry and pasted text too. Recordings are saved locally, including text you enter while recording.",false);
    public final Setting.Bool hud=bool("hud","Recording HUD","Shows recording/playback status and elapsed time.",true);
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Pulse macro IO");t.setDaemon(true);return t;});
    private final Map<Integer,MacroTape> tapes=new HashMap<>();
    private final List<MacroTape.Event> events=new ArrayList<>();
    private final Map<Integer,KeyEvent> keys=new HashMap<>();private final Map<Integer,MouseButtonInfo> buttons=new HashMap<>();
    public String state="Idle",status="F6 records; F7 plays the selected slot";
    public boolean synthetic;public int modifiers;public String clipboardOverride;
    private Object world;private long started,blockedSince;private int index,recordSlot,generation;private MacroTape tape;
    private int width,height,scale,startSlot;private float yaw,pitch;
    public Macros(){super("macros","Macros","Record Minecraft keyboard, clicks, scrolling, inventory interactions, text and mouse movement. F6 record/stop, F7 play/stop, Escape stops playback. Local recordings; no system-wide capture.",Items.REPEATER,false,-1,Cat.SURVIVAL);
        action("editor","Open action editor","See, add, edit or delete recorded actions, relative mouse movement, key down/up, clicks and waits.",()->"OPEN EDITOR",()->openEditor(Minecraft.getInstance()));
        action("record","Record / stop","Close this menu and start recording, or stop and save.",()->recording()?"STOP & SAVE":"RECORD",()->toggleRecord(Minecraft.getInstance()));
        action("play","Play / stop","Replay the selected recording once. Keep the same window size, GUI scale and mouse sensitivity.",()->playing()?"STOP PLAYBACK":"PLAY",()->togglePlay(Minecraft.getInstance()));
        action("stop","Stop","Stop immediately and release replayed inputs.",()->"STOP",()->stop(Minecraft.getInstance(),"Stopped"));
        action("status","Status","Recordings live in this instance's config/pulse-macros folder.",()->Schematics.shorten(status,55),()->{});
    }
    public boolean recording(){return state.equals("Recording");}
    public boolean playing(){return state.equals("Playing");}
    public void openEditor(Minecraft mc){stop(mc,"Editor opened");mc.gui.setScreen(new MacroScreen(mc.gui.screen(),this));}
    public MacroTape blank(Minecraft mc){return new MacroTape(1,mc.getWindow().getScreenWidth(),mc.getWindow().getScreenHeight(),mc.getWindow().getGuiScale(),mc.player==null?0:mc.player.getYRot(),mc.player==null?0:mc.player.getXRot(),mc.player==null?0:mc.player.getInventory().getSelectedSlot(),0,List.of());}
    public void editSlot(int selected,java.util.function.Consumer<MacroTape> success,java.util.function.Consumer<String> error){
        var mc=Minecraft.getInstance();if(tapes.containsKey(selected)){success.accept(tapes.get(selected));return;}MacroTape empty=blank(mc);
        worker.submit(()->{try{Path path=file(selected);MacroTape value=empty;if(Files.exists(path)){if(Files.size(path)>32L*1024*1024)throw new IllegalArgumentException("Macro exceeds 32 MiB");value=new Gson().fromJson(Files.readString(path),MacroTape.class);value.validate();}MacroTape result=value;mc.execute(()->{tapes.put(selected,result);success.accept(result);});}catch(Exception e){mc.execute(()->error.accept(Schematics.errorText(e)));}});
    }
    public void saveEdited(int destination,MacroTape value){
        value.validate();tapes.put(destination,value);var mc=Minecraft.getInstance();
        worker.submit(()->{try{Path path=file(destination);Files.createDirectories(path.getParent());Path temp=path.resolveSibling(path.getFileName()+".tmp");Files.writeString(temp,new Gson().toJson(value));if(Files.exists(path))Files.copy(path,path.resolveSibling(path.getFileName()+".bak"),StandardCopyOption.REPLACE_EXISTING);Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}catch(Exception e){mc.execute(()->status="Recording kept in memory; save failed: "+Schematics.errorText(e));}});
    }
    public Path file(int slot){return Minecraft.getInstance().gameDirectory.toPath().resolve("config/pulse-macros/slot-"+(slot+1)+".json");}
    public static String screen(Minecraft mc){return mc.gui.screen()==null?"game":mc.gui.screen().getClass().getName();}
    private boolean ready(Minecraft mc){return mc.player!=null&&mc.level!=null&&mc.isWindowActive()&&mc.gui.overlay()==null;}
    private long elapsed(){return Math.max(0,(System.nanoTime()-started)/1_000_000);}
    public void toggleRecord(Minecraft mc){
        if(recording()){stop(mc,"Saved recording");return;}stop(mc,"Idle");if(!ready(mc)){status="Join a world and focus Minecraft first";return;}
        setEnabled(true);mc.gui.setScreen(null);((MacroMouseAccess)mc.mouseHandler).pulse$clearMacroMotion();events.clear();world=mc.level;recordSlot=slot.v;
        width=mc.getWindow().getScreenWidth();height=mc.getWindow().getScreenHeight();scale=mc.getWindow().getGuiScale();yaw=mc.player.getYRot();pitch=mc.player.getXRot();startSlot=mc.player.getInventory().getSelectedSlot();
        started=System.nanoTime();state="Recording";status="Recording slot "+(recordSlot+1)+"; press Record again to save";
    }
    public void togglePlay(Minecraft mc){
        if(playing()||state.equals("Loading")){stop(mc,"Playback stopped");return;}
        if(recording())stop(mc,"Saved recording");if(!ready(mc)){status="Join a world and focus Minecraft first";return;}
        setEnabled(true);mc.gui.setScreen(null);int selected=slot.v;world=mc.level;
        if(tapes.containsKey(selected)){begin(mc,tapes.get(selected));return;}
        int token=++generation;state="Loading";status="Loading recording";
        worker.submit(()->{try{Path path=file(selected);if(Files.size(path)>32L*1024*1024)throw new IllegalArgumentException("Macro exceeds 32 MiB");MacroTape loaded=new Gson().fromJson(Files.readString(path),MacroTape.class);loaded.validate();mc.execute(()->{if(token!=generation)return;tapes.put(selected,loaded);if(active()&&ready(mc)&&mc.level==world)begin(mc,loaded);else{state="Idle";status="Playback cancelled";}});}catch(Exception e){mc.execute(()->{if(token==generation){state="Idle";status="Cannot load recording: "+Schematics.errorText(e);}});}});
    }
    private void begin(Minecraft mc,MacroTape value){
        if(value.events().isEmpty()){state="Idle";status="Recording is empty";return;}
        if(value.width()!=mc.getWindow().getScreenWidth()||value.height()!=mc.getWindow().getScreenHeight()||value.guiScale()!=mc.getWindow().getGuiScale()){state="Idle";status="Restore recorded window size / GUI scale first";return;}
        tape=value;world=mc.level;index=0;blockedSince=0;modifiers=0;keys.clear();buttons.clear();KeyMapping.releaseAll();((MacroMouseAccess)mc.mouseHandler).pulse$clearMacroMotion();
        mc.player.setYRot(value.yaw());mc.player.setXRot(value.pitch());mc.player.getInventory().setSelectedSlot(value.slot());((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();
        started=System.nanoTime();state="Playing";status="Playing; Escape or Play stops";
    }
    public void stop(Minecraft mc,String reason){
        boolean wasRecording=recording(),wasPlaying=playing();long duration=elapsed();state="Idle";++generation;
        if(wasRecording){
            MacroTape saved=new MacroTape(1,width,height,scale,yaw,pitch,startSlot,Math.min(300_000,duration),new ArrayList<>(events));saveEdited(recordSlot,saved);
        }
        if(wasPlaying){synthetic=true;try{
            long handle=mc.getWindow().handle();for(var e:new ArrayList<>(keys.values())){mc.keyboardHandler.keyPress(handle,InputConstants.RELEASE,e);KeyMapping.set(InputConstants.getKey(e),false);}
            for(var b:new ArrayList<>(buttons.values())){mc.mouseHandler.onButton(handle,b,InputConstants.RELEASE);KeyMapping.set(InputConstants.Type.MOUSE.getOrCreate(b.button()),false);}
        }finally{synthetic=false;}}
        keys.clear();buttons.clear();clipboardOverride=null;modifiers=0;status=reason;
    }
    public boolean control(Minecraft mc,int code,int action){
        if(synthetic||!active())return false;
        if(playing()&&code==InputConstants.KEY_ESCAPE){if(action==InputConstants.PRESS)stop(mc,"Playback stopped");return true;}
        // Pulse settings need to receive keys normally when rebinding controls.
        if(mc.gui.screen() instanceof PulseMenuScreen||mc.gui.screen() instanceof MacroScreen)return false;
        if(code==recordKey.v&&code!=-1){if(action==InputConstants.PRESS)toggleRecord(mc);return true;}
        if(code==playKey.v&&code!=-1){if(action==InputConstants.PRESS)togglePlay(mc);return true;}
        return false;
    }
    public void capture(Minecraft mc,String kind,int action,int code,int keycode,int mods,double x,double y,double dx,double dy,String value){
        if(!recording()||synthetic||!ready(mc)||mc.level!=world||mc.gui.screen() instanceof PulseMenuScreen)return;
        long time=elapsed();if(time>=maximum.v*1000||events.size()>=MacroTape.MAX_EVENTS){stop(mc,"Recording limit reached; saved");return;}
        if(kind.equals("move")&&!mouse.v||kind.equals("char")&&!text.v)return;
        if(kind.equals("key")&&(code<0||code>511)||kind.equals("button")&&(code<1||code>8))return;
        if(value!=null&&value.length()>16384){status="Paste too long to record (16,384 characters maximum)";return;}
        if(!Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(dx)||!Double.isFinite(dy)||Math.abs(x)>4||Math.abs(y)>4)return;
        String context=screen(mc);var event=new MacroTape.Event(time,kind,context,action,code,keycode,mods,x,y,dx,dy,value);
        // Keep the first mouse event after a grab separate: Minecraft deliberately
        // discards that event. Merging it with the next one loses a real camera turn.
        events.add(event);
    }
    public double cursorX(Minecraft mc){return mc.mouseHandler.getScaledXPos(mc.getWindow())/mc.getWindow().getGuiScaledWidth();}
    public double cursorY(Minecraft mc){return mc.mouseHandler.getScaledYPos(mc.getWindow())/mc.getWindow().getGuiScaledHeight();}
    public int currentModifiers(Minecraft mc){return (mc.hasShiftDown()?3:0)|(mc.hasControlDown()?192:0)|(mc.hasAltDown()?768:0);}
    @Override public void tick(Minecraft mc){advance(mc);}
    @Override public void frame(Minecraft mc){advance(mc);}
    private void advance(Minecraft mc){
        if(!recording()&&!playing()&&!state.equals("Loading"))return;
        if(!ready(mc)||mc.level!=world){stop(mc,"Stopped: focus or world changed");return;}
        if(recording()){if(elapsed()>=maximum.v*1000||events.size()>=MacroTape.MAX_EVENTS)stop(mc,"Recording limit reached; saved");return;}
        if(!playing())return;
        if(mc.getWindow().getScreenWidth()!=tape.width()||mc.getWindow().getScreenHeight()!=tape.height()||mc.getWindow().getGuiScale()!=tape.guiScale()){stop(mc,"Stopped: window size changed");return;}
        long time=elapsed();int budget=256;
        while(index<tape.events().size()&&tape.events().get(index).ms()<=time&&budget-->0){
            var event=tape.events().get(index);
            if(!event.screen().equals("*")&&!event.screen().equals(screen(mc))){if(blockedSince==0)blockedSince=System.nanoTime();if(System.nanoTime()-blockedSince>1_000_000_000L)stop(mc,"Stopped: expected screen did not open");return;}
            blockedSince=0;index++;synthetic=true;modifiers=event.modifiers();clipboardOverride=event.text();
            try{replay(mc,event);}catch(Exception e){stop(mc,"Playback failed: "+Schematics.errorText(e));return;}finally{synthetic=false;clipboardOverride=null;}
        }
        if(index==tape.events().size()&&time>=tape.duration())stop(mc,"Playback finished");
    }
    private void replay(Minecraft mc,MacroTape.Event e){
        long handle=mc.getWindow().handle();
        switch(e.kind()){
            case "key"->{var key=new KeyEvent(e.code(),e.keycode(),e.modifiers());if(e.action()==InputConstants.RELEASE)keys.remove(e.code());else keys.put(e.code(),key);mc.keyboardHandler.keyPress(handle,e.action(),key);}
            case "char"->mc.keyboardHandler.charTyped(handle,new CharacterEvent(e.code()));
            case "button"->{mc.mouseHandler.onMove(handle,e.x()*tape.width(),e.y()*tape.height(),0,0);var button=new MouseButtonInfo(e.code(),e.modifiers());if(e.action()==InputConstants.RELEASE)buttons.remove(e.code());else buttons.put(e.code(),button);mc.mouseHandler.onButton(handle,button,e.action());}
            case "move"->mc.mouseHandler.onMove(handle,e.x()*tape.width(),e.y()*tape.height(),e.dx(),e.dy());
            case "scroll"->{mc.mouseHandler.onMove(handle,e.x()*tape.width(),e.y()*tape.height(),0,0);mc.mouseHandler.onScroll(handle,e.dx(),e.dy());}
        }
    }
    @Override protected void onDisable(){stop(Minecraft.getInstance(),"Macros disabled");}
    @Override public void overlay(Draw d,Minecraft mc,float w,float h){if(!hud.v||(!recording()&&!playing()))return;int color=recording()?0xffff5555:0xff73e69b;d.fill(7,7,220,36,0xcc151519);d.text((recording()?"REC ":"PLAY ")+String.format(Locale.ROOT,"%.1fs",elapsed()/1000.0),13,12,color,false,.8f);d.text(Schematics.shorten(Pulse.keyName(recordKey.v)+" record / "+Pulse.keyName(playKey.v)+" play / Esc stops",51),13,25,0xffbbbbbb,false,.65f);}
}
