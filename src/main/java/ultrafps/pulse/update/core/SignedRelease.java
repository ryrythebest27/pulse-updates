package ultrafps.pulse.update.core;

import com.google.gson.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.*;
import java.util.*;
import java.util.jar.*;

public record SignedRelease(String version,String fileName,URI url,String sha256,long size,long releasedAt,String notes) {
    public static final int MAX_MANIFEST=24*1024;
    public static final long MAX_JAR=192L*1024*1024;
    public static final String REPOSITORY="ryrythebest27/pulse-updates";
    public static final URI MANIFEST=URI.create("https://raw.githubusercontent.com/"+REPOSITORY+"/main/pulse-update.json");
    public static SignedRelease verify(byte[] envelope,PublicKey key)throws IOException,GeneralSecurityException {
        JsonObject outer=StrictJson.object(envelope,MAX_MANIFEST);StrictJson.keys(outer,"signed","signature");
        byte[] data,sig;
        try{data=Base64.getDecoder().decode(StrictJson.text(outer,"signed",20*1024));sig=Base64.getDecoder().decode(StrictJson.text(outer,"signature",100));}catch(IllegalArgumentException e){throw new IOException("Invalid signature encoding",e);}
        if(sig.length!=64||data.length>15*1024)throw new IOException("Invalid signature size");
        Signature check=Signature.getInstance("Ed25519");check.initVerify(key);check.update(data);
        if(!check.verify(sig))throw new SignatureException("Release signature did not verify");
        JsonObject p=StrictJson.object(data,15*1024);
        StrictJson.keys(p,"schema","modId","minecraft","version","fileName","url","sha256","size","releasedAt","notes");
        if(StrictJson.integer(p,"schema",1,1)!=1||!StrictJson.text(p,"modId",20).equals("pulse")||!StrictJson.text(p,"minecraft",20).equals("26.3"))throw new IOException("Incompatible release");
        String version=StrictJson.text(p,"version",80);new ReleaseVersion(version);
        String file=StrictJson.text(p,"fileName",120);
        if(!file.equals("pulse-"+version+"+26.3.jar"))throw new IOException("Unexpected release file name");
        String u=StrictJson.text(p,"url",500);
        String expected="https://github.com/"+REPOSITORY+"/releases/download/v"+version+"/"+file;
        if(!u.equals(expected))throw new IOException("Unexpected release URL");
        String hash=StrictJson.text(p,"sha256",64);if(!hash.matches("[0-9a-f]{64}"))throw new IOException("Invalid release hash");
        long size=StrictJson.integer(p,"size",1024,MAX_JAR),time=StrictJson.integer(p,"releasedAt",1700000000L,4102444800L);
        String notes=StrictJson.text(p,"notes",3000);if(notes.chars().anyMatch(c->c<32&&c!='\n'&&c!='\r'&&c!='\t'))throw new IOException("Invalid release notes");
        return new SignedRelease(version,file,URI.create(u),hash,size,time,notes);
    }
    public static PublicKey publicKey(String base64)throws GeneralSecurityException {
        return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(base64)));
    }
    public static String hash(Path path)throws IOException {
        try{MessageDigest d=MessageDigest.getInstance("SHA-256");try(var in=Files.newInputStream(path,LinkOption.NOFOLLOW_LINKS)){byte[] b=new byte[64*1024];int n;while((n=in.read(b))!=-1)d.update(b,0,n);}return HexFormat.of().formatHex(d.digest());}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    public void checkJar(Path file)throws IOException {
        if(Files.isSymbolicLink(file)||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.size(file)!=size||!hash(file).equals(sha256))throw new IOException("Release file does not match its signature");
        jarVersion(file,version);
    }
    public static String jarVersion(Path file,String expected)throws IOException {
        try(JarFile jar=new JarFile(file.toFile(),true)){
            Set<String> names=new HashSet<>();long total=0;var entries=jar.entries();
            while(entries.hasMoreElements()){
                var e=entries.nextElement();String n=e.getName();
                if(!names.add(n)||names.size()>30000||n.startsWith("/")||n.contains("\\")||Arrays.asList(n.split("/")).contains(".."))throw new IOException("Unsafe JAR entries");
                if(e.getSize()<0||e.getSize()>128L*1024*1024||(total+=e.getSize())>300L*1024*1024)throw new IOException("Oversized JAR contents");
            }
            var meta=jar.getJarEntry("fabric.mod.json");if(meta==null||meta.getSize()>64*1024)throw new IOException("Missing mod metadata");
            JsonObject p;try(var in=jar.getInputStream(meta)){p=StrictJson.object(in.readNBytes(64*1024+1),64*1024);}
            if(!StrictJson.text(p,"id",30).equals("pulse"))throw new IOException("Not a Pulse mod");
            if(!p.has("depends")||!p.get("depends").isJsonObject()||!Set.of("26.3","~26.3").contains(StrictJson.text(p.getAsJsonObject("depends"),"minecraft",30)))throw new IOException("Wrong Minecraft dependency");
            String version=StrictJson.text(p,"version",80);new ReleaseVersion(version);
            if(expected!=null&&!version.equals(expected))throw new IOException("Wrong Pulse version");
            return version;
        }
    }
}
