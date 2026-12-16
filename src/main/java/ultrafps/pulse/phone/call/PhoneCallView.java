package ultrafps.pulse.phone.call;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import fr.zeffut.mcphone.client.net.*;
import fr.zeffut.mcphone.client.ui.*;
import ultrafps.pulse.phone.PhoneHook;

/** Original compact call view; all actions stay in a separate bottom tray. */
public final class PhoneCallView {
    private static final Color BG=new Color(0x101d27),TRAY=new Color(0x1d303d),CARD=new Color(0x293e4d),INK=new Color(0xe9f4f7),DIM=new Color(0xa9bcc9),GREEN=new Color(0x79d3a4);
    private static final CallSpeaker voice=new CallSpeaker();private static String callId="";private static int pinned=Integer.MIN_VALUE,contactPage;private static boolean picking;
    private PhoneCallView(){}
    public static boolean render(Graphics2D g,Ctx ctx){
        Calls c=Calls.get();var call=c.current();if(c.recording()||c.state()!=Calls.State.ACTIVE||call==null||!call.video)return false;
        if(!call.id.equals(callId)){callId=call.id;pinned=Integer.MIN_VALUE;contactPage=0;picking=false;voice.clear();}
        List<Calls.Member> others=call.others().stream().limit(5).toList();ArrayList<Integer> slots=new ArrayList<>();for(var member:others)slots.add(member.slot());slots.add(-1);if(!slots.contains(pinned))pinned=Integer.MIN_VALUE;
        HashMap<Integer,Float> levels=new HashMap<>();for(var member:others)levels.put(member.slot(),c.voice().level(member.slot()));levels.put(-1,c.voice().muted()?0:c.voice().level());int speaker=voice.update(levels,System.currentTimeMillis());
        g.setColor(BG);g.fillRect(0,0,Ui.W,Ui.H);for(var tile:CallLayout.tiles(slots,pinned)){
            boolean local=tile.slot()==-1;Calls.Member member=local?null:others.stream().filter(m->m.slot()==tile.slot()).findFirst().orElse(null);if(!local&&member==null)continue;
            String name=local?"You":Online.get().displayName(member.person().number()),uuid=local?null:member.person().uuid();BufferedImage frame=local?c.localFrame():c.remoteFrames().get(tile.slot());boolean camera=c.video()&&(local?c.cameraOn():c.cameraOn(tile.slot()));
            Ui.fill(g,CARD,tile.x(),tile.y(),tile.width(),tile.height(),9);double x=tile.x()+2,y=tile.y()+2,w=tile.width()-4,h=tile.imageHeight()-4;
            if(camera&&frame!=null){if(local||!PhoneOS.get().video(g,tile.slot(),x,y,w,h))Ui.drawCover(g,frame,x,y,w,h,6);}
            else{Ui.avatar(g,name,uuid,x+w/2,y+h/2,Math.min(31,Math.min(w,h)*.31));Ui.text(g,camera?"Connecting video…":local?"Camera off":member.state().equals("held")?"On hold":"Camera off",x+w/2,y+h-7,Ui.font(400,8),DIM,Ui.Align.CENTER);}
            Ui.text(g,Ui.ellipsize(g,name+(pinned==tile.slot()?" · pinned":""),Ui.font(600,10),tile.width()-12),tile.x()+6,tile.y()+tile.height()-5,Ui.font(600,10),INK);
            if(speaker==tile.slot()){g.setColor(GREEN);g.setStroke(new BasicStroke(2.5f));g.draw(new RoundRectangle2D.Double(tile.x()+1.5,tile.y()+1.5,tile.width()-3,tile.height()-3,14,14));}
            int slot=tile.slot();ctx.button(tile.x(),tile.y(),tile.width(),tile.height(),()->pinned=pinned==slot?Integer.MIN_VALUE:slot);
        }
        Ui.fill(g,TRAY,0,CallLayout.CONTROLS_Y,Ui.W,Ui.H-CallLayout.CONTROLS_Y,15);
        var waiting=c.waiting();if(waiting!=null){waiting(g,ctx,c,waiting);return true;}if(picking){picker(g,ctx,c,call);return true;}
        Ui.text(g,String.format(Locale.ROOT,"%d:%02d · %d people%s",c.seconds()/60,c.seconds()%60,slots.size(),c.reconnecting()?" · reconnecting":c.direct()?" · direct":""),14,443,Ui.font(500,10),DIM);
        control(g,ctx,c.voice().muted()?"micoff":"mic",c.voice().muted()?"Unmute":"Mute",30,478,c.voice().muted()?GREEN:CARD,()->c.voice().setMuted(!c.voice().muted()));
        control(g,ctx,"video",c.cameraOn()?"Camera":"Cam off",85,478,CARD,c::toggleCamera);control(g,ctx,"speaker",c.speaker()?"Speaker":"Quiet",140,478,CARD,c::toggleSpeaker);control(g,ctx,"plus","Add",195,478,CARD,()->{picking=true;contactPage=0;});control(g,ctx,"hangup","End",250,478,new Color(0xba5268),c::hangup);
        if(c.held()!=null){small(g,ctx,"Switch call",14,532,120,c::swap);small(g,ctx,"Merge",145,532,120,c::merge);}
        else{small(g,ctx,PhoneHook.instance.avatar.v?"Front camera":"Game view",14,532,150,()->{PhoneHook.instance.avatar.v=!PhoneHook.instance.avatar.v;ultrafps.pulse.Pulse.markDirty();});if(pinned!=Integer.MIN_VALUE)small(g,ctx,"Unpin",175,532,90,()->pinned=Integer.MIN_VALUE);else Ui.text(g,"Tap a tile to pin",220,550,Ui.font(400,9),DIM,Ui.Align.CENTER);}
        return true;
    }
    private static void control(Graphics2D g,Ctx ctx,String icon,String text,double x,double y,Color color,Runnable action){Ui.circle(g,color,x,y,20);Ui.glyph(g,icon,INK,x-10,y-10,20);Ui.text(g,text,x,y+35,Ui.font(500,9),INK,Ui.Align.CENTER);ctx.button(x-24,y-24,48,58,action);}
    private static void small(Graphics2D g,Ctx ctx,String text,double x,double y,double width,Runnable action){Ui.fill(g,CARD,x,y,width,30,8);Ui.text(g,text,x+width/2,y+19,Ui.font(600,10),INK,Ui.Align.CENTER);ctx.button(x,y,width,30,action);}
    private static void waiting(Graphics2D g,Ctx ctx,Calls c,Calls.Call waiting){Ui.text(g,Ui.ellipsize(g,"Incoming · "+waiting.title(),Ui.font(600,12),250),14,446,Ui.font(600,12),INK);small(g,ctx,"Decline",12,473,78,c::decline);small(g,ctx,"Hold + answer",97,473,88,c::answer);small(g,ctx,"End + answer",192,473,78,c::answerEnd);Ui.text(g,"Your current video stays visible.",14,542,Ui.font(400,10),DIM);}
    private static void picker(Graphics2D g,Ctx ctx,Calls c,Calls.Call call){var contacts=Online.get().contacts.stream().filter(contact->Online.get().isOnline(contact.number())&&call.members.stream().noneMatch(member->member.person().number().equals(contact.number()))).toList();int pages=Math.max(1,(contacts.size()+3)/4);contactPage=Math.clamp(contactPage,0,pages-1);Ui.text(g,"Add an online contact",13,443,Ui.font(600,11),INK);small(g,ctx,"Back",218,430,52,()->picking=false);for(int i=0;i<4;i++){int at=contactPage*4+i;if(at>=contacts.size())break;var contact=contacts.get(at);small(g,ctx,Ui.ellipsize(g,contact.name(),Ui.font(600,10),112),13+i%2*133,468+i/2*37,121,()->{c.add(contact.number());picking=false;});}if(contacts.isEmpty())Ui.text(g,"No other online contacts.",14,486,Ui.font(400,11),DIM);if(pages>1){small(g,ctx,"‹",13,549,40,()->contactPage=Math.max(0,contactPage-1));Ui.text(g,(contactPage+1)+" / "+pages,140,568,Ui.font(400,9),DIM,Ui.Align.CENTER);small(g,ctx,"›",227,549,40,()->contactPage=Math.min(pages-1,contactPage+1));}}
}
