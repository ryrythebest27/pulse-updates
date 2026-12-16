package ultrafps.pulse.phone.apps.party;

import com.google.gson.*;
import java.util.*;

/** Only these DTOs may cross the relay. The authoritative host object has no serializer here. */
public final class PartyWire {
    private static final Gson JSON=new Gson();
    private PartyWire(){}
    public static JsonObject base(String type,String party){JsonObject o=new JsonObject();o.addProperty("v",1);o.addProperty("t",type);o.addProperty("party",party);return o;}
    public static JsonObject invite(PartyInvite i){i.validate();var o=base("invite",i.party);o.add("invite",JSON.toJsonTree(i));return o;}
    public static JsonObject state(PartyView v){v.validate();var o=base("state",v.party);o.add("view",JSON.toJsonTree(v));return o;}
    public static JsonObject command(String party,PartyCommand c){c.validate();var o=base("command",party);o.add("command",JSON.toJsonTree(c));return o;}
    public static String header(JsonObject body){
        if(body==null||body.toString().length()>12000||integer(body,"v",1,1)!=1||!PartyHost.uuid(text(body,"party",36)))throw new IllegalArgumentException("Invalid party frame");String type=text(body,"t",16);Set<String> keys=switch(type){case "invite"->Set.of("v","t","party","invite");case "answer"->Set.of("v","t","party","token","accept");case "command"->Set.of("v","t","party","command");case "state"->Set.of("v","t","party","view");case "sync"->Set.of("v","t","party");case "depart"->Set.of("v","t","party","token");case "closed"->Set.of("v","t","party","reason");default->throw new IllegalArgumentException("Unknown party message");};if(!body.keySet().equals(keys))throw new IllegalArgumentException("Unknown party message fields");return type;
    }
    public static PartyInvite readInvite(JsonObject body){var o=object(body,"invite");keys(o,"token","party","host","to","hostName","expires");integer(o,"expires",0,4102444800000L);for(String key:List.of("token","party","host","to","hostName"))text(o,key,key.equals("hostName")?24:36);PartyInvite i=JSON.fromJson(o,PartyInvite.class);i.validate();return i;}
    public static PartyCommand readCommand(JsonObject body){var o=object(body,"command");keys(o,"id","kind","sequence","card","color","target","uno","ready");text(o,"id",36);text(o,"kind",12);integer(o,"sequence",1,1_000_000_000L);integer(o,"card",-1,107);integer(o,"color",0,3);integer(o,"target",-1,7);bool(o,"uno");bool(o,"ready");var c=JSON.fromJson(o,PartyCommand.class);c.validate();return c;}
    public static PartyView readView(JsonObject body){
        var o=object(body,"view");keys(o,"party","host","recipient","phase","event","ackId","ackResult","revision","ackSequence","nextSequence","seats","hand","legal","self","turn","top","color","direction","winner","deckCount","discardCount","ownDrawn","catchable","round","waitingFor","canDraw","canPass","canUno");
        for(String key:List.of("party","host","recipient","phase","event","ackId","ackResult"))text(o,key,key.equals("event")?160:64);
        for(String key:List.of("revision","ackSequence","nextSequence","self","turn","top","color","direction","winner","deckCount","discardCount","ownDrawn","catchable","waitingFor"))integer(o,key,-1,1_000_000_001L);
        integer(o,"round",0,Integer.MAX_VALUE);
        for(String key:List.of("canDraw","canPass","canUno"))bool(o,key);
        if(!o.get("seats").isJsonArray()||o.getAsJsonArray("seats").size()>8)throw new IllegalArgumentException("Invalid party seats");for(JsonElement e:o.getAsJsonArray("seats")){if(!e.isJsonObject())throw new IllegalArgumentException("Invalid seat");var s=e.getAsJsonObject();keys(s,"name","bot","ready","connected","count");text(s,"name",24);integer(s,"count",0,108);bool(s,"bot");bool(s,"ready");bool(s,"connected");}
        for(String key:List.of("hand","legal")){if(!o.get(key).isJsonArray()||o.getAsJsonArray(key).size()>108)throw new IllegalArgumentException("Invalid private cards");for(JsonElement card:o.getAsJsonArray(key)){if(!card.isJsonPrimitive()||!card.getAsJsonPrimitive().isNumber())throw new IllegalArgumentException("Invalid card ID");try{int n=card.getAsBigDecimal().intValueExact();if(n<0||n>107)throw new ArithmeticException();}catch(ArithmeticException invalid){throw new IllegalArgumentException("Invalid card ID");}}}
        var v=JSON.fromJson(o,PartyView.class);v.validate();return v;
    }
    private static void keys(JsonObject o,String...keys){if(!o.keySet().equals(Set.of(keys)))throw new IllegalArgumentException("Unexpected private party fields");}
    private static JsonObject object(JsonObject o,String key){if(!o.has(key)||!o.get(key).isJsonObject())throw new IllegalArgumentException("Expected party object");return o.getAsJsonObject(key);}
    public static String text(JsonObject o,String key,int max){var v=o.get(key);if(v==null||!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isString()||v.getAsString().length()>max)throw new IllegalArgumentException("Expected party text");return v.getAsString();}
    public static boolean bool(JsonObject o,String key){var v=o.get(key);if(v==null||!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isBoolean())throw new IllegalArgumentException("Expected party boolean");return v.getAsBoolean();}
    public static long integer(JsonObject o,String key,long min,long max){var v=o.get(key);if(v==null||!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isNumber())throw new IllegalArgumentException("Expected party integer");try{long n=v.getAsBigDecimal().longValueExact();if(n<min||n>max)throw new ArithmeticException();return n;}catch(ArithmeticException invalid){throw new IllegalArgumentException("Invalid party integer");}}
}
