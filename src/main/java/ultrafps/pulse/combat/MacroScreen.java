package ultrafps.pulse.combat;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.gfx.*;
import ultrafps.pulse.screen.PulseMenuScreen;

/** Pulse-native action timeline. Edits stay in a draft until Save or Play. */
public final class MacroScreen extends Screen {
    private static final String[] TYPES={"Key press","Key down","Key up","Mouse click","Mouse down","Mouse up","Mouse move","Wait","Scroll","Text"};
    private final Screen parent;private final Macros module;private final Draw d=new Draw();private final List<Hit> hits=new ArrayList<>();
    public MacroTimeline model;private int selected=-1,slot,type,key=26,keycode='w',mods,button=1,loadToken;private boolean dirty,loading,capture,replace;
    private String context="*",message="Loading recording...",editing="",buffer="";private final Map<String,String> values=new HashMap<>();
    private float ui=1,x,y,mx,my,scroll,targetScroll;private long lastFrame;
    public MacroScreen(Screen parent,Macros module){super(Component.literal("Pulse Macro Editor"));this.parent=parent;this.module=module;slot=module.slot.v;defaults();load(slot);}
    private void defaults(){values.put("at","0");values.put("duration","100");values.put("dx","0");values.put("dy","0");values.put("x","50");values.put("y","50");values.put("text","");}
    private void load(int destination){if(dirty){message="Save your draft or Discard before switching slots";return;}slot=destination;module.slot.v=slot;Pulse.markDirty();loading=true;model=null;selected=-1;int token=++loadToken;module.editSlot(slot,tape->{if(token!=loadToken)return;model=new MacroTimeline(tape);loading=false;scroll=targetScroll=0;message="Select an action to edit, or choose a type and Add";if(!tape.events().isEmpty())select(0);},error->{if(token!=loadToken)return;loading=false;message="Cannot load: "+error;});}
    @Override public boolean isPauseScreen(){return false;}
    @Override protected void init(){super.init();minecraft.textInputManager().startTextInput(this);}
    @Override public void removed(){minecraft.textInputManager().stopTextInput(this);super.removed();}
    @Override public void onClose(){commit();if(dirty){message="Unsaved draft: Save or Discard before closing";return;}minecraft.gui.setScreen(parent);}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float partial){}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float partial){
        ui=Math.max(.25f,Math.min(PulseMenuScreen.menuScale(),Math.min((width-16)/780f,(height-16)/430f)));x=(width/ui-780)/2;y=(height/ui-430)/2;mx=mouseX/ui;my=mouseY/ui;
        long now=System.currentTimeMillis();float dt=lastFrame==0?1/60f:Math.min(.1f,(now-lastFrame)/1000f);lastFrame=now;
        int count=model==null?0:model.tape.events().size();targetScroll=Math.clamp(targetScroll,0,Math.max(0,count*28-270));scroll+=(targetScroll-scroll)*(1-(float)Math.exp(-18*dt));
        hits.clear();d.begin(g,0,0,width,height);d.origin(0,0,ui);d.fill(x,y,x+780,y+430,Colors.BG);d.outline(x,y,x+780,y+430,1,Colors.DUST_DIM);Redstone.logo(d,x+14,y+12,1.05f,now,1);
        d.text("MACRO EDITOR",x+67,y+18,Colors.TEXT,false);d.text("Pulse 5.13.0",x+210,y+19,Colors.TEXT_FAINT,false);button("< Back",x+691,y+10,76,24,this::onClose);
        for(int i=0;i<4;i++){int n=i;button("Slot "+(i+1),x+14+i*85,y+46,78,23,()->{commit();load(n);});if(i==slot)d.fill(x+14+i*85,y+68,x+92+i*85,y+70,Colors.DUST_ON);}
        button("Record",x+370,y+46,80,23,()->{if(save()){module.toggleRecord(minecraft);}});button("Play",x+458,y+46,70,23,()->{if(save())module.togglePlay(minecraft);});button("Save",x+536,y+46,70,23,this::save);button("Discard",x+614,y+46,76,23,()->{dirty=false;load(slot);});button("Clear",x+698,y+46,69,23,()->edit(()->{model.clear();selected=-1;}));
        d.text(count+" actions  |  "+(model==null?"0":String.format(Locale.ROOT,"%.2f",model.tape.duration()/1000.0))+" seconds"+(dirty?"  |  UNSAVED":""),x+15,y+82,dirty?0xffffbd70:Colors.TEXT_DIM,false);
        float left=x+14,top=y+102,bottom=y+372;d.fill(left,top,left+393,bottom,0xff131519);d.scissorLocal(left,top,left+393,bottom);
        if(model!=null){int start=Math.max(0,(int)(scroll/28)),end=Math.min(count,start+12);for(int i=start;i<end;i++){int index=i;var e=model.tape.events().get(i);float row=top+i*28-scroll;d.fill(left+1,row,left+392,row+26,i==selected?0xff3a262a:hover(left,row,393,26)?Colors.CARD_HOVER:Colors.CARD);d.text(String.format(Locale.ROOT,"%7.3fs",e.ms()/1000.0),left+6,row+5,0xffffbd70,false,.8f);d.text(Schematics.shorten(MacroTimeline.describe(e),43),left+73,row+5,Colors.TEXT,false,.8f);long gap=i==0?e.ms():e.ms()-model.tape.events().get(i-1).ms();String extra=e.kind().equals("move")?String.format(Locale.ROOT,"Cursor %.1f%%, %.1f%%  |  ",e.x()*100,e.y()*100):"";d.text(extra+"wait "+gap+" ms since previous",left+74,row+16,Colors.TEXT_FAINT,false,.65f);hit(left,Math.max(top,row),393,Math.min(bottom,row+26)-Math.max(top,row),()->select(index));}}
        if(count==0)d.text(loading?"Loading...":"No actions yet. Record or add an action.",left+14,top+20,Colors.TEXT_DIM,false,.8f);d.noScissor();
        form(x+425,y+100);
        button("Undo edit",x+14,y+382,90,23,()->{if(model!=null&&model.undo()){dirty=true;selected=-1;message="Edit undone";}});
        button("Delete selected",x+112,y+382,130,23,()->edit(()->{if(selected>=0){model.delete(selected);selected=-1;}}));
        d.text("Changes affect this slot only",x+255,y+391,Colors.TEXT_FAINT,false,.72f);
        d.text(Schematics.shorten(message,126),x+14,y+416,Colors.TEXT_DIM,false,.8f);d.end();
    }
    private void form(float cx,float cy){
        d.text(selected<0?"NEW ACTION":"ACTION "+(selected+1),cx,cy,Colors.TEXT_DIM,false);
        button(TYPES[type]+"  >",cx,cy+18,341,23,()->{commit();type=(type+1)%TYPES.length;});
        field("at","At time (ms)",cx,cy+49,162);field("duration","Duration (ms)",cx+179,cy+49,162);
        float row=cy+100;
        if(type<=2){button(capture?"Press a key...":"Key: "+Pulse.keyName(key),cx,row,341,25,()->{commit();capture=true;});
            for(int i=0;i<3;i++){int bit=new int[]{3,192,768}[i];String label=new String[]{"Shift","Ctrl","Alt"}[i];button(label+((mods&bit)!=0?": ON":": OFF"),cx+i*116,row+34,109,22,()->mods^=bit);}
            d.text(type==0?"Key press adds Down + Up with this duration.":"Down holds until a matching Up or playback ends.",cx,row+70,Colors.TEXT_FAINT,false,.72f);
        }else if(type<=5){button("Button: "+(button==1?"Left":button==2?"Middle":"Right")+"  >",cx,row,341,25,()->button=button%3+1);field("x","Cursor X (%)",cx,row+35,162);field("y","Cursor Y (%)",cx+179,row+35,162);}
        else if(type==6||type==8){field("dx",type==6?"Relative X":"Scroll X",cx,row,162);field("dy",type==6?"Relative Y":"Scroll Y",cx+179,row,162);if(type==6){field("x","Cursor X (%)",cx,row+47,162);field("y","Cursor Y (%)",cx+179,row+47,162);}d.text(type==6?"Relative input; mouse sensitivity controls turn size.":"Positive scroll moves up; negative moves down.",cx,row+91,Colors.TEXT_FAINT,false,.7f);}
        else if(type==7){d.text("Adds a wait and shifts later actions forward.",cx,row+5,Colors.TEXT_DIM,false,.8f);d.text("Duration is in milliseconds: 1000 = one second.",cx,row+24,Colors.TEXT_FAINT,false,.75f);}
        else field("text","Text to type",cx,row,341);
        String where=context.equals("*")?"Any screen":context.equals("game")?"In game":"Recorded screen";
        button("Context: "+where,cx,cy+210,341,22,()->context=context.equals("*")?"game":context.equals("game")&&selected>=0?model.tape.events().get(selected).screen():"*");
        button("Add at time",cx,cy+244,162,26,()->apply(false));button("Apply to selected",cx+179,cy+244,162,26,()->apply(true));
        d.text("Duration applies to press, click, move, text and wait.",cx,cy+284,Colors.TEXT_FAINT,false,.68f);
    }
    private void select(int index){commit();if(model==null||index<0||index>=model.tape.events().size())return;selected=index;var e=model.tape.events().get(index);context=e.screen();if(e.kind().equals("key")){key=e.code();keycode=e.keycode();}mods=e.modifiers();button=e.kind().equals("button")?e.code():1;
        type=switch(e.kind()){case "key"->e.action()==0?2:1;case "button"->e.action()==0?5:4;case "move"->6;case "wait"->7;case "scroll"->8;default->9;};
        values.put("at",Long.toString(e.ms()));values.put("duration",e.kind().equals("wait")?Long.toString((long)e.dx()):"100");values.put("dx",Double.toString(e.dx()));values.put("dy",Double.toString(e.dy()));values.put("x",Double.toString(e.x()*100));values.put("y",Double.toString(e.y()*100));values.put("text",e.kind().equals("char")?new String(Character.toChars(e.code())):e.text()==null?"":e.text());capture=false;message=MacroTimeline.describe(e);
    }
    private long number(String id){return Long.parseLong(values.get(id).trim());}
    private double decimal(String id){double value=Double.parseDouble(values.get(id).trim());if(!Double.isFinite(value))throw new IllegalArgumentException("Enter a finite number");return value;}
    private MacroTape.Event event(long time,String kind,int action,int code,int ascii,double dx,double dy){return new MacroTape.Event(time,kind,context,action,code,ascii,mods,decimal("x")/100,decimal("y")/100,dx,dy,null);}
    private MacroTape.Event release(long time,String kind,int code,int ascii){var e=event(time,kind,0,code,ascii,0,0);return new MacroTape.Event(e.ms(),e.kind(),"*",0,e.code(),e.keycode(),e.modifiers(),e.x(),e.y(),0,0,null);}
    private void apply(boolean update){commit();if(model==null)return;try{long at=number("at"),duration=number("duration");if(duration<0||duration>300000)throw new IllegalArgumentException("Duration must be 0 to 300000 ms");var group=new ArrayList<MacroTape.Event>();long span=0;
        if(type<=2){group.add(event(0,"key",type==2?0:1,key,keycode,0,0));if(type==0){span=Math.max(1,duration);group.add(release(span,"key",key,keycode));}}
        else if(type<=5){group.add(event(0,"button",type==5?0:1,button,0,0,0));if(type==3){span=Math.max(1,duration);group.add(release(span,"button",button,0));}}
        else if(type==6){double dx=decimal("dx"),dy=decimal("dy");int steps=update?1:Math.max(1,(int)Math.ceil(duration/16.0));span=update?0:duration;if(!update)group.add(event(0,"move",0,0,0,0,0));for(int i=0;i<steps;i++)group.add(event(steps==1?0:i*duration/steps,"move",0,0,0,dx/steps,dy/steps));}
        else if(type==7){span=duration;group.add(event(0,"wait",0,0,0,duration,0));}
        else if(type==8)group.add(event(0,"scroll",0,0,0,decimal("dx"),decimal("dy")));
        else {int[] points=values.get("text").codePoints().toArray();if(points.length==0)throw new IllegalArgumentException("Enter text first");span=update?0:duration;for(int i=0;i<points.length;i++)group.add(event(points.length==1?0:i*span/points.length,"char",0,points[i],0,0,0));}
        if(update){if(selected<0)throw new IllegalArgumentException("Select an action first");if(group.size()!=1)throw new IllegalArgumentException("Use Add for a sequence; Apply edits one existing action");var e=group.getFirst();var old=model.tape.events().get(selected);if(e.kind().equals("key")&&old.kind().equals("key"))e=new MacroTape.Event(e.ms(),e.kind(),e.screen(),e.action(),e.code(),e.keycode(),e.modifiers(),e.x(),e.y(),e.dx(),e.dy(),old.text());model.replace(selected,MacroTimeline.time(e,at));}
        else model.insert(at,group,span);
        dirty=true;selected=-1;message=update?"Action updated; Save when ready":"Added "+group.size()+" action(s); later actions shifted by "+span+" ms";values.put("at",Long.toString(at+span));
    }catch(Exception e){message=Schematics.errorText(e);}}
    private void edit(Runnable action){if(model==null)return;try{commit();action.run();dirty=true;message="Draft updated; Save when ready";}catch(Exception e){message=Schematics.errorText(e);}}
    private boolean save(){commit();if(model==null){message="Wait for this slot to load";return false;}try{module.saveEdited(slot,model.tape);dirty=false;message="Saved slot "+(slot+1);return true;}catch(Exception e){message=Schematics.errorText(e);return false;}}
    private boolean hover(float a,float b,float w,float h){return mx>=a&&mx<a+w&&my>=b&&my<b+h;}
    private void hit(float a,float b,float w,float h,Runnable r){if(h>0)hits.add(new Hit(a,b,w,h,r));}
    private void button(String label,float a,float b,float w,float h,Runnable r){boolean over=hover(a,b,w,h);d.fill(a,b,a+w,b+h,over?Colors.CARD_HOVER:Colors.CARD);d.fill(a,b+h-1,a+w,b+h,over?Colors.DUST_HOT:Colors.DUST_DIM);d.textCentered(label,a+w/2,b+(h-8)/2,Colors.TEXT,false);hit(a,b,w,h,r);}
    private void field(String id,String label,float a,float b,float w){d.text(label,a,b,Colors.TEXT_DIM,false,.8f);d.fill(a,b+14,a+w,b+37,0xff111216);d.fill(a,b+36,a+w,b+37,editing.equals(id)?Colors.DUST_ON:Colors.LINE);d.text(Schematics.shorten(editing.equals(id)?buffer+"_":values.get(id),Math.max(5,(int)(w/5.4))),a+5,b+21,Colors.TEXT,false,.85f);hit(a,b+14,w,23,()->{commit();editing=id;buffer=values.get(id);replace=true;});}
    private void commit(){if(!editing.isEmpty()){values.put(editing,buffer);editing="";}}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){mx=(float)e.x()/ui;my=(float)e.y()/ui;if(e.button()==1){for(int i=hits.size()-1;i>=0;i--){var h=hits.get(i);if(hover(h.x,h.y,h.w,h.h)){h.run.run();return true;}}commit();}return true;}
    @Override public boolean mouseScrolled(double mx,double my,double dx,double dy){if(mx/ui<x+410)targetScroll-=dy*56;return true;}
    @Override public boolean keyPressed(KeyEvent e){if(capture){if(e.isEscape()){capture=false;return true;}key=e.key();keycode=e.keycode();mods=e.modifiers();capture=false;message="Key captured: "+Pulse.keyName(key);return true;}if(!editing.isEmpty()){if(e.isEscape()){editing="";return true;}if((e.key()==40||e.key()==88)){commit();return true;}if(e.isSelectAll()){replace=true;return true;}if(e.isPaste()){String text=minecraft.keyboardHandler.getClipboard();buffer=(replace?"":buffer)+text;buffer=buffer.substring(0,Math.min(16384,buffer.length()));replace=false;return true;}if(e.key()==42){buffer=replace||buffer.isEmpty()?"":buffer.substring(0,buffer.offsetByCodePoints(buffer.length(),-1));replace=false;return true;}return true;}return super.keyPressed(e);}
    @Override public boolean charTyped(CharacterEvent e){if(editing.isEmpty()||capture)return false;if(buffer.length()<16384){buffer=(replace?"":buffer)+new String(Character.toChars(e.codepoint()));replace=false;}return true;}
    private record Hit(float x,float y,float w,float h,Runnable run){}
}
