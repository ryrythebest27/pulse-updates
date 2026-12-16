package ultrafps.pulse.phone.apps.web;

import com.google.gson.*;
import ultrafps.pulse.update.core.StrictJson;
import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

/** Extract only the signed client's fixed helper bundle; no downloads or user-configured executables. */
public final class WebBundle {
    private static final Set<String> NAMES=Set.of("PulsePhoneWeb.exe","Microsoft.Web.WebView2.Core.dll","Microsoft.Web.WebView2.WinForms.dll","WebView2Loader.dll","WebView2-LICENSE.txt","WebView2-NOTICE.txt");
    private static final Map<String,String> MICROSOFT=Map.of("Microsoft.Web.WebView2.Core.dll","e0d7ce1a7cd11f5ba3ca15986eef8fee405b40b72aa69d0fa98030baa910b9e7","Microsoft.Web.WebView2.WinForms.dll","8427511721a4cb7ada8d0e4466a46ef34106a20f9dfdf51f3ff0b12d969ec494","WebView2Loader.dll","aab9cedc175f7c4173a864e4d8b5708ccde7a2bd5fd07ea7365e85944e6aaff3");
    private WebBundle(){}
    private static byte[] resource(String name,int max)throws IOException {
        try(var in=WebBundle.class.getResourceAsStream("/assets/pulse/web/"+name)){if(in==null)throw new FileNotFoundException("Web apps are not installed in this build");byte[] bytes=in.readNBytes(max+1);if(bytes.length>max)throw new IOException("Web browser bundle limit");return bytes;}
    }
    static String hash(byte[] data){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}}
    private static Path directory(Path path)throws IOException {
        if(Files.isSymbolicLink(path))throw new IOException("Linked web browser directory");if(!Files.exists(path,LinkOption.NOFOLLOW_LINKS))Files.createDirectory(path);if(!Files.isDirectory(path,LinkOption.NOFOLLOW_LINKS)||!path.toRealPath().equals(path))throw new IOException("Changed web browser directory");return path;
    }
    public static synchronized Path extract(Path game)throws IOException {
        if(!System.getProperty("os.name").startsWith("Windows")||!System.getProperty("os.arch").matches("amd64|x86_64"))throw new IOException("These web apps need Windows x64 and Microsoft WebView2 Runtime");
        byte[] manifest=resource("manifest.json",16384);JsonObject root=StrictJson.object(manifest,16384);StrictJson.keys(root,"schema","sdk","width","height","files");StrictJson.integer(root,"schema",1,1);StrictJson.integer(root,"width",WebProtocol.WIDTH,WebProtocol.WIDTH);StrictJson.integer(root,"height",WebProtocol.HEIGHT,WebProtocol.HEIGHT);if(!StrictJson.text(root,"sdk",30).equals("1.0.4402.50"))throw new IOException("Unreviewed web runtime SDK");
        JsonObject entries=root.getAsJsonObject("files");if(entries==null||!entries.keySet().equals(NAMES))throw new IOException("Unexpected browser bundle files");
        Path parent=directory(game.toRealPath().resolve(".pulse-web-runtime"));
        try(var channel=FileChannel.open(parent.resolve(".extract.lock"),StandardOpenOption.CREATE,StandardOpenOption.READ,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);var lock=channel.lock()){
        // Previous hosts inherited an incomplete Windows environment and could leave a
        // literal %SystemDrive% cache beside the helper. Keep that directory untouched.
        Path layout=directory(parent.resolve("host-v2"));
        Path out=directory(layout.resolve(hash(manifest)));
        try(var list=Files.list(out)){for(Path child:list.limit(NAMES.size()+1).toList())if(!NAMES.contains(child.getFileName().toString()))throw new IOException("Unexpected files beside browser helper");}
        for(String name:NAMES){JsonObject e=entries.getAsJsonObject(name);StrictJson.keys(e,"sha256","size");String expected=StrictJson.text(e,"sha256",64);long size=StrictJson.integer(e,"size",1,2*1024*1024);if(!expected.matches("[0-9a-f]{64}")||MICROSOFT.containsKey(name)&&!MICROSOFT.get(name).equals(expected))throw new IOException("Browser dependency pin changed");
            byte[] bytes=resource(name,2*1024*1024);if(bytes.length!=size||!hash(bytes).equals(expected))throw new IOException("Browser resource hash mismatch");Path target=out.resolve(name);
            if(Files.exists(target,LinkOption.NOFOLLOW_LINKS)){if(Files.isSymbolicLink(target)||!Files.isRegularFile(target,LinkOption.NOFOLLOW_LINKS)||Files.size(target)!=size||!hash(Files.readAllBytes(target)).equals(expected))throw new IOException("Browser helper files changed");}
            else{Path temp=out.resolve(name+"."+UUID.randomUUID()+".tmp");try(var file=FileChannel.open(temp,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS)){ByteBuffer buffer=ByteBuffer.wrap(bytes);while(buffer.hasRemaining())file.write(buffer);file.force(true);}try{Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE);}finally{Files.deleteIfExists(temp);}}
        }return out.resolve("PulsePhoneWeb.exe");}
    }
    public static Path profile(Path config,UUID account,String app)throws IOException {
        if(!Set.of("tiktok","krillion").contains(app))throw new IllegalArgumentException("Web app");Path root=directory(config.toRealPath().resolve("pulse-web"));Path user=directory(root.resolve(account.toString()));return directory(user.resolve(app));
    }
}
