package ultrafps.pulse.chess;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

/** Small, bounded frames for the phone relay's 2,000-character signalling limit. */
public final class ChessWire {
    public static final int CHUNK=1250,MAX_PARTS=96,MAX_TEXT=131072;
    private ChessWire(){}
    public static List<String> encode(String json)throws IOException{
        byte[] raw=json.getBytes(StandardCharsets.UTF_8);if(raw.length>MAX_TEXT)throw new IOException("Chess state exceeds limit");
        var bytes=new ByteArrayOutputStream();try(var zip=new GZIPOutputStream(bytes)){zip.write(raw);}
        String encoded=Base64.getEncoder().encodeToString(bytes.toByteArray());var parts=new ArrayList<String>();
        for(int i=0;i<encoded.length();i+=CHUNK)parts.add(encoded.substring(i,Math.min(encoded.length(),i+CHUNK)));
        if(parts.size()>MAX_PARTS)throw new IOException("Too many chess frames");return parts;
    }
    public static String decode(List<String> parts)throws IOException{
        if(parts.isEmpty()||parts.size()>MAX_PARTS)throw new IOException("Invalid chess frames");StringBuilder joined=new StringBuilder();
        for(String p:parts){if(p==null||p.length()>CHUNK)throw new IOException("Invalid chess frame");joined.append(p);}
        byte[] compressed;try{compressed=Base64.getDecoder().decode(joined.toString());}catch(IllegalArgumentException e){throw new IOException("Invalid chess encoding",e);}
        try(var input=new GZIPInputStream(new ByteArrayInputStream(compressed))){byte[] raw=input.readNBytes(MAX_TEXT+1);if(raw.length>MAX_TEXT||input.read()!=-1)throw new IOException("Chess state exceeds limit");return new String(raw,StandardCharsets.UTF_8);}
    }
}
