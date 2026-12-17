package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import fr.zeffut.mcphone.client.ui.*;
import ultrafps.pulse.phone.clips.*;

/** Local Minecraft recording library and nondestructive trim editor. Source frames
 * always come from the real decoder service; no network or external app is opened. */
public final class ClipsApp extends App {
    private static final Color CORAL=new Color(0xF56378),INK=new Color(0x131925),MINT=new Color(0x52DDB2);
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("MMM d · HH:mm",Locale.ROOT).withZone(ZoneId.systemDefault());
    private final GameFeedback feedback=new GameFeedback();
    private ClipsState.Clip selected;
    private ClipsTimeline timeline;
    private boolean active,dirty,confirmDelete;
    private long requestAt,lastRequested=-1;
    private int dragMode;
    private int durationSeconds=30;
    private String notice="";
    public ClipsApp(){super("pulse_clips","Clips");}
    private static ClipsUi.Service service(){return ClipsUi.service();}
    private static String seconds(long value){return String.format(Locale.ROOT,"%.1fs",value/1000d);}
    private static String clock(long value){return String.format(Locale.ROOT,"%d:%02d.%01d",value/60000,(value/1000)%60,(value/100)%10);}
    private void note(String value){notice=value;}
    private void button(Graphics2D g,Ctx c,String label,double x,double y,double w,double h,Color color,Runnable action){AppPaint.button(g,c,label,x,y,w,h,color,color==CORAL||color==MINT?INK:Ui.text(),action==null?null:()->{feedback.press(x,y,w,h,color);action.run();});feedback.button(g,x,y,w,h);}
    private void small(Graphics2D g,String text,double x,double y,int size,Color color){Ui.text(g,text,x,y,Ui.font(400,size),color);}
    private void lines(Graphics2D g,String text,double x,double y,double width,int size){for(String line:Ui.wrap(g,text,Ui.font(400,size),width)){small(g,line,x,y,size,Ui.text2());y+=size+4;}}
    @Override public void onOpen(){active=true;notice="";confirmDelete=false;lastRequested=-1;requestAt=0;scroll.reset();tick();}
    @Override public void onClose(){active=false;confirmDelete=false;save();if(timeline!=null)timeline.pause();service().releasePreview();}
    @Override public boolean back(){if(confirmDelete){confirmDelete=false;return true;}if(selected!=null){library();return true;}return false;}
    @Override public boolean animating(){var s=service().snapshot();return super.animating()||feedback.active()||timeline!=null&&timeline.playing()||s.busy()||s.export()==ClipsUi.Export.RUNNING;}
    @Override public void tick(){
        if(!active||selected==null||timeline==null)return;
        timeline.update(System.nanoTime());long now=System.nanoTime();long position=timeline.position();
        if(position!=lastRequested&&(requestAt==0||now-requestAt>=50_000_000L||now<requestAt)){requestAt=now;lastRequested=position;service().requestPreview(selected.id,position);}
    }
    private boolean save(){if(!dirty||selected==null||timeline==null)return true;boolean saved=service().saveEdit(selected.id,timeline.edit());if(saved){selected.edit=timeline.edit();dirty=false;}else note("Edit could not be saved. Try again before leaving.");return saved;}
    private void library(){if(!save())return;if(timeline!=null)timeline.pause();service().releasePreview();selected=null;timeline=null;confirmDelete=false;scroll.reset();lastRequested=-1;}
    private void edit(ClipsState.Clip clip){if(!save())return;service().releasePreview();selected=clip.copy();timeline=new ClipsTimeline(clip.durationMs,clip.edit);dirty=false;confirmDelete=false;notice="";lastRequested=-1;requestAt=0;scroll.reset();tick();}
    private void changed(){dirty=true;lastRequested=-1;requestAt=0;}
    private void endpoint(boolean start,long change){if(timeline==null)return;var e=timeline.edit();if(start)timeline.start(e.startMs+change);else timeline.end(e.endMs+change);changed();save();tick();}
    private void aspect(ClipsState.Aspect value){timeline.aspect(value);changed();save();}
    private void record(){notice="";if(!service().start(durationSeconds))note("Recording could not start. Check the status below.");}
    private void stop(){notice="";if(!service().stop())note("Recording could not stop. Check the status below.");}
    private void export(){if(selected==null||!save())return;timeline.pause();notice="";if(!service().export(selected.id,timeline.edit()))note("Export could not start. Check the status below.");}
    private void delete(){if(selected==null)return;String id=selected.id;if(service().delete(id)){dirty=false;selected=null;timeline=null;confirmDelete=false;service().releasePreview();note("Clip deleted from this local library.");}else{confirmDelete=false;note("Clip could not be deleted. It may still be busy.");}}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);if(selected==null)library(g,c);else editor(g,c);
        Ui.fill(g,Ui.bg(),0,548,280,31,0);String message=!notice.isEmpty()?notice:service().snapshot().message();small(g,Ui.ellipsize(g,message,Ui.font(400,10),248),16,565,10,Ui.text2());
        if(confirmDelete)confirmation(g,c);
    }
    private void library(Graphics2D g,Ctx c){
        header(g,c,"Clips",null,null);var s=service().snapshot();
        Ui.fill(g,INK,12,93,256,162,18);small(g,"CAPTURE A MOMENT",25,116,10,new Color(0xB5C5D9));
        boolean rec=s.capture()==ClipsUi.Capture.RECORDING,finalizing=s.capture()==ClipsUi.Capture.FINALIZING,preparing=s.capture()==ClipsUi.Capture.STARTING||s.capture()==ClipsUi.Capture.COUNTDOWN;
        Ui.circle(g,rec?CORAL:new Color(0x65748A),31,143,4);String captureTitle=rec?clock(s.elapsedMs()):finalizing?"Finishing clip…":preparing?"Preparing recorder…":"Ready when you are";Ui.text(g,captureTitle,43,151,Ui.fit(g,captureTitle,600,21,15,212),Color.WHITE);
        small(g,"Game video · microphone stays off",25,174,10,new Color(0xB5C5D9));
        if(rec||preparing)button(g,c,preparing?"Cancel":"■  Stop",25,187,116,27,CORAL,this::stop);
        else if(finalizing)small(g,"Saving the real MP4 to your local library",25,205,10,new Color(0xB5C5D9));
        else button(g,c,"●  Record",25,187,116,27,CORAL,s.available()?this::record:null);
        small(g,"Up to "+(s.busy()?s.maxDurationMs()/1000:durationSeconds)+" seconds",151,205,10,new Color(0xB5C5D9));
        int[] limits={15,30,60,120};for(int i=0;i<limits.length;i++){int limit=limits[i];button(g,c,limit+"s",23+i*60,224,53,22,durationSeconds==limit?MINT:Ui.card2(),s.busy()?null:()->durationSeconds=limit);}
        var clips=service().clips();AppPaint.text(g,"Your library",17,281,17,Ui.text());Ui.text(g,clips.size()+" / "+ClipsState.CAP,264,280,Ui.font(400,10),Ui.text2(),Ui.Align.RIGHT);
        Shape oldClip=g.getClip();var transform=g.getTransform();g.clipRect(8,293,264,244);g.translate(0,-scroll.offset());
        if(clips.isEmpty()){
            Ui.fill(g,Ui.card(),13,308,254,170,16);Ui.glyph(g,"camera",CORAL,119,334,42);AppPaint.center(g,"Keep the good moments",140,405,17,Ui.text());lines(g,"Record gameplay, trim it, then export an MP4. Nothing is uploaded or posted.",32,429,218,11);
        }
        for(int i=0;i<clips.size();i++){
            var clip=clips.get(i);double y=302+i*88;Ui.fill(g,Ui.card(),12,y,256,78,14);Ui.fill(g,INK,21,y+12,63,52,9);Ui.glyph(g,"play",MINT,43,y+28,19);small(g,clock(clip.durationMs),25,y+59,8,Color.WHITE);
            Ui.text(g,Ui.ellipsize(g,clip.title,Ui.font(600,13),159),96,y+23,Ui.font(600,13),Ui.text());small(g,DATE.format(Instant.ofEpochMilli(clip.createdAt)),96,y+40,10,Ui.text2());small(g,clip.width+"×"+clip.height+" · "+clip.fps+"fps"+(clip.exportId.isEmpty()?"":" · exported"),96,y+57,9,Ui.text2());c.button(12,y,256,78,()->edit(clip));
        }
        g.setTransform(transform);g.setClip(oldClip);scroll.setMax(Math.max(190,clips.size()*88+16),244);
    }
    private void editor(Graphics2D g,Ctx c){
        navBar(g,c,"Edit clip","Clips",this::library);var status=service().snapshot();boolean busy=status.export()==ClipsUi.Export.RUNNING;
        Ui.text(g,Ui.ellipsize(g,selected.title,Ui.font(600,12),250),16,91,Ui.font(600,12),Ui.text());
        preview(g,12,101,256,171);
        var frame=service().preview();boolean source=frame!=null&&frame.clipId().equals(selected.id);String progress=clock(timeline.position())+" / "+clock(timeline.duration());
        small(g,progress,16,290,11,Ui.text2());button(g,c,timeline.playing()?"Pause":"Play",208,277,59,26,MINT,()->{timeline.toggle(System.nanoTime());tick();});
        if(source&&Math.abs(frame.requestedMs()-timeline.position())>800)small(g,"Decoding next frame…",21,260,9,Color.WHITE);
        var edit=timeline.edit();small(g,"TRIM",16,321,10,Ui.text2());small(g,seconds(edit.endMs-edit.startMs)+" selected",165,321,10,Ui.text2());
        timeline(g,c,22,332,236,25);
        small(g,"Start "+seconds(edit.startMs),16,381,11,Ui.text());small(g,"End "+seconds(edit.endMs),150,381,11,Ui.text());
        button(g,c,"−0.1",16,390,57,25,Ui.card2(),busy?null:()->endpoint(true,-100));button(g,c,"+0.1",78,390,57,25,Ui.card2(),busy?null:()->endpoint(true,100));button(g,c,"−0.1",146,390,57,25,Ui.card2(),busy?null:()->endpoint(false,-100));button(g,c,"+0.1",208,390,57,25,Ui.card2(),busy?null:()->endpoint(false,100));
        var modes=ClipsState.Aspect.values();String[] labels={"Original","9:16 Crop","9:16 Fit"};for(int i=0;i<3;i++){var mode=modes[i];button(g,c,labels[i],15+i*86,429,80,28,edit.aspect==mode?MINT:Ui.card2(),busy?null:()->aspect(mode));}
        if(busy){double value=status.progress();Ui.fill(g,Ui.card2(),17,473,246,7,3);Ui.fill(g,MINT,17,473,246*value,7,3);small(g,"Exporting "+Math.round(value*100)+"%",17,496,11,Ui.text());button(g,c,"Cancel export",158,486,107,30,Ui.card2(),()->{if(!service().cancelExport())note("Export is already finishing.");});}
        else{button(g,c,"Export MP4",16,478,180,34,CORAL,this::export);button(g,c,"Delete",203,478,62,34,Ui.card2(),()->{timeline.pause();confirmDelete=true;});String suffix=status.export()==ClipsUi.Export.DONE&&status.exportClipId().equals(selected.id)?"Export saved locally. Your original is kept.":status.export()==ClipsUi.Export.CANCELLED?"Export cancelled. Your original is kept.":"Trim keeps the original. Export creates a new MP4.";small(g,Ui.ellipsize(g,suffix,Ui.font(400,9),246),17,533,9,Ui.text2());}
    }
    private void preview(Graphics2D g,double x,double y,double w,double h){
        Ui.fill(g,Color.BLACK,x,y,w,h,12);var frame=service().preview();
        if(frame==null||!frame.clipId().equals(selected.id)){AppPaint.center(g,"Decoding preview…",x+w/2,y+h/2,13,new Color(0xCBD5E1));return;}
        BufferedImage image=frame.image();double targetW=w,targetH=h;var mode=timeline.edit().aspect;
        if(mode!=ClipsState.Aspect.ORIGINAL){targetW=Math.min(w,h*9/16d);targetH=targetW*16/9d;}
        double left=x+(w-targetW)/2,top=y+(h-targetH)/2;Graphics2D out=(Graphics2D)g.create();try{out.clip(new RoundRectangle2D.Double(left,top,targetW,targetH,mode==ClipsState.Aspect.ORIGINAL?20:0,mode==ClipsState.Aspect.ORIGINAL?20:0));out.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);double scale=mode==ClipsState.Aspect.CROP_9_16?Math.max(targetW/image.getWidth(),targetH/image.getHeight()):Math.min(targetW/image.getWidth(),targetH/image.getHeight());int dw=(int)Math.round(image.getWidth()*scale),dh=(int)Math.round(image.getHeight()*scale);out.drawImage(image,(int)Math.round(left+(targetW-dw)/2),(int)Math.round(top+(targetH-dh)/2),dw,dh,null);}finally{out.dispose();}
        if(mode!=ClipsState.Aspect.ORIGINAL)Ui.stroke(g,new Color(0x667788),left,top,targetW,targetH,0,.6f);
    }
    private void timeline(Graphics2D g,Ctx c,double x,double y,double w,double h){
        var e=timeline.edit();double a=x+w*e.startMs/timeline.duration(),b=x+w*e.endMs/timeline.duration(),p=x+w*timeline.position()/timeline.duration();Ui.fill(g,Ui.card2(),x,y,w,h,7);Ui.fill(g,new Color(0x286658),a,y,b-a,h,0);Ui.stroke(g,MINT,a,y,b-a,h,0,1.5f);Ui.fill(g,MINT,a-3,y-3,6,h+6,2);Ui.fill(g,MINT,b-3,y-3,6,h+6,2);Ui.fill(g,Color.WHITE,p-1,y-4,2,h+8,1);
        if(!confirmDelete&&service().snapshot().export()!=ClipsUi.Export.RUNNING)c.press(x-8,y-8,w+16,h+16,new Ctx.Press(){
            public void down(double px,double py){double da=Math.abs(px-a),db=Math.abs(px-b);dragMode=Math.min(da,db)<=11?(da<=db?1:2):3;move(px,py);}
            public void move(double px,double py){long at=timeline.at((px-x)/w);if(dragMode==1)timeline.start(at);else if(dragMode==2)timeline.end(at);else timeline.seek(at);if(dragMode<3)dirty=true;lastRequested=-1;requestAt=0;tick();}
            public void up(double px,double py,boolean cancel){if(!cancel)move(px,py);dragMode=0;save();}
        });
    }
    private void confirmation(Graphics2D g,Ctx c){
        Ui.fill(g,new Color(0,0,0,185),0,74,280,506,0);c.button(0,74,280,506,()->confirmDelete=false);Ui.fill(g,Ui.card(),20,211,240,170,18);AppPaint.center(g,"Delete this local clip?",140,242,17,Ui.text());lines(g,"Deletes the recording and its saved export. This cannot be undone.",37,267,207,12);button(g,c,"Keep clip",34,329,99,32,Ui.card2(),()->confirmDelete=false);button(g,c,"Delete",145,329,99,32,CORAL,this::delete);
    }
}
