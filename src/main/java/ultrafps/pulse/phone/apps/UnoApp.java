package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.*;
import java.util.Random;
import fr.zeffut.mcphone.client.ui.*;

/** Four-color card game with saved bot tables, draw-one rules and explicit wild-color choices. */
public final class UnoApp extends GameApp {
    private static final Color[] COLORS={new Color(0xd8596d),new Color(0xdbab3e),new Color(0x4fa278),new Color(0x5687d1)};
    private int wild=-1,seats=4;
    private boolean announce,confirm;
    private double handOffset,startOffset;
    private long botAt;
    private String message="Match the color or the symbol.";
    public UnoApp(){super("pulse_uno","UNO");}
    @Override public void onOpen(){feedback.clear();if(PhoneGameStore.get().uno==null)newGame();botAt=System.currentTimeMillis()+1100;}
    private void newGame(){String[] players=new String[seats];players[0]="You";for(int i=1;i<seats;i++)players[i]=new String[]{"Copper","Birch","Moss","Quartz","Cinder","Iris","Slate"}[i-1]+" bot";PhoneGameStore.transaction(s->{s.uno=new UnoGame(players,new Random().nextLong());return true;});handOffset=0;wild=-1;announce=confirm=false;botAt=System.currentTimeMillis()+1100;}
    @Override public void tick(){
        if(PhoneOS.peek()==null||PhoneOS.peek().current()!=this)return;
        var game=PhoneGameStore.get().uno;if(game==null||game.winner>=0||game.turn==0||System.currentTimeMillis()<botAt)return;
        PhoneGameStore.transaction(s->{var v=s.uno;if(v.unoVulnerable==0&&v.catchUno(v.players[v.turn],0))message="Caught without UNO! Two cards added.";v.bot();return true;});botAt=System.currentTimeMillis()+950;wild=-1;
    }
    private void play(int card,int color){if(Boolean.TRUE.equals(PhoneGameStore.transaction(s->s.uno.play("You",card,color,announce)))){announce=false;wild=-1;message="Match the color or the symbol.";botAt=System.currentTimeMillis()+1100;}}
    private void choose(int card){var v=PhoneGameStore.get().uno;if(!v.legal(0,card)){message="Choose a matching color or symbol.";return;}if(UnoGame.cardColor(card)<0)wild=card;else play(card,UnoGame.cardColor(card));}
    private static String value(int card){return switch(UnoGame.value(card)){case 10->"SKIP";case 11->"↔";case 12->"+2";case 13->"WILD";case 14->"+4";default->Integer.toString(UnoGame.value(card));};}
    private static void card(Graphics2D g,int card,double x,double y,double w,double h,boolean legal){
        if(card<0){Ui.fill(g,new Color(0x26374a),x,y,w,h,9);Ui.stroke(g,new Color(0x95b7cb),x+4,y+4,w-8,h-8,6,1);AppPaint.center(g,"DRAW",x+w/2,y+h*.57,10,Color.WHITE);return;}
        Color color=UnoGame.cardColor(card)<0?new Color(0x344153):COLORS[UnoGame.cardColor(card)];Ui.fill(g,Color.WHITE,x,y,w,h,9);Ui.fill(g,color,x+3,y+3,w-6,h-6,7);
        var old=g.getTransform();g.rotate(.18,x+w/2,y+h/2);g.setColor(new Color(255,255,255,35));g.fill(new Ellipse2D.Double(x+w*.15,y+h*.18,w*.7,h*.64));g.setTransform(old);
        Font f=Ui.fit(g,value(card),700,20,9,w-10);Ui.text(g,value(card),x+w/2,y+h*.58,f,Color.WHITE,Ui.Align.CENTER);if(!legal)Ui.fill(g,new Color(0,0,0,72),x,y,w,h,9);
    }
    @Override public void onScroll(double dy){var v=PhoneGameStore.get().uno;if(v!=null)handOffset=Math.clamp(handOffset-dy,0,Math.max(0,v.hands.get(0).size()*43-243));}
    @Override public boolean dragStart(double x,double y,boolean horizontal){if(y<382||y>490||!horizontal)return false;startOffset=handOffset;return true;}
    @Override public void drag(double dx,double dy){var v=PhoneGameStore.get().uno;if(v!=null)handOffset=Math.clamp(startOffset-dx,0,Math.max(0,v.hands.get(0).size()*43-243));}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"UNO","Party",()->PhoneOS.get().open("pulse_party"));var v=PhoneGameStore.get().uno;if(v==null){empty(g,"Game save is protected",PhoneGameStore.status,210);return;}
        feedback.table(new GameFeedback.CardTable("bot:"+v.seed,v.top(),v.turn,v.color,v.direction,0,v.hands.get(0),v.hands.stream().map(java.util.List::size).toList(),java.util.List.of(v.players)),202,202,403,95);
        int count=v.players.length-1;for(int i=1;i<v.players.length;i++){double x=12+(i-1)*256.0/count,w=256.0/count-3;Ui.fill(g,v.turn==i?Ui.alpha(COLORS[v.color],.2):Ui.card(),x,95,w,52,10);Ui.text(g,Ui.ellipsize(g,v.players[i].replace(" bot",""),Ui.font(600,10),w-8),x+w/2,114,Ui.font(600,10),Ui.text(),Ui.Align.CENTER);AppPaint.center(g,Integer.toString(v.hands.get(i).size()),x+w/2,135,14,Ui.text());}
        AppPaint.center(g,v.winner>=0?v.players[v.winner]+" wins!":v.turn==0?"Your turn":v.players[v.turn]+" is playing",140,176,17,Ui.text());
        Ui.fill(g,new Color(0x26374a),43,202,61,87,10);AppPaint.center(g,"DRAW",73,247,11,Color.WHITE);c.button(43,202,61,87,()->{PhoneGameStore.transaction(s->s.uno.draw("You"));wild=-1;botAt=System.currentTimeMillis()+1100;});
        card(g,v.top(),168,202,61,87,true);Ui.circle(g,COLORS[v.color],139,246,10);
        if(wild>=0){AppPaint.center(g,"Choose the next color",140,317,12,Ui.text());for(int i=0;i<4;i++){int color=i;double x=54+i*51;Ui.circle(g,COLORS[i],x,345,17);c.button(x-20,325,40,40,()->play(wild,color));}}
        else{AppPaint.center(g,message,140,323,10,Ui.text2());if(v.drawn&&v.turn==0)pill(g,c,"Keep drawn card & pass",41,340,198,30,Ui.card2(),Ui.text(),()->PhoneGameStore.transaction(s->s.uno.pass("You")));}
        AppPaint.text(g,"YOUR HAND · "+v.hands.get(0).size(),16,387,10,Ui.text2());
        Shape clip=g.getClip();AffineTransform transform=g.getTransform();g.clipRect(12,398,256,99);g.translate(-handOffset,0);var hand=v.hands.get(0);handOffset=Math.min(handOffset,Math.max(0,hand.size()*43-243));
        for(int i=0;i<hand.size();i++){int which=hand.get(i);double x=16+i*43;card(g,which,x,403,58,85,v.legal(0,which));c.button(x,403,i==hand.size()-1?58:43,85,()->choose(which));}
        g.setTransform(transform);g.setClip(clip);
        pill(g,c,announce?"UNO armed ✓":"UNO!",16,510,98,35,announce?COLORS[0]:Ui.card2(),announce?Color.WHITE:Ui.text(),()->{if(v.hands.get(0).size()==1)PhoneGameStore.transaction(s->s.uno.callUno("You"));else announce=!announce;});
        pill(g,c,"Players: "+seats,126,510,138,35,Ui.card2(),Ui.text(),()->seats=seats==8?2:seats+1);
        pill(g,c,confirm?"Confirm new game":"New bot table",16,556,248,30,Ui.card2(),Ui.text2(),()->{if(!confirm&&v.winner<0){confirm=true;return;}newGame();});
        feedback.cards(g,(copy,id,x,y,w,h)->card(copy,id,x,y,w,h,true));if(wild<0)feedback.caption(g,17,299,246);
    }
}
