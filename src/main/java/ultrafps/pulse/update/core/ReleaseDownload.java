package ultrafps.pulse.update.core;

import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.channels.*;
import java.nio.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;

/** Public HTTPS downloads only; never attaches authentication, cookies or game data. */
public final class ReleaseDownload {
    private static final Set<String> ASSET_HOSTS=Set.of("github.com","release-assets.githubusercontent.com","objects.githubusercontent.com");
    private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
    private ReleaseDownload(){}
    public static byte[] manifest()throws IOException,InterruptedException {
        try(InputStream in=open(SignedRelease.MANIFEST,false)){
            byte[] data=in.readNBytes(SignedRelease.MAX_MANIFEST+1);if(data.length>SignedRelease.MAX_MANIFEST)throw new IOException("Manifest exceeds limit");return data;
        }
    }
    public static void asset(SignedRelease release,Path destination)throws IOException,InterruptedException {
        try(InputStream in=open(release.url(),true);FileChannel out=FileChannel.open(destination,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS)){
            byte[] b=new byte[64*1024];long total=0;int n;
            while((n=in.read(b))!=-1){if((total+=n)>release.size())throw new IOException("Download exceeds signed size");ByteBuffer data=ByteBuffer.wrap(b,0,n);while(data.hasRemaining())out.write(data);}
            if(total!=release.size())throw new IOException("Incomplete release download");out.force(true);
        }
        release.checkJar(destination);
    }
    public static boolean allowed(URI uri,boolean asset){
        return uri!=null&&"https".equals(uri.getScheme())&&uri.getUserInfo()==null&&uri.getPort()==-1&&uri.getFragment()==null&&
            (asset?ASSET_HOSTS.contains(uri.getHost()):uri.equals(SignedRelease.MANIFEST));
    }
    private static InputStream open(URI uri,boolean asset)throws IOException,InterruptedException {
        for(int redirects=0;redirects<=4;redirects++){
            if(!allowed(uri,asset))throw new IOException("Update download host rejected");
            HttpRequest request=HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(45)).header("User-Agent","Pulse-Signed-Updater/1").GET().build();
            HttpResponse<InputStream> response=HTTP.send(request,HttpResponse.BodyHandlers.ofInputStream());
            int code=response.statusCode();
            if(code==200){
                InputStream source=response.body();
                // HttpRequest's timeout ends after response headers with an InputStream handler.
                // Close the body after a fixed deadline so a stalled peer cannot pin the worker.
                Timer timer=new Timer("Pulse update download deadline",true);
                timer.schedule(new TimerTask(){public void run(){try{source.close();}catch(IOException ignored){}}},120_000L);
                return new FilterInputStream(source){@Override public void close()throws IOException{timer.cancel();super.close();}};
            }
            try(var body=response.body()){
                if(code==404)throw new FileNotFoundException("No published update manifest or asset");
                if(code!=301&&code!=302&&code!=303&&code!=307&&code!=308)throw new IOException("Update server response "+code);
                if(!asset)throw new IOException("Manifest redirects are not accepted");
                String next=response.headers().firstValue("location").orElseThrow(()->new IOException("Missing redirect location"));
                uri=uri.resolve(next);
            }
        }throw new IOException("Too many download redirects");
    }
}
