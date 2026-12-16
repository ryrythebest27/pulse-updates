package ultrafps.pulse.social;

import java.io.IOException;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.nio.ByteBuffer;

/** One fixed WSS connection with bounded queues and Minecraft-thread receive backpressure. */
final class RelaySocket implements WebSocket.Listener,AutoCloseable {
    interface Events {CompletionStage<Void> message(String text);void closed(int code);}
    private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build();
    private final Events events;
    private final AtomicBoolean closed=new AtomicBoolean();
    private final ArrayDeque<String> outgoing=new ArrayDeque<>();
    private final StringBuilder partial=new StringBuilder();
    private volatile WebSocket socket;
    private CompletableFuture<WebSocket> opening;
    private boolean sending;
    private RelaySocket(Events events){this.events=events;}
    static RelaySocket open(Events events){
        if(!RelayEndpoint.DEPLOYED||Boolean.getBoolean("pulse.social.disabled"))throw new IllegalStateException("Relay deployment is disabled");RelaySocket relay=new RelaySocket(events);
        relay.opening=HTTP.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(10)).buildAsync(RelayEndpoint.uri(),relay);
        relay.opening.orTimeout(15,TimeUnit.SECONDS).whenComplete((ws,error)->{if(error!=null)relay.fail(1006);else if(relay.closed.get())ws.abort();});return relay;
    }
    @Override public void onOpen(WebSocket ws){socket=ws;if(closed.get()){ws.abort();return;}ws.request(1);drain();}
    @Override public CompletionStage<?> onText(WebSocket ws,CharSequence data,boolean last){
        if(closed.get())return CompletableFuture.completedFuture(null);
        String text;
        synchronized(this){if(data.length()>RelayProtocol.MAX_IN-partial.length()){fail(1009);return CompletableFuture.completedFuture(null);}partial.append(data);if(!last){ws.request(1);return CompletableFuture.completedFuture(null);}text=partial.toString();partial.setLength(0);}
        try{return events.message(text).whenComplete((ignored,error)->{if(error!=null)fail(1002);else if(!closed.get())ws.request(1);});}
        catch(RuntimeException invalid){fail(1002);return CompletableFuture.completedFuture(null);}
    }
    @Override public CompletionStage<?> onBinary(WebSocket ws,ByteBuffer data,boolean last){fail(1003);return CompletableFuture.completedFuture(null);}
    @Override public CompletionStage<?> onPing(WebSocket ws,ByteBuffer data){if(data.remaining()>125){fail(1009);return CompletableFuture.completedFuture(null);}ws.request(1);return ws.sendPong(data);}
    @Override public CompletionStage<?> onPong(WebSocket ws,ByteBuffer data){ws.request(1);return CompletableFuture.completedFuture(null);}
    @Override public CompletionStage<?> onClose(WebSocket ws,int code,String reason){fail(code);return CompletableFuture.completedFuture(null);}
    @Override public void onError(WebSocket ws,Throwable error){fail(1006);}
    synchronized boolean send(com.google.gson.JsonObject message){
        if(closed.get()||outgoing.size()>=16)return false;
        try{outgoing.add(RelayProtocol.encode(message));}catch(IOException invalid){return false;}
        drain();return true;
    }
    private synchronized void drain(){
        if(sending||closed.get()||socket==null||outgoing.isEmpty())return;sending=true;String text=outgoing.removeFirst();
        try{socket.sendText(text,true).orTimeout(10,TimeUnit.SECONDS).whenComplete((ws,error)->{synchronized(this){sending=false;}if(error!=null)fail(1006);else drain();});}
        catch(RuntimeException invalid){sending=false;fail(1006);}
    }
    private void fail(int code){if(!closed.compareAndSet(false,true))return;WebSocket ws=socket;if(ws!=null)ws.abort();synchronized(this){outgoing.clear();partial.setLength(0);}events.closed(code);}
    @Override public void close(){if(!closed.compareAndSet(false,true))return;CompletableFuture<WebSocket> future=opening;if(future!=null)future.cancel(true);WebSocket ws=socket;if(ws!=null)ws.abort();synchronized(this){outgoing.clear();partial.setLength(0);}}
}
