package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import fr.zeffut.mcphone.client.net.Online;
import fr.zeffut.mcphone.client.net.PhoneNet;
import fr.zeffut.mcphone.client.ui.*;
import net.minecraft.client.Minecraft;
import ultrafps.pulse.social.*;

/** Server-room conversations are relay snapshots, never simulated local messages. */
public final class PulseChatApp extends GameApp {
    private static final int LIMIT=240;
    private static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault());
    private String page="chat",draft="",notice="";
    private UUID selected;
    private final LinkedHashMap<UUID,String> names=new LinkedHashMap<>();
    private boolean privacy,keyboard,shift,symbols,focused,selectAll,dragging;
    private char pendingHigh;
    private final LinkedHashMap<String,List<String>> wrappedMessages=new LinkedHashMap<>();
    private double chatBack,listOffset,dragOrigin,contentHeight,viewHeight=300,lastChatHeight;
    private int lastCount,newMessages;
    private long noticeAt;
    public PulseChatApp(){super("pulse_chat","Pulse Chat");}
    @Override public void onOpen(){privacy=false;selected=null;keyboard=false;focused=false;notice="";}
    @Override public boolean back(){if(selected!=null){selected=null;return true;}if(privacy){privacy=false;return true;}if(keyboard){keyboard=false;return true;}return super.back();}
    private void say(String text){notice=text;noticeAt=System.currentTimeMillis();}
    private void sharing(boolean enabled){
        if(!Boolean.TRUE.equals(PhoneGameStore.transaction(s->{s.networkEnabled=enabled;return true;}))){say("Sharing preference could not be saved. Try again.");return;}
        PulseSocial.setEnabled(enabled);say(PulseSocial.status());
    }
    private void block(UUID id){
        if(id.equals(own()))return;boolean blocked=!PulseSocial.isBlocked(id);
        if(blocked&&PhoneGameStore.get().socialBlocked.size()>=128&&!PhoneGameStore.get().socialBlocked.contains(id.toString())){say("You can save up to 128 local blocks. Unblock someone first.");return;}
        if(!Boolean.TRUE.equals(PhoneGameStore.transaction(s->{if(blocked)s.socialBlocked.add(id.toString());else s.socialBlocked.remove(id.toString());return true;}))){say("Your block preference could not be saved. Try again.");return;}
        PulseSocial.setBlocked(id,blocked);say(blocked?"Their chat is hidden on this device.":"Their chat is visible again.");
    }
    private UUID own(){UUID id=PulseSocial.localId();return id!=null?id:Minecraft.getInstance().getUser().getProfileId();}
    private void remember(UUID id,String name){if(id==null||name==null)return;names.put(id,name);while(names.size()>500)names.remove(names.keySet().iterator().next());}
    private String name(UUID id){return names.getOrDefault(id,id.toString().substring(0,8));}
    private void page(String value){page=value;selected=null;listOffset=0;focused=false;keyboard=false;}
    private void send(){
        if(draft.isBlank()){say("Write a message first.");return;}
        if(!PulseSocial.ready()){say(PulseSocial.status());return;}
        if(PulseSocial.sendChat(draft)){draft="";selectAll=false;chatBack=0;newMessages=0;say("Message queued. Waiting for the relay.");}
        else say(PulseSocial.status());
    }
    private void input(String text){
        if(selectAll){draft="";selectAll=false;}
        StringBuilder clean=new StringBuilder();for(int i=0;i<text.length();){int cp=text.codePointAt(i);i+=Character.charCount(cp);if(cp=='\n'||cp=='\r'||cp=='\t')clean.append(' ');else if(!Character.isISOControl(cp)&&Character.getType(cp)!=Character.FORMAT&&cp!='\u00a7'&&(cp<0xd800||cp>0xdfff))clean.appendCodePoint(cp);}
        String add=clean.toString();int room=LIMIT-draft.length();if(add.length()>room)add=add.substring(0,room);
        if(!add.isEmpty()&&Character.isHighSurrogate(add.charAt(add.length()-1)))add=add.substring(0,add.length()-1);
        draft+=add;focused=true;
    }
    private void erase(){if(selectAll){draft="";selectAll=false;}else if(!draft.isEmpty())draft=draft.substring(0,draft.offsetByCodePoints(draft.length(),-1));}
    @Override public boolean charTyped(char value){if(privacy||selected!=null||!page.equals("chat")||Character.isISOControl(value))return false;if(Character.isHighSurrogate(value)){pendingHigh=value;return true;}if(Character.isLowSurrogate(value)){if(pendingHigh!=0)input(new String(new char[]{pendingHigh,value}));pendingHigh=0;return true;}pendingHigh=0;input(String.valueOf(value));return true;}
    @Override public boolean keyPressed(int key,int mods){
        if(privacy||selected!=null||!page.equals("chat"))return false;
        if(key==256&&keyboard){keyboard=false;return true;}
        if(key==257||key==335){send();return true;}
        if(key==259){erase();return true;}
        if((mods&2)!=0&&key==65){selectAll=true;focused=true;return true;}
        if((mods&2)!=0&&key==86){input(Minecraft.getInstance().keyboardHandler.getClipboard());return true;}
        return false;
    }
    @Override public void onScroll(double amount){if(privacy||selected!=null)return;if(page.equals("chat"))chatBack=Math.clamp(chatBack+amount*30,0,Math.max(0,contentHeight-viewHeight));else listOffset=Math.clamp(listOffset-amount*34,0,Math.max(0,contentHeight-viewHeight));}
    @Override public boolean dragStart(double x,double y,boolean horizontal){if(privacy||selected!=null||y<153||y>(keyboard&&page.equals("chat")?340:page.equals("chat")?483:546))return false;dragging=true;dragOrigin=page.equals("chat")?chatBack:listOffset;return true;}
    @Override public void drag(double dx,double dy){if(!dragging)return;if(page.equals("chat"))chatBack=Math.clamp(dragOrigin+dy,0,Math.max(0,contentHeight-viewHeight));else listOffset=Math.clamp(dragOrigin-dy,0,Math.max(0,contentHeight-viewHeight));}
    @Override public void dragEnd(double vx,double vy){dragging=false;}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);for(var p:PulseSocial.people())remember(p.uuid(),p.name());for(var m:PulseSocial.chat())remember(m.uuid(),m.name());
        if(selected!=null){profile(g,c);return;}
        header(g,c,"Pulse chat",null,null);pill(g,c,privacy?"Done":"Privacy",220,43,54,26,Ui.card2(),Ui.text2(),()->privacy=!privacy);
        if(privacy){privacy(g,c);return;}
        int online=PulseSocial.ready()?PulseSocial.people().size():0;
        tab(g,c,"Chat","chat",12,76);tab(g,c,"Players · "+online,"people",94,96);tab(g,c,"Blocked","blocked",196,72);
        status(g,PulseSocial.status(),PulseSocial.ready(),120);
        if(page.equals("chat")){messages(g,c);composer(g,c);}else people(g,c);
        if(!notice.isEmpty()&&System.currentTimeMillis()-noticeAt<7000){
            Ui.fill(g,Ui.card2(),12,keyboard&&page.equals("chat")?548:550,256,24,8);
            Ui.text(g,Ui.ellipsize(g,notice,Ui.font(500,9),240),140,keyboard&&page.equals("chat")?564:566,Ui.font(500,9),Ui.text(),Ui.Align.CENTER);
        }
    }
    private void tab(Graphics2D g,Ctx c,String label,String value,double x,double w){pill(g,c,label,x,82,w,29,page.equals(value)?AppPaint.GREEN:Ui.card2(),page.equals(value)?Color.WHITE:Ui.text2(),()->page(value));}
    private static void status(Graphics2D g,String text,boolean ready,double y){Ui.circle(g,ready?AppPaint.GREEN:AppPaint.ORANGE,19,y+8,3);var lines=Ui.wrap(g,text==null?"Status unavailable":text,Ui.font(500,9),237);for(int i=0;i<Math.min(2,lines.size());i++)Ui.text(g,lines.get(i),29,y+12+i*12,Ui.font(500,9),Ui.text2());}
    private void emptyState(Graphics2D g,Ctx c,double y){
        Ui.fill(g,Ui.alpha(AppPaint.GREEN,.12),110,y,60,58,18);Ui.text(g,"P",140,y+40,Ui.font(700,32),AppPaint.GREEN,Ui.Align.CENTER);
        AppPaint.center(g,PulseSocial.enabled()?"Waiting for Pulse":"Meet your server",140,y+87,18,Ui.text());
        String copy=PulseSocial.enabled()?"Live messages appear when the relay connects to this server room.":"Chat with other Pulse players on your current Minecraft server.";
        var lines=Ui.wrap(g,copy,Ui.font(400,12),222);for(int i=0;i<lines.size();i++)Ui.text(g,lines.get(i),140,y+112+i*17,Ui.font(400,12),Ui.text2(),Ui.Align.CENTER);
        if(!PulseSocial.enabled())pill(g,c,"Review sharing & enable",32,y+165,216,34,AppPaint.GREEN,Color.WHITE,()->privacy=true);
    }
    private void messages(Graphics2D g,Ctx c){
        double top=155,bottom=keyboard?340:483;viewHeight=bottom-top;
        List<RelayChat> messages=PulseSocial.ready()?PulseSocial.chat().stream().filter(m->!PulseSocial.isBlocked(m.uuid())).sorted(Comparator.comparingLong(RelayChat::at).thenComparing(RelayChat::id)).toList():List.of();
        if(messages.isEmpty()){contentHeight=0;lastChatHeight=0;chatBack=0;lastCount=0;if(!PulseSocial.ready()){if(keyboard){AppPaint.center(g,"Waiting for live chat",140,234,17,Ui.text());AppPaint.center(g,"Your unsent draft stays here.",140,260,11,Ui.text2());}else emptyState(g,c,214);}else{AppPaint.center(g,"A fresh conversation",140,keyboard?224:260,19,Ui.text());AppPaint.center(g,"Say hello to the Pulse players here.",140,keyboard?248:284,11,Ui.text2());}return;}
        var wrapped=new ArrayList<List<String>>();double total=8;
        for(var message:messages){String key=message.id()+"\n"+message.text();var lines=wrappedMessages.computeIfAbsent(key,k->wrapMessage(g,message.text()));while(wrappedMessages.size()>240)wrappedMessages.remove(wrappedMessages.keySet().iterator().next());wrapped.add(lines);total+=39+Math.max(1,lines.size())*15+9;}
        if(chatBack>0&&lastChatHeight>0&&total>lastChatHeight){chatBack+=total-lastChatHeight;newMessages+=Math.max(0,messages.size()-lastCount);}
        contentHeight=total;lastChatHeight=total;lastCount=messages.size();chatBack=Math.clamp(chatBack,0,Math.max(0,total-viewHeight));
        double y=bottom-total+chatBack;Shape clip=g.getClip();g.clipRect(8,(int)top,264,(int)viewHeight);
        for(int i=0;i<messages.size();i++){
            var m=messages.get(i);var lines=wrapped.get(i);double h=39+Math.max(1,lines.size())*15;boolean mine=m.uuid().equals(own());double x=mine?34:12;
            if(y+h>=top&&y<bottom){Ui.fill(g,mine?Ui.mix(Ui.card(),AppPaint.GREEN,.16):Ui.card(),x,y,234,h,13);
                Ui.text(g,Ui.ellipsize(g,mine?"You":m.name(),Ui.font(700,11),145),x+12,y+18,Ui.font(700,11),mine?AppPaint.GREEN:Ui.text());
                String time;try{time=CLOCK.format(Instant.ofEpochMilli(m.at()));}catch(RuntimeException invalid){time="";}
                Ui.text(g,time,x+222,y+18,Ui.font(400,9),Ui.text2(),Ui.Align.RIGHT);
                for(int row=0;row<lines.size();row++)Ui.text(g,lines.get(row),x+12,y+39+row*15,Ui.font(400,12),Ui.text());
                if(!mine&&y+3>=top&&y+24<=bottom)c.button(x+5,y+3,177,23,()->{selected=m.uuid();keyboard=false;});
            }y+=h+9;
        }g.setClip(clip);scrollbar(g,top,viewHeight,total,Math.max(0,total-viewHeight-chatBack));
        if(chatBack>30)pill(g,c,newMessages>0?newMessages+" new · Latest":"Jump to latest",153,bottom-29,113,26,AppPaint.GREEN,Color.WHITE,()->{chatBack=0;newMessages=0;});
    }
    private void composer(Graphics2D g,Ctx c){
        double y=keyboard?352:494;Ui.fill(g,Ui.card(),12,y,207,39,12);Ui.stroke(g,focused?AppPaint.GREEN:Ui.separator(),12,y,207,39,12,1);
        String shown=draft.isEmpty()?"Say something…":draft;Font font=Ui.font(400,12);if(!draft.isEmpty()&&Ui.width(g,shown,font)>185){int[] points=shown.codePoints().toArray();int start=0;while(start<points.length&&Ui.width(g,"…"+new String(points,start,points.length-start),font)>185)start++;shown="…"+new String(points,start,points.length-start);}Ui.text(g,shown,23,y+25,font,draft.isEmpty()?Ui.text2():Ui.text());
        if(selectAll&&!draft.isEmpty())Ui.stroke(g,AppPaint.BLUE,19,y+7,192,25,5,1);
        c.button(12,y,207,39,()->{focused=true;keyboard=true;});pill(g,c,"Send",225,y,43,39,PulseSocial.ready()&&!draft.isBlank()?AppPaint.GREEN:Ui.card2(),PulseSocial.ready()&&!draft.isBlank()?Color.WHITE:Ui.text2(),this::send);
        if(keyboard){Ui.text(g,draft.length()+" / "+LIMIT,266,405,Ui.font(400,9),Ui.text2(),Ui.Align.RIGHT);keys(g,c);}
        else{pill(g,c,"ABC",12,543,48,28,Ui.card2(),Ui.text2(),()->{keyboard=true;focused=true;});Ui.text(g,"Enter sends · filtered chat",268,562,Ui.font(400,9),Ui.text2(),Ui.Align.RIGHT);}
    }
    private void keys(Graphics2D g,Ctx c){
        String[] rows=symbols?new String[]{"1234567890","-/:;()$&@",".,?!'\"+="}:new String[]{"QWERTYUIOP","ASDFGHJKL","ZXCVBNM"};
        for(int row=0;row<rows.length;row++){String letters=rows[row];double x=(280-(letters.length()*25-2))/2.0,y=413+row*33;
            for(int i=0;i<letters.length();i++){String value=String.valueOf(letters.charAt(i));pill(g,c,shift?value:value.toLowerCase(Locale.ROOT),x+i*25,y,23,28,Ui.card2(),Ui.text(),()->input(shift?value:value.toLowerCase(Locale.ROOT)));}}
        pill(g,c,symbols?"ABC":"123",12,516,40,28,Ui.card2(),Ui.text2(),()->symbols=!symbols);
        pill(g,c,shift?"SHIFT":"Shift",57,516,42,28,shift?AppPaint.GREEN:Ui.card2(),shift?Color.WHITE:Ui.text2(),()->shift=!shift);
        pill(g,c,"Space",104,516,76,28,Ui.card2(),Ui.text(),()->input(" "));pill(g,c,"Del",185,516,38,28,Ui.card2(),Ui.text2(),this::erase);pill(g,c,"Hide",228,516,40,28,Ui.card2(),Ui.text2(),()->keyboard=false);
    }
    private static List<String> wrapMessage(Graphics2D g,String text){
        Font font=Ui.font(400,12);var out=new ArrayList<String>();for(String line:Ui.wrap(g,text,font,207)){
            String remaining=line;while(!remaining.isEmpty()&&Ui.width(g,remaining,font)>207){int[] points=remaining.codePoints().toArray();int low=1,high=points.length;while(low<high){int mid=(low+high+1)/2;String part=new String(points,0,mid);if(Ui.width(g,part,font)<=207)low=mid;else high=mid-1;}out.add(new String(points,0,low));remaining=new String(points,low,points.length-low);}out.add(remaining);
        }return List.copyOf(out);
    }
    private void people(Graphics2D g,Ctx c){
        boolean blockedPage=page.equals("blocked");List<UUID> ids;
        if(blockedPage)ids=PulseSocial.blocked().stream().sorted(Comparator.comparing(this::name)).toList();
        else ids=PulseSocial.ready()?PulseSocial.people().stream().filter(p->!PulseSocial.isBlocked(p.uuid())).sorted(Comparator.comparing(RelayPerson::name,String.CASE_INSENSITIVE_ORDER)).map(RelayPerson::uuid).toList():List.of();
        double top=155,bottom=546;viewHeight=bottom-top;contentHeight=ids.size()*65+5;listOffset=Math.clamp(listOffset,0,Math.max(0,contentHeight-viewHeight));
        if(ids.isEmpty()){if(!blockedPage&&!PulseSocial.ready())emptyState(g,c,214);else{AppPaint.center(g,blockedPage?"No blocked players":"Nobody else here yet",140,275,18,Ui.text());AppPaint.center(g,blockedPage?"You control whose messages you see.":"Pulse players in this server appear here.",140,299,11,Ui.text2());}return;}
        Shape clip=g.getClip();g.clipRect(8,(int)top,264,(int)viewHeight);
        for(int i=0;i<ids.size();i++){UUID id=ids.get(i);double y=top+5+i*65-listOffset;if(y+58<top||y>bottom)continue;
            Ui.fill(g,Ui.card(),12,y,256,58,13);avatar(g,name(id),id,23,y+12,34);Ui.text(g,Ui.ellipsize(g,name(id),Ui.font(700,13),167),66,y+25,Ui.font(700,13),Ui.text());
            String hint=blockedPage?"Hidden locally · tap to unblock":id.equals(own())?"You":friend(id)?"Phone friend":"Tap to connect";Ui.text(g,hint,66,y+43,Ui.font(400,10),blockedPage?AppPaint.ORANGE:Ui.text2());
            if(y>=top&&y+58<=bottom)c.button(12,y,256,58,()->selected=id);
        }g.setClip(clip);scrollbar(g,top,viewHeight,contentHeight,listOffset);
    }
    static void avatar(Graphics2D g,String name,UUID id,double x,double y,double size){
        Color tint=Ui.colorFor(id.toString());Ui.fill(g,Ui.mix(Ui.card(),tint,.28),x,y,size,size,9);Ui.fill(g,tint,x+size*.23,y+size*.16,size*.54,size*.25,3);Ui.fill(g,Ui.mix(tint,Color.WHITE,.28),x+size*.17,y+size*.42,size*.66,size*.39,3);
        String initial=name==null||name.isEmpty()?"?":name.substring(0,1).toUpperCase(Locale.ROOT);Ui.text(g,initial,x+size/2,y+size*.73,Ui.font(700,(float)(size*.35)),Ui.dark()?Color.WHITE:new Color(0x243c40),Ui.Align.CENTER);
    }
    private static void scrollbar(Graphics2D g,double top,double height,double total,double offset){if(total<=height)return;double thumb=Math.max(18,height*height/total);Ui.fill(g,Ui.separator(),273,top+offset/(total-height)*(height-thumb),3,thumb,2);}
    private boolean friend(UUID id){return Online.get().friends.stream().anyMatch(p->same(id,p.uuid()));}
    private static boolean same(UUID id,String text){try{return id.equals(UUID.fromString(text));}catch(RuntimeException invalid){return false;}}
    private void addFriend(UUID id){
        if(id.equals(own()))return;if(!PhoneNet.online()){say("Connect the phone relay to add a phone friend.");return;}
        var online=Online.get();String uuid=id.toString();if(friend(id)){say("Already in your phone friends.");return;}if(online.outgoingTo(uuid)){say("A friend request is already pending.");return;}
        if(online.isBlocked(uuid)){say("Unblock this person in phone Contacts first.");return;}
        Online.Person known=online.people.values().stream().filter(p->same(id,p.uuid())).findFirst().orElse(new Online.Person(uuid,name(id),"",true));
        boolean accepting=online.incomingFrom(uuid)!=null;Online.requestFriend(known);say(accepting?"Friend acceptance queued.":"Friend request queued.");
    }
    private void profile(Graphics2D g,Ctx c){
        UUID id=selected;header(g,c,"Player","Back",()->selected=null);avatar(g,name(id),id,105,105,70);AppPaint.center(g,name(id),140,206,23,Ui.text());
        boolean self=id.equals(own()),blocked=PulseSocial.isBlocked(id);AppPaint.center(g,self?"This is you":friend(id)?"Your phone friend":"Pulse player",140,232,12,Ui.text2());
        String compact=id.toString();Ui.text(g,compact.substring(0,18),140,259,Ui.font(400,9),Ui.text2(),Ui.Align.CENTER);Ui.text(g,compact.substring(18),140,273,Ui.font(400,9),Ui.text2(),Ui.Align.CENTER);
        if(!self){var online=Online.get();String label=friend(id)?"Already friends":online.incomingFrom(compact)!=null?"Accept friend request":online.outgoingTo(compact)?"Request pending":"Add phone friend";
            if(!PhoneNet.online())AppPaint.center(g,"Phone relay offline",140,294,9,Ui.text2());
            pill(g,c,label,24,307,232,39,friend(id)||!PhoneNet.online()?Ui.card2():AppPaint.GREEN,friend(id)||!PhoneNet.online()?Ui.text2():Color.WHITE,()->addFriend(id));
            pill(g,c,blocked?"Unblock locally":"Block locally",24,363,232,39,blocked?Ui.card2():Ui.alpha(AppPaint.ORANGE,.18),blocked?Ui.text():AppPaint.ORANGE,()->block(id));
            var lines=Ui.wrap(g,"Saved local blocks hide this player's chat on this device. They do not report or remove the player from the server.",Ui.font(400,11),226);for(int i=0;i<lines.size();i++)Ui.text(g,lines.get(i),27,432+i*16,Ui.font(400,11),Ui.text2());
        }
        if(!notice.isEmpty()&&System.currentTimeMillis()-noticeAt<7000){var lines=Ui.wrap(g,notice,Ui.font(500,11),226);for(int i=0;i<Math.min(3,lines.size());i++)Ui.text(g,lines.get(i),140,522+i*15,Ui.font(500,11),AppPaint.GREEN,Ui.Align.CENTER);}
    }
    private void privacy(Graphics2D g,Ctx c){
        AppPaint.center(g,"Your server, your choice",140,127,20,Ui.text());
        var lines=Ui.wrap(g,"When enabled, Pulse shares your account ID, name, current server room, chosen cosmetics and game scores with its social relay.",Ui.font(400,12),238);for(int i=0;i<lines.size();i++)Ui.text(g,lines.get(i),21,163+i*18,Ui.font(400,12),Ui.text2());
        pill(g,c,PulseSocial.enabled()?"Pulse social · ON":"Enable Pulse social",18,279,244,40,PulseSocial.enabled()?AppPaint.GREEN:Ui.card2(),PulseSocial.enabled()?Color.WHITE:Ui.text(),()->sharing(!PulseSocial.enabled()));
        var details=Ui.wrap(g,"Chat is shared with Pulse users on this server and filtered by the relay. Blocks are saved locally. This switch controls Pulse social sharing; phone calls, contacts and music keep their own settings.",Ui.font(400,11),234);for(int i=0;i<details.size();i++)Ui.text(g,details.get(i),23,353+i*17,Ui.font(400,11),Ui.text2());
        status(g,PulseSocial.status(),PulseSocial.ready(),490);pill(g,c,"Back to conversation",18,539,244,33,Ui.card2(),Ui.text(),()->privacy=false);
    }
}
