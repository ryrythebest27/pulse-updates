package ultrafps.pulse.phone.apps.web;

import java.awt.*;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import ultrafps.pulse.phone.clips.ClipsUi;
import ultrafps.pulse.phone.clips.ClipsState;
import java.util.concurrent.*;
import fr.zeffut.mcphone.client.PhoneState;
import fr.zeffut.mcphone.client.ui.*;
import fr.zeffut.mcphone.client.ui.TextField;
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
    private volatile String route="home";
    private final TextField search=new TextField(false);
    private volatile String searchQuery="";
    private boolean moreOpen;
    private volatile boolean fullSite;
    private volatile boolean muted=true;
    private long sequence,frameAt;
    private double pointerX=140,pointerY=300,downX,downY,lastDragY;
    private boolean dragging;
    private final WebTextInput.Typed typed=new WebTextInput.Typed();
    private String inputNotice="";
    private long inputNoticeUntil;
    private WebProcess uploadOwner;
    private String pickerTicket="",seenUpload="",selectedUpload="",pickerNote="";
    private int pickerPage;
    private boolean pickerEdited;
    protected PhoneWebApp(String id,String title,String app){super(id,title);this.app=app;search.maxLength=96;search.placeholder="Search TikTok";search.onSubmit=this::submitSearch;APPS.add(this);}
    @Override public void onOpen(){active=true;error="";moreOpen=false;typed.clear();inputNotice="";start();}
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
            if(opened!=null){opened.mute(muted);if(app.equals("tiktok")&&fullSite&&searchQuery.isEmpty())opened.view("full");if(!searchQuery.isEmpty())opened.search(searchQuery);else if(!route.equals("home"))opened.route(route);}
        });
    }
    private void stop(){typed.clear();clearUploadOnClose();generation++;WebProcess old=browser;browser=null;if(old!=null)IO.execute(old::close);}
    @Override public void onClose(){active=false;moreOpen=false;if(search.focused())PhoneOS.get().focus=null;stop();super.onClose();}
    @Override public void tick(){
        if(!active)return;
        if(!PhoneState.isOpen()){stop();return;}
        WebProcess b=browser;if(b!=null){syncUpload(b);if(b.code().equals("official-full"))fullSite=true;else if(b.code().equals("official-phone"))fullSite=false;if(b.sequence()!=sequence){sequence=b.sequence();frameAt=System.currentTimeMillis();}if(!b.alive()){error=explain(b.code());stop();}}
        else if(!starting&&error.isEmpty())start();
    }
    @Override public boolean animating(){return active&&(super.animating()||!pickerTicket.isEmpty()||search.focused()||moreOpen||starting||browser!=null&&System.currentTimeMillis()-frameAt<400);}
    public static void shutdown(){synchronized(APPS){for(var app:APPS){app.active=false;app.stop();}}}
    private static String explain(String code){
        if(code.equals("photo-invalid-image"))return "Choose a local PNG or JPG under 20 MB.";
        if(code.equals("photo-selection-unavailable"))return "Use TikTok's picture attachment button in Messages, or open the site in your browser.";
        if(code.startsWith("startup-filenotfound"))return "A packaged browser component could not load. Update Pulse and restart Minecraft.";
        if(code.startsWith("runtime-webview2runtimenotfound"))return "Microsoft WebView2 Runtime is missing. Install Microsoft's Evergreen Runtime, then restart Minecraft.";
        return switch(code){case "upload-invalid-video"->"That clip is unavailable or unsupported. Export an MP4 from Clips and try again.";case "upload-expired"->"The selection expired. Choose a video again on TikTok.";case "upload-selection-unavailable"->"Use the official uploader’s single-video selection button.";case "upload-canceled"->"Video selection cancelled.";case "external-window-disabled"->"This page tried to open another window. Use the site's direct sign-in if available.";case "file-uploads-disabled"->"File uploads are disabled in the phone browser.";case "downloads-disabled"->"Downloads are disabled in the phone browser.";case "official-pages-only"->"The phone keeps this app on its official website.";case "certificate-rejected"->"The website's security certificate was rejected.";case "runtime-unavailable-or-policy-failed"->"Microsoft WebView2 Runtime could not start safely. Check that it is installed.";case "browser-timed-out"->"The website stopped responding. Tap Reload to try again.";default->"The phone browser closed. Tap Reload to try again.";};
    }
    private void route(String next){typed.clear();route=next;if(Set.of("upload","messages","following").contains(next))fullSite=true;searchQuery="";search.set("");if(search.focused())PhoneOS.get().focus=null;moreOpen=false;WebProcess b=browser;if(b!=null)b.route(next);}
    private void submitSearch(String text){
        typed.clear();
        String query=text.codePoints().filter(c->!Character.isISOControl(c)&&!(c>=0xd800&&c<=0xdfff)).collect(StringBuilder::new,StringBuilder::appendCodePoint,StringBuilder::append).toString().strip();
        if(!app.equals("tiktok")||query.isEmpty()||query.length()>96)return;search.set(query);searchQuery=query;fullSite=true;moreOpen=false;PhoneOS.get().focus=null;WebProcess b=browser;if(b!=null)b.search(query);else if(!starting)retry();
    }
    private void focusSearch(){typed.clear();search.focus();}
    private void view(boolean full){typed.clear();fullSite=full;moreOpen=false;if(search.focused())PhoneOS.get().focus=null;if(!full){route="home";searchQuery="";search.set("");}WebProcess b=browser;if(b!=null)b.view(full?"full":"phone");else if(!starting)retry();}
    private void openSite(boolean create){typed.clear();moreOpen=false;try{fr.zeffut.mcphone.compat.Sys.openUri(create?TikTokSiteLinks.upload():TikTokSiteLinks.page(searchQuery));}catch(RuntimeException failure){error="TikTok could not open in your browser.";}}
    private void retry(){typed.clear();error="";WebProcess b=browser;if(b!=null)b.reload();else start();}
    private void toggleMore(){typed.clear();moreOpen=!moreOpen;if(moreOpen&&search.focused())PhoneOS.get().focus=null;}
    @Override public void render(Graphics2D g,Ctx c){
        if(!pickerTicket.isEmpty()){renderUploadPicker(g,c);return;}
        AppPaint.bg(g);header(g,c,label(),null,null);
        if(Double.isFinite(c.mouseX)&&Double.isFinite(c.mouseY)){pointerX=c.mouseX;pointerY=c.mouseY;}
        WebProcess b=browser;
        if(app.equals("krillion")){
            pill(g,c,"Daily",10,79,62,26,route.equals("home")?Ui.ACCENT:Ui.card2(),route.equals("home")?Color.WHITE:Ui.text(),()->route("home"));
            pill(g,c,"Party",79,79,62,26,route.equals("party")?Ui.ACCENT:Ui.card2(),route.equals("party")?Color.WHITE:Ui.text(),()->route("party"));
            pill(g,c,"Reload",148,79,61,26,Ui.card2(),Ui.text(),this::retry);
            pill(g,c,muted?"Silent":"Sound",216,79,55,26,muted?Ui.card2():Ui.ACCENT,muted?Ui.text():Color.WHITE,()->{muted=!muted;if(browser!=null)browser.mute(muted);});
        }else{
            pill(g,c,"⋯",174,44,27,24,Ui.card2(),Ui.text(),this::toggleMore);
            pill(g,c,muted?"Muted":"Sound",209,44,61,24,muted?Ui.card2():Ui.ACCENT,muted?Ui.text():Color.WHITE,()->{muted=!muted;if(browser!=null)browser.mute(muted);});
            Ui.fill(g,Ui.card2(),10,79,260,27,9);c.button(10,79,228,27,this::focusSearch);Ui.glyph(g,"search",Ui.text2(),20,86,14);
            search.draw(g,c,40,83,174,22,Ui.font(400,12),Ui.text());
            c.button(40,83,174,22,this::focusSearch);
            if(!search.text.isEmpty()){Ui.glyph(g,"close",Ui.text2(),218,87,12);c.button(210,79,28,27,()->{search.set("");focusSearch();});}
            pill(g,c,"Go",240,82,27,21,Ui.ACCENT,Color.WHITE,()->submitSearch(search.text));
        }
        if(b!=null&&b.image()!=null){
            g.drawImage(b.image(),0,TOP,280,WebProtocol.HEIGHT/2,null);
            if(!moreOpen)c.press(0,TOP,280,WebProtocol.HEIGHT/2,new Ctx.Press(){
                public void down(double x,double y){if(!pickerTicket.isEmpty())return;typed.clear();if(search.focused())PhoneOS.get().focus=null;moreOpen=false;downX=x;downY=y;lastDragY=y;dragging=false;}
                public void move(double x,double y){if(!pickerTicket.isEmpty())return;if(Math.abs(x-downX)+Math.abs(y-downY)>7)dragging=true;if(dragging&&browser!=null&&!app.equals("tiktok")){browser.wheel(pixelX(x),pixelY(y),(int)((lastDragY-y)*2));lastDragY=y;}}
                public void up(double x,double y,boolean cancel){if(!pickerTicket.isEmpty()||cancel||browser==null)return;if(!dragging)browser.click(pixelX(x),pixelY(y));else if(app.equals("tiktok"))browser.wheel(pixelX(x),pixelY(y),(int)Math.clamp((downY-y)*2,-936,936));}
            });
            if(b.state().equals("blocked")||b.state().equals("error")){String message=explain(b.code());var lines=Ui.wrap(g,message,Ui.font(400,10),245);int h=Math.min(3,lines.size())*14+12;Ui.fill(g,Ui.alpha(Ui.card(),.97),9,575-h,262,h,10);for(int i=0;i<Math.min(3,lines.size());i++)Ui.text(g,lines.get(i),18,575-h+18+i*14,Ui.font(400,10),Ui.text());}
        }else{
            Ui.glyph(g,"globe",Ui.ACCENT,113,217,53);AppPaint.center(g,starting||b!=null?"Opening the official site":"Phone browser",140,309,19,Ui.text());
            String message=error.isEmpty()?"The real website loads here. Sign in on its own page if you choose.":error;int y=345;for(String line:Ui.wrap(g,message,Ui.font(400,12),238)){Ui.text(g,line,21,y,Ui.font(400,12),Ui.text2());y+=17;}
            if(!error.isEmpty())pill(g,c,"Try again",18,440,244,35,Ui.ACCENT,Color.WHITE,this::retry);
        }
        if(!inputNotice.isEmpty()&&System.currentTimeMillis()<inputNoticeUntil){Ui.fill(g,Ui.alpha(Ui.card(),.97),8,546,264,28,9);Ui.text(g,Ui.ellipsize(g,inputNotice,Ui.font(400,10),245),17,564,Ui.font(400,10),Ui.text());}
        if(app.equals("tiktok")&&moreOpen){
            c.button(0,74,280,506,()->moreOpen=false);Ui.fill(g,Ui.card(),88,75,184,327,12);
            pill(g,c,"Phone feed",96,83,168,27,!fullSite?Ui.ACCENT:Ui.card2(),!fullSite?Color.WHITE:Ui.text(),()->view(false));
            pill(g,c,"Full website",96,118,168,27,fullSite?Ui.ACCENT:Ui.card2(),fullSite?Color.WHITE:Ui.text(),()->view(true));
            pill(g,c,"Messages",96,153,168,27,Ui.card2(),Ui.text(),()->route("messages"));
            pill(g,c,"Following",96,188,168,27,Ui.card2(),Ui.text(),()->route("following"));
            pill(g,c,"Upload a clip",96,223,168,27,Ui.card2(),Ui.text(),()->route("upload"));
            pill(g,c,"Open in browser",96,258,168,27,Ui.card2(),Ui.text(),()->openSite(false));
            pill(g,c,"Create in browser ↗",96,293,168,27,Ui.card2(),Ui.text(),()->openSite(true));
            pill(g,c,"Back",96,328,168,27,Ui.card2(),Ui.text(),()->{typed.clear();moreOpen=false;if(browser!=null)browser.back();});
            pill(g,c,"Reload",96,363,168,27,Ui.card2(),Ui.text(),()->{moreOpen=false;retry();});
        }
    }
    private void resetPicker(boolean seen){pickerTicket="";selectedUpload="";pickerEdited=false;pickerPage=0;pickerNote="";dragging=false;if(seen)seenUpload="";}
    private void clearUploadOnClose(){if(uploadOwner!=null&&!pickerTicket.isEmpty())uploadOwner.upload(pickerTicket,"");resetPicker(true);uploadOwner=null;}
    private void syncUpload(WebProcess value){
        if(!app.equals("tiktok"))return;if(uploadOwner!=value){resetPicker(true);uploadOwner=value;}
        String ticket=value.uploadTicket();if(!pickerTicket.isEmpty()&&!pickerTicket.equals(ticket))resetPicker(false);
        if(!ticket.isEmpty()&&!ticket.equals(seenUpload)){seenUpload=ticket;pickerTicket=ticket;selectedUpload="";pickerEdited=false;pickerPage=0;pickerNote="";moreOpen=false;dragging=false;PhoneOS.get().focus=null;}
    }
    private boolean cancelUpload(){
        if(pickerTicket.isEmpty())return true;
        if(uploadOwner==browser&&uploadOwner!=null&&pickerTicket.equals(uploadOwner.uploadTicket())&&!uploadOwner.upload(pickerTicket,"")){pickerNote="Browser is busy. Tap Cancel again.";return false;}
        resetPicker(false);return true;
    }
    private List<ClipsState.Clip> pickerClips(){
        try{List<ClipsState.Clip> result=new ArrayList<>();for(var clip:ClipsUi.service().clips()){if(result.size()>=ClipsState.CAP)break;if(clip==null)continue;try{clip.validate();result.add(clip.copy());}catch(RuntimeException invalid){}}return List.copyOf(result);}
        catch(RuntimeException unavailable){pickerNote="Your local clip library is unavailable.";return List.of();}
    }
    private void selectUpload(){
        WebProcess target=browser;if(pickerTicket.isEmpty()||target==null||target!=uploadOwner||!pickerTicket.equals(target.uploadTicket())){resetPicker(false);return;}
        if(selectedUpload.isEmpty())return;
        String path;try{path=ClipsUi.service().uploadFile(selectedUpload,pickerEdited);}catch(RuntimeException unavailable){path="";}
        if(path==null||path.isEmpty()){pickerNote="This version is unavailable. Export it in Clips first.";return;}
        if(target.upload(pickerTicket,path))resetPicker(false);else pickerNote="Could not select this clip. Try again or cancel.";
    }
    @Override public boolean back(){if(!pickerTicket.isEmpty()){cancelUpload();return true;}return super.back();}
    private void renderUploadPicker(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Choose clip","Cancel",this::cancelUpload);
        Ui.fill(g,Ui.card(),12,88,256,70,12);Ui.text(g,"Select sends this video to TikTok.",23,109,Ui.font(600,12),Ui.text());Ui.text(g,"Finish posting on the website.",23,128,Ui.font(400,12),Ui.text2());Ui.text(g,"Only your local Pulse Clips are listed.",23,146,Ui.font(400,10),Ui.text2());
        var clips=pickerClips();int pages=Math.max(1,(clips.size()+3)/4);pickerPage=Math.clamp(pickerPage,0,pages-1);
        ClipsState.Clip selected=null;for(var clip:clips)if(clip.id.equals(selectedUpload)){selected=clip;break;}if(selected==null){selectedUpload="";pickerEdited=false;}
        if(clips.isEmpty()){
            Ui.fill(g,Ui.card(),14,181,252,229,15);Ui.glyph(g,"camera",Ui.ACCENT,122,206,36);AppPaint.center(g,"No local clips yet",140,274,17,Ui.text());
            int y=300;for(String line:Ui.wrap(g,"Record gameplay in Clips, then return to the uploader to choose a video.",Ui.font(400,12),212)){Ui.text(g,line,34,y,Ui.font(400,12),Ui.text2());y+=17;}
            pill(g,c,"Open Clips",57,361,166,31,Ui.card2(),Ui.text(),()->{if(cancelUpload())PhoneOS.get().open("pulse_clips");});
        }else for(int i=0;i<4;i++){
            int index=pickerPage*4+i;if(index>=clips.size())break;var clip=clips.get(index);int y=174+i*58;boolean chosen=clip.id.equals(selectedUpload);Ui.fill(g,chosen?Ui.alpha(Ui.ACCENT,.18):Ui.card(),14,y,252,52,11);
            Ui.text(g,Ui.ellipsize(g,clip.title,Ui.font(600,12),221),25,y+20,Ui.font(600,12),Ui.text());String info=String.format(Locale.ROOT,"%.1fs · %d×%d",clip.durationMs/1000d,clip.width,clip.height)+(clip.exportId.isEmpty()?"":" · edited MP4");Ui.text(g,info,25,y+39,Ui.font(400,10),Ui.text2());c.button(14,y,252,52,()->{selectedUpload=clip.id;pickerEdited=false;pickerNote="";});
        }
        if(pages>1){if(pickerPage>0)pill(g,c,"‹ Previous",16,414,89,25,Ui.card2(),Ui.text(),()->pickerPage--);AppPaint.center(g,(pickerPage+1)+" / "+pages,140,432,11,Ui.text2());if(pickerPage+1<pages)pill(g,c,"Next ›",178,414,88,25,Ui.card2(),Ui.text(),()->pickerPage++);}
        if(selected!=null){boolean exported=!selected.exportId.isEmpty();pill(g,c,"Original",16,454,117,29,!pickerEdited?Ui.ACCENT:Ui.card2(),!pickerEdited?Color.WHITE:Ui.text(),()->pickerEdited=false);if(exported)pill(g,c,"Edited MP4",146,454,118,29,pickerEdited?Ui.ACCENT:Ui.card2(),pickerEdited?Color.WHITE:Ui.text(),()->pickerEdited=true);else Ui.text(g,"No edited export",151,473,Ui.font(400,11),Ui.text2());}
        if(!pickerNote.isEmpty())Ui.text(g,Ui.ellipsize(g,pickerNote,Ui.font(400,10),247),17,507,Ui.font(400,10),Ui.text2());
        pill(g,c,"Cancel",16,529,116,32,Ui.card2(),Ui.text(),this::cancelUpload);if(selected!=null)pill(g,c,"Select & send",146,529,118,32,Ui.ACCENT,Color.WHITE,this::selectUpload);else Ui.text(g,"Choose a clip first",151,549,Ui.font(400,11),Ui.text2());
    }
    private static int pixelX(double x){return Math.clamp((int)Math.round(x*2),0,WebProtocol.WIDTH-1);}
    private static int pixelY(double y){return Math.clamp((int)Math.round((y-TOP)*2),0,WebProtocol.HEIGHT-1);}
    @Override public void onScroll(double dy){if(!pickerTicket.isEmpty())return;if(moreOpen||search.focused()&&pointerY<TOP)return;WebProcess b=browser;if(b!=null)b.wheel(pixelX(pointerX),pixelY(pointerY),(int)Math.clamp(dy*2,-936,936));}
    @Override public boolean charTyped(char value){if(!pickerTicket.isEmpty()||moreOpen){typed.clear();return true;}if(search.focused()){typed.clear();return search.charTyped(value);}if(browser==null){typed.clear();return false;}String text=typed.push(value);if(!text.isEmpty())browser.text(text);return true;}
    @Override public boolean keyPressed(int key,int mods){
        typed.clear();if(!pickerTicket.isEmpty()){if(key==256)cancelUpload();return true;}
        if(app.equals("tiktok")&&(mods&2)!=0&&key==70){moreOpen=false;focusSearch();return true;}
        if(moreOpen){if(key==256)moreOpen=false;return true;}
        if(search.focused()){if(key==256){PhoneOS.get().focus=null;return true;}if((mods&2)!=0&&key==65){search.set("");return true;}return search.keyPressed(key,mods);}
        if(browser==null)return false;
        if(key==86&&(mods&2)!=0){String clip=Minecraft.getInstance().keyboardHandler.getClipboard();if(clip!=null&&!browser.paste(clip)){inputNotice=clip.length()>WebTextInput.MAX_PASTE?"Paste up to 4,096 characters at once.":"Browser busy. Try pasting again.";inputNoticeUntil=System.currentTimeMillis()+3500;}return true;}
        String name=switch(key){case 257,335->"ENTER";case 258->"TAB";case 256->"ESCAPE";case 259->"BACKSPACE";case 261->"DELETE";case 263->"LEFT";case 262->"RIGHT";case 265->"UP";case 264->"DOWN";case 268->"HOME";case 269->"END";case 266->"PAGEUP";case 267->"PAGEDOWN";case 65->(mods&2)!=0?"SELECTALL":"";default->"";};if(!name.isEmpty()){browser.key(name,mods&15);return true;}return (mods&2)!=0;
    }
}
