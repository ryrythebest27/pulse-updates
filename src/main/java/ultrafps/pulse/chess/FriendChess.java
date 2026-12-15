package ultrafps.pulse.chess;

import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import fr.zeffut.mcphone.client.net.*;
import net.minecraft.client.Minecraft;
import ultrafps.pulse.Pulse;

/** Unrated friend games over the existing phone relay. Ranked Paper games remain server-owned. */
public final class FriendChess {
    private static final Gson JSON=new Gson();
    private static final LinkedHashMap<String,Outgoing> queue=new LinkedHashMap<>();
    private static final LinkedHashSet<String> commands=new LinkedHashSet<>();
    private record Outgoing(String to,JsonObject body){}
    private static final class Assembly {String id;String[] parts;long at;Assembly(String id,int count){this.id=id;parts=new String[count];at=System.currentTimeMillis();}}
    private static Assembly assembly;
    private static String peer="",self="",match="",lastAck="",pendingId="";
    private static JsonObject pending;
    private static boolean host,loaded,awaiting;
    private static long lastPeer,lastClock,lastSend,lastSave,retryAt,lastSync,lastSocial,revision,lastRevision;
    private static int retries;
    private static Path save;
    private FriendChess(){}
    public static boolean available(){return ultrafps.pulse.phone.PhoneHook.installed()&&PhoneNet.online()&&Online.get().me!=null;}
    public static boolean active(){return !match.isEmpty()&&ChessClient.game!=null&&match.equals(ChessClient.game.id);}
    public static String me(){return self.isEmpty()&&available()?Online.get().me.number():self;}
    public static String emptyMessage(){return available()?"Add a friend in the phone's Contacts. Both players need Pulse 5.29. Friends appear here while online, even on different servers.":"Join a world to connect the phone, then add a friend in Contacts. Server players also appear when Pulse Companion is installed.";}
    private static Online.Person friend(String number){if(!ultrafps.pulse.phone.PhoneHook.installed())return null;for(var p:Online.get().friends)if(p.number().equals(number))return p;return null;}
    public static void refreshFriends(){long now=System.currentTimeMillis();if(available()&&now-lastSocial>10000){lastSocial=now;PhoneNet.send(Map.of("t","sync_social"));}}
    public static void appendOpponents(List<JsonObject> rows){if(!available())return;for(var p:Online.get().friends){if(!Online.get().isOnline(p.number()))continue;JsonObject row=new JsonObject();row.addProperty("id","friend:"+p.number());row.addProperty("name",p.name());row.addProperty("elo",0);row.addProperty("available",true);row.addProperty("friend",true);rows.add(row);}}
    private static JsonObject packet(String type){JsonObject out=new JsonObject();out.addProperty("k","pulse_chess");out.addProperty("v",1);out.addProperty("t",type);out.addProperty("game",match);return out;}
    private static void enqueue(String to,JsonObject body,String key){if(body.toString().length()>1900||queue.size()>=128)return;queue.put(key,new Outgoing(to,body));}
    private static void message(String to,JsonObject body){enqueue(to,body,UUID.randomUUID().toString());}
    private static void status(String text){ChessClient.status=text;}
    private static boolean busy(){return ChessClient.game!=null&&!ChessClient.game.finished()&&!ChessClient.local;}
    public static boolean route(String action,JsonObject fields){
        if(action.equals("challenge")&&fields.get("to").getAsString().startsWith("friend:")){challenge(fields);return true;}
        if(action.equals("respond")&&ChessClient.invite!=null&&ChessClient.invite.has("friend")){respond(fields.get("accept").getAsBoolean());return true;}
        if(action.equals("cancel")&&ChessClient.sent!=null&&ChessClient.sent.has("friend")){JsonObject end=packet("endInvite");end.addProperty("invite",ChessClient.sent.get("id").getAsString());message(ChessClient.sent.get("peer").getAsString(),end);ChessClient.sent=null;status("Challenge canceled");return true;}
        if(!active()||Set.of("hello","lobby","leaderboard").contains(action))return false;
        if(action.equals("pgn")){Minecraft.getInstance().keyboardHandler.setClipboard(ChessClient.game.pgn());status("Complete PGN copied to clipboard");return true;}
        if(action.equals("review")){if(ChessClient.game.finished())Minecraft.getInstance().gui.setScreen(new ChessAnalysisScreen(Minecraft.getInstance().gui.screen(),ChessClient.game));return true;}
        if(action.equals("resume")){sync();return true;}
        if(action.equals("rematch")){JsonObject next=new JsonObject();next.addProperty("to","friend:"+peer);next.addProperty("minutes",ChessClient.game.minutes);next.addProperty("increment",ChessClient.game.increment);next.addProperty("rated",false);next.addProperty("color",ChessClient.game.whiteId.equals(me())?"black":"white");challenge(next);return true;}
        if(!pendingId.isEmpty()){status("Waiting for your last chess action to arrive");return true;}
        JsonObject command=packet("command");command.addProperty("action",action);command.addProperty("request",UUID.randomUUID().toString());command.add("fields",fields.deepCopy());
        if(host)apply(me(),command);else{pending=command;pendingId=command.get("request").getAsString();retryAt=0;retries=0;}return true;
    }
    private static void challenge(JsonObject fields){
        if(!available()){status("Connect the phone before challenging a friend");return;}String to=fields.get("to").getAsString().substring(7);var person=friend(to);
        if(person==null||!Online.get().isOnline(to)){status("That friend is offline");return;}if(busy()){status("Finish your current online game first");return;}
        if(fields.get("rated").getAsBoolean()){status("Friend games are unrated. Choose a server player for ranked Elo.");return;}
        JsonObject out=packet("invite");String id=UUID.randomUUID().toString();out.addProperty("invite",id);out.addProperty("minutes",Math.clamp(fields.get("minutes").getAsInt(),1,180));out.addProperty("increment",Math.clamp(fields.get("increment").getAsInt(),0,60));String color=fields.get("color").getAsString();out.addProperty("color",Set.of("white","black","random").contains(color)?color:"random");
        JsonObject sent=out.deepCopy();sent.addProperty("id",id);sent.addProperty("name",person.name());sent.addProperty("peer",to);sent.addProperty("friend",true);sent.addProperty("rated",false);sent.addProperty("expires",System.currentTimeMillis()+30000);ChessClient.sent=sent;message(to,out);status("Friend challenge sent • waiting for acceptance");
    }
    private static void respond(boolean accept){
        JsonObject invite=ChessClient.invite;if(invite==null)return;JsonObject answer=packet("answer");answer.addProperty("invite",invite.get("id").getAsString());answer.addProperty("accept",accept&&!busy());String to=invite.get("peer").getAsString();
        if(accept&&!busy()){self=Online.get().me.number();peer=to;match=invite.get("id").getAsString();host=false;awaiting=true;lastPeer=System.currentTimeMillis();lastRevision=0;pendingId="";status("Accepted • connecting to your friend's board");}
        message(to,answer);ChessClient.invite=null;
    }
    public static boolean receive(String from,JsonObject body){
        if(!body.has("k")||!body.get("k").getAsString().equals("pulse_chess"))return false;
        try{
            if(body.toString().length()>2000||!available()||friend(from)==null||body.get("v").getAsInt()!=1)return true;
            String type=body.get("t").getAsString();long now=System.currentTimeMillis();
            if(type.equals("invite")){String id=body.get("invite").getAsString();if(id.length()>60)return true;if(!ChessClient.instance.invitations.v||busy()||ChessClient.invite!=null){JsonObject no=packet("answer");no.addProperty("invite",id);no.addProperty("accept",false);message(from,no);return true;}int minutes=body.get("minutes").getAsInt(),increment=body.get("increment").getAsInt();if(minutes<1||minutes>180||increment<0||increment>60)return true;JsonObject invite=body.deepCopy();invite.addProperty("id",id);invite.addProperty("peer",from);invite.addProperty("friend",true);invite.addProperty("rated",false);invite.addProperty("name",friend(from).name());invite.addProperty("expires",now+30000);ChessClient.invite=invite;status("Chess challenge from "+friend(from).name());return true;}
            if(type.equals("endInvite")){if(ChessClient.invite!=null&&ChessClient.invite.has("friend")&&ChessClient.invite.get("peer").getAsString().equals(from)&&ChessClient.invite.get("id").getAsString().equals(body.get("invite").getAsString()))ChessClient.invite=null;return true;}
            if(type.equals("answer")){JsonObject sent=ChessClient.sent;if(sent==null||!sent.has("friend")||!sent.get("peer").getAsString().equals(from)||!sent.get("id").getAsString().equals(body.get("invite").getAsString()))return true;if(!body.get("accept").getAsBoolean()){ChessClient.sent=null;status("Friend declined or is already playing");return true;}start(sent,from);return true;}
            if(!from.equals(peer)||!body.get("game").getAsString().equals(match))return true;lastPeer=now;
            if(type.equals("ping")){if(host&&active()&&ChessClient.game.paused&&!ChessClient.game.finished()){ChessClient.game.resume(clock());snapshot();}return true;}
            if(type.equals("sync")){if(host&&active())snapshot();return true;}
            if(type.equals("frame")){if(!host)frame(body);return true;}
            if(!active())return true;
            if(type.equals("command")){if(host)apply(from,body);return true;}
            if(type.equals("clock")&&!host){var game=ChessClient.game;if(game.moves.size()!=body.get("ply").getAsInt()){sync();return true;}game.whiteMillis=bounded(body.get("w").getAsDouble());game.blackMillis=bounded(body.get("b").getAsDouble());game.paused=body.get("paused").getAsBoolean();ChessClient.receivedAt=System.nanoTime();return true;}
        }catch(Exception e){Pulse.LOG.debug("Ignored an invalid friend chess packet",e);}return true;
    }
    private static void start(JsonObject sent,String from){
        if(busy())return;self=Online.get().me.number();peer=from;match=sent.get("id").getAsString();host=true;awaiting=false;commands.clear();lastAck=pendingId="";revision=lastRevision=0;
        String color=sent.get("color").getAsString();boolean white=color.equals("white")||color.equals("random")&&new Random().nextBoolean();String other=friend(peer).name(),mine=Online.get().me.name();
        if(ChessClient.local)ChessClient.saveLocal();var game=new ChessMatch(white?self:peer,white?peer:self,white?mine:other,white?other:mine,sent.get("minutes").getAsInt(),sent.get("increment").getAsInt(),false,clock());game.id=match;game.whiteElo=game.blackElo=0;ChessClient.game=game;ChessClient.local=false;lastPeer=System.currentTimeMillis();show();snapshot();persist();
    }
    private static void show(){ChessClient.receivedAt=System.nanoTime();ChessClient.invite=ChessClient.sent=null;status("Online friend game • unrated • works across servers");Minecraft mc=Minecraft.getInstance();if(ChessClient.instance.autoOpen.v&&!(mc.gui.screen() instanceof ChessScreen))mc.gui.setScreen(new ChessScreen(mc.gui.screen(),0));}
    private static void apply(String player,JsonObject command){
        String request=command.get("request").getAsString();if(request.length()>60)return;if(commands.contains(request)){lastAck=request;snapshot();return;}commands.add(request);while(commands.size()>128)commands.remove(commands.iterator().next());lastAck=request;
        var g=ChessClient.game;g.advance(clock());String action=command.get("action").getAsString();JsonObject f=command.getAsJsonObject("fields");
        if(!g.finished())switch(action){
            case "move"->{String move=f.get("move").getAsString();if(!move.matches("[a-h][1-8][a-h][1-8][qrbn]?"))break;g.move(player,move,clock());}
            case "resign"->g.finish(player.equals(g.whiteId)?0:1,(player.equals(g.whiteId)?"Black":"White")+" wins by resignation");
            case "draw"->g.drawOffer=player;
            case "drawReply"->{if(!g.drawOffer.isEmpty()&&!g.drawOffer.equals(player)){if(f.get("accept").getAsBoolean())g.finish(.5,"Draw by agreement");g.drawOffer="";}}
            case "takeback"->{if(!g.moves.isEmpty())g.takebackOffer=player;}
            case "takebackReply"->{if(!g.takebackOffer.isEmpty()&&!g.takebackOffer.equals(player)){String requester=g.takebackOffer;if(f.get("accept").getAsBoolean())g.takeback(requester,clock());g.takebackOffer="";}}
        }
        ChessClient.receivedAt=System.nanoTime();snapshot();persist();ChessClient.playPremove();
    }
    private static double bounded(double value){if(!Double.isFinite(value)||value<0||value>1e9)throw new IllegalArgumentException("Invalid chess clock");return value;}
    private static double clock(){return System.nanoTime()/1e6;}
    private static void snapshot(){
        if(!host||!active())return;try{JsonObject state=new JsonObject();state.addProperty("revision",++revision);state.add("acks",JSON.toJsonTree(commands));JsonObject game=JSON.toJsonTree(ChessClient.game).getAsJsonObject();game.remove("clockHistory");game.remove("notation");state.add("state",game);var parts=ChessWire.encode(state.toString());String id=UUID.randomUUID().toString();queue.entrySet().removeIf(e->e.getKey().startsWith("state:"));for(int i=0;i<parts.size();i++){JsonObject frame=packet("frame");frame.addProperty("frame",id);frame.addProperty("part",i);frame.addProperty("count",parts.size());frame.addProperty("data",parts.get(i));enqueue(peer,frame,"state:"+i);}}catch(Exception e){status("Could not send the chess board");Pulse.LOG.warn("Friend chess state failed",e);}
    }
    private static void frame(JsonObject data)throws Exception{
        if(!active()&&!awaiting)return;
        int count=data.get("count").getAsInt(),part=data.get("part").getAsInt();String id=data.get("frame").getAsString(),chunk=data.get("data").getAsString();if(count<1||count>ChessWire.MAX_PARTS||part<0||part>=count||id.length()>60||chunk.length()>ChessWire.CHUNK)return;
        if(assembly==null||!assembly.id.equals(id)){assembly=new Assembly(id,count);}if(assembly.parts.length!=count)return;assembly.parts[part]=chunk;for(String p:assembly.parts)if(p==null)return;
        JsonObject decoded=JsonParser.parseString(ChessWire.decode(Arrays.asList(assembly.parts))).getAsJsonObject();assembly=null;long seq=decoded.get("revision").getAsLong();if(seq<=lastRevision)return;ChessMatch view=JSON.fromJson(decoded.get("state"),ChessMatch.class);
        if(view.version!=1||!view.id.equals(match)||view.rated||view.botElo!=0||view.snapshotFen!=null||view.plyOffset!=0||view.moves.size()>2048||!Set.of(self,peer).equals(Set.of(view.whiteId,view.blackId))||view.minutes<1||view.minutes>180||view.increment<0||view.increment>60||!Set.of(-1.0,0.0,.5,1.0).contains(view.score))return;
        bounded(view.whiteMillis);bounded(view.blackMillis);if(view.result.length()>160||view.whiteName.length()>32||view.blackName.length()>32)return;
        var rebuilt=new ChessMatch(view.whiteId,view.blackId,view.whiteName,view.blackName,view.minutes,view.increment,false,clock());rebuilt.id=view.id;
        double replayAt=clock();for(String move:view.moves)if(!move.matches("[a-h][1-8][a-h][1-8][qrbn]?")||!rebuilt.move(rebuilt.position().white?rebuilt.whiteId:rebuilt.blackId,move,replayAt))throw new IllegalArgumentException("Invalid friend chess history");
        rebuilt.whiteMillis=view.whiteMillis;rebuilt.blackMillis=view.blackMillis;rebuilt.drawOffer=view.drawOffer;rebuilt.takebackOffer=view.takebackOffer;rebuilt.paused=view.paused;if(view.finished()&&!rebuilt.finished())rebuilt.finish(view.score,view.result);
        boolean fresh=!active();var old=ChessClient.game;if(!fresh&&old.moves.size()+1==rebuilt.moves.size()){String move=rebuilt.moves.getLast();ChessClient.animFrom=ChessPosition.parseSquare(move.substring(0,2));ChessClient.animTo=ChessPosition.parseSquare(move.substring(2,4));ChessClient.animPiece=old.position().at(ChessClient.animFrom);ChessClient.animAt=System.nanoTime();}
        ChessClient.game=rebuilt;ChessClient.local=false;awaiting=false;rebuilt.whiteElo=rebuilt.blackElo=0;lastRevision=seq;ChessClient.receivedAt=System.nanoTime();if(decoded.getAsJsonArray("acks").contains(new JsonPrimitive(pendingId))){pendingId="";pending=null;}if(fresh)show();persist();ChessClient.playPremove();
    }
    private static void sync(){long now=System.currentTimeMillis();if(now-lastSync<3000)return;lastSync=now;message(peer,packet("sync"));}
    public static void tick(){
        load();long now=System.currentTimeMillis();if(Minecraft.getInstance().gui.screen() instanceof ChessScreen)refreshFriends();
        if(available()&&now-lastSend>=250&&!queue.isEmpty()&&ultrafps.pulse.phone.PhoneRelayBudget.take(now)){lastSend=now;var it=queue.entrySet().iterator();Outgoing item=it.next().getValue();it.remove();if(friend(item.to)!=null){JsonObject out=new JsonObject();out.addProperty("t","dsig");out.addProperty("to",item.to);out.add("d",item.body);PhoneNet.send(out);}}
        if(ChessClient.sent!=null&&ChessClient.sent.has("friend")&&ChessClient.sent.get("expires").getAsLong()<now){ChessClient.sent=null;status("Challenge expired. Your friend needs Pulse 5.29 and must be online in the phone.");}
        if(!active())return;var g=ChessClient.game;
        if(!pendingId.isEmpty()&&now-retryAt>1500){retryAt=now;if(++retries<=5)message(peer,pending.deepCopy());else{pendingId="";pending=null;status("Move could not reach your friend • reconnecting");sync();}}
        if(host&&!g.finished()){if(now-lastPeer>8000&&!g.paused){g.pause(clock());snapshot();}else if(!g.paused){boolean was=g.finished();g.advance(clock());ChessClient.receivedAt=System.nanoTime();if(!was&&g.finished()){snapshot();persist();}}}
        if(!host&&!g.finished()&&now-lastPeer>8000)g.paused=true;
        if(available()&&!g.finished()&&now-lastClock>2000){lastClock=now;JsonObject heartbeat=packet(host?"clock":"ping");if(host){heartbeat.addProperty("w",g.whiteMillis);heartbeat.addProperty("b",g.blackMillis);heartbeat.addProperty("paused",g.paused);heartbeat.addProperty("ply",g.moves.size());}enqueue(peer,heartbeat,"heartbeat");}
        if(now-lastSave>10000)persist();
    }
    private static void load(){if(loaded)return;loaded=true;save=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pulse-chess/friend-"+Minecraft.getInstance().getUser().getProfileId()+".json");try{if(!Files.isRegularFile(save)||Files.size(save)>262144)return;JsonObject record=JsonParser.parseString(Files.readString(save)).getAsJsonObject();ChessMatch g=JSON.fromJson(record.get("state"),ChessMatch.class);if(g.version!=1||g.rated||g.moves.size()>2048)return;g.position();self=record.get("self").getAsString();peer=record.get("peer").getAsString();host=record.get("host").getAsBoolean();revision=record.get("revision").getAsLong();lastRevision=0;match=g.id;g.resume(clock());if(!g.finished())g.pause(clock());ChessClient.game=g;ChessClient.local=false;ChessClient.receivedAt=System.nanoTime();}catch(Exception e){Pulse.LOG.warn("Friend chess save was kept but could not be restored",e);}}
    public static void persist(){if(save==null||!active())return;try{JsonObject out=new JsonObject();out.addProperty("self",self);out.addProperty("peer",peer);out.addProperty("host",host);out.addProperty("revision",revision);out.add("state",JSON.toJsonTree(ChessClient.game));Files.createDirectories(save.getParent());Path temp=save.resolveSibling(save.getFileName()+".tmp");Files.writeString(temp,JSON.toJson(out));if(Files.isRegularFile(save))Files.copy(save,save.resolveSibling(save.getFileName()+".bak"),StandardCopyOption.REPLACE_EXISTING);Files.move(temp,save,StandardCopyOption.REPLACE_EXISTING);lastSave=System.currentTimeMillis();}catch(Exception e){status("Friend chess save failed; your previous file was kept");}}
    public static void detach(){if(active())persist();match=peer="";awaiting=false;pendingId="";pending=null;queue.clear();assembly=null;}
    public static void close(){if(active()&&!ChessClient.game.finished())ChessClient.game.pause(clock());persist();}
}
