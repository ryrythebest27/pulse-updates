package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.AffineTransform;
import fr.zeffut.mcphone.client.ui.*;
import fr.zeffut.mcphone.client.net.Online;

/** One contact picker and explicit invitation acceptance shared by the board games. */
public final class FriendBoardPanel {
    public boolean choosing;
    private final Scroller scroll;
    public FriendBoardPanel(Scroller scroll){this.scroll=scroll;}
    public void onScroll(double dy){scroll.scrollBy(dy);}
    public boolean render(Graphics2D g,Ctx c,String game){
        var root=PhoneGameStore.get().friendBoards;var incoming=root.incoming;
        if(incoming!=null&&incoming.game.equals(game)){
            AppPaint.card(g,16,156,248,218);AppPaint.center(g,"Game challenge",140,194,20,Ui.text());
            var friend=PhonePeers.friend(incoming.host);AppPaint.center(g,friend==null?"A contact":friend.name(),140,228,15,Ui.text());
            AppPaint.center(g,game.equals("mines")?"Clear a minefield together":"A game of Connect Four",140,256,12,Ui.text2());
            AppPaint.button(g,c,"Decline",28,306,101,38,Ui.card2(),Ui.text(),()->FriendBoardClient.respond(false));
            AppPaint.button(g,c,"Accept",148,306,101,38,Ui.ACCENT,Color.WHITE,()->{FriendBoardClient.respond(true);choosing=false;});return true;
        }
        AppPaint.button(g,c,"Contacts",184,82,80,27,Ui.card2(),Ui.text2(),()->choosing=!choosing);
        if(!choosing)return false;
        AppPaint.center(g,"Play with a contact",140,145,20,Ui.text());
        if(root.session!=null&&!root.session.finished()){
            AppPaint.center(g,FriendBoardClient.waiting()?"Waiting for the connection…":"Your contact match is saved.",140,202,12,Ui.text2());
            AppPaint.button(g,c,"Return to board",24,252,232,39,Ui.ACCENT,Color.WHITE,()->{choosing=false;PhoneOS.get().open("pulse_"+root.session.game);});
            AppPaint.button(g,c,"End this match",24,310,232,39,Ui.card2(),Ui.text(),FriendBoardClient::end);
        }else if(root.outgoing!=null){
            AppPaint.center(g,"Challenge sent",140,211,18,Ui.text());AppPaint.center(g,"Your contact has 45 seconds to accept.",140,244,11,Ui.text2());
        }else if(!PhonePeers.available()){
            AppPaint.center(g,"The phone is offline",140,210,18,Ui.text());
            AppPaint.center(g,"Join a world and connect the phone first.",140,243,11,Ui.text2());
        }else{
            Shape clip=g.getClip();AffineTransform transform=g.getTransform();g.clipRect(12,173,256,319);g.translate(0,-scroll.offset());int row=0;
            for(var friend:Online.get().friends){if(!Online.get().isOnline(friend.number()))continue;double y=178+row++*57;AppPaint.card(g,16,y,248,49);Ui.text(g,Ui.ellipsize(g,friend.name(),Ui.font(600,14),151),29,y+30,Ui.font(600,14),Ui.text());Ui.text(g,"Invite",249,y+30,Ui.font(600,12),Ui.ACCENT,Ui.Align.RIGHT);c.button(16,y,248,49,()->{if(FriendBoardClient.challenge(friend.number(),game))choosing=true;});}
            g.setTransform(transform);g.setClip(clip);scroll.setMax(row*57,319);
            if(row==0){AppPaint.center(g,"No online contacts yet",140,217,17,Ui.text());AppPaint.center(g,"Add each other in the phone's Contacts.",140,249,11,Ui.text2());}
        }
        int y=523;for(String line:Ui.wrap(g,FriendBoardClient.status,Ui.font(400,11),240)){Ui.text(g,line,20,y,Ui.font(400,11),Ui.text2());y+=15;}
        return true;
    }
}
