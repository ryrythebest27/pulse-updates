package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.util.concurrent.*;
import fr.zeffut.mcphone.client.ui.*;

public final class ConnectFourApp extends GameApp {
    private static final ExecutorService BOT=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"pulse-connect-four");t.setDaemon(true);return t;});
    private CompletableFuture<Integer> thinking;
    private ConnectFourState searched;
    private boolean confirm;
    private long moved;
    private final FriendBoardPanel contacts=new FriendBoardPanel(scroll);
    public ConnectFourApp(){super("pulse_connect4","Connect Four");}
    private void clearBot(){if(thinking!=null)thinking.cancel(false);thinking=null;searched=null;}
    @Override public void onClose(){clearBot();super.onClose();}
    @Override public boolean animating(){return thinking!=null||System.nanoTime()-moved<300_000_000;}
    private void drop(int column){var peer=FriendBoardClient.session("connect4");if(peer!=null){if(FriendBoardClient.action("drop",column))moved=System.nanoTime();return;}var s=PhoneGameStore.get();if(thinking!=null||s.connectBot>0&&s.connectFour.turn==2)return;if(Boolean.TRUE.equals(PhoneGameStore.transaction(v->v.connectFour.drop(v.connectFour.turn,column))))moved=System.nanoTime();}
    @Override public void onScroll(double dy){if(contacts.choosing)contacts.onScroll(dy);else super.onScroll(dy);}
    @Override public void tick(){
        if(PhoneOS.peek()==null||PhoneOS.peek().current()!=this)return;
        if(FriendBoardClient.session("connect4")!=null){clearBot();return;}
        var s=PhoneGameStore.get();
        if(thinking!=null&&thinking.isDone()){
            int column=thinking.getNow(-1);boolean same=searched.moves.equals(s.connectFour.moves)&&s.connectFour.turn==2;clearBot();
            if(same&&column>=0&&Boolean.TRUE.equals(PhoneGameStore.transaction(v->v.connectFour.drop(2,column))))moved=System.nanoTime();
        }
        s=PhoneGameStore.get();if(!PhoneGameStore.blocked&&thinking==null&&s.connectBot>0&&s.connectFour.turn==2&&s.connectFour.winner==0){searched=s.connectFour.copy();ConnectFourState copy=searched;int depth=s.connectBot+2;thinking=CompletableFuture.supplyAsync(()->copy.botMove(depth),BOT);}
    }
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Connect Four",null,null);if(contacts.render(g,c,"connect4"))return;var s=PhoneGameStore.get();var peer=FriendBoardClient.session("connect4");var board=peer==null?s.connectFour:peer.connect();
        String title=board.winner==3?"A perfect draw":board.winner>0?(board.winner==1?"Coral":"Gold")+" wins!":thinking!=null?"Thinking…":(board.turn==1?"Coral":"Gold")+" to move";
        if(peer!=null&&(peer.ended()||FriendBoardClient.waiting()))title=peer.ended()?"Match ended":"Connecting…";
        AppPaint.center(g,title,140,120,19,Ui.text());
        AppPaint.center(g,"Connect four in any direction",140,143,11,Ui.text2());
        Ui.fill(g,new Color(0x4269b2),15,177,250,221,18);
        int lastColumn=board.moves.isEmpty()?-1:board.moves.getLast(),lastRow=-1;
        if(lastColumn>=0)for(int row=5;row>=0;row--)if(board.cells[row*7+lastColumn]!=0){lastRow=row;break;}
        for(int column=0;column<7;column++){
            int col=column;c.button(20+col*34,160,34,239,()->drop(col));
            for(int row=0;row<6;row++){
                int value=board.cells[row*7+col];double px=38+col*34,py=375-row*34;
                Ui.circle(g,new Color(0x2d4f8a),px,py+2,14);
                if(value>0){double t=Math.clamp((System.nanoTime()-moved)/300_000_000.0,0,1);double y=col==lastColumn&&row==lastRow?160+(py-160)*(1-Math.pow(1-t,3)):py;Ui.circle(g,new Color(value==1?0xef817c:0xf1ce6a),px,y,13);Ui.circle(g,new Color(255,255,255,44),px-3,y-4,7);}
            }
        }
        if(peer!=null){AppPaint.center(g,"Contact game · progress saved",140,439,12,Ui.text2());pill(g,c,peer.finished()?"Return to local games":"Match options",22,479,236,39,Ui.ACCENT,Color.WHITE,()->{if(peer.finished())FriendBoardClient.dismiss();else contacts.choosing=true;});return;}
        String mode=new String[]{"Pass the phone","Relaxed bot","Thoughtful bot","Strong bot"}[s.connectBot];
        AppPaint.center(g,mode,140,439,12,Ui.text2());
        pill(g,c,"Change opponent",22,459,236,34,Ui.card2(),Ui.text(),()->{clearBot();PhoneGameStore.transaction(v->{v.connectBot=(v.connectBot+1)%4;v.connectFour=new ConnectFourState();return true;});});
        pill(g,c,confirm?"Confirm new board":"New board",22,508,236,37,Ui.ACCENT,Color.WHITE,()->{if(!confirm&&board.winner==0&&!board.moves.isEmpty()){confirm=true;return;}clearBot();PhoneGameStore.transaction(v->{v.connectFour=new ConnectFourState();return true;});confirm=false;});
        AppPaint.center(g,"Tap any column to drop your counter.",140,568,10,Ui.text2());
    }
}
