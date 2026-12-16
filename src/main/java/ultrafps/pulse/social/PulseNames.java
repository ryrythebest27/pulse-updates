package ultrafps.pulse.social;

import com.google.gson.JsonObject;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import ultrafps.pulse.update.core.StrictJson;

/** Presentation names only. Missing names never change the relay's verified UUID or authentication. */
public final class PulseNames {
    static final int MAX_PENDING=128,MAX_CACHE=512,MAX_BODY=16384;
    static final long CACHE_MS=12*60*60*1000L,FAILURE_MS=60000,RATE_MS=500;
    private static final Pattern NAME=Pattern.compile("[A-Za-z0-9_]{1,16}");
    private PulseNames(){}
    private static final class Holder {
        static final Resolver NAMES=new Resolver(PulseNames::worldName,PulseNames::officialName,
            ()->System.nanoTime()/1000000,Thread::sleep);
    }
    private static final class Network {
        static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NEVER).proxy(new ProxySelector(){
                @Override public List<Proxy> select(URI uri){return List.of(Proxy.NO_PROXY);}
                @Override public void connectFailed(URI uri,SocketAddress address,IOException failure){}
            }).build();
    }
    public static String placeholder(UUID id){return "p_"+Objects.requireNonNull(id).toString().replace("-","").substring(0,14);}
    static boolean isPlaceholder(UUID id,String name){return id!=null&&placeholder(id).equals(name);}
    static boolean valid(String name){return name!=null&&NAME.matcher(name).matches();}
    public static String display(UUID id,String relayName){if(!isPlaceholder(id,relayName))return relayName;var names=Holder.NAMES;if(Boolean.getBoolean("pulse.social.disabled"))names.setActive(false);return names.display(id,relayName);}
    static void setActive(boolean active){Holder.NAMES.setActive(active&&!Boolean.getBoolean("pulse.social.disabled"));}
    private static String worldName(UUID id){
        try{
            Minecraft mc=Minecraft.getInstance();
            if(mc.getUser().getProfileId().equals(id))return mc.getUser().getName();
            var connection=mc.getConnection();var info=connection==null?null:connection.getPlayerInfo(id);
            return info==null?null:info.getProfile().name();
        }catch(RuntimeException unavailable){return null;}
    }
    static URI lookupUri(UUID id){return URI.create("https://api.minecraftservices.com/minecraft/profile/lookup/"+Objects.requireNonNull(id).toString().replace("-",""));}
    static String parseName(UUID id,byte[] body)throws IOException {
        JsonObject value=StrictJson.object(body,MAX_BODY);StrictJson.keys(value,"id","name");
        String raw=StrictJson.text(value,"id",36),name=StrictJson.text(value,"name",16);
        if(!raw.equalsIgnoreCase(id.toString())&&!raw.equalsIgnoreCase(id.toString().replace("-","")))throw new IOException("Profile UUID mismatch");
        if(!valid(name))throw new IOException("Invalid profile name");return name;
    }
    private static String officialName(UUID id)throws Exception {
        HttpRequest request=HttpRequest.newBuilder(lookupUri(id)).GET().timeout(Duration.ofSeconds(5))
            .header("Accept","application/json").build();
        CompletableFuture<HttpResponse<byte[]>> response=Network.HTTP.sendAsync(request,info->{
            boolean reject=info.statusCode()!=200||info.headers().firstValueAsLong("content-length").orElse(0)>MAX_BODY;
            return new BoundedBody(reject);
        });
        try{return parseName(id,response.get(5,TimeUnit.SECONDS).body());}
        finally{response.cancel(true);}
    }
    /** Applies the limit before allocating/copying each network chunk. No partial oversized body survives. */
    static final class BoundedBody implements HttpResponse.BodySubscriber<byte[]> {
        private final CompletableFuture<byte[]> body=new CompletableFuture<>();
        private final ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        private final boolean reject;
        private Flow.Subscription subscription;
        BoundedBody(boolean reject){this.reject=reject;}
        @Override public CompletionStage<byte[]> getBody(){return body;}
        @Override public void onSubscribe(Flow.Subscription value){subscription=value;if(reject){value.cancel();body.completeExceptionally(new IOException("Profile HTTP response rejected"));}else value.request(1);}
        @Override public void onNext(List<ByteBuffer> values){
            if(body.isDone())return;
            for(ByteBuffer value:values){int size=value.remaining();if(size>MAX_BODY-bytes.size()){subscription.cancel();body.completeExceptionally(new IOException("Profile body limit"));bytes.reset();return;}
                byte[] chunk=new byte[size];value.get(chunk);bytes.write(chunk,0,size);
            }subscription.request(1);
        }
        @Override public void onError(Throwable failure){bytes.reset();body.completeExceptionally(failure);}
        @Override public void onComplete(){body.complete(bytes.toByteArray());bytes.reset();}
    }
    @FunctionalInterface interface Lookup {String get(UUID id)throws Exception;}
    @FunctionalInterface interface Sleeper {void sleep(long millis)throws InterruptedException;}
    /** Injectable clock/lookup permit offline capacity, expiry, rate and cancellation regression checks. */
    static final class Resolver implements AutoCloseable {
        private record Cached(String name,long at,long ttl){}
        private final Object lock=new Object();
        private final Function<UUID,String> current;
        private final Lookup lookup;
        private final LongSupplier clock;
        private final Sleeper sleeper;
        private final ThreadPoolExecutor worker;
        private final LinkedHashMap<UUID,Cached> cache=new LinkedHashMap<>(16,.75f,true);
        private final HashMap<UUID,FutureTask<Void>> pending=new HashMap<>();
        private boolean active,closed,hasRate;
        private long generation,lastStart;
        Resolver(Function<UUID,String> current,Lookup lookup,LongSupplier clock,Sleeper sleeper){
            this.current=Objects.requireNonNull(current);this.lookup=Objects.requireNonNull(lookup);this.clock=Objects.requireNonNull(clock);this.sleeper=Objects.requireNonNull(sleeper);
            worker=new ThreadPoolExecutor(1,1,0,TimeUnit.MILLISECONDS,new ArrayBlockingQueue<>(MAX_PENDING-1),task->{Thread t=new Thread(task,"Pulse public profile names");t.setDaemon(true);return t;},new ThreadPoolExecutor.AbortPolicy());
        }
        String display(UUID id,String relayName){
            if(!isPlaceholder(id,relayName))return relayName;
            String local=current.apply(id);if(valid(local))return local;
            synchronized(lock){
                long now=clock.getAsLong();Cached old=cache.get(id);
                if(old!=null){long age=now-old.at();if(age>=0&&age<old.ttl())return old.name().isEmpty()?relayName:old.name();cache.remove(id);}
                if(!active||closed||pending.containsKey(id)||pending.size()>=MAX_PENDING)return relayName;
                long ticket=generation;
                FutureTask<Void> job=new FutureTask<>(()->{resolve(id,ticket);return null;}){
                    @Override protected void done(){synchronized(lock){pending.remove(id,this);}}
                };
                pending.put(id,job);try{worker.execute(job);}catch(RejectedExecutionException full){pending.remove(id,job);}
            }return relayName;
        }
        private void resolve(UUID id,long ticket){
            String name="";
            try{
                long wait;
                synchronized(lock){if(!active||closed||ticket!=generation)return;long now=clock.getAsLong(),elapsed=now-lastStart;wait=hasRate?RATE_MS-Math.min(RATE_MS,Math.max(0,elapsed)):0;}
                if(wait>0)sleeper.sleep(wait);
                synchronized(lock){if(!active||closed||ticket!=generation)return;lastStart=clock.getAsLong();hasRate=true;}
                String found=lookup.get(id);if(valid(found))name=found;
            }catch(InterruptedException interrupted){Thread.currentThread().interrupt();return;}
            catch(Exception unavailable){/* A display lookup failure never changes relay identity or connection state. */}
            synchronized(lock){if(!active||closed||ticket!=generation)return;cache.put(id,new Cached(name,clock.getAsLong(),name.isEmpty()?FAILURE_MS:CACHE_MS));while(cache.size()>MAX_CACHE)cache.remove(cache.keySet().iterator().next());}
        }
        void setActive(boolean on){synchronized(lock){if(closed||active==on)return;active=on;generation++;if(!on){var jobs=List.copyOf(pending.values());pending.clear();worker.getQueue().clear();for(var job:jobs)job.cancel(true);worker.purge();}}}
        int pendingSize(){synchronized(lock){return pending.size();}}
        int cacheSize(){synchronized(lock){return cache.size();}}
        @Override public void close(){synchronized(lock){if(closed)return;active=false;closed=true;generation++;var jobs=List.copyOf(pending.values());pending.clear();worker.getQueue().clear();for(var job:jobs)job.cancel(true);}worker.shutdownNow();}
    }
}
