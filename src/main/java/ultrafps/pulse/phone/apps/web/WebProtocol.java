package ultrafps.pulse.phone.apps.web;

import com.google.gson.*;
import ultrafps.pulse.update.core.StrictJson;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.imageio.*;
import javax.imageio.stream.*;

/** Bounded framing for browser-only PNGs and fixed status codes. */
public final class WebProtocol {
    public static final int WIDTH=560,HEIGHT=936,MAX_FRAME=4*1024*1024,MAX_COMMAND=4096;
    public record Frame(BufferedImage image,String state,String code){}
    private WebProtocol(){}
    public static String uploadTicket(String state,String code){return "ready".equals(state)&&code!=null&&code.matches("upload-[0-9a-f]{32}")?code.substring(7):"";}
    public static Frame read(DataInputStream input)throws IOException {
        int size=input.readInt();if(size<2||size>MAX_FRAME)throw new IOException("Browser frame length");
        byte[] packet=input.readNBytes(size);if(packet.length!=size)throw new EOFException("Incomplete browser frame");
        if(packet[0]==2){byte[] bytes=Arrays.copyOfRange(packet,1,size);JsonObject o=StrictJson.object(bytes,4096);StrictJson.keys(o,"state","code");String state=StrictJson.text(o,"state",16),code=StrictJson.text(o,"code",64);if(!Set.of("loading","ready","error","blocked").contains(state)||!code.matches("[a-z0-9-]{1,64}"))throw new IOException("Browser status");return new Frame(null,state,code);}
        if(packet[0]!=1)throw new IOException("Unknown browser frame");
        byte[] signature={(byte)137,80,78,71,13,10,26,10};for(int i=0;i<8;i++)if(size<=i+1||packet[i+1]!=signature[i])throw new IOException("Browser image must be PNG");
        ImageReader reader=ImageIO.getImageReadersByFormatName("png").next();
        try(ImageInputStream image=new MemoryCacheImageInputStream(new ByteArrayInputStream(packet,1,size-1))){reader.setInput(image,true,true);if(reader.getWidth(0)!=WIDTH||reader.getHeight(0)!=HEIGHT)throw new IOException("Unexpected browser image dimensions");BufferedImage value=reader.read(0);if(value==null)throw new IOException("Empty browser image");return new Frame(value,"","");}finally{reader.dispose();}
    }
    public static void write(DataOutputStream out,JsonObject command)throws IOException {
        byte[] bytes=command.toString().getBytes(StandardCharsets.UTF_8);if(bytes.length<1||bytes.length>MAX_COMMAND)throw new IOException("Browser command size");out.writeInt(bytes.length);out.write(bytes);out.flush();
    }
    public static JsonObject command(String name){if(!Set.of("ping","quit","back","reload","route","search","view","mute","text","key","click","wheel","upload").contains(name))throw new IllegalArgumentException("Browser command");JsonObject o=new JsonObject();o.addProperty("cmd",name);return o;}
}
