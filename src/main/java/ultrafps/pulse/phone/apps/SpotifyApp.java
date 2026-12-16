package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.Arc2D;
import java.util.List;
import fr.zeffut.mcphone.client.net.Online;
import fr.zeffut.mcphone.client.ui.*;
import fr.zeffut.mcphone.client.ui.TextField;
import net.minecraft.client.Minecraft;
import ultrafps.pulse.phone.spotify.*;

/** Original invitation companion. Spotify's own app handles sign-in, Jam and playback. */
public final class SpotifyApp extends App {
    private static final Color GREEN=new Color(0x1DB954);
    private final TextField link=new TextField(false);
    private boolean inbox;
    public SpotifyApp(){super("pulse_spotify","Spotify");link.maxLength=SpotifyLinks.MAX;link.placeholder="Paste Spotify Jam link";link.onSubmit=s->saveLink();}
    @Override public void onOpen(){if(link.focused())PhoneOS.get().focus=null;link.set(SpotifyContacts.state().jamLink);inbox=!SpotifyContacts.state().incoming.isEmpty();scroll.reset();}
    @Override public void onClose(){if(link.focused())PhoneOS.get().focus=null;PhoneGameStore.save();}
    @Override public boolean animating(){return link.focused();}
    private void saveLink(){if(SpotifyContacts.useLink(link.text)){link.set(SpotifyContacts.state().jamLink);PhoneOS.get().focus=null;}}
    private void showInvites(boolean value){if(link.focused())PhoneOS.get().focus=null;inbox=value;scroll.reset();}
    private void button(Graphics2D g,Ctx c,String text,double x,double y,double w,double h,Runnable r){AppPaint.button(g,c,text,x,y,w,h,GREEN,Color.BLACK,r);}
    private void note(Graphics2D g,String text,double x,double y,double width,int size){for(String line:Ui.wrap(g,text,Ui.font(400,size),width)){Ui.text(g,line,x,y,Ui.font(400,size),Ui.text2());y+=size+4;}}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Spotify",null,null);
        Ui.fill(g,Ui.card2(),12,79,256,31,12);AppPaint.button(g,c,"Your Jam",15,82,123,25,inbox?Ui.card2():GREEN,inbox?Ui.text():Color.BLACK,()->showInvites(false));AppPaint.button(g,c,"Invites · "+SpotifyContacts.state().incoming.size(),142,82,123,25,inbox?GREEN:Ui.card2(),inbox?Color.BLACK:Ui.text(),()->showInvites(true));
        if(inbox)invitations(g,c);else home(g,c);
        Ui.fill(g,Ui.bg(),0,548,280,30,0);Ui.text(g,Ui.ellipsize(g,SpotifyContacts.status,Ui.font(400,9),246),17,565,Ui.font(400,9),Ui.text2());
    }
    private void home(Graphics2D g,Ctx c){
        Ui.fill(g,Ui.card(),12,121,256,137,16);Ui.circle(g,GREEN,42,152,17);g.setColor(Color.BLACK);g.setStroke(new BasicStroke(2.2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));for(int i=0;i<3;i++)g.draw(new Arc2D.Double(30+i,143+i*5,25-i*2,15-i,35,110,Arc2D.OPEN));
        AppPaint.text(g,"Listen together",69,148,18,Ui.text());AppPaint.text(g,"Real Spotify. Your own account.",69,169,10,Ui.text2());
        button(g,c,"Open Spotify to sign in",23,185,234,32,()->{if(!SpotifyLauncher.openPlayer())SpotifyContacts.status="Your browser could not open Spotify.";});
        Ui.text(g,"Opens the official site outside the phone.",24,240,Ui.font(400,10),Ui.text2());
        AppPaint.text(g,"1  Start a Jam in Spotify",17,281,13,Ui.text());note(g,"Track or playlist → Start a Jam → Invite → Copy link.",17,300,245,11);
        AppPaint.text(g,"2  Paste its invitation link",17,345,13,Ui.text());Ui.fill(g,Ui.card2(),13,357,254,32,8);link.draw(g,c,23,365,182,20,Ui.font(400,11),Ui.text());
        AppPaint.button(g,c,"Paste",210,361,51,24,Ui.card(),Ui.text(),()->{String value=Minecraft.getInstance().keyboardHandler.getClipboard();if(value!=null&&value.length()<=SpotifyLinks.MAX)link.set(value);else SpotifyContacts.status="Clipboard link is too long.";});
        button(g,c,"Use link",15,400,120,31,this::saveLink);AppPaint.button(g,c,"Clear",142,400,58,31,Ui.card2(),Ui.text(),()->{if(SpotifyContacts.clearLink())link.set("");});AppPaint.button(g,c,"Help",207,400,59,31,Ui.card2(),Ui.text(),SpotifyLauncher::openHelp);
        note(g,"Premium is needed to host and to listen remotely. Spotify confirms whether a link is a live Jam.",17,450,245,11);
        if(SpotifyLinks.valid(SpotifyContacts.state().jamLink))button(g,c,"Choose a contact",15,503,251,31,()->showInvites(true));
    }
    private void invitations(Graphics2D g,Ctx c){
        Shape clip=g.getClip();var transform=g.getTransform();g.clipRect(10,117,260,420);g.translate(0,-scroll.offset());double y=126;
        var s=SpotifyContacts.state();AppPaint.text(g,"Received invitations",17,y+14,16,Ui.text());y+=30;
        if(s.incoming.isEmpty()){note(g,"A contact can share their copied Spotify Jam link here. Nothing opens automatically.",17,y+10,242,11);y+=61;}
        for(var invite:List.copyOf(s.incoming)){
            var friend=PhonePeers.friend(invite.from);Ui.fill(g,Ui.card(),12,y,256,112,13);AppPaint.text(g,friend==null?"Unavailable contact":Ui.ellipsize(g,friend.name(),Ui.font(600,14),225),23,y+24,14,Ui.text());Ui.text(g,invite.status.equals("opened")?"Open requested · finish in Spotify":"Spotify invite · expires in "+Math.max(0,(invite.expires-System.currentTimeMillis()+59999)/60000)+" min",23,y+43,Ui.font(400,10),Ui.text2());
            boolean allowed=SpotifyContacts.allowed(invite.from);if(allowed){button(g,c,"Open Spotify",22,y+57,142,29,()->SpotifyContacts.open(invite.id));AppPaint.button(g,c,"Copy",171,y+57,45,29,Ui.card2(),Ui.text(),()->{String url=SpotifyContacts.copyable(invite.id);if(!url.isEmpty()){Minecraft.getInstance().keyboardHandler.setClipboard(url);SpotifyContacts.status="Spotify invitation copied.";}});}
            AppPaint.button(g,c,"×",226,y+57,30,29,Ui.card2(),Ui.text(),()->SpotifyContacts.dismiss(invite.id));y+=122;
        }
        AppPaint.text(g,"Invite a contact",17,y+19,16,Ui.text());y+=35;
        if(!SpotifyLinks.valid(s.jamLink)){note(g,"Save your copied Jam link on Your Jam first.",17,y+10,240,11);y+=40;}
        else if(!PhonePeers.available()){note(g,"Connect the phone and add a mutual contact to share your link.",17,y+10,240,11);y+=50;}
        else{int count=0;for(var friend:Online.get().friends){if(!Online.get().isOnline(friend.number())||!SpotifyContacts.allowed(friend.number()))continue;if(count++>=128)break;Ui.fill(g,Ui.card(),12,y,256,47,11);Ui.text(g,Ui.ellipsize(g,friend.name(),Ui.font(600,13),159),23,y+28,Ui.font(600,13),Ui.text());button(g,c,"Invite",192,y+10,62,27,()->SpotifyContacts.invite(friend.number()));y+=55;}if(count==0){note(g,"No mutual contacts online right now.",17,y+10,240,11);y+=35;}}
        if(!s.outgoing.isEmpty()){AppPaint.text(g,"Sent links",17,y+21,16,Ui.text());y+=36;for(var invite:List.copyOf(s.outgoing)){Ui.fill(g,Ui.card2(),12,y,256,75,11);String name=Online.get().displayName(invite.to);AppPaint.text(g,Ui.ellipsize(g,name,Ui.font(600,12),225),23,y+21,12,Ui.text());String status=switch(invite.status){case "received"->"Delivered · not a Spotify join confirmation";case "opened"->"Open requested · not a join confirmation";case "dismissed"->"Dismissed by your contact";default->invite.attempts>=6?"Not delivered yet":"Waiting for delivery";};Ui.text(g,status,23,y+39,Ui.font(400,9),Ui.text2());if(invite.status.equals("pending"))AppPaint.button(g,c,"Retry",23,y+46,72,23,Ui.card(),Ui.text(),()->SpotifyContacts.retry(invite.id));AppPaint.button(g,c,"Clear",180,y+46,74,23,Ui.card(),Ui.text(),()->SpotifyContacts.clearOutgoing(invite.id));y+=83;}}
        g.setTransform(transform);g.setClip(clip);scroll.setMax(y-117+14,420);
    }
    @Override public boolean charTyped(char value){return link.focused()&&link.charTyped(value);}
    @Override public boolean keyPressed(int key,int mods){if(!link.focused())return false;if(key==256){PhoneOS.get().focus=null;return true;}if((mods&2)!=0&&key==65){link.set("");return true;}return link.keyPressed(key,mods);}
}
