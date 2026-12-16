package ultrafps.pulse.phone.apps;
import java.util.*;import com.google.gson.*;import fr.zeffut.mcphone.client.net.*;import ultrafps.pulse.chess.ChessWire;
/** Bounded app messages over MC Phone's existing mutual-friend relay, not chat messages. */
public final class PhonePeers {
    private record Item(String to,String app,JsonObject data){}
    private static final ArrayDeque<Item> queue=new ArrayDeque<>();private static long last;
    private static final class Parts {String[] values;long at=System.currentTimeMillis();Parts(int count){values=new String[count];}}
    private static final LinkedHashMap<String,Parts> assemblies=new LinkedHashMap<>();
    private static String identity="";
    private PhonePeers(){}
    public static boolean available(){return ultrafps.pulse.phone.PhoneHook.installed()&&PhoneNet.online()&&Online.get().me!=null;}
    public static Online.Person friend(String number){if(!available())return null;for(var p:Online.get().friends)if(p.number().equals(number))return p;return null;}
    public static String me(){return available()?Online.get().me.number():"";}
    public static boolean send(String to,String app,JsonObject payload){
        if(friend(to)==null||queue.size()>80)return false;try{JsonObject body=new JsonObject();body.addProperty("app",app);body.add("body",payload.deepCopy());var encoded=ChessWire.encode(body.toString());if(encoded.size()>48||queue.size()+encoded.size()>96)return false;String id=UUID.randomUUID().toString();ArrayList<Item> frames=new ArrayList<>();for(int i=0;i<encoded.size();i++){JsonObject frame=new JsonObject();frame.addProperty("k","pulse_apps");frame.addProperty("v",1);frame.addProperty("id",id);frame.addProperty("n",i);frame.addProperty("count",encoded.size());frame.addProperty("data",encoded.get(i));if(frame.toString().length()>1900)return false;frames.add(new Item(to,app,frame));}queue.addAll(frames);return true;}catch(Exception e){return false;}
    }
    public static boolean sendLatest(String to,String app,JsonObject payload){queue.removeIf(item->item.to.equals(to)&&item.app.equals(app));return send(to,app,payload);}
    public static void tick(){long now=System.currentTimeMillis();String self=me();if(!self.equals(identity)){queue.clear();assemblies.clear();identity=self;}assemblies.entrySet().removeIf(e->now-e.getValue().at>60000);if(!available()||now-last<350||queue.isEmpty()||!ultrafps.pulse.phone.PhoneRelayBudget.take(now))return;last=now;Item item=queue.remove();if(friend(item.to)==null)return;JsonObject packet=new JsonObject();packet.addProperty("t","dsig");packet.addProperty("to",item.to);packet.add("d",item.data);PhoneNet.send(packet);}
    public static boolean receive(String from,JsonObject frame){
        if(!frame.has("k")||!frame.get("k").getAsString().equals("pulse_apps"))return false;
        try{if(friend(from)==null||frame.toString().length()>2000||frame.get("v").getAsInt()!=1)return true;String id=frame.get("id").getAsString();int n=frame.get("n").getAsInt(),count=frame.get("count").getAsInt();String data=frame.get("data").getAsString();if(!id.matches("[0-9a-f-]{36}")||count<1||count>48||n<0||n>=count||data.length()>ChessWire.CHUNK)return true;String key=from+":"+id;Parts parts=assemblies.computeIfAbsent(key,k->new Parts(count));while(assemblies.size()>32)assemblies.remove(assemblies.keySet().iterator().next());if(parts.values.length!=count)return true;parts.values[n]=data;for(String part:parts.values)if(part==null)return true;assemblies.remove(key);JsonObject object=JsonParser.parseString(BoundedJson.check(ChessWire.decode(Arrays.asList(parts.values)))).getAsJsonObject();String app=object.get("app").getAsString();JsonObject body=object.getAsJsonObject("body");switch(app){case "bank"->ultrafps.pulse.phone.bank.BankClient.receive(from,body);case "autopets"->ultrafps.pulse.phone.apps.autopets.AutoPetsFriends.receive(from,body);case "blockymon"->ultrafps.pulse.phone.apps.blockymon.BlockymonContacts.receive(from,body);case "rhythm"->ultrafps.pulse.phone.apps.rhythm.RhythmFriends.receive(from,body);case "geo"->ultrafps.pulse.phone.apps.geo.GeoFriends.receive(from,body);case "party"->ultrafps.pulse.phone.apps.party.PartyClient.receive(from,body);case "spotify"->ultrafps.pulse.phone.spotify.SpotifyContacts.receive(from,body);case "cosmetics"->ultrafps.pulse.cosmetics.CosmeticsClient.receive(from,body);case "badge"->ultrafps.pulse.ascension.FriendBadges.receive(from,body);case "board","board_state"->FriendBoardClient.receive(from,body);}}
        catch(Exception e){ultrafps.pulse.Pulse.LOG.debug("Invalid Pulse phone app message",e);}return true;
    }
}


