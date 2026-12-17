package ultrafps.pulse.phone.clips;

import com.google.gson.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.MemoryCacheImageInputStream;
import ultrafps.pulse.update.core.StrictJson;

/** Strict bounded protocol for the pinned, local video helper. No commands come from webpages. */
public final class ClipVideoWire {
    public static final int MAX_IMAGE=1_048_576,MAX_JSON=4096,MAX_FRAME=1280*720*4+9;
    public record Reply(JsonObject json,BufferedImage image){}
    private static final Set<String> KEYS=Set.of("v","state","code","id","width","height","fps","frames","durationUs","codec","audio","audioRequested","audioCode","percent","timestampUs","requestedMs","hresult");
    private ClipVideoWire(){}
    public static Reply read(DataInputStream in)throws IOException{
        int n=in.readInt();if(n<2||n>MAX_IMAGE+1)throw new IOException("Video reply length");
        int kind=in.readUnsignedByte();byte[] data=in.readNBytes(n-1);if(data.length!=n-1)throw new EOFException("Truncated video reply");
        if(kind==2){
            JsonObject o=StrictJson.object(data,MAX_JSON);if(o.size()>KEYS.size()||!KEYS.containsAll(o.keySet()))throw new IOException("Video reply fields");
            StrictJson.integer(o,"v",1,1);String state=StrictJson.text(o,"state",12),code=StrictJson.text(o,"code",64);
            if(!Set.of("ready","progress","complete","error").contains(state)||!code.matches("[a-z0-9-]{1,64}"))throw new IOException("Video reply state");
            for(var e:o.entrySet())if(!e.getValue().isJsonPrimitive())throw new IOException("Nested video reply");
            return new Reply(o,null);
        }
        if(kind!=1||data.length<33||data.length>MAX_IMAGE)throw new IOException("Video preview kind");
        byte[] signature={(byte)137,80,78,71,13,10,26,10};for(int i=0;i<8;i++)if(data[i]!=signature[i])throw new IOException("Video preview format");
        ImageReader png=ImageIO.getImageReadersByFormatName("png").next();
        try(var stream=new MemoryCacheImageInputStream(new ByteArrayInputStream(data))){
            png.setInput(stream,true,true);int w=png.getWidth(0),h=png.getHeight(0);if(w<1||w>360||h<1||h>640||(long)w*h>230400)throw new IOException("Video preview dimensions");
            BufferedImage image=png.read(0);if(image==null)throw new IOException("Video preview decode");return new Reply(null,image);
        }finally{png.dispose();}
    }
    public static boolean bool(JsonObject o,String key)throws IOException{var e=o.get(key);if(e==null||!e.isJsonPrimitive()||!e.getAsJsonPrimitive().isBoolean())throw new IOException("Video boolean "+key);return e.getAsBoolean();}
    public static void frame(DataOutputStream out,long micros,byte[] bgra,int width,int height)throws IOException{
        if(width<16||height<16||width>1280||height>1280||(width&1)!=0||(height&1)!=0||(long)width*height>921600||bgra==null||bgra.length!=width*height*4||micros<0||micros>=120_000_000L)throw new IOException("Video frame bounds");
        out.writeInt(bgra.length+9);out.writeByte(1);out.writeLong(micros);out.write(bgra);out.flush();
    }
    public static void finish(DataOutputStream out,long micros)throws IOException{if(micros<100_000||micros>120_000_000)throw new IOException("Video finish bounds");out.writeInt(9);out.writeByte(2);out.writeLong(micros);out.flush();}
    public static void seek(DataOutputStream out,long millis)throws IOException{if(millis<0||millis>=120_000)throw new IOException("Video seek bounds");out.writeInt(9);out.writeByte(4);out.writeLong(millis);out.flush();}
    public static void cancel(DataOutputStream out)throws IOException{out.writeInt(1);out.writeByte(3);out.flush();}
}
