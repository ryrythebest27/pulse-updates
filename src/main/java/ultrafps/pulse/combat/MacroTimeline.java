package ultrafps.pulse.combat;
import java.util.*;

/** Editable timestamps with transactional validation and reversible edits. */
public final class MacroTimeline {
    public MacroTape tape;
    private final ArrayDeque<MacroTape> undo=new ArrayDeque<>();
    public MacroTimeline(MacroTape tape){tape.validate();this.tape=tape;}
    public static MacroTape.Event time(MacroTape.Event e,long ms){return new MacroTape.Event(ms,e.kind(),e.screen(),e.action(),e.code(),e.keycode(),e.modifiers(),e.x(),e.y(),e.dx(),e.dy(),e.text());}
    private void install(List<MacroTape.Event> events,long duration){
        events.sort(Comparator.comparingLong(MacroTape.Event::ms));
        long end=duration;for(var e:events)end=Math.max(end,e.ms()+(e.kind().equals("wait")?(long)e.dx():0));
        var next=new MacroTape(1,tape.width(),tape.height(),tape.guiScale(),tape.yaw(),tape.pitch(),tape.slot(),end,events);next.validate();
        undo.addLast(tape);if(undo.size()>20)undo.removeFirst();tape=next;
    }
    public void insert(long at,List<MacroTape.Event> relative,long span){
        if(at<0||span<0||at+span>300000)throw new IllegalArgumentException("Timeline must stay within five minutes");
        var next=new ArrayList<MacroTape.Event>();for(var e:tape.events())next.add(e.ms()>=at?time(e,e.ms()+span):e);
        for(var e:relative)next.add(time(e,at+e.ms()));install(next,Math.max(tape.duration(),at)+span);
    }
    public void replace(int index,MacroTape.Event event){
        var next=new ArrayList<>(tape.events());var old=next.set(index,event);long change=0;
        if(old.kind().equals("wait")&&event.kind().equals("wait")){change=(long)(event.dx()-old.dx());for(int i=index+1;i<next.size();i++)next.set(i,time(next.get(i),Math.max(event.ms(),next.get(i).ms()+change)));}
        install(next,tape.duration()+change);
    }
    public void delete(int index){var next=new ArrayList<>(tape.events());var old=next.remove(index);long shift=old.kind().equals("wait")?(long)old.dx():0;for(int i=index;i<next.size();i++)next.set(i,time(next.get(i),Math.max(old.ms(),next.get(i).ms()-shift)));install(next,tape.duration()-shift);}
    public void clear(){install(new ArrayList<>(),0);}
    public boolean undo(){if(undo.isEmpty())return false;tape=undo.removeLast();return true;}
    public static String describe(MacroTape.Event e){return switch(e.kind()){
        case "key"->(e.action()==0?"Key up ":e.action()==-1?"Key repeat ":"Key down ")+ultrafps.pulse.Pulse.keyName(e.code());
        case "button"->"Mouse "+(e.action()==0?"up ":"down ")+(e.code()==1?"Left":e.code()==2?"Middle":e.code()==3?"Right":e.code());
        case "move"->String.format(Locale.ROOT,"Turn X %+.2f / Y %+.2f relative",e.dx(),e.dy());
        case "scroll"->String.format(Locale.ROOT,"Scroll X %+.1f / Y %+.1f",e.dx(),e.dy());
        case "char"->"Type "+new String(Character.toChars(e.code()));
        case "wait"->"Wait "+(long)e.dx()+" ms";
        default->e.kind();};}
}
