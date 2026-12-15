package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.util.Random;
import fr.zeffut.mcphone.client.ui.*;

public final class TilesApp extends GameApp {
    private final Random random=new Random();
    private long moved;
    private boolean confirmNew;
    public TilesApp(){super("pulse_2048","2048");}
    private Tile2048State state(){return PhoneGameStore.get().tiles;}
    private void move(int direction){if(Boolean.TRUE.equals(PhoneGameStore.transaction(s->s.tiles.move(direction,random))))moved=System.nanoTime();}
    @Override public void onClose(){PhoneGameStore.save();}
    @Override public boolean animating(){return System.nanoTime()-moved<180_000_000;}
    @Override public boolean keyPressed(int key,int mods){int direction=switch(key){case 263,65->0;case 265,87->1;case 262,68->2;case 264,83->3;default->-1;};if(direction<0)return false;move(direction);return true;}
    @Override public boolean dragStart(double x,double y,boolean horizontal){return y>=170&&y<=435;}
    @Override public void dragEnd(double vx,double vy){if(Math.max(Math.abs(vx),Math.abs(vy))>40)move(Math.abs(vx)>Math.abs(vy)?vx<0?0:2:vy<0?1:3);}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"2048",null,null);Tile2048State s=state();
        AppPaint.card(g,12,98,124,54);AppPaint.card(g,144,98,124,54);
        AppPaint.text(g,"SCORE",24,115,9,Ui.text2());AppPaint.text(g,AppPaint.number(s.score),24,138,19,Ui.text());
        AppPaint.text(g,"PERSONAL BEST",156,115,9,Ui.text2());AppPaint.text(g,AppPaint.number(s.bestScore),156,138,19,Ui.text());
        Ui.fill(g,new Color(0x958b80),10,166,260,260,16);
        double pop=1+.045*Math.max(0,1-(System.nanoTime()-moved)/180_000_000.0);
        for(int y=0;y<4;y++)for(int x=0;x<4;x++){
            int value=s.board[y*4+x];double px=17+x*63,py=173+y*63;
            Color color=value==0?new Color(0xaba196):tile(value);
            Ui.fill(g,color,px,py,57,57,9);
            if(value>0){String text=value>=1_000_000?(value/1_000_000)+"M":Integer.toString(value);Font font=Ui.fit(g,text,700,27*(float)pop,14,49);Ui.text(g,text,px+28.5,py+36,font,value<=4?new Color(0x62574d):Color.WHITE,Ui.Align.CENTER);}
        }
        String hint=s.canMove()?"Swipe, use arrows, or tap a direction":"No moves left — try another board";
        AppPaint.center(g,hint,140,446,11,Ui.text2());
        String[] labels={"←","↑","→","↓"};for(int i=0;i<4;i++){int direction=i;pill(g,c,labels[i],14+i*65,461,57,35,Ui.card2(),Ui.text(),()->move(direction));}
        pill(g,c,s.undo==null?"Undo used":"Undo",14,510,118,34,Ui.card2(),s.undo==null?Ui.text2():Ui.text(),()->PhoneGameStore.transaction(v->v.tiles.undo()));
        pill(g,c,confirmNew?"Confirm new":"New board",148,510,118,34,confirmNew?Ui.ORANGE:Ui.ACCENT,Color.WHITE,()->{if(!confirmNew){confirmNew=true;return;}PhoneGameStore.transaction(v->{v.tiles.newGame(random);return true;});confirmNew=false;});
        AppPaint.center(g,"Reach 2048, then keep building.",140,565,10,Ui.text2());
    }
    private static Color tile(int value){int power=Integer.numberOfTrailingZeros(value);int[] colors={0,0xeee4da,0xede0c8,0xf2b179,0xf59563,0xf67c5f,0xe95c48,0xe8ba55,0xdca940,0xcb9632,0x75ae68,0x4c997d,0x3c879b,0x5e70b7};return new Color(colors[Math.min(colors.length-1,power)]);}
}
