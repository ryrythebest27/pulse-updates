package ultrafps.pulse.social;

import com.google.gson.JsonObject;
import io.github.ad417.BreakInfinity.BigDouble;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import ultrafps.pulse.ascension.*;
import ultrafps.pulse.cosmetics.CosmeticsLook;

/** Optional Pulse relay. All mutable gameplay-facing state is changed on Minecraft's thread. */
public final class PulseSocial {
    private static final ThreadPoolExecutor AUTH=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(1),r->{Thread t=new Thread(r,"Pulse relay profile proof");t.setDaemon(true);return t;},new ThreadPoolExecutor.AbortPolicy());
    private static final Set<UUID> blocked=ConcurrentHashMap.newKeySet();
    private static volatile List<RelayPerson> people=List.of();
    private static volatile List<RelayChat> chat=List.of();
    private static volatile RelayBoards boards=RelayBoards.EMPTY;
    private static volatile UUID localId;
    private static volatile boolean enabled,authenticated,joined;
    private static volatile String status="Pulse sharing is off";
    private static volatile long generation;
    private static volatile RelaySocket socket;
    private static Future<?> proof;
    private static Object world;
    private static volatile String room="";
    private static boolean authSent,replaced;
    private static long reconnectAt,authDeadline,lastReceived,lastPing,lastScore,lastBoards,lastChat,lastLook;
    private static int failures;
    private static volatile CosmeticsLook ownLook=CosmeticsLook.EMPTY;
    private static CosmeticsLook sharedLook;
    private PulseSocial(){}
    public static boolean enabled(){return enabled;}
    public static void setEnabled(boolean on){if(enabled==on)return;enabled=on;replaced=false;if(!on)shutdown();else{reconnectAt=0;status=RelayEndpoint.DEPLOYED?"Join multiplayer to share with Pulse users":"Pulse relay is not deployed in this build";}}
    public static String status(){return status;}
    public static boolean ready(){return enabled&&authenticated&&joined&&socket!=null&&!room.isEmpty();}
    public static UUID localId(){return localId;}
    public static List<RelayPerson> people(){return people.stream().map(person->new RelayPerson(person.uuid(),displayName(person.uuid(),person.name()),person.look())).toList();}
    public static List<RelayChat> chat(){return chat.stream().filter(message->!blocked.contains(message.uuid())).map(message->new RelayChat(message.id(),message.uuid(),displayName(message.uuid(),message.name()),message.text(),message.at())).toList();}
    public static RelayBoards boards(){var raw=boards;return new RelayBoards(raw.industry().stream().map(row->new RelayBoards.Industry(row.uuid(),displayName(row.uuid(),row.name()),row.tier(),row.log())).toList(),raw.flight().stream().map(row->new RelayBoards.Flight(row.uuid(),displayName(row.uuid(),row.name()),row.score())).toList());}
    private static String displayName(UUID id,String name){return blocked.contains(id)?name:PulseNames.display(id,name);}
    public static Set<UUID> blocked(){return Set.copyOf(blocked);}
    public static boolean isBlocked(UUID id){return id!=null&&blocked.contains(id);}
    public static boolean blocked(UUID id){return isBlocked(id);}
    public static synchronized void setBlocked(UUID id,boolean value){if(id==null||id.equals(localId))return;if(value){if(blocked.size()<128)blocked.add(id);}else blocked.remove(id);}
    /** Restore account-scoped preferences before the next identity tick without using its stale self ID. */
    public static synchronized void applySavedBlocks(UUID owner,Collection<UUID> values){
        Objects.requireNonNull(owner);Objects.requireNonNull(values);Set<UUID> replacement=new LinkedHashSet<>();for(UUID value:values)if(value!=null&&!value.equals(owner)&&replacement.size()<128)replacement.add(value);blocked.clear();blocked.addAll(replacement);
    }
    public static boolean has(UUID id,String name){if(!ready())return false;for(var person:people)if(PulseBadgeIndex.samePlayer(person.uuid().toString(),displayName(person.uuid(),person.name()),id,name))return true;return false;}
    public static void publishLook(CosmeticsLook look){ownLook=Objects.requireNonNull(look);}

    public static void tick(Minecraft mc){
        if(Boolean.getBoolean("pulse.social.disabled")){if(socket!=null||authenticated)drop("Pulse sharing is disabled in this test session",false);status="Pulse sharing is disabled in this test session";return;}
        UUID account=mc.getUser().getProfileId();String next=enabled?PulseBadgeDiscovery.scopeKey(mc):null;
        if(!enabled){if(socket!=null||authenticated)drop("Pulse sharing is off",false);return;}
        if(!RelayEndpoint.DEPLOYED){if(socket!=null)drop("Pulse relay is not deployed in this build",false);status="Pulse relay is not deployed in this build";return;}
        if(next==null||mc.level==null||mc.player==null){if(socket!=null||authenticated||world!=null)drop("Join multiplayer to share with Pulse users",false);world=null;room="";localId=account;status="Join multiplayer to share with Pulse users";return;}
        if(!account.equals(localId)||world!=mc.level||!room.equals(next)){drop("Connecting to Pulse",false);localId=account;world=mc.level;room=next;failures=0;reconnectAt=0;replaced=false;}
        long now=System.currentTimeMillis();if(socket==null){if(!replaced&&now>=reconnectAt)connect(mc,now);return;}
        if(now-lastReceived>90000||!authenticated&&now>authDeadline){drop("Pulse relay timed out; reconnecting",true);return;}
        if(!authenticated)return;
        if(now-lastPing>=30000){lastPing=now;send(RelayProtocol.type("ping"));}
        if(now-lastScore>=30000){lastScore=now;publishScore();}
        if(!ownLook.equals(sharedLook)&&now-lastLook>=2000){lastLook=now;if(send(RelayProtocol.lookMessage(ownLook)))sharedLook=ownLook;}
    }
    private static void connect(Minecraft mc,long now){
        long ticket=++generation;authSent=false;authenticated=false;authDeadline=now+60000;lastReceived=now;status="Connecting to Pulse";
        try{socket=RelaySocket.open(new RelaySocket.Events(){
            public CompletionStage<Void> message(String text){CompletableFuture<Void> done=new CompletableFuture<>();mc.execute(()->{try{if(ticket==generation)handle(mc,ticket,RelayProtocol.parse(text));done.complete(null);}catch(IOException|RuntimeException invalid){if(ticket==generation)drop("Pulse sent an invalid message; reconnecting",true);done.completeExceptionally(invalid);}});return done;}
            public void closed(int code){mc.execute(()->{if(ticket==generation){drop(closeStatus(code),true);if(code==4004)replaced=true;if(code==4008||code==4009)reconnectAt=System.currentTimeMillis()+60000;}});}
        });}catch(RuntimeException unavailable){drop("Pulse relay is unavailable; reconnecting",true);}
    }
    private static void handle(Minecraft mc,long ticket,RelayProtocol.Event event)throws IOException{
        lastReceived=System.currentTimeMillis();
        if(event instanceof RelayProtocol.Challenge challenge){
            if(authenticated||authSent||challenge.expires()<lastReceived||challenge.expires()-lastReceived>65000)throw new IOException("Unexpected authentication challenge");authSent=true;status="Verifying your Minecraft profile";
            var manager=mc.getProfileKeyPairManager();UUID account=localId;
            try{proof=AUTH.submit(()->{
                try{var key=manager.prepareKeyPair().get(15,TimeUnit.SECONDS).orElseThrow(()->new IOException("No signed profile key"));var data=key.publicKey().data();JsonObject auth=RelayProof.sign(account,key.privateKey(),data.key().getEncoded(),data.keySignature(),data.expiresAt().toEpochMilli(),challenge.nonce(),System.currentTimeMillis());
                    mc.execute(()->{if(ticket==generation&&enabled){if(System.currentTimeMillis()>challenge.expires()||!send(auth))drop("Profile verification expired; reconnecting",true);}});
                }catch(Exception unavailable){mc.execute(()->{if(ticket==generation)drop("A signed Minecraft profile key is unavailable. Check your official Minecraft sign-in.",true);});}
            });}catch(RejectedExecutionException busy){drop("Profile verification is still closing; reconnecting",true);}return;
        }
        if(!authenticated&&event instanceof RelayProtocol.Failure){drop("Minecraft profile verification failed. Check your official Minecraft sign-in.",true);return;}
        if(event instanceof RelayProtocol.Ready ready){
            if(authenticated||!authSent||!ready.uuid().equals(localId))throw new IOException("Unexpected relay account");authenticated=true;failures=0;status="Joining the current server's Pulse room";lastPing=lastReceived;lastLook=0;sharedLook=null;
            if(!send(RelayProtocol.roomMessage(room)))drop("Pulse room could not be joined; reconnecting",true);return;
        }
        if(!authenticated)throw new IOException("Relay message before profile verification");
        if(event instanceof RelayProtocol.Presence presence){if(presence.room().equals(room)){people=presence.people();if(!joined){status="Connected to Pulse · current server";if(!Boolean.getBoolean("pulse.social.disabled"))ultrafps.pulse.Pulse.LOG.info("Pulse relay joined the current server");}joined=true;PulseNames.setActive(true);}}
        else if(event instanceof RelayProtocol.Chat incoming){if(incoming.room().equals(room)&&chat.stream().noneMatch(message->message.id().equals(incoming.message().id()))){ArrayList<RelayChat> messages=new ArrayList<>(chat);messages.add(incoming.message());while(messages.size()>200)messages.removeFirst();chat=List.copyOf(messages);}}
        else if(event instanceof RelayProtocol.Boards incoming)boards=incoming.boards();
        else if(event instanceof RelayProtocol.Ping)send(RelayProtocol.type("pong"));
        else if(event instanceof RelayProtocol.Failure error)status=switch(error.code()){case "filtered"->"Message blocked by the chat filter";case "rate"->"Pulse request limit reached; wait a moment";case "capacity"->"The Pulse room or leaderboard is full";case "room"->"Join a current-server Pulse room before chatting";default->"Pulse could not complete that request";};
    }
    public static boolean sendChat(String text){
        String clean;try{clean=RelayProtocol.chatText(text);}catch(IllegalArgumentException invalid){status=invalid.getMessage();return false;}
        if(!ready()){status=enabled?"Connect to Pulse on a multiplayer server first":"Enable Pulse sharing to chat";return false;}long now=System.currentTimeMillis();if(now-lastChat<1500){status="Wait a moment before sending another message";return false;}
        JsonObject message=RelayProtocol.type("chat");message.addProperty("text",clean);if(!send(message)){status="The Pulse connection is busy; try again";return false;}lastChat=now;status="Message queued for the current server";return true;
    }
    public static boolean requestBoards(){if(!ready())return false;long now=System.currentTimeMillis();if(now-lastBoards<10000)return false;if(!send(RelayProtocol.type("boards")))return false;lastBoards=now;return true;}
    private static void publishScore(){
        AscensionState state=EmeraldAscension.state;if(state==null)return;int tier=Math.clamp(state.highestMaterial,0,9);double log=-1e12;
        if(state.grove!=null){var g=state.grove;int currency=0;for(int i=3;i>0;i--)if(g.lifetime!=null&&g.lifetime.length>i&&magnitude(g.lifetime[i])>-1e12){currency=i;break;}tier=g.chapter>=5?40:9+10*currency;if(g.lifetime!=null&&g.lifetime.length>currency)log=magnitude(g.lifetime[currency]);}
        else if(state.lifetime!=null&&state.lifetime.length>tier)log=magnitude(state.lifetime[tier]);
        JsonObject message=RelayProtocol.type("score");message.addProperty("tier",tier);message.addProperty("log",log);message.addProperty("flight",Math.clamp(state.bestFlight,0,1000000));send(message);
    }
    private static double magnitude(BigDouble value){if(value==null||BigDouble.isNaN(value)||BigDouble.isInfinite(value)||value.lte(0))return -1e12;double result=Math.log10(value.getMantissa())+value.getExponent();return Double.isFinite(result)?Math.clamp(result,-1e12,1e12):-1e12;}
    private static boolean send(JsonObject value){RelaySocket connection=socket;return connection!=null&&connection.send(value);}
    private static String closeStatus(int code){return switch(code){case 4001->"Minecraft profile verification was rejected";case 4002->"Minecraft profile certificate expired; reconnecting";case 4004->"Pulse connected elsewhere with this Minecraft account";case 4008->"Pulse relay is full; trying again later";case 4009->"Pulse request limit reached; reconnecting later";default->"Pulse disconnected; reconnecting";};}
    private static void drop(String reason,boolean backoff){
        PulseNames.setActive(false);
        generation++;RelaySocket old=socket;socket=null;authenticated=false;joined=false;authSent=false;if(old!=null)old.close();Future<?> job=proof;proof=null;if(job!=null){job.cancel(true);if(job instanceof Runnable task)AUTH.remove(task);AUTH.purge();}people=List.of();chat=List.of();boards=RelayBoards.EMPTY;sharedLook=null;status=reason;
        long delay=backoff?Math.min(60000,1000L<<Math.min(6,failures++)):0;reconnectAt=System.currentTimeMillis()+delay;lastChat=lastBoards=lastLook=0;
    }
    public static void shutdown(){drop(enabled?"Pulse disconnected":"Pulse sharing is off",false);world=null;room="";}
}
