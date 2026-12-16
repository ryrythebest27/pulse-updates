package ultrafps.pulse.social;

import com.google.gson.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import ultrafps.pulse.cosmetics.CosmeticsLook;
import ultrafps.pulse.update.core.StrictJson;

/** Strict directional v1 contract. No received URL, script, path or executable is accepted. */
public final class RelayProtocol {
    public static final int MAX_IN=65536,MAX_OUT=8192;
    public sealed interface Event permits Challenge,Ready,Presence,Chat,Boards,Failure,Ping,Pong {}
    public record Challenge(String nonce,long expires) implements Event {}
    public record Ready(UUID uuid,String name) implements Event {}
    public record Presence(String room,List<RelayPerson> people) implements Event {public Presence{people=List.copyOf(people);}}
    public record Chat(String room,RelayChat message) implements Event {}
    public record Boards(RelayBoards boards) implements Event {}
    public record Failure(String code) implements Event {}
    public record Ping() implements Event {}
    public record Pong() implements Event {}
    private RelayProtocol(){}
    public static UUID uuid(String text)throws IOException{try{UUID value=UUID.fromString(text);if(!value.toString().equals(text))throw new IllegalArgumentException();return value;}catch(RuntimeException invalid){throw new IOException("Invalid relay UUID");}}
    private static String name(JsonObject o)throws IOException{String n=StrictJson.text(o,"name",16);if(!n.matches("[A-Za-z0-9_]{1,16}"))throw new IOException("Invalid relay name");return n;}
    private static UUID account(JsonObject o)throws IOException{return uuid(StrictJson.text(o,"uuid",36));}
    public static String room(String text)throws IOException{if(text==null||!text.isEmpty()&&!text.matches("[0-9a-f]{32}"))throw new IOException("Invalid relay room");return text;}
    public static String chatText(String text){
        if(text==null)throw new IllegalArgumentException("Write a message first.");String clean=text.strip();
        if(clean.isEmpty()||clean.length()>240)throw new IllegalArgumentException("Use between 1 and 240 characters.");
        for(int at=0;at<clean.length();){int c=clean.codePointAt(at);if(Character.isISOControl(c)||Character.getType(c)==Character.FORMAT||c=='§'||c>=0xd800&&c<=0xdfff)throw new IllegalArgumentException("Use ordinary text without control or formatting characters.");at+=Character.charCount(c);}
        return clean;
    }
    private static JsonArray list(JsonObject o,String key,int max)throws IOException{JsonElement e=o.get(key);if(e==null||!e.isJsonArray()||e.getAsJsonArray().size()>max)throw new IOException("Relay list limit");return e.getAsJsonArray();}
    private static JsonObject object(JsonElement e)throws IOException{if(e==null||!e.isJsonObject())throw new IOException("Expected relay object");return e.getAsJsonObject();}
    public static Event parse(String text)throws IOException{
        if(text==null||text.length()>MAX_IN)throw new IOException("Relay frame limit");JsonObject o=StrictJson.object(text.getBytes(StandardCharsets.UTF_8),MAX_IN);String type=StrictJson.text(o,"t",16);
        return switch(type){
            case "challenge"->{StrictJson.keys(o,"t","v","nonce","expires");StrictJson.integer(o,"v",1,1);String nonce=StrictJson.text(o,"nonce",43);try{if(!nonce.matches("[A-Za-z0-9_-]{43}")||Base64.getUrlDecoder().decode(nonce).length!=32)throw new IllegalArgumentException();}catch(IllegalArgumentException invalid){throw new IOException("Invalid relay nonce");}yield new Challenge(nonce,StrictJson.integer(o,"expires",1,4102444800000L));}
            case "ready"->{StrictJson.keys(o,"t","v","uuid","name");StrictJson.integer(o,"v",1,1);yield new Ready(account(o),name(o));}
            case "presence"->{StrictJson.keys(o,"t","room","people");String room=room(StrictJson.text(o,"room",32));ArrayList<RelayPerson> people=new ArrayList<>();Set<UUID> ids=new HashSet<>();for(var raw:list(o,"people",128)){var p=object(raw);StrictJson.keys(p,"uuid","name","look");UUID id=account(p);if(!ids.add(id))throw new IOException("Duplicate relay identity");people.add(new RelayPerson(id,name(p),look(object(p.get("look")))));}yield new Presence(room,people);}
            case "chat"->{StrictJson.keys(o,"t","room","id","uuid","name","text","at");String room=room(StrictJson.text(o,"room",32)),id=StrictJson.text(o,"id",36);uuid(id);String value=StrictJson.text(o,"text",240);try{if(!chatText(value).equals(value))throw new IllegalArgumentException();}catch(IllegalArgumentException invalid){throw new IOException("Invalid relay chat");}yield new Chat(room,new RelayChat(id,account(o),name(o),value,StrictJson.integer(o,"at",0,4102444800000L)));}
            case "boards"->{StrictJson.keys(o,"t","industry","flight");ArrayList<RelayBoards.Industry> industry=new ArrayList<>();ArrayList<RelayBoards.Flight> flight=new ArrayList<>();Set<UUID> ids=new HashSet<>();for(var raw:list(o,"industry",50)){var row=object(raw);StrictJson.keys(row,"uuid","name","tier","log");UUID id=account(row);if(!ids.add(id))throw new IOException("Duplicate board account");var n=row.get("log");if(n==null||!n.isJsonPrimitive()||!n.getAsJsonPrimitive().isNumber())throw new IOException("Invalid board magnitude");double log=n.getAsDouble();if(!Double.isFinite(log)||Math.abs(log)>1e12)throw new IOException("Invalid board magnitude");industry.add(new RelayBoards.Industry(id,name(row),(int)StrictJson.integer(row,"tier",0,40),log));}ids.clear();for(var raw:list(o,"flight",50)){var row=object(raw);StrictJson.keys(row,"uuid","name","score");UUID id=account(row);if(!ids.add(id))throw new IOException("Duplicate flight account");flight.add(new RelayBoards.Flight(id,name(row),(int)StrictJson.integer(row,"score",0,1000000)));}yield new Boards(new RelayBoards(industry,flight));}
            case "error"->{StrictJson.keys(o,"t","code");String code=StrictJson.text(o,"code",32);if(!code.matches("[a-z0-9_-]{1,32}"))throw new IOException("Invalid relay error");yield new Failure(code);}
            case "ping"->{StrictJson.keys(o,"t");yield new Ping();}
            case "pong"->{StrictJson.keys(o,"t");yield new Pong();}
            default->throw new IOException("Unknown relay message");
        };
    }
    public static CosmeticsLook look(JsonObject o)throws IOException{StrictJson.keys(o,"hat","glasses","cape","pet");try{return new CosmeticsLook(StrictJson.text(o,"hat",40),StrictJson.text(o,"glasses",40),StrictJson.text(o,"cape",40),StrictJson.text(o,"pet",40));}catch(IllegalArgumentException invalid){throw new IOException("Unknown relay appearance");}}
    public static JsonObject type(String type){JsonObject o=new JsonObject();o.addProperty("t",type);return o;}
    public static JsonObject roomMessage(String value)throws IOException{JsonObject o=type("room");o.addProperty("room",room(value));return o;}
    public static JsonObject lookMessage(CosmeticsLook look){JsonObject o=type("look"),v=new JsonObject();v.addProperty("hat",look.hat());v.addProperty("glasses",look.glasses());v.addProperty("cape",look.cape());v.addProperty("pet",look.pet());o.add("look",v);return o;}
    public static String encode(JsonObject message)throws IOException{String value=message.toString();if(value.getBytes(StandardCharsets.UTF_8).length>MAX_OUT)throw new IOException("Relay output limit");return value;}
}
