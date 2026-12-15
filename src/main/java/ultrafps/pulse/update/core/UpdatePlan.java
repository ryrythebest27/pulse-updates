package ultrafps.pulse.update.core;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public record UpdatePlan(Path mods,String oldName,String oldHash,long processId,long expires,byte[] manifest) {
    public byte[] bytes(){
        JsonObject o=new JsonObject();o.addProperty("schema",1);o.addProperty("mods",mods.toString());o.addProperty("oldName",oldName);o.addProperty("oldHash",oldHash);o.addProperty("processId",processId);o.addProperty("expires",expires);o.addProperty("manifest",Base64.getEncoder().encodeToString(manifest));
        return o.toString().getBytes(StandardCharsets.UTF_8);
    }
    public static UpdatePlan read(Path file,String expectedHash)throws IOException {
        byte[] bytes=SafeUpdateFiles.read(file,40*1024);
        try{if(!expectedHash.matches("[0-9a-f]{64}")||!HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(bytes)).equals(expectedHash))throw new IOException("Update plan changed");}catch(java.security.NoSuchAlgorithmException e){throw new AssertionError(e);}
        JsonObject o=StrictJson.object(bytes,40*1024);
        StrictJson.keys(o,"schema","mods","oldName","oldHash","processId","expires","manifest");StrictJson.integer(o,"schema",1,1);
        Path mods=Path.of(StrictJson.text(o,"mods",2000)).toAbsolutePath().normalize();
        if(!mods.equals(mods.toRealPath()))throw new IOException("Mods directory changed");
        String name=StrictJson.text(o,"oldName",160),hash=StrictJson.text(o,"oldHash",64);
        SafeUpdateFiles.child(mods,name);
        if(!name.endsWith(".jar")||!hash.matches("[0-9a-f]{64}"))throw new IOException("Invalid installed JAR");
        long pid=StrictJson.integer(o,"processId",1,Long.MAX_VALUE),expires=StrictJson.integer(o,"expires",1,Long.MAX_VALUE);
        long now=System.currentTimeMillis();if(expires<now||expires-now>16*60_000L)throw new IOException("Update plan expired");
        byte[] manifest;try{manifest=Base64.getDecoder().decode(StrictJson.text(o,"manifest",34*1024));}catch(IllegalArgumentException e){throw new IOException("Invalid manifest encoding",e);}
        if(manifest.length>SignedRelease.MAX_MANIFEST)throw new IOException("Manifest exceeds limit");
        return new UpdatePlan(mods,name,hash,pid,expires,manifest);
    }
}
