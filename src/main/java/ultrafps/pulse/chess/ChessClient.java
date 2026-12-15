package ultrafps.pulse.chess;

import java.util.*;import java.nio.file.*;
import com.google.gson.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;import ultrafps.pulse.Pulse;import ultrafps.pulse.Setting;
import ultrafps.pulse.ascension.GroveCanvas;import ultrafps.pulse.ascension.PulsePresence;

public final class ChessClient extends Module {
    public static ChessClient instance;public static ChessMatch game;public static JsonObject invite,sent,profile=new JsonObject();
    public static final ArrayList<JsonObject> opponents=new ArrayList<>(),leaders=new ArrayList<>();
    public static String status="Add a phone friend to challenge them across servers. Both players need Pulse 5.29.",premove="";
    public static boolean connected,local;public static long receivedAt;public static int animFrom=-1,animTo=-1;public static char animPiece;public static long animAt;
    private static final ArrayList<JsonObject> serverOpponents=new ArrayList<>();private static long lastFriends;
    private static final Map<Integer,List<String>> reviewChunks=new HashMap<>();private static String reviewId="";
    private static final Gson JSON=new Gson();private static Object connection;private static long lastHello,lastLobby,lastLocalSave;
    private static final ultrafps.pulse.security.RequestedText pgnExport=new ultrafps.pulse.security.RequestedText();private static Path localFile;
    public final Setting.Text enginePath=text("enginePath","Stockfish executable","Leave blank to use the bundled Windows engine. On another platform, enter the path to your Stockfish executable.","",512);
    public final Setting.Bool invitations=bool("invitations","Accept challenges","Show incoming chess invitations in the corner. Accepting is always your choice.",true);
    public final Setting.Bool autoOpen=bool("autoOpen","Open accepted matches","Open the board when an accepted match begins. Closing the board keeps an online match running.",true);
    public final Setting.Choice boardTheme=choice("boardTheme","Board colors","Classic green, warm walnut, or Pulse red.",0,"Classic","Walnut","Pulse");
    public final Setting.Bool coordinates=bool("coordinates","Coordinates","Show algebraic file and rank labels.",true);
    public final Setting.Bool legalDots=bool("legalDots","Legal move markers","Show where the selected piece can legally move.",true);
    public final Setting.Bool premoves=bool("premoves","Premoves","Queue one move on the opponent's turn. It is played only if legal when your turn arrives.",true);
    public final Setting.Key accept=keySetting("accept","Accept challenge key","Accept the visible corner challenge.",InputConstants.KEY_F6);
    public final Setting.Key decline=keySetting("decline","Decline challenge key","Decline the visible corner challenge.",InputConstants.KEY_F7);
    private ChessClient(){super("chess","Chess","Challenge a phone friend across Minecraft servers without a plugin. Friend games are unrated. Server players can also play ranked games with Pulse Companion and shared Elo.",Items.CLOCK,true,-1);
        action("open","Open Chess","Open your current match or challenge lobby.",()->"Open Chess",()->open(false));
        action("leaderboard","View leaderboard","Shared Elo rankings for this Paper server.",()->"View leaderboard",()->open(true));
    }
    @Override public boolean toggleable(){return false;}
    @Override public String keyLabel(){return "Open Chess key";}
    @Override public void onKey(Minecraft mc){open(false);}
    @Override public void open(Minecraft mc){open(false);}
    @Override public void onAnyKey(Minecraft mc,int key){if(invite==null)return;if(key==accept.v)respond(true);else if(key==decline.v)respond(false);}
    public static void register(){instance=Pulse.add(new ChessClient());net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(mc->{saveLocal();FriendChess.close();ChessComputer.close();});ClientTickEvents.END_CLIENT_TICK.register(ChessClient::update);
        ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->{connected=false;connection=null;serverOpponents.clear();pgnExport.clear();if(!FriendChess.active()){invite=sent=null;if(!local)game=null;}refreshOpponents();premove="";});}
    public static void open(boolean leaderboard){Minecraft mc=Minecraft.getInstance();mc.gui.setScreen(new ChessScreen(mc.gui.screen(),leaderboard?2:0));if(leaderboard)send("leaderboard",new JsonObject());else lobby();}
    public static String me(){if(FriendChess.active())return FriendChess.me();return Minecraft.getInstance().player==null?"":Minecraft.getInstance().player.getUUID().toString();}
    public static boolean myWhite(){if(game==null)return true;if(!local)return game.whiteId.equals(me());return ChessComputer.bot()?game.humanWhite:game.position().white;}
    public static boolean myTurn(){return game!=null&&(local?(!ChessComputer.bot()||game.position().white==game.humanWhite):game.turn(me()));}
    public static void send(String action,JsonObject fields){
        if(FriendChess.route(action,fields))return;Minecraft mc=Minecraft.getInstance();if(mc.getConnection()==null||!ClientPlayNetworking.canSend(PulsePresence.Payload.TYPE)){status=action.equals("leaderboard")?"Ranked server leaderboards need Pulse Companion 1.3.0. Friend games are unrated.":FriendChess.emptyMessage();return;}
        fields.addProperty("protocol",1);fields.addProperty("op","chess");fields.addProperty("action",action);ClientPlayNetworking.send(new PulsePresence.Payload(fields.toString()));
    }
    public static void refreshOpponents(){opponents.clear();FriendChess.appendOpponents(opponents);opponents.addAll(serverOpponents);}
    public static void lobby(){FriendChess.refreshFriends();refreshOpponents();if(Minecraft.getInstance().getConnection()==null||!ClientPlayNetworking.canSend(PulsePresence.Payload.TYPE)){status=FriendChess.emptyMessage();lastLobby=System.currentTimeMillis();return;}JsonObject out=new JsonObject();out.addProperty("allow",instance.invitations.v);send("lobby",out);lastLobby=System.currentTimeMillis();}
    public static void command(String action){if(game==null)return;if(action.equals("pgn")&&!FriendChess.active())pgnExport.request(game.id,System.currentTimeMillis());JsonObject out=new JsonObject();out.addProperty("game",game.id);send(action,out);}
    public static void challenge(String to,int minutes,int increment,boolean rated,String color){JsonObject out=new JsonObject();out.addProperty("to",to);out.addProperty("minutes",minutes);out.addProperty("increment",increment);out.addProperty("rated",rated);out.addProperty("color",color);send("challenge",out);}
    public static void respond(boolean accept){if(invite==null)return;JsonObject out=new JsonObject();out.addProperty("invite",invite.get("id").getAsString());out.addProperty("accept",accept);send("respond",out);invite=null;}
    public static void reply(String kind,boolean accept){if(game==null)return;JsonObject out=new JsonObject();out.addProperty("game",game.id);out.addProperty("accept",accept);send(kind+"Reply",out);}
    public static void move(String uci){if(game==null)return;if(local){if(!myTurn())return;if(game.move(game.position().white?game.whiteId:game.blackId,uci,System.nanoTime()/1e6)){receivedAt=System.nanoTime();saveLocal();}return;}
        JsonObject out=new JsonObject();out.addProperty("game",game.id);out.addProperty("move",uci);send("move",out);}
    public static void playPremove(){if(!premove.isEmpty()&&game!=null&&!game.finished()&&game.turn(me())){String nextMove=premove;premove="";if(game.position().find(nextMove)!=null)move(nextMove);else status="Premove canceled: position changed";}}
    public static void startLocal(){if(FriendChess.active()&&!game.finished()){status="Finish your friend match first";return;}FriendChess.detach();local=true;game=new ChessMatch("local-white","local-black","White","Black",10,0,false,System.nanoTime()/1e6);receivedAt=System.nanoTime();status="Local practice • both sides are yours";saveLocal();}
    public static void saveLocal(){if(!local||game==null||localFile==null)return;try{Files.createDirectories(localFile.getParent());Path tmp=localFile.resolveSibling(localFile.getFileName()+".tmp");Files.writeString(tmp,JSON.toJson(game));if(Files.isRegularFile(localFile))Files.copy(localFile,localFile.resolveSibling(localFile.getFileName()+".bak"),StandardCopyOption.REPLACE_EXISTING);try{Files.move(tmp,localFile,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,localFile,StandardCopyOption.REPLACE_EXISTING);}lastLocalSave=System.currentTimeMillis();}catch(Exception e){status="Local chess save failed: "+e.getMessage();}}
    private static void update(Minecraft mc){
        if(localFile==null){localFile=net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("pulse-chess").resolve(mc.getUser().getProfileId()+".json");try{if(Files.isRegularFile(localFile)){ChessMatch saved=JSON.fromJson(Files.readString(localFile),ChessMatch.class);if(saved.version!=1)throw new IllegalStateException("Newer chess save version");saved.position();game=saved;local=true;game.resume(System.nanoTime()/1e6);}}catch(Exception e){status="Local chess backup could not be read; file kept.";}}
        FriendChess.tick();if(System.currentTimeMillis()-lastFriends>1000){lastFriends=System.currentTimeMillis();refreshOpponents();}
        if(local&&game!=null){if(mc.gui.screen() instanceof ChessScreen)game.advance(System.nanoTime()/1e6);else game.resume(System.nanoTime()/1e6);if(System.currentTimeMillis()-lastLocalSave>15000)saveLocal();}
        ChessComputer.update(mc);
        if(mc.getConnection()==null)return;if(connection!=mc.getConnection()){connection=mc.getConnection();lastHello=0;connected=false;}
        long now=System.currentTimeMillis();if(ClientPlayNetworking.canSend(PulsePresence.Payload.TYPE)&&now-lastHello>(connected?30000:3000)){JsonObject out=new JsonObject();out.addProperty("allow",instance.invitations.v);send("hello",out);lastHello=now;}
        if(mc.gui.screen() instanceof ChessScreen&&now-lastLobby>5000&&connected)lobby();
        if(invite!=null&&invite.get("expires").getAsLong()<now)invite=null;
    }
    public static void receive(JsonObject body){
        connected=true;String kind=body.get("event").getAsString();Minecraft mc=Minecraft.getInstance();
        switch(kind){
            case "status"->status=body.get("text").getAsString();
            case "lobby"->{serverOpponents.clear();for(var p:body.getAsJsonArray("players"))serverOpponents.add(p.getAsJsonObject());refreshOpponents();profile=body.getAsJsonObject("profile");status="Shared chess • "+opponents.size()+" other Pulse players online";}
            case "leaderboard"->{leaders.clear();for(var p:body.getAsJsonArray("rows"))leaders.add(p.getAsJsonObject());profile=body.getAsJsonObject("profile");}
            case "invite"->{if(instance.invitations.v){invite=body.getAsJsonObject("invite");status="Chess challenge from "+invite.get("name").getAsString();}else{invite=body.getAsJsonObject("invite");respond(false);}}
            case "sent"->{sent=body.getAsJsonObject("invite");status="Challenge sent • waiting for acceptance";}
            case "inviteEnd"->{String id=body.get("id").getAsString();if(invite!=null&&invite.get("id").getAsString().equals(id))invite=null;if(sent!=null&&sent.get("id").getAsString().equals(id))sent=null;status=body.get("text").getAsString();}
            case "game"->{if(FriendChess.active()&&!game.finished())return;FriendChess.detach();ChessMatch next=JSON.fromJson(body.get("game"),ChessMatch.class);if(next.version!=1){status="This chess game needs a newer client";return;}if(local&&next.finished())return;next.position();boolean fresh=game==null||!next.id.equals(game.id);int oldPlies=game==null?0:game.plyOffset+game.moves.size(),newPlies=next.plyOffset+next.moves.size();
                if(!fresh&&newPlies==oldPlies+1&&!next.moves.isEmpty()){String last=next.moves.getLast();animFrom=ChessPosition.parseSquare(last.substring(0,2));animTo=ChessPosition.parseSquare(last.substring(2,4));animPiece=game.position().at(animFrom);animAt=System.nanoTime();}
                if(local)saveLocal();game=next;local=false;receivedAt=System.nanoTime();invite=sent=null;
                if(fresh&&instance.autoOpen.v&&!(mc.gui.screen() instanceof ChessScreen))mc.gui.setScreen(new ChessScreen(mc.gui.screen(),0));
                if(!premove.isEmpty()&&game.turn(me())&&!game.finished()){String nextMove=premove;premove="";if(game.position().find(nextMove)!=null)move(nextMove);else status="Premove canceled: position changed";}
            }
            case "review"->{String id=body.get("game").getAsString();if(!id.equals(reviewId)||game==null||!game.id.equals(id)||!game.finished())return;List<String> moves=new ArrayList<>();for(var element:body.getAsJsonArray("moves"))moves.add(element.getAsString());reviewChunks.put(body.get("index").getAsInt(),moves);int count=body.get("count").getAsInt();if(reviewChunks.size()==count){ChessMatch copy=JSON.fromJson(JSON.toJson(game),ChessMatch.class);copy.snapshotFen=null;copy.plyOffset=0;copy.moves.clear();for(int i=0;i<count;i++)copy.moves.addAll(reviewChunks.get(i));copy.position();reviewId="";reviewChunks.clear();mc.gui.setScreen(new ChessAnalysisScreen(mc.gui.screen(),copy));}}
            case "pgn"->{String text=pgnExport.accept(body.get("game").getAsString(),body.get("index").getAsInt(),body.get("count").getAsInt(),body.get("text").getAsString(),System.currentTimeMillis());if(text!=null){mc.keyboardHandler.setClipboard(text);status="Complete PGN copied to clipboard";}}
        }
    }
    public static double clock(boolean white){if(game==null)return 0;double value=white?game.whiteMillis:game.blackMillis;if(!local&&!game.paused&&!game.finished()&&game.position().white==white)value-=Math.max(0,(System.nanoTime()-receivedAt)/1e6);return Math.max(0,value);}
    public static void review(){if(game==null||!game.finished())return;Minecraft mc=Minecraft.getInstance();if(local){mc.gui.setScreen(new ChessAnalysisScreen(mc.gui.screen(),game));return;}reviewId=game.id;reviewChunks.clear();status="Loading finished game review…";command("review");}
    public static void copyPgn(){if(game==null)return;if(local){Minecraft.getInstance().keyboardHandler.setClipboard(game.pgn());status="PGN copied";}else command("pgn");}
    public static void overlay(GuiGraphicsExtractor graphics){if(invite==null||Minecraft.getInstance().gui.screen() instanceof ChessScreen)return;
        GroveCanvas c=new GroveCanvas();float width=graphics.guiWidth(),height=graphics.guiHeight(),scale=Math.min(1.15f,width/650f),w=252,h=96,x=width/scale-w-12,y=height/scale-h-18;
        c.begin(graphics,(int)width,(int)height,scale);c.fill(x+3,y+4,w,h,0xa0000000);c.fill(x,y,w,h,0xf51c242b);c.fill(x,y,3,h,0xffd76b77);
        c.text("CHESS CHALLENGE",x+13,y+10,.82f,0xffef9aa4,true);c.text(invite.get("name").getAsString(),x+13,y+31,1.1f,0xfff3efe4,true);
        c.text(invite.get("minutes").getAsInt()+" + "+invite.get("increment").getAsInt()+" • "+(invite.get("rated").getAsBoolean()?"Rated":"Unrated"),x+13,y+49,.8f,0xffaebbb8,false);
        c.fill(x+13,y+69,109,21,0xff56734c);c.fill(x+132,y+69,107,21,0xff3d4249);c.center("Accept",x+67,y+74,.83f,0xffffffff,true);c.center("Decline",x+185,y+74,.83f,0xffd9dce2,true);c.end();
    }
    public static boolean overlayClick(double mouseX,double mouseY){if(invite==null||Minecraft.getInstance().gui.screen()==null||Minecraft.getInstance().gui.screen() instanceof ChessScreen)return false;
        var w=Minecraft.getInstance().getWindow();float scale=Math.min(1.15f,w.getGuiScaledWidth()/650f),x=w.getGuiScaledWidth()/scale-264,y=w.getGuiScaledHeight()/scale-114;
        double px=mouseX/scale,py=mouseY/scale;if(py<y+69||py>y+90)return false;if(px>=x+13&&px<x+122){respond(true);return true;}if(px>=x+132&&px<x+239){respond(false);return true;}return false;}
}
