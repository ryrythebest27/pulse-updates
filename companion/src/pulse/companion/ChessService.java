package pulse.companion;

import com.google.gson.*;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import java.nio.file.*;
import java.util.*;
import ultrafps.pulse.chess.ChessMatch;

/** Authoritative chess games, clocks, invitations and persistent server-wide Elo. */
public final class ChessService {
    private final PulseCompanion plugin;private final Gson json=new Gson();private final Path folder;
    private final Map<String,Rating> ratings=new HashMap<>();private final Map<String,ChessMatch> games=new HashMap<>();
    private final Map<String,String> current=new HashMap<>();private final Map<String,Invite> invites=new HashMap<>();
    private final Map<String,Boolean> capable=new HashMap<>();private final Map<String,Long> challenged=new HashMap<>(),disconnected=new HashMap<>();
    private final Set<String> ratedResults=new HashSet<>();private long lastPush;private boolean protectedStorage;
    public static final class Rating {public String id,name;public int elo=1200,wins,losses,draws;public ArrayList<String> recent=new ArrayList<>();}
    private record Invite(String id,String from,String to,String name,int minutes,int increment,boolean rated,String color,long expires){}
    public ChessService(PulseCompanion plugin){this.plugin=plugin;folder=plugin.getDataFolder().toPath().resolve("chess");
        try{Files.createDirectories(folder.resolve("games"));Path path=folder.resolve("ratings.json");if(Files.exists(path)||Files.exists(path.resolveSibling(path.getFileName()+".bak"))){
            JsonObject saved=readRatings(path);
            for(var entry:saved.getAsJsonObject("players").entrySet())ratings.put(entry.getKey(),json.fromJson(entry.getValue(),Rating.class));
            if(saved.has("ratedResults"))for(var id:saved.getAsJsonArray("ratedResults"))ratedResults.add(id.getAsString());
        }
        try(var files=Files.list(folder.resolve("games"))){files.filter(p->p.toString().endsWith(".json")).forEach(p->{try{
            ChessMatch game=json.fromJson(Files.readString(p),ChessMatch.class);if(game.version!=1)throw new IllegalStateException("Unsupported chess game version");game.position();
            if(!game.finished()){game.paused=true;games.put(game.id,game);current.put(game.whiteId,game.id);current.put(game.blackId,game.id);}else if(!ratedResults.contains(game.id))settle(game);
        }catch(Exception error){plugin.getLogger().warning("Could not restore chess game "+p.getFileName());}});}
        }catch(Exception error){protectedStorage=true;plugin.getLogger().severe("Chess files protected: "+error.getMessage());}
        plugin.getServer().getScheduler().runTaskTimer(plugin,this::tick,2,2);
    }
    static JsonObject readRatings(Path path)throws Exception {
        Exception failure=null;
        for(Path candidate:new Path[]{path,path.resolveSibling(path.getFileName()+".bak")})if(Files.isRegularFile(candidate))try{
            JsonObject value=JsonParser.parseString(Files.readString(candidate)).getAsJsonObject();
            if(value.has("version")&&value.get("version").getAsInt()!=1)throw new UnsupportedVersion();
            if(!value.has("version")||!value.has("players")||!value.get("players").isJsonObject())throw new IllegalStateException("Invalid chess ratings");return value;
        }catch(UnsupportedVersion future){throw future;}catch(Exception error){failure=error;}
        throw new IllegalStateException("No readable chess ratings or backup",failure);
    }
    private static final class UnsupportedVersion extends RuntimeException {UnsupportedVersion(){super("Unsupported chess save version; files kept");}}
    private static double clock(){return System.nanoTime()/1e6;}
    private Rating rating(Player player){return rating(player.getUniqueId().toString(),player.getName());}
    private Rating rating(String id,String name){Rating r=ratings.computeIfAbsent(id,key->{Rating next=new Rating();next.id=key;next.name=name;return next;});r.name=name;return r;}
    private Player player(String id){try{return Bukkit.getPlayer(UUID.fromString(id));}catch(Exception e){return null;}}
    private void send(Player player,JsonObject body){JsonObject wrapper=new JsonObject();wrapper.addProperty("protocol",1);wrapper.add("chess",body);plugin.sendJson(player,wrapper);}
    private JsonObject event(String kind){JsonObject out=new JsonObject();out.addProperty("event",kind);return out;}
    private void status(Player player,String text){JsonObject body=event("status");body.addProperty("text",text);send(player,body);}
    private void write(Path path,String content)throws Exception{Files.createDirectories(path.getParent());Path temp=path.resolveSibling(path.getFileName()+".tmp");Files.writeString(temp,content);if(Files.exists(path))Files.copy(path,path.resolveSibling(path.getFileName()+".bak"),StandardCopyOption.REPLACE_EXISTING);try{Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException e){Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}}
    private void saveRatings(){if(protectedStorage)return;try{JsonObject out=new JsonObject();out.addProperty("version",1);out.add("players",json.toJsonTree(ratings));out.add("ratedResults",json.toJsonTree(ratedResults));write(folder.resolve("ratings.json"),out.toString());}catch(Exception e){protectedStorage=true;plugin.getLogger().severe("Chess ratings could not save; rated play paused: "+e.getMessage());}}
    private void save(ChessMatch game){try{write(folder.resolve("games").resolve(game.id+".json"),json.toJson(game));}catch(Exception error){plugin.getLogger().warning("Could not save chess game "+game.id);}}
    public void stop(){for(var game:games.values())if(!game.finished()){game.pause(clock());save(game);}saveRatings();}
    public void quit(Player player){String id=player.getUniqueId().toString();capable.remove(id);disconnected.put(id,System.currentTimeMillis());ChessMatch game=match(id);if(game!=null&&!game.finished()){if(player(game.other(id))==null)game.pause(clock());save(game);push(game);}}
    private ChessMatch match(String id){return games.get(current.get(id));}
    public void message(Player sender,JsonObject packet){
        String id=sender.getUniqueId().toString(),action=packet.get("action").getAsString();rating(sender);
        if(action.equals("hello")||action.equals("lobby")){capable.put(id,!packet.has("allow")||packet.get("allow").getAsBoolean());disconnected.remove(id);lobby(sender);ChessMatch game=match(id);
            if(game!=null){if(game.paused&&player(game.whiteId)!=null&&player(game.blackId)!=null){game.resume(clock());save(game);}pushTo(sender,game);}return;}
        if(action.equals("leaderboard")){leaderboard(sender);return;}
        if(action.equals("challenge")){challenge(sender,packet);return;}
        if(action.equals("respond")){respond(sender,packet);return;}
        if(action.equals("cancel")){for(var invite:new ArrayList<>(invites.values()))if(invite.from().equals(id))removeInvite(invite,"Challenge canceled");return;}
        ChessMatch game=match(id);if(game==null||!game.contains(id)||!game.id.equals(packet.has("game")?packet.get("game").getAsString():"")){status(sender,"No matching chess game");return;}
        if(action.equals("review")){if(!game.finished()){status(sender,"Review is available after the game ends");return;}int count=Math.max(1,(game.moves.size()+127)/128);for(int i=0;i<count;i++){JsonObject out=event("review");out.addProperty("game",game.id);out.addProperty("index",i);out.addProperty("count",count);out.add("moves",json.toJsonTree(game.moves.subList(i*128,Math.min(game.moves.size(),(i+1)*128))));send(sender,out);}return;}
        if(action.equals("resume")){pushTo(sender,game);return;}
        if(action.equals("pgn")){String pgn=game.pgn();int count=(pgn.length()+3999)/4000;for(int i=0;i<count;i++){JsonObject out=event("pgn");out.addProperty("game",game.id);out.addProperty("index",i);out.addProperty("count",count);out.addProperty("text",pgn.substring(i*4000,Math.min(pgn.length(),(i+1)*4000)));send(sender,out);}return;}
        if(action.equals("rematch")&&game.finished()){JsonObject next=new JsonObject();next.addProperty("to",game.other(id));next.addProperty("minutes",game.minutes);next.addProperty("increment",game.increment);next.addProperty("rated",game.rated);next.addProperty("color",id.equals(game.whiteId)?"black":"white");challenge(sender,next);return;}
        if(game.finished())return;game.advance(clock());
        switch(action){
            case "move"->{if(!game.move(id,packet.get("move").getAsString(),clock()))status(sender,"That move is not legal now");}
            case "resign"->game.finish(id.equals(game.whiteId)?0:1,(id.equals(game.whiteId)?game.blackName:game.whiteName)+" wins by resignation");
            case "draw"->{if(game.drawOffer.equals(game.other(id)))game.finish(.5,"Draw by agreement");else{game.drawOffer=id;status(sender,"Draw offered");}}
            case "drawReply"->{if(game.drawOffer.equals(game.other(id))){if(packet.get("accept").getAsBoolean())game.finish(.5,"Draw by agreement");else game.drawOffer="";}}
            case "takeback"->{if(!game.rated&&!game.moves.isEmpty())game.takebackOffer=id;else status(sender,"Takebacks are available in unrated games");}
            case "takebackReply"->{if(game.takebackOffer.equals(game.other(id))){if(packet.get("accept").getAsBoolean())game.takeback(game.takebackOffer,clock());game.takebackOffer="";}}
            default->{return;}
        }
        save(game);settle(game);save(game);push(game);
    }
    private void challenge(Player sender,JsonObject packet){
        String id=sender.getUniqueId().toString(),to=packet.get("to").getAsString();Player receiver=player(to);
        if(receiver==null||to.equals(id)||!Boolean.TRUE.equals(capable.get(to))){status(sender,"That Pulse player is not accepting challenges");return;}
        if(match(id)!=null&&!match(id).finished()||match(to)!=null&&!match(to).finished()){status(sender,"One of you is already in a match");return;}
        long now=System.currentTimeMillis();if(now-challenged.getOrDefault(id,0L)<5000){status(sender,"Please wait a few seconds before challenging again");return;}
        int minutes=Math.clamp(packet.get("minutes").getAsInt(),1,180),increment=Math.clamp(packet.get("increment").getAsInt(),0,60);boolean rated=packet.has("rated")&&packet.get("rated").getAsBoolean();
        if(protectedStorage&&rated){status(sender,"Rated chess is unavailable until server save storage is repaired");return;}
        for(var old:new ArrayList<>(invites.values()))if(old.from().equals(id)||old.to().equals(to))removeInvite(old,"Previous challenge replaced");
        String color=packet.has("color")?packet.get("color").getAsString():"random";
        Invite invite=new Invite(UUID.randomUUID().toString(),id,to,sender.getName(),minutes,increment,rated,color,now+30000);invites.put(invite.id(),invite);challenged.put(id,now);
        JsonObject body=event("invite");body.add("invite",json.toJsonTree(invite));send(receiver,body);body=event("sent");body.add("invite",json.toJsonTree(invite));send(sender,body);
    }
    private void removeInvite(Invite invite,String text){invites.remove(invite.id());for(String id:new String[]{invite.from(),invite.to()}){Player p=player(id);if(p!=null){JsonObject out=event("inviteEnd");out.addProperty("id",invite.id());out.addProperty("text",text);send(p,out);}}}
    private void respond(Player sender,JsonObject packet){
        Invite invite=invites.get(packet.get("invite").getAsString());if(invite==null||!invite.to().equals(sender.getUniqueId().toString()))return;
        if(!packet.get("accept").getAsBoolean()){removeInvite(invite,"Challenge declined");return;}
        Player challenger=player(invite.from());if(challenger==null||invite.expires()<System.currentTimeMillis()||match(invite.from())!=null&&!match(invite.from()).finished()||match(invite.to())!=null&&!match(invite.to()).finished()){removeInvite(invite,"Challenge is no longer available");return;}
        if(invite.rated()&&protectedStorage){removeInvite(invite,"Rated save storage is unavailable");return;}
        boolean challengerWhite=invite.color().equals("white")||!invite.color().equals("black")&&java.util.concurrent.ThreadLocalRandom.current().nextBoolean();
        Player white=challengerWhite?challenger:sender,black=challengerWhite?sender:challenger;
        ChessMatch game=new ChessMatch(white.getUniqueId().toString(),black.getUniqueId().toString(),white.getName(),black.getName(),invite.minutes(),invite.increment(),invite.rated(),clock());
        game.whiteElo=rating(white).elo;game.blackElo=rating(black).elo;games.put(game.id,game);current.put(game.whiteId,game.id);current.put(game.blackId,game.id);
        Set<String> retained=new HashSet<>(current.values());games.entrySet().removeIf(e->e.getValue().finished()&&!retained.contains(e.getKey()));removeInvite(invite,"Match started");save(game);push(game);
    }
    private void lobby(Player sender){JsonObject body=event("lobby");JsonArray players=new JsonArray();for(var entry:capable.entrySet()){
        Player p=player(entry.getKey());if(p==null||p==sender)continue;JsonObject row=new JsonObject();row.addProperty("id",entry.getKey());row.addProperty("name",p.getName());row.addProperty("elo",rating(p).elo);row.addProperty("available",entry.getValue()&&(match(entry.getKey())==null||match(entry.getKey()).finished()));players.add(row);
    }body.add("players",players);body.add("profile",json.toJsonTree(rating(sender)));send(sender,body);}
    private void leaderboard(Player sender){JsonObject body=event("leaderboard");ArrayList<Rating> sorted=new ArrayList<>(ratings.values());sorted.sort(Comparator.comparingInt((Rating r)->r.elo).reversed().thenComparing(r->r.name,String.CASE_INSENSITIVE_ORDER));JsonArray rows=new JsonArray();for(Rating r:sorted){if(rows.size()>=50)break;JsonObject row=json.toJsonTree(r).getAsJsonObject();row.remove("recent");rows.add(row);}body.add("rows",rows);body.add("profile",json.toJsonTree(rating(sender)));send(sender,body);}
    private void pushTo(Player player,ChessMatch game){JsonObject body=event("game"),view=json.toJsonTree(game).getAsJsonObject();view.remove("clockHistory");view.addProperty("snapshotFen",game.position().fen());int offset=Math.max(0,game.moves.size()-256);offset-=offset%2;view.addProperty("plyOffset",offset);view.add("moves",json.toJsonTree(game.moves.subList(offset,game.moves.size())));view.add("notation",json.toJsonTree(game.notation.subList(offset,game.notation.size())));body.add("game",view);send(player,body);}
    private void push(ChessMatch game){for(String id:new String[]{game.whiteId,game.blackId}){Player p=player(id);if(p!=null)pushTo(p,game);}}
    private void settle(ChessMatch game){if(!game.finished()||ratedResults.contains(game.id))return;
        Rating white=rating(game.whiteId,game.whiteName),black=rating(game.blackId,game.blackName);
        if(game.rated){int[] next=ChessMatch.elo(white.elo,black.elo,game.score);game.whiteDelta=next[0]-white.elo;game.blackDelta=next[1]-black.elo;white.elo=next[0];black.elo=next[1];if(game.score==.5){white.draws++;black.draws++;}else if(game.score==1){white.wins++;black.losses++;}else{black.wins++;white.losses++;}}
        for(Rating r:new Rating[]{white,black}){r.recent.addFirst(game.id);while(r.recent.size()>20)r.recent.removeLast();}
        ratedResults.add(game.id);saveRatings();
    }
    private void tick(){long now=System.currentTimeMillis();for(var invite:new ArrayList<>(invites.values()))if(invite.expires()<now)removeInvite(invite,"Challenge expired");
        for(var game:new ArrayList<>(games.values())){if(game.finished())continue;game.advance(clock());
            if(!game.paused)for(String id:new String[]{game.whiteId,game.blackId})if(player(id)==null&&player(game.other(id))!=null&&now-disconnected.getOrDefault(id,now)>60000)game.finish(id.equals(game.whiteId)?0:1,"Opponent disconnected");
            if(game.finished()){save(game);settle(game);save(game);push(game);}else if(now-lastPush>=1000)push(game);
        }if(now-lastPush>=1000)lastPush=now;
    }
}
