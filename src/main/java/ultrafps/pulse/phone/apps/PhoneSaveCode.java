package ultrafps.pulse.phone.apps;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Game progress, including shared-match IDs; excludes the contact book, messages and credentials. */
public final class PhoneSaveCode {
    private static final int MAX_CODE=2*1024*1024;
    private static final Gson JSON=new Gson();
    private PhoneSaveCode(){}
    private static String checksum(byte[] bytes)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes),0,12);}
    public static String encode(PhoneGameState state){
        state.validate();
        try{
            JsonObject progress=JSON.toJsonTree(state).getAsJsonObject();
            // Active listening invitations are private contact data, not game progress.
            // They remain in the local autosave and never travel in a copy/paste code.
            progress.remove("spotify");
            byte[] raw=JSON.toJson(progress).getBytes(StandardCharsets.UTF_8);
            if(raw.length>LocalSaveFile.MAX_BYTES)throw new IllegalArgumentException("Save is too large");
            ByteArrayOutputStream buffer=new ByteArrayOutputStream();
            try(DeflaterOutputStream zip=new DeflaterOutputStream(buffer)){zip.write(raw);}
            byte[] packed=buffer.toByteArray();String code="PULSE1."+Base64.getUrlEncoder().withoutPadding().encodeToString(packed)+"."+checksum(packed);
            if(code.length()>MAX_CODE)throw new IllegalArgumentException("Save code is too large");return code;
        }catch(IllegalArgumentException invalid){throw invalid;}catch(Exception failed){throw new IllegalArgumentException("Could not create save code",failed);}
    }
    public static PhoneGameState decode(String code){
        if(code==null||code.length()>MAX_CODE)throw new IllegalArgumentException("Save code is too large");
        try{
            String[] parts=code.strip().split("\\.",-1);
            if(parts.length!=3||!parts[0].equals("PULSE1")||!parts[2].matches("[0-9a-f]{24}"))throw new IllegalArgumentException("Use a Pulse game save code");
            byte[] packed=Base64.getUrlDecoder().decode(parts[1]);
            if(!checksum(packed).equals(parts[2]))throw new IllegalArgumentException("Save code is incomplete or damaged");
            byte[] raw;try(InflaterInputStream zip=new InflaterInputStream(new ByteArrayInputStream(packed))){raw=zip.readNBytes(LocalSaveFile.MAX_BYTES+1);}
            if(raw.length>LocalSaveFile.MAX_BYTES)throw new IllegalArgumentException("Save expands beyond its limit");
            JsonElement parsed=JsonParser.parseString(BoundedJson.check(new String(raw,StandardCharsets.UTF_8)));
            if(!parsed.isJsonObject())throw new IllegalArgumentException("Save must be an object");
            JsonObject progress=parsed.getAsJsonObject();progress.remove("spotify");
            PhoneGameState state=JSON.fromJson(progress,PhoneGameState.class);
            if(state==null)throw new IllegalArgumentException("Empty save");state.validate();return state;
        }catch(IllegalArgumentException invalid){throw invalid;}catch(Exception failed){throw new IllegalArgumentException("Could not read this save code",failed);}
    }
}
