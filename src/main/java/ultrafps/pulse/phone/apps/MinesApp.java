package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.*;
import java.util.Random;
import fr.zeffut.mcphone.client.ui.*;

public final class MinesApp extends GameApp {
    private boolean flags,confirm;
    private long last;
    private final Random random=new Random();
    private final FriendBoardPanel contacts=new FriendBoardPanel(scroll);
    public MinesApp(){super("pulse_mines","Minesweeper");}
    @Override public void onOpen(){last=System.nanoTime();flags=false;confirm=false;}
    @Override public void tick(){
        long now=System.nanoTime();if(PhoneOS.peek()!=null&&PhoneOS.peek().current()==this){var s=PhoneGameStore.get().mines;if(s.started&&!s.finished&&last>0)s.elapsedMillis=Math.min(31536000000L,s.elapsedMillis+Math.clamp((now-last)/1000000,0,250));}last=now;
    }
    @Override public void onScroll(double dy){if(contacts.choosing)contacts.onScroll(dy);else super.onScroll(dy);}
    private void act(int cell,boolean flag){var peer=FriendBoardClient.session("mines");if(peer!=null){FriendBoardClient.action(flag?"flag":peer.mines().revealed[cell]?"chord":"reveal",cell);return;}int revealed=PhoneGameStore.get().mines.revealCount;boolean saved=Boolean.TRUE.equals(PhoneGameStore.transaction(v->{boolean before=v.mines.won;boolean changed=flag?v.mines.flag(cell):v.mines.revealed[cell]?v.mines.chord(cell):v.mines.reveal(cell);if(changed&&!before&&v.mines.won){v.minesWins++;v.minesBestMillis=v.minesBestMillis==0?v.mines.elapsedMillis:Math.min(v.minesBestMillis,v.mines.elapsedMillis);}return changed;}));if(saved){var s=PhoneGameStore.get().mines;double size=Math.min(27,246.0/Math.max(s.width,s.height)),left=(280-size*s.width)/2;String text=flag?(s.flagged[cell]?"Flag":"Clear"):s.exploded>=0?"Mine!":"+"+(s.revealCount-revealed);feedback.impact("cell"+cell,text,left+(cell%s.width+.5)*size,168+(cell/s.width+.5)*size,flag?AppPaint.PINK:s.exploded>=0?Ui.RED:AppPaint.GREEN);}}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Minesweeper",null,null);if(contacts.render(g,c,"mines"))return;var root=PhoneGameStore.get();var peer=FriendBoardClient.session("mines");var s=peer==null?root.mines:peer.mines();
        AppPaint.text(g,(s.mineCount-s.flags())+" mines",19,115,16,Ui.text());Ui.text(g,AppPaint.time(s.elapsedMillis,false),260,115,Ui.font(600,16),Ui.text(),Ui.Align.RIGHT);
        AppPaint.center(g,s.finished?(s.won?"All clear — nicely done!":"A mine! Try another path."):!s.started?(flags?"Flagging only · switch below to reveal.":"Safe opening clears its nearby starter flags."):"Flags protect tiles until you remove them.",140,147,10,s.won?AppPaint.GREEN:Ui.text2());
        double size=Math.min(27,246.0/Math.max(s.width,s.height)),left=(280-size*s.width)/2,top=168;
        Color[] numbers={Ui.text(),new Color(0x4775c4),new Color(0x33956c),new Color(0xd46671),new Color(0x8866b1),new Color(0xa56e38),new Color(0x3c9da5),Ui.text(),Ui.text2()};
        for(int row=0;row<s.height;row++)for(int col=0;col<s.width;col++){
            int index=row*s.width+col;double x=left+col*size,y=top+row*size;boolean mine=s.finished&&s.mines[index];
            Ui.fill(g,s.revealed[index]?Ui.card2():Ui.card(),x+1,y+1,size-2,size-2,4);
            if(!s.revealed[index])Ui.fill(g,Ui.alpha(Color.WHITE,.12),x+3,y+3,size-6,2,1);
            if(mine){Ui.circle(g,index==s.exploded?Ui.RED:Ui.text2(),x+size/2,y+size/2,6);}
            else if(s.flagged[index]){g.setStroke(new BasicStroke(1.8f));g.setColor(Ui.text2());g.draw(new Line2D.Double(x+size*.4,y+6,x+size*.4,y+size-5));Path2D flag=new Path2D.Double();flag.moveTo(x+size*.4,y+6);flag.lineTo(x+size-5,y+10);flag.lineTo(x+size*.4,y+14);flag.closePath();g.setColor(AppPaint.PINK);g.fill(flag);}
            else if(s.revealed[index]&&s.adjacent(index)>0)AppPaint.center(g,Integer.toString(s.adjacent(index)),x+size/2,y+size*.72,14,numbers[s.adjacent(index)]);
            c.button(x,y,size,size,()->act(index,flags));c.longPress(x,y,size,size,()->act(index,true));
        }
        feedback.impacts(g);pill(g,c,flags?"Flag mode · tap for Reveal":"Reveal mode · tap for Flags",18,435,244,35,flags?AppPaint.PINK:Ui.ACCENT,Color.WHITE,()->flags=!flags);
        if(peer!=null){pill(g,c,peer.finished()?"Return to local games":"Match options",18,496,244,39,Ui.card2(),Ui.text(),()->{if(peer.finished())FriendBoardClient.dismiss();else contacts.choosing=true;});AppPaint.center(g,FriendBoardClient.waiting()?"Waiting for your contact…":"Co-op · both players can reveal and flag",140,570,10,Ui.text2());return;}
        String level=s.mineCount<=10?"Calm · 10":s.mineCount<=16?"Tricky · 16":"Expert · 24";
        pill(g,c,level+" mines",18,484,244,31,Ui.card2(),Ui.text(),()->{if(Boolean.TRUE.equals(PhoneGameStore.transaction(v->{int count=v.mines.mineCount<=10?16:v.mines.mineCount<=16?24:10;v.mines=new MinesweeperState(9,9,count,random.nextLong());return true;}))){flags=false;confirm=false;}});
        pill(g,c,confirm?"Confirm new field":"New field",18,528,244,34,Ui.card2(),Ui.text(),()->{if(!confirm&&s.started&&!s.finished){confirm=true;return;}if(Boolean.TRUE.equals(PhoneGameStore.transaction(v->{v.mines=new MinesweeperState(9,9,v.mines.mineCount,random.nextLong());return true;})))flags=false;confirm=false;});
        AppPaint.center(g,"Hold to flag · tap a numbered cell to chord",140,581,9,Ui.text2());
    }
}
