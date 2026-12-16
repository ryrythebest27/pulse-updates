package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.LongSupplier;
import fr.zeffut.mcphone.client.ui.Ui;

/** Ephemeral presentation only: never delays a transaction, changes RNG or enters a save/replay. */
public final class GameFeedback {
    public static volatile boolean reducedMotion;
    private static final int CAP=24;
    private final LongSupplier clock;
    private record Impact(String key,String text,double x,double y,Color color,long at){}
    private record Press(double x,double y,double w,double h,Color color,long at){}
    private record Flight(int card,double x,double y,double tx,double ty,long at){}
    private final ArrayList<Impact> impacts=new ArrayList<>();
    private final ArrayList<Press> presses=new ArrayList<>();
    private final ArrayList<Flight> flights=new ArrayList<>();
    private String notice="";private Color noticeColor=AppPaint.GREEN;private long noticeAt;
    public record CardTable(String id,int top,int turn,int color,int direction,int self,List<Integer> hand,List<Integer> counts,List<String> names){public CardTable{hand=List.copyOf(hand);counts=List.copyOf(counts);names=List.copyOf(names);}}
    private CardTable table;
    public GameFeedback(){this(()->System.nanoTime()/1_000_000);}
    public GameFeedback(LongSupplier clock){this.clock=Objects.requireNonNull(clock);}
    public long now(){return clock.getAsLong();}
    private static <T>void cap(List<T> list){while(list.size()>CAP)list.removeFirst();}
    public synchronized void press(double x,double y,double w,double h,Color color){presses.add(new Press(x,y,w,h,color,now()));cap(presses);}
    public synchronized void impact(String key,String text,double x,double y,Color color){impacts.removeIf(hit->hit.key.equals(key));impacts.add(new Impact(key,text,x,y,color,now()));cap(impacts);}
    public synchronized void note(String text,Color color){notice=text==null?"":text;noticeColor=color;noticeAt=now();}
    public synchronized void fly(int card,double x,double y,double tx,double ty){flights.add(new Flight(card,x,y,tx,ty,now()));cap(flights);}
    public synchronized void clear(){impacts.clear();presses.clear();flights.clear();notice="";table=null;}
    /** Observe accepted public state, including remote/bot actions; pending requests never animate. */
    public synchronized void table(CardTable next,double deckY,double discardY,double handY,double seatsY){
        CardTable old=table;table=next;if(old==null||!old.id.equals(next.id)||old.equals(next))return;
        int actor=old.turn;String actorName=actor>=0&&actor<next.names.size()?next.names.get(actor):"Player";
        if(old.top!=next.top&&next.top>=0){
            double fromX=20,fromY=handY;if(actor==next.self){int index=old.hand.indexOf(next.top);fromX=Math.clamp(16+Math.max(0,index)*43,16,211);}else{int visible=actor<next.self?actor:actor-1;int others=Math.max(1,next.counts.size()-1);fromX=12+Math.max(0,visible)*256.0/Math.min(4,others);fromY=seatsY;}
            fly(next.top,fromX,fromY,170,discardY);int value=UnoGame.value(next.top);String kind=switch(value){case 10->"SKIP";case 11->"REVERSE";case 12->"DRAW TWO";case 13->"WILD";case 14->"WILD +4";default->Integer.toString(value);};
            note(actorName+" · "+kind+(value>=13?" → "+new String[]{"Red","Gold","Green","Blue"}[next.color]:""),AppPaint.BLUE);
        }
        int drawn=0;String recipient="";
        for(int i=0;i<Math.min(old.counts.size(),next.counts.size());i++){int gain=next.counts.get(i)-old.counts.get(i);if(gain<=0)continue;drawn+=gain;recipient=next.names.get(i);for(int n=0;n<Math.min(4,gain);n++){double tx=i==next.self?22+n*24:12+(i<next.self?i:i-1)*256.0/Math.max(1,Math.min(4,next.counts.size()-1));fly(-1,43+n*3,deckY,tx,i==next.self?handY:seatsY);}}
        if(drawn>0)note(recipient+" draws "+drawn+(old.top!=next.top?" · penalty":" card"+(drawn==1?"":"s")),AppPaint.ORANGE);
        else if(old.top==next.top&&old.turn!=next.turn)note(actorName+" passes · next turn",AppPaint.BLUE);
    }
    public synchronized boolean active(){prune();return !impacts.isEmpty()||!presses.isEmpty()||!flights.isEmpty()||!notice.isEmpty()&&now()-noticeAt<1500;}
    private void prune(){long t=now();impacts.removeIf(v->t-v.at>800||t<v.at);presses.removeIf(v->t-v.at>260||t<v.at);flights.removeIf(v->t-v.at>420||t<v.at);}
    public synchronized double recoil(String key){if(reducedMotion)return 0;double n=0;long t=now();for(var hit:impacts)if(hit.key.equals(key)){double p=(t-hit.at)/420.0;if(p>=0&&p<=1)n+=Math.sin(p*Math.PI*5)*5*(1-p);}return Math.clamp(n,-7,7);}
    public synchronized double flash(String key){double strength=0;long t=now();for(var hit:impacts)if(hit.key.equals(key)){double p=(t-hit.at)/500.0;if(p>=0&&p<=1)strength=Math.max(strength,1-p);}return strength;}
    public synchronized void button(Graphics2D g,double x,double y,double w,double h){
        button(g,x,y,w,h,w<36?7:h/2);
    }
    public synchronized void button(Graphics2D g,double x,double y,double w,double h,double corner){
        prune();long t=now();for(var p:presses)if(Math.abs(p.x-x)<.1&&Math.abs(p.y-y)<.1&&Math.abs(p.w-w)<.1&&Math.abs(p.h-h)<.1){double age=Math.clamp((t-p.at)/260.0,0,1);Ui.stroke(g,Ui.alpha(p.color,(1-age)*.8),x-1,y-1,w+2,h+2,corner,2);}
    }
    public synchronized void impacts(Graphics2D g){
        prune();long t=now();for(var hit:impacts){double age=Math.clamp((t-hit.at)/800.0,0,1),rise=reducedMotion?0:age*25,alpha=age<.65?1:(1-age)/.35;
            if(!reducedMotion&&age<.5){double radius=7+age*30;for(int i=0;i<8;i++){double angle=i*Math.PI/4;Ui.line(g,Ui.alpha(hit.color,(.5-age)*1.2),hit.x+Math.cos(angle)*radius,hit.y+Math.sin(angle)*radius,hit.x+Math.cos(angle)*(radius+4),hit.y+Math.sin(angle)*(radius+4),1.5f);}}
            Font font=Ui.font(700,17);Ui.text(g,hit.text,hit.x+1,hit.y-rise+1,font,Ui.alpha(new Color(0x172a32),alpha),Ui.Align.CENTER);Ui.text(g,hit.text,hit.x,hit.y-rise,font,Ui.alpha(hit.color,alpha),Ui.Align.CENTER);
        }
    }
    @FunctionalInterface public interface CardPainter{void draw(Graphics2D g,int card,double x,double y,double w,double h);}
    public synchronized void cards(Graphics2D g,CardPainter painter){
        prune();if(reducedMotion)return;long t=now();for(var card:flights){double p=Math.clamp((t-card.at)/420.0,0,1),ease=1-Math.pow(1-p,3);Graphics2D copy=(Graphics2D)g.create();double x=card.x+(card.tx-card.x)*ease,y=card.y+(card.ty-card.y)*ease-Math.sin(p*Math.PI)*27;
            copy.setComposite(AlphaComposite.SrcOver.derive((float)(p>.8?(1-p)*5:1)));copy.rotate(Math.sin(p*Math.PI)*.18,x+25,y+36);painter.draw(copy,card.card,x,y,50,72);copy.dispose();}
    }
    public synchronized void caption(Graphics2D g,double x,double y,double width){if(notice.isEmpty()||now()-noticeAt>=1500)return;String text=Ui.ellipsize(g,notice,Ui.font(600,10),width-16);Ui.fill(g,Ui.mix(Ui.card(),noticeColor,.13),x,y,width,25,9);Ui.text(g,text,x+width/2,y+17,Ui.font(600,10),Ui.text(),Ui.Align.CENTER);}
}
