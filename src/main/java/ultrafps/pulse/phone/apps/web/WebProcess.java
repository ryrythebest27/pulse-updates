package ultrafps.pulse.phone.apps.web;

import com.google.gson.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

/** No window automation or game launch arguments: the helper receives app/profile only. */
public final class WebProcess implements AutoCloseable {
    private final Process process;
    private final FileChannel profileChannel;
    private final FileLock profileLock;
    private final ArrayBlockingQueue<JsonObject> commands=new ArrayBlockingQueue<>(32);
    private volatile boolean closed;
    private volatile BufferedImage image;
    private volatile String state="loading",code="starting-browser";
    private volatile long lastOutput=System.currentTimeMillis(),sequence;
    private final Thread reader,writer;
    public static boolean disabled(){return Boolean.getBoolean("pulse.web.disabled");}
    WebProcess(Path executable,Path profile,String app,int lifetime)throws IOException {
        if(!Set.of("tiktok","krillion").contains(app)||lifetime<0||lifetime>300)throw new IllegalArgumentException("Browser startup");
        profileChannel=FileChannel.open(profile.resolve(".pulse-browser.lock"),StandardOpenOption.CREATE,StandardOpenOption.READ,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
        FileLock held;
        try{held=profileChannel.tryLock();if(held==null)throw new IOException("This phone web profile is already open");}catch(IOException|OverlappingFileLockException problem){profileChannel.close();throw new IOException("This phone web profile is already open",problem);}profileLock=held;
        ProcessBuilder start=new ProcessBuilder(executable.toString(),app,profile.toString(),Integer.toString(lifetime)).directory(executable.getParent().toFile()).redirectError(ProcessBuilder.Redirect.DISCARD);
        Set<String> allowed=Set.of("SYSTEMROOT","SYSTEMDRIVE","WINDIR","TEMP","TMP","LOCALAPPDATA","APPDATA","USERPROFILE","USERNAME","USERDOMAIN","HOMEDRIVE","HOMEPATH","PATH","PROGRAMFILES","PROGRAMFILES(X86)","PROGRAMW6432","COMMONPROGRAMFILES","COMMONPROGRAMFILES(X86)","COMMONPROGRAMW6432","PROGRAMDATA","ALLUSERSPROFILE","PUBLIC","COMSPEC","NUMBER_OF_PROCESSORS","PROCESSOR_ARCHITECTURE","SESSIONNAME","OS");
        start.environment().entrySet().removeIf(e->!allowed.contains(e.getKey().toUpperCase(Locale.ROOT)));
        try{process=start.start();}catch(IOException failure){profileLock.release();profileChannel.close();throw failure;}
        reader=new Thread(this::read,"Pulse web frames");reader.setDaemon(true);writer=new Thread(this::write,"Pulse web commands");writer.setDaemon(true);reader.start();writer.start();
    }
    public static WebProcess open(Path game,Path config,UUID account,String app)throws IOException {return new WebProcess(WebBundle.extract(game),WebBundle.profile(config,account,app),app,0);}
    public BufferedImage image(){return image;}
    public long sequence(){return sequence;}
    public String state(){return state;}
    public String code(){return code;}
    public boolean alive(){return !closed&&process.isAlive();}
    public void send(JsonObject command){if(!closed)commands.offer(command.deepCopy());}
    public void click(int x,int y){JsonObject o=WebProtocol.command("click");o.addProperty("x",Math.clamp(x,0,WebProtocol.WIDTH-1));o.addProperty("y",Math.clamp(y,0,WebProtocol.HEIGHT-1));send(o);}
    public void wheel(int x,int y,int delta){JsonObject o=WebProtocol.command("wheel");o.addProperty("x",Math.clamp(x,0,WebProtocol.WIDTH-1));o.addProperty("y",Math.clamp(y,0,WebProtocol.HEIGHT-1));o.addProperty("delta",Math.clamp(delta,-936,936));send(o);}
    public void text(String text){if(text==null||text.length()>256||text.chars().anyMatch(c->c<32||c==127))return;JsonObject o=WebProtocol.command("text");o.addProperty("text",text);send(o);}
    public void key(String key){JsonObject o=WebProtocol.command("key");o.addProperty("key",key);send(o);}
    public void route(String route){JsonObject o=WebProtocol.command("route");o.addProperty("route",route);send(o);}
    public void view(String view){if(view==null||!Set.of("phone","full").contains(view))throw new IllegalArgumentException("Browser view");JsonObject o=WebProtocol.command("view");o.addProperty("text",view);send(o);}
    public void search(String text){if(text==null)return;String query=text.strip();if(query.isEmpty()||query.length()>96||query.codePoints().anyMatch(c->Character.isISOControl(c)||c>=0xd800&&c<=0xdfff))return;JsonObject o=WebProtocol.command("search");o.addProperty("text",query);send(o);}
    public void mute(boolean mute){JsonObject o=WebProtocol.command("mute");o.addProperty("value",mute);send(o);}
    public void reload(){send(WebProtocol.command("reload"));}
    public void back(){send(WebProtocol.command("back"));}
    private void read(){
        try(var input=new DataInputStream(new BufferedInputStream(process.getInputStream()))){while(!closed){var frame=WebProtocol.read(input);lastOutput=System.currentTimeMillis();if(frame.image()!=null){image=frame.image();sequence++;}else{state=frame.state();code=frame.code();}}}
        catch(IOException|RuntimeException problem){if(!closed){if(!state.equals("error")&&!state.equals("blocked"))code="browser-closed";state="error";}}
    }
    private void write(){
        try(var output=new DataOutputStream(new BufferedOutputStream(process.getOutputStream()))){long ping=0;while(!closed&&process.isAlive()){
            JsonObject command=commands.poll(200,TimeUnit.MILLISECONDS);if(command!=null)WebProtocol.write(output,command);long now=System.currentTimeMillis();if(now-ping>=1000){WebProtocol.write(output,WebProtocol.command("ping"));ping=now;}if(now-lastOutput>20000){state="error";code="browser-timed-out";break;}
        }}catch(IOException|InterruptedException problem){if(!closed){state="error";code="browser-input-closed";}Thread.currentThread().interrupt();}
        finally{if(!closed)close();}
    }
    @Override public synchronized void close(){
        if(closed)return;closed=true;
        var descendants=process.descendants().toList();
        // Closing stdin is the helper's shutdown signal. Keep reader active until it exits.
        try{process.getOutputStream().close();}catch(IOException ignored){}
        try{if(!process.waitFor(1200,TimeUnit.MILLISECONDS))process.destroy();if(!process.waitFor(500,TimeUnit.MILLISECONDS)){for(var child:descendants)if(child.isAlive())child.destroyForcibly();process.destroyForcibly();}}
        catch(InterruptedException interrupted){Thread.currentThread().interrupt();process.destroyForcibly();}
        // Profiles are exclusive, so these are this helper's browser children, never another app's session.
        for(var child:descendants)if(child.isAlive())child.destroy();
        long until=System.currentTimeMillis()+500;while(descendants.stream().anyMatch(ProcessHandle::isAlive)&&System.currentTimeMillis()<until)try{Thread.sleep(20);}catch(InterruptedException interrupted){Thread.currentThread().interrupt();break;}
        for(var child:descendants)if(child.isAlive())child.destroyForcibly();
        try{profileLock.release();profileChannel.close();}catch(IOException ignored){}
        writer.interrupt();
    }
}
