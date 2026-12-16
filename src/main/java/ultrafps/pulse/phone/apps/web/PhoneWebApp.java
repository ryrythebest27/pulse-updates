package ultrafps.pulse.phone.apps.web;

import java.awt.*;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import fr.zeffut.mcphone.client.PhoneState;
import fr.zeffut.mcphone.client.ui.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import ultrafps.pulse.phone.apps.*;

/** User-operated official webpages. All browser pixels stay inside the phone's canvas. */
public abstract class PhoneWebApp extends GameApp {
    private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Pulse phone web lifecycle");t.setDaemon(true);return t;});
    private static final Set<PhoneWebApp> APPS=Collections.synchronizedSet(new HashSet<>());
    private static final int TOP=112;
    private final String app;
    private volatile WebProcess browser;
    private volatile boolean starting,active;
    private volatile long generation;
    private volatile String error="";
    private String route="home";
    private boolean muted=true;
    private long sequence,frameAt;
    private double pointerX=140,pointerY=300,downX,downY,lastDragY;
    private boolean dragging;
    protected PhoneWebApp(String id,String title,String app){super(id,title);this.app=app;APPS.add(this);}
    @Override public void onOpen(){active=true;error="";start();}
    private void start(){
        if(starting||browser!=null)return;
        if(WebProcess.disabled()){error="Web apps are disabled in this test session.";return;}
        starting=true;long ticket=++generation;var mc=Minecraft.getInstance();Path game=mc.gameDirectory.toPath(),config=FabricLoader.getInstance().getConfigDir();UUID account=mc.getUser().getProfileId();
        IO.execute(()->{
            WebProcess opened=null;String problem="";
            try{opened=WebProcess.open(game,config,account,app);}
            catch(IOException|RuntimeException failure){
                ultrafps.pulse.Pulse.LOG.warn("Pulse phone browser startup failed ({})",failure.getClass().getSimpleName());
                problem=failure instanceof FileNotFoundException?"Web apps are not installed in this build.":
                    failure.getMessage()!=null&&failure.getMessage().contains("already open")?"This web app is already open in another Minecraft instance.":
                    failure.getMessage()!=null&&failure.getMessage().contains("Windows x64")?failure.getMessage():
                    "The phone browser could not start or verify its files. Restart Minecraft after updating Pulse. Windows x64 and WebView2 Runtime are required.";
            }
            boolean discard;
            synchronized(this){discard=ticket!=generation||!active;if(!discard){browser=opened;error=problem;}starting=false;}
            if(discard){if(opened!=null)opened.close();return;}
            if(opened!=null){opened.mute(muted);if(!route.equals("home"))opened.route(route);}
        });
    }
    private void stop(){generation++;WebProcess old=browser;browser=null;if(old!=null)IO.execute(old::close);}
    @Override public void onClose(){active=false;stop();super.onClose();}
    @Override public void tick(){
        if(!active)return;
        if(!PhoneState.isOpen()){stop();return;}
        WebProcess b=browser;if(b!=null){if(b.sequence()!=sequence){sequence=b.sequence();frameAt=System.currentTimeMillis();}if(!b.alive()){error=explain(b.code());stop();}}
        else if(!starting&&error.isEmpty())start();
    }
    @Override public boolean animating(){return active&&(starting||browser!=null&&System.currentTimeMillis()-frameAt<400);}
    public static void shutdown(){synchronized(APPS){for(var app:APPS){app.active=false;app.stop();}}}
    private static String explain(String code){
        if(code.startsWith("startup-filenotfound"))return "A packaged browser component could not load. Update Pulse and restart Minecraft.";
        if(code.startsWith("runtime-webview2runtimenotfound"))return "Microsoft WebView2 Runtime is missing. Install Microsoft's Evergreen Runtime, then restart Minecraft.";
        return switch(code){case "external-window-disabled"->"This page tried to open another window. Use the site's direct sign-in if available.";case "file-uploads-disabled"->"File uploads are disabled in the phone browser.";case "downloads-disabled"->"Downloads are disabled in the phone browser.";case "official-pages-only"->"The phone keeps this app on its official website.";case "certificate-rejected"->"The website's security certificate was rejected.";case "runtime-unavailable-or-policy-failed"->"Microsoft WebView2 Runtime could not start safely. Check that it is installed.";case "browser-timed-out"->"The website stopped responding. Tap Reload to try again.";default->"The phone browser closed. Tap Reload to try again.";};
    }
    private void route(String next){route=next;WebProcess b=browser;if(b!=null)b.route(next);}
    private void retry(){error="";WebProcess b=browser;if(b!=null)b.reload();else start();}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,label(),null,null);
        if(Double.isFinite(c.mouseX)&&Double.isFinite(c.mouseY)){pointerX=c.mouseX;pointerY=c.mouseY;}
        WebProcess b=browser;
        if(app.equals("krillion")){
            pill(g,c,"Daily",10,79,62,26,route.equals("home")?Ui.ACCENT:Ui.card2(),route.equals("home")?Color.WHITE:Ui.text(),()->route("home"));
            pill(g,c,"Party",79,79,62,26,route.equals("party")?Ui.ACCENT:Ui.card2(),route.equals("party")?Color.WHITE:Ui.text(),()->route("party"));
        }else{
            pill(g,c,"Home",10,79,62,26,Ui.card2(),Ui.text(),()->route("home"));
            pill(g,c,"Back",79,79,62,26,Ui.card2(),Ui.text(),()->{if(browser!=null)browser.back();});
        }
        pill(g,c,"Reload",148,79,61,26,Ui.card2(),Ui.text(),this::retry);
        pill(g,c,muted?"Silent":"Sound",216,79,55,26,muted?Ui.card2():Ui.ACCENT,muted?Ui.text():Color.WHITE,()->{muted=!muted;if(browser!=null)browser.mute(muted);});
        if(b!=null&&b.image()!=null){
            g.drawImage(b.image(),0,TOP,280,WebProtocol.HEIGHT/2,null);
            c.press(0,TOP,280,WebProtocol.HEIGHT/2,new Ctx.Press(){
                public void down(double x,double y){downX=x;downY=y;lastDragY=y;dragging=false;}
                public void move(double x,double y){if(Math.abs(x-downX)+Math.abs(y-downY)>7)dragging=true;if(dragging&&browser!=null){browser.wheel(pixelX(x),pixelY(y),(int)((lastDragY-y)*2));lastDragY=y;}}
                public void up(double x,double y,boolean cancel){if(!cancel&&!dragging&&browser!=null)browser.click(pixelX(x),pixelY(y));}
            });
            if(b.state().equals("blocked")||b.state().equals("error")){String message=explain(b.code());var lines=Ui.wrap(g,message,Ui.font(400,10),245);int h=Math.min(3,lines.size())*14+12;Ui.fill(g,Ui.alpha(Ui.card(),.97),9,575-h,262,h,10);for(int i=0;i<Math.min(3,lines.size());i++)Ui.text(g,lines.get(i),18,575-h+18+i*14,Ui.font(400,10),Ui.text());}
        }else{
            Ui.glyph(g,"globe",Ui.ACCENT,113,217,53);AppPaint.center(g,starting||b!=null?"Opening the official site":"Phone browser",140,309,19,Ui.text());
            String message=error.isEmpty()?"The real website loads here. Sign in on its own page if you choose.":error;int y=345;for(String line:Ui.wrap(g,message,Ui.font(400,12),238)){Ui.text(g,line,21,y,Ui.font(400,12),Ui.text2());y+=17;}
            if(!error.isEmpty())pill(g,c,"Try again",18,440,244,35,Ui.ACCENT,Color.WHITE,this::retry);
        }
    }
    private static int pixelX(double x){return Math.clamp((int)Math.round(x*2),0,WebProtocol.WIDTH-1);}
    private static int pixelY(double y){return Math.clamp((int)Math.round((y-TOP)*2),0,WebProtocol.HEIGHT-1);}
    @Override public void onScroll(double dy){WebProcess b=browser;if(b!=null)b.wheel(pixelX(pointerX),pixelY(pointerY),(int)Math.clamp(-dy*65,-936,936));}
    @Override public boolean charTyped(char value){if(browser==null||Character.isISOControl(value))return false;browser.text(Character.toString(value));return true;}
    @Override public boolean keyPressed(int key,int mods){
        if(browser==null)return false;
        if(key==86&&(mods&2)!=0){String clip=Minecraft.getInstance().keyboardHandler.getClipboard();if(clip!=null){String text=clip.codePoints().filter(c->c>=32&&c!=127).limit(256).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString();browser.text(text);}return true;}
        String name=switch(key){case 257,335->"ENTER";case 258->"TAB";case 256->"ESCAPE";case 259->"BACKSPACE";case 261->"DELETE";case 263->"LEFT";case 262->"RIGHT";case 265->"UP";case 264->"DOWN";case 268->"HOME";case 269->"END";case 266->"PAGEUP";case 267->"PAGEDOWN";case 65->(mods&2)!=0?"SELECTALL":"";default->"";};if(!name.isEmpty()){browser.key(name);return true;}return (mods&2)!=0;
    }
}
