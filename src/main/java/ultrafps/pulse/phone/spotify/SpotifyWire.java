package ultrafps.pulse.phone.spotify;

import com.google.gson.*;
import java.util.Set;

/** Small exact schemas; no supplied titles, OAuth data, HTML or media. */
public final class SpotifyWire {
    public record Packet(String type,String id,SpotifyState.Invite invite){}
    private SpotifyWire(){}
    public static JsonObject message(String type,String id){if(!SpotifyState.uuid(id)||!Set.of("invite","received","opened","dismissed").contains(type))throw new IllegalArgumentException("Spotify message");var o=new JsonObject();o.addProperty("v",1);o.addProperty("type",type);o.addProperty("id",id);return o;}
    public static JsonObject invite(SpotifyState.Invite i){i.validate();var o=message("invite",i.id);o.addProperty("from",i.from);o.addProperty("to",i.to);o.addProperty("url",i.url);o.addProperty("created",i.created);o.addProperty("expires",i.expires);return o;}
    public static Packet parse(JsonObject o){
        if(o==null||o.toString().length()>2048)throw new IllegalArgumentException("Spotify packet size");String type=text(o,"type",16),id=text(o,"id",36);if(!SpotifyState.uuid(id)||integer(o,"v")!=1)throw new IllegalArgumentException("Spotify packet version");
        if(type.equals("invite")){
            if(!o.keySet().equals(Set.of("v","type","id","from","to","url","created","expires")))throw new IllegalArgumentException("Spotify invite fields");
            var i=new SpotifyState.Invite();i.id=id;i.from=text(o,"from",10);i.to=text(o,"to",10);i.url=text(o,"url",SpotifyLinks.MAX);i.created=integer(o,"created");i.expires=integer(o,"expires");i.validate();return new Packet(type,id,i);
        }
        if(!Set.of("received","opened","dismissed").contains(type)||!o.keySet().equals(Set.of("v","type","id")))throw new IllegalArgumentException("Spotify acknowledgment fields");return new Packet(type,id,null);
    }
    private static String text(JsonObject o,String key,int max){var v=o.get(key);if(v==null||!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isString())throw new IllegalArgumentException("Spotify text field");String s=v.getAsString();if(s.length()>max)throw new IllegalArgumentException("Spotify text length");return s;}
    private static long integer(JsonObject o,String key){var v=o.get(key);if(v==null||!v.isJsonPrimitive()||!v.getAsJsonPrimitive().isNumber()||!v.getAsString().matches("0|[1-9][0-9]{0,14}"))throw new IllegalArgumentException("Spotify numeric field");return v.getAsLong();}
}
