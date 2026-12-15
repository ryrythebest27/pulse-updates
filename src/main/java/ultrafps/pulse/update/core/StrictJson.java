package ultrafps.pulse.update.core;

import com.google.gson.*;
import com.google.gson.stream.*;
import java.io.*;
import java.nio.*;
import java.nio.charset.*;
import java.util.*;

/** Small, strict JSON surface shared by the client, publisher and isolated helper. */
public final class StrictJson {
    private StrictJson() {}
    public static JsonObject object(byte[] bytes,int max)throws IOException {
        if(bytes.length>max)throw new IOException("JSON exceeds limit");
        String text=StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        try(JsonReader r=new JsonReader(new StringReader(text))){
            r.setStrictness(Strictness.STRICT);
            JsonElement value=read(r,0);
            if(!value.isJsonObject()||r.peek()!=JsonToken.END_DOCUMENT)throw new IOException("Expected one JSON object");
            return value.getAsJsonObject();
        }catch(IllegalStateException|NumberFormatException e){throw new IOException("Invalid JSON",e);}
    }
    private static JsonElement read(JsonReader r,int depth)throws IOException {
        if(depth>12)throw new IOException("JSON nesting limit");
        return switch(r.peek()){
            case BEGIN_OBJECT->{r.beginObject();JsonObject o=new JsonObject();while(r.hasNext()){String k=r.nextName();if(o.has(k)||o.size()>=40)throw new IOException("Duplicate or excessive fields");o.add(k,read(r,depth+1));}r.endObject();yield o;}
            case BEGIN_ARRAY->{r.beginArray();JsonArray a=new JsonArray();while(r.hasNext()){if(a.size()>=100)throw new IOException("Excessive array");a.add(read(r,depth+1));}r.endArray();yield a;}
            case STRING->new JsonPrimitive(r.nextString());
            case NUMBER->{String n=r.nextString();if(n.length()>40)throw new IOException("Number exceeds limit");yield new JsonPrimitive(new java.math.BigDecimal(n));}
            case BOOLEAN->new JsonPrimitive(r.nextBoolean());
            case NULL->{r.nextNull();yield JsonNull.INSTANCE;}
            default->throw new IOException("Invalid JSON token");
        };
    }
    public static void keys(JsonObject o,String...expected)throws IOException {
        if(!o.keySet().equals(Set.of(expected)))throw new IOException("Unexpected JSON fields");
    }
    public static String text(JsonObject o,String key,int max)throws IOException {
        JsonElement e=o.get(key);
        if(e==null||!e.isJsonPrimitive()||!e.getAsJsonPrimitive().isString())throw new IOException("Expected text: "+key);
        String v=e.getAsString();if(v.length()>max||v.indexOf('\0')>=0)throw new IOException("Text exceeds limit: "+key);return v;
    }
    public static long integer(JsonObject o,String key,long min,long max)throws IOException {
        JsonElement e=o.get(key);
        if(e==null||!e.isJsonPrimitive()||!e.getAsJsonPrimitive().isNumber())throw new IOException("Expected integer: "+key);
        try{long v=e.getAsBigDecimal().longValueExact();if(v<min||v>max)throw new ArithmeticException();return v;}catch(ArithmeticException ex){throw new IOException("Invalid integer: "+key);}
    }
}
