package ultrafps.pulse.phone.clips;

import com.google.gson.*;
import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import ultrafps.pulse.update.core.StrictJson;

/** Extracts only the reviewed first-party encoder packaged inside Pulse. Never downloads executable code. */
public final class ClipVideoBundle {
    private ClipVideoBundle(){}
    public static boolean supported(){return System.getProperty("os.name","").startsWith("Windows")&&Set.of("amd64","x86_64").contains(System.getProperty("os.arch",""));}
    private static byte[] resource(String name,int cap)throws IOException{
        try(var in=ClipVideoBundle.class.getResourceAsStream("/assets/pulse/video/"+name)){if(in==null)throw new FileNotFoundException("Video recorder is not packaged");byte[] bytes=in.readNBytes(cap+1);if(bytes.length>cap)throw new IOException("Video resource bound");return bytes;}
    }
    private static String hash(byte[] b){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));}catch(GeneralSecurityException impossible){throw new AssertionError(impossible);}}
    private static Path dir(Path path)throws IOException{if(Files.isSymbolicLink(path))throw new IOException("Linked video directory");if(!Files.exists(path,LinkOption.NOFOLLOW_LINKS))Files.createDirectory(path);if(!Files.isDirectory(path,LinkOption.NOFOLLOW_LINKS)||!path.toRealPath().equals(path))throw new IOException("Changed video directory");return path;}
    public static synchronized Path extract(Path game)throws IOException{
        if(!supported())throw new IOException("Recording needs Windows x64");byte[] raw=resource("manifest.json",4096);JsonObject m=StrictJson.object(raw,4096);
        StrictJson.keys(m,"schema","protocol","file","sha256","size");StrictJson.integer(m,"schema",1,1);StrictJson.integer(m,"protocol",1,1);
        if(!StrictJson.text(m,"file",40).equals("PulsePhoneVideo.exe"))throw new IOException("Unexpected video helper");
        String pin=StrictJson.text(m,"sha256",64);long size=StrictJson.integer(m,"size",1,2_097_152);if(!pin.matches("[a-f0-9]{64}"))throw new IOException("Video helper pin");
        byte[] helper=resource("PulsePhoneVideo.exe",2_097_152);if(helper.length!=size||!hash(helper).equals(pin))throw new IOException("Video helper integrity");
        Path parent=dir(game.toRealPath().resolve(".pulse-video-runtime"));
        try(var ch=FileChannel.open(parent.resolve(".extract.lock"),StandardOpenOption.CREATE,StandardOpenOption.READ,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);var lock=ch.lock()){
            Path folder=dir(parent.resolve(hash(raw)));Path exe=folder.resolve("PulsePhoneVideo.exe");
            try(var files=Files.list(folder)){if(files.anyMatch(p->!p.equals(exe)))throw new IOException("Unexpected files beside video helper");}
            if(Files.exists(exe,LinkOption.NOFOLLOW_LINKS)){if(Files.isSymbolicLink(exe)||!Files.isRegularFile(exe)||Files.size(exe)!=size||!hash(Files.readAllBytes(exe)).equals(pin))throw new IOException("Video helper changed");}
            else{Path temp=folder.resolve(UUID.randomUUID()+".tmp");try{Files.write(temp,helper,StandardOpenOption.CREATE_NEW);Files.move(temp,exe,StandardCopyOption.ATOMIC_MOVE);}finally{Files.deleteIfExists(temp);}}
            return exe;
        }
    }
    public static Path accountRoot(Path config,UUID account)throws IOException{Path base=dir(config.toRealPath().resolve("pulse-clips"));return dir(base.resolve(account.toString()));}
    public static Path file(Path root,String id)throws IOException{if(!ClipsState.uuid(id))throw new IOException("Invalid clip identifier");Path base=root.toRealPath();if(!base.equals(root.toAbsolutePath().normalize())||Files.isSymbolicLink(root))throw new IOException("Clip folder changed");Path file=base.resolve(id+".mp4");if(!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.isSymbolicLink(file)||!file.toRealPath().equals(file)||Files.size(file)<32||Files.size(file)>ClipsState.MAX_BYTES)throw new IOException("Clip is unavailable");return file;}
}
