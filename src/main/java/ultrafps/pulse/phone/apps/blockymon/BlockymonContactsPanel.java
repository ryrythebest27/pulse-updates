package ultrafps.pulse.phone.apps.blockymon;

import java.awt.*;
import java.awt.geom.*;
import java.util.List;
import fr.zeffut.mcphone.client.ui.*;
import fr.zeffut.mcphone.client.net.Online;
import ultrafps.pulse.phone.apps.*;

/** Preview-first casual contact battles. No global matchmaking or rating is implied. */
public final class BlockymonContactsPanel {
    private BlockymonContactsPanel(){}
    private static final Color TEAL=new Color(0x4da894);
    private static void button(Graphics2D g,Ctx c,String label,double x,double y,double w,double h,Runnable run){AppPaint.button(g,c,label,x,y,w,h,TEAL,Color.WHITE,run);}
    private static void preview(Graphics2D g,List<BlockymonCreature> team,double y,double time){for(int i=0;i<team.size();i++){var a=team.get(i);double x=54+i%3*86,yy=y+i/3*70;BlockymonArt.creature(g,a.species,a.alternate,x,yy+41,43,time,true);Ui.text(g,Ui.ellipsize(g,a.name(),Ui.font(600,8),79),x,yy+59,Ui.font(600,8),Ui.text(),Ui.Align.CENTER);}}
    public static void render(Graphics2D g,Ctx c,Scroller scroll){
        var root=PhoneGameStore.get().blockymon;var s=root.contacts;
        if(s.incoming!=null){var invite=s.incoming;var friend=PhonePeers.friend(invite.host);AppPaint.center(g,"Duel invitation",140,137,21,Ui.text());AppPaint.center(g,friend==null?"A contact":friend.name(),140,163,13,Ui.text2());AppPaint.center(g,"Their team · normalized level 50",140,190,10,TEAL);preview(g,invite.team,204,c.time);AppPaint.center(g,"Your current team",140,373,11,TEAL);preview(g,root.party(),384,c.time);button(g,c,"Decline",15,526,118,33,()->BlockymonContacts.answer(false));button(g,c,"Accept duel",147,526,118,33,()->BlockymonContacts.answer(true));return;}
        if(s.duel!=null){
            var duel=s.duel;var b=duel.battle();String other=s.other();var friend=PhonePeers.friend(other);String name=friend==null?"Your contact":friend.name();
            if(b.finished()){boolean won=s.host()?b.result.equals("win"):b.result.equals("loss");AppPaint.center(g,b.result.equals("tie")?"A hard-fought draw":won?"You won!":"Good game",140,160,26,Ui.text());preview(g,s.host()?duel.first:duel.second,195,c.time);AppPaint.center(g,name+" · "+b.turn+" turns",140,367,12,Ui.text2());AppPaint.center(g,"Casual record: "+root.friendWins+" W / "+root.friendLosses+" L / "+root.friendDraws+" D",140,402,11,TEAL);button(g,c,"Close finished match",18,495,244,35,BlockymonContacts::dismiss);return;}
            if(!s.previewReady){AppPaint.center(g,"Team preview",140,136,21,Ui.text());AppPaint.center(g,name+" · level 50 · casual",140,162,11,Ui.text2());preview(g,s.host()?duel.second:duel.first,180,c.time);AppPaint.center(g,"Your team",140,350,12,TEAL);preview(g,s.host()?duel.first:duel.second,365,c.time);button(g,c,"Ready to battle",18,524,244,34,BlockymonContacts::ready);return;}
            var own=s.host()?b.player():b.enemy();var foe=s.host()?b.enemy():b.player();var team=s.host()?b.allies:b.enemies;
            AppPaint.center(g,name+" · turn "+(b.turn+1),140,136,13,Ui.text());BlockymonArt.landscape(g,13,151,254,156,root.region,c.time);BlockymonArt.creature(g,foe.creature.species,foe.creature.alternate,204,228,65,c.time,true);BlockymonArt.creature(g,own.creature.species,own.creature.alternate,65,293,70,c.time,true);
            AppPaint.text(g,foe.creature.name(),25,173,12,new Color(0x294658));AppPaint.text(g,foe.creature.hp+" / "+foe.creature.maxHp()+" HP",25,192,9,new Color(0x294658));AppPaint.text(g,own.creature.name(),126,260,12,new Color(0x294658));AppPaint.text(g,own.creature.hp+" HP · "+own.creature.energy+" energy",126,280,9,new Color(0x294658));
            for(int i=0;i<team.size();i++){int index=i;var f=team.get(i);double x=30+i*44;Ui.circle(g,Ui.card2(),x,332,18);BlockymonArt.creature(g,f.creature.species,f.creature.alternate,x,345,29,c.time,f.creature.hp>0);if(!s.waiting()&&b.legal(new BlockymonBattle.Action("switch",i),s.host()))c.button(x-20,313,40,40,()->BlockymonContacts.choose("switch",index));}
            if(!s.waiting()&&own.creature.hp>0){for(int i=0;i<4;i++){int slot=i;var m=BlockymonCatalog.move(own.creature.moves.get(i));double x=13+i%2*133,y=367+i/2*53;Ui.fill(g,Ui.card(),x,y,121,46,11);AppPaint.text(g,m.name(),x+8,y+18,11,Ui.text());AppPaint.text(g,m.cost()+" energy · ≈"+BlockymonBattle.expectedDamage(own,foe,m)+" damage",x+8,y+35,8,TEAL);if(b.legal(new BlockymonBattle.Action("move",i),s.host()))c.button(x,y,121,46,()->BlockymonContacts.choose("move",slot));}button(g,c,"Rest",18,480,95,28,()->BlockymonContacts.choose("rest",0));}
            else AppPaint.center(g,s.awaiting?"Confirming both teams…":s.pending!=null?"Your move is locked. Waiting for your contact.":"Waiting for the turn acknowledgment…",140,402,10,Ui.text2());
            if(own.creature.hp==0&&!s.waiting())AppPaint.center(g,"Choose a healthy companion above.",140,403,11,TEAL);
            AppPaint.button(g,c,"End duel",160,480,104,28,Ui.card2(),Ui.text(),BlockymonContacts::leave);
            int first=Math.max(0,b.log.size()-2);for(int i=first;i<b.log.size();i++)Ui.text(g,Ui.ellipsize(g,b.log.get(i),Ui.font(400,9),247),17,536+(i-first)*17,Ui.font(400,9),Ui.text2());return;
        }
        AppPaint.center(g,"Play with a contact",140,139,21,Ui.text());AppPaint.center(g,"Level 50 · equal genes · casual results",140,165,10,Ui.text2());
        if(s.outgoing!=null){AppPaint.center(g,"Invitation sent",140,240,20,Ui.text());AppPaint.center(g,"Your friend has a minute to preview and accept.",140,273,10,Ui.text2());button(g,c,"Cancel invitation",24,328,232,34,BlockymonContacts::cancelInvite);}
        else if(!PhonePeers.available()){AppPaint.center(g,"Phone is offline",140,240,19,Ui.text());AppPaint.center(g,"Connect the phone and add a mutual contact.",140,274,11,Ui.text2());}
        else{Shape clip=g.getClip();var transform=g.getTransform();g.clipRect(12,186,256,322);g.translate(0,-scroll.offset());int row=0;for(var friend:Online.get().friends){if(!Online.get().isOnline(friend.number()))continue;double y=192+row++*57;Ui.fill(g,Ui.card(),13,y,254,48,12);Ui.text(g,Ui.ellipsize(g,friend.name(),Ui.font(600,14),180),25,y+29,Ui.font(600,14),Ui.text());AppPaint.text(g,"Invite",216,y+29,11,TEAL);c.button(13,y,254,48,()->BlockymonContacts.challenge(friend.number()));}g.setTransform(transform);g.setClip(clip);scroll.setMax(row*57,322);if(row==0)AppPaint.center(g,"No contacts online right now",140,244,16,Ui.text2());}
        Ui.text(g,Ui.ellipsize(g,BlockymonContacts.status,Ui.font(400,10),245),18,543,Ui.font(400,10),Ui.text2());
    }
}
