package ultrafps.pulse.phone.apps;
import java.awt.*;import fr.zeffut.mcphone.client.ui.*;
public final class StopwatchApp extends App {
    public StopwatchApp(){super("pulse_stopwatch","Stopwatch");}
    private StopwatchState state(){return PhoneGameStore.get().stopwatch;}
    @Override public boolean animating(){return state().running;}
    @Override public void onClose(){PhoneGameStore.save();}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Stopwatch",null,null);StopwatchState s=state();long now=System.currentTimeMillis();
        AppPaint.center(g,"EVERY SECOND COUNTS",140,137,10,Ui.text2());String shown=AppPaint.time(s.elapsed(now),true);Font face=Ui.fit(g,shown,400,49,25,250);Ui.text(g,shown,140,214,face,Ui.text(),Ui.Align.CENTER);
        String left=s.running?"Lap":"Reset";Ui.circle(g,Ui.card2(),62,282,35);AppPaint.center(g,left,62,287,14,Ui.text());c.button(27,247,70,70,()->PhoneGameStore.transaction(v->{if(v.stopwatch.running)v.stopwatch.lap(System.currentTimeMillis());else v.stopwatch.reset();return true;}));
        boolean run=s.running;roundButton(g,c,run?"pause":"play",218,282,35,run?Ui.RED:AppPaint.GREEN,Color.WHITE,()->{if(s.running)s.pause(System.currentTimeMillis());else s.start(System.currentTimeMillis());PhoneGameStore.save();});AppPaint.center(g,run?"Pause":"Start",218,336,13,run?Ui.RED:AppPaint.GREEN);
        Shape clip=g.getClip();var transform=g.getTransform();g.clipRect(12,354,256,185);g.translate(0,-scroll.offset());long best=Long.MAX_VALUE,worst=-1;for(int i=0;i<s.laps.size();i++){long d=s.lapDuration(i);best=Math.min(best,d);worst=Math.max(worst,d);}for(int row=0;row<s.laps.size();row++){int i=s.laps.size()-1-row;double y=374+row*37;Color color=s.laps.size()>1&&s.lapDuration(i)==best?AppPaint.GREEN:s.laps.size()>1&&s.lapDuration(i)==worst?Ui.RED:Ui.text();AppPaint.text(g,"Lap "+(i+1),22,y,13,color);Ui.text(g,AppPaint.time(s.lapDuration(i),true),254,y,Ui.font(400,17),color,Ui.Align.RIGHT);AppPaint.line(g,20,y+13,240);}g.setTransform(transform);g.setClip(clip);scroll.setMax(s.laps.size()*37,185);
        AppPaint.center(g,s.laps.isEmpty()?"Runs until you pause it—even between worlds.":s.laps.size()+" laps saved",140,567,10,Ui.text2());
    }
}
