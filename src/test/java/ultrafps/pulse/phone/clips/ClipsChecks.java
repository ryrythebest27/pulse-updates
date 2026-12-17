package ultrafps.pulse.phone.clips;

import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import com.google.gson.*;
import ultrafps.pulse.phone.clips.*;

/** Standalone bounded model/local-persistence regressions; no game, capture,
 * native helper, accounts, network, sound device or user configuration is used. */
public final class ClipsChecks {
    private static int checks;
    private static final Gson JSON=new Gson();
    private static void yes(boolean value,String label){checks++;if(!value)throw new AssertionError(label);}
    private static void rejects(Runnable action,String label){boolean rejected=false;try{action.run();}catch(RuntimeException expected){rejected=true;}yes(rejected,label);}
    private static ClipsState.Clip clip(){return new ClipsState.Clip(UUID.randomUUID().toString(),"Minecraft moment",1_800_000_000_000L,60_000,1280,720,30,1_000_000);}
    private static void metadata(){
        var state=new ClipsState();var c=clip();state.add(c);c.title="Changed outside";yes(state.clips.getFirst().title.equals("Minecraft moment"),"add copies caller metadata");
        var values=state.snapshot();rejects(()->values.clear(),"immutable list");values.getFirst().edit.endMs=500;yes(state.clips.getFirst().edit.endMs==60_000,"snapshot deep-copies edit");
        var e=new ClipsState.Edit(200,2000,ClipsState.Aspect.CROP_9_16);yes(state.edit(state.clips.getFirst().id,e),"edit existing clip");e.endMs=800;yes(state.clips.getFirst().edit.endMs==2000,"edit copies caller");
        rejects(()->state.add(state.clips.getFirst()),"duplicate source");
        for(var change:List.<java.util.function.Consumer<ClipsState.Clip>>of(
            v->v.id="../source",v->v.title="bad\nname",v->v.title="x".repeat(65),v->v.title=" ",v->v.createdAt=-1,v->v.createdAt=Long.MAX_VALUE,v->v.durationMs=Long.MAX_VALUE,v->v.durationMs=99,v->v.width=Integer.MAX_VALUE,v->v.height=0,v->v.fps=0,v->v.fps=61,v->v.sourceBytes=Long.MAX_VALUE,v->v.sourceBytes=0,v->v.edit=null,v->v.edit.aspect=null,v->v.edit.startMs=-1,v->v.edit.endMs=60_001,v->v.edit.endMs=99,v->v.edit.startMs=Long.MAX_VALUE,v->v.exportId=null,v->v.exportId=v.id,v->v.exportId=UUID.randomUUID().toString(),v->v.exportedAt=1)){
            var bad=clip();change.accept(bad);rejects(bad::validate,"invalid imported clip metadata");
        }
        var second=clip();state.add(second);state.clips.getFirst().exportId=second.id;state.clips.getFirst().exportedAt=1;rejects(state::validate,"export cannot alias another source");
        var full=new ClipsState();for(int i=0;i<ClipsState.CAP;i++)full.add(clip());full.validate();rejects(()->full.add(clip()),"library cap");
        var serialized=JSON.fromJson(JSON.toJson(full),ClipsState.class);serialized.validate();yes(serialized.clips.size()==ClipsState.CAP,"full library JSON roundtrip");
        var unicode=clip();unicode.title="Clip "+new String(Character.toChars(0x1D800));unicode.validate();yes(JSON.fromJson(JSON.toJson(unicode),ClipsState.Clip.class).title.equals(unicode.title),"supplementary code point with surrogate-range low16bits roundtrips");
        unicode.title="Clip \uD800";rejects(unicode::validate,"isolated high surrogate rejected");unicode.title="Clip \uDC00";rejects(unicode::validate,"isolated low surrogate rejected");
        full.schema=2;rejects(full::validate,"future schema rejected");
    }
    private static void timeline(){
        var t=new ClipsTimeline(60_000,new ClipsState.Edit(0,60_000,ClipsState.Aspect.ORIGINAL));
        t.start(Long.MAX_VALUE);yes(t.edit().startMs==59_900,"start clamped to minimum range without overflow");t.end(Long.MIN_VALUE);yes(t.edit().endMs==60_000,"end clamp keeps minimum selection");
        t.start(-1);t.end(10_000);t.seek(500);t.toggle(1_000_000_000);t.update(2_000_000_000);yes(t.position()==1500&&t.playing(),"play follows real monotonic source time");t.update(40_000_000_000L);yes(t.position()==10_000&&!t.playing(),"play stops exactly at out point");
        t.toggle(50_000_000_000L);yes(t.position()==0&&t.playing(),"play at end restarts selected range");t.update(49_000_000_000L);yes(!t.playing(),"backward clock safely pauses");
        t.seek(Long.MAX_VALUE);yes(t.position()==10_000,"seek upper bound");t.seek(Long.MIN_VALUE);yes(t.position()==0,"seek lower bound");rejects(()->t.at(Double.NaN),"NaN pointer");rejects(()->t.at(Double.POSITIVE_INFINITY),"infinite pointer");yes(t.at(-10)==0&&t.at(10)==60_000,"pointer fractions clamp");
        var rng=new Random(540);for(int i=0;i<25_000;i++){
            switch(i%4){case 0->t.start(rng.nextLong());case 1->t.end(rng.nextLong());case 2->t.seek(rng.nextLong());default->t.aspect(ClipsState.Aspect.values()[i%3]);}
            t.edit().validate(t.duration());yes(t.position()>=t.edit().startMs&&t.position()<=t.edit().endMs,"fuzzed editor keeps valid range/playhead");
        }
    }
    private static void persistence(Path root)throws Exception{
        Path folder=Files.createTempDirectory(root,"clips-library-");var store=new ClipsStore(folder);yes(!store.blocked()&&store.clips().isEmpty(),"fresh private library");var c=clip();yes(store.add(c),"record metadata atomically saved");yes(new ClipsStore(folder).clip(c.id).durationMs==60_000,"actual disk reload");
        yes(store.edit(c.id,new ClipsState.Edit(1000,2000,ClipsState.Aspect.FIT_9_16)),"edit persisted");var loaded=new ClipsStore(folder);yes(loaded.clip(c.id).edit.startMs==1000&&loaded.clip(c.id).edit.aspect==ClipsState.Aspect.FIT_9_16,"range/aspect survive restart");
        yes(!store.edit(c.id,new ClipsState.Edit(Long.MAX_VALUE,0,null))&&store.clip(c.id).edit.startMs==1000,"invalid edit rolls back");
        String export=UUID.randomUUID().toString();yes(store.exported(c.id,export,1_800_000_100_000L)&&new ClipsStore(folder).clip(c.id).exportId.equals(export),"export receipt persisted");yes(!store.exported(c.id,c.id,1)&&store.clip(c.id).exportId.equals(export),"export cannot replace original metadata");
        var copy=store.clip(c.id);copy.edit.startMs=0;yes(store.clip(c.id).edit.startMs==1000,"store exposes copies");
        Path temp=folder.resolve("library.json.tmp");Files.createDirectory(temp);yes(!store.remove(c.id)&&store.clip(c.id)!=null,"failed atomic write cannot erase in-memory original");Files.delete(temp);yes(store.remove(c.id)&&new ClipsStore(folder).clips().isEmpty(),"explicit removal persists");
        Path protectedFolder=Files.createTempDirectory(root,"clips-future-");Path future=protectedFolder.resolve("library.json");String value="{\"schema\":2,\"clips\":[]}";Files.writeString(future,value);var blocked=new ClipsStore(protectedFolder);yes(blocked.blocked()&&!blocked.add(clip())&&Files.readString(future).equals(value),"future library preserved read-only");
        Path recovery=Files.createTempDirectory(root,"clips-recovery-");var healthy=new ClipsStore(recovery);yes(healthy.add(c)&&healthy.edit(c.id,new ClipsState.Edit(1500,2500,ClipsState.Aspect.ORIGINAL)),"backup prepared");Files.writeString(recovery.resolve("library.json"),"broken");var recovered=new ClipsStore(recovery);yes(!recovered.blocked()&&recovered.clip(c.id)!=null&&recovered.clip(c.id).edit.startMs==0,"corrupt primary recovers last atomic backup");
    }
    private static void uiBoundary(){
        rejects(()->new ClipsUi.Status(true,ClipsUi.Capture.IDLE,0,120_000,ClipsUi.Export.RUNNING,Double.NaN,"",""),"NaN export progress");rejects(()->new ClipsUi.Status(true,ClipsUi.Capture.IDLE,0,120_000,ClipsUi.Export.RUNNING,1.1,"",""),"overflow export progress");rejects(()->new ClipsUi.Status(true,ClipsUi.Capture.RECORDING,Long.MAX_VALUE,120_000,ClipsUi.Export.IDLE,0,"",""),"unbounded elapsed");rejects(()->new ClipsUi.Status(true,ClipsUi.Capture.IDLE,0,120_000,ClipsUi.Export.IDLE,0,"","raw\nstatus"),"multiline status");
        String id=clip().id;var image=new BufferedImage(360,640,BufferedImage.TYPE_INT_RGB);yes(new ClipsUi.Frame(id,100,image).image()==image,"real decoder frame accepted");rejects(()->new ClipsUi.Frame("../clip",0,image),"preview path rejected");rejects(()->new ClipsUi.Frame(id,Long.MAX_VALUE,image),"unbounded preview time");rejects(()->new ClipsUi.Frame(id,0,new BufferedImage(1281,1,BufferedImage.TYPE_INT_RGB)),"preview dimensions bounded");
        yes(!ClipsUi.service().snapshot().available()&&!ClipsUi.service().start(30)&&ClipsUi.service().preview()==null,"unwired service reports unavailable without fake media");
    }
    public static void main(String[] args)throws Exception{if(args.length!=1)throw new IllegalArgumentException("private test output directory required");Path root=Path.of(args[0]).toAbsolutePath().normalize();Files.createDirectories(root);metadata();timeline();persistence(root);uiBoundary();System.out.println("CLIPS PASS "+checks+" model/persistence bounds; no capture/helper/game/network/audio device accessed");}
}
