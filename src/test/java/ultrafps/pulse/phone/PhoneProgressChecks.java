package ultrafps.pulse.phone;

import ultrafps.pulse.phone.apps.*;
import com.google.gson.Gson;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

public final class PhoneProgressChecks {
    private static int checks;
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static void rejects(Runnable action,String label){try{action.run();throw new AssertionError(label);}catch(IllegalArgumentException expected){checks++;}}
    public static final class Sample {public int schema=1,value;void validate(){if(schema!=1||value<0)throw new IllegalArgumentException("Bad sample");}}
    private static LocalSaveFile<Sample> save(Path path){return new LocalSaveFile<>(path,Sample.class,Sample::new,Sample::validate);}
    public static void main(String[] args)throws Exception {
        Path fixtures=Path.of(args[0]).toAbsolutePath().resolve("run-"+UUID.randomUUID());Files.createDirectories(fixtures);
        Path path=fixtures.resolve("progress.json"),backup=fixtures.resolve("progress.json.bak");
        LocalSaveFile<Sample> disk=save(path);Sample value=disk.load();check(value.value==0&&!disk.blocked(),"Fresh save");
        value.value=25;check(disk.save(value),"First save");value.value=80;check(disk.save(value),"Second save");
        check(save(path).load().value==80,"Load primary");check(new Gson().fromJson(Files.readString(backup),Sample.class).value==25,"Backup contains prior save");
        Files.writeString(path,"{broken");byte[] broken=Files.readAllBytes(path);disk=save(path);value=disk.load();
        check(value.value==25&&!disk.blocked()&&!disk.status().isEmpty(),"Recover backup");value.value=30;check(disk.save(value),"Save recovered progress");
        check(new Gson().fromJson(Files.readString(backup),Sample.class).value==25,"Recovery preserves good backup");
        try(var files=Files.list(fixtures)){Path archive=files.filter(p->p.getFileName().toString().contains(".unreadable-")).findFirst().orElseThrow();check(Arrays.equals(broken,Files.readAllBytes(archive)),"Unreadable original archived unchanged");}
        Files.writeString(path,"{\"schema\":2,\"value\":900}");disk=save(path);value=disk.load();check(disk.blocked()&&value.value==0,"Newer schema protected rather than restoring stale backup");
        check(!disk.save(value)&&Files.readString(path).contains("900"),"Protected primary never overwritten");
        Files.writeString(path,"bad");Files.writeString(backup,"also bad");disk=save(path);disk.load();check(disk.blocked(),"Both invalid files protected");check(!disk.save(new Sample()),"Blocked write rejected");
        check(Files.readString(path).equals("bad")&&Files.readString(backup).equals("also bad"),"Failed recovery preserves both originals");
        Sample imported=new Sample();imported.value=409;
        check(disk.restore(imported)&&!disk.blocked(),"Explicit valid import recovers a protected save");
        check(save(path).load().value==409,"Imported recovery is readable after restart");
        try(var files=Files.list(fixtures)){Path archive=files.filter(p->p.getFileName().toString().contains(".before-import-")).findFirst().orElseThrow();check(Files.readString(archive.resolve("progress.json")).equals("bad")&&Files.readString(archive.resolve("progress.json.bak")).equals("also bad"),"Confirmed recovery archives both originals unchanged");}
        Files.writeString(path,"{\"schema\":2,\"value\":111}");Files.writeString(backup,"{\"schema\":2,\"value\":99}");disk=save(path);disk.load();check(disk.blocked(),"Newer version stays protected until explicit restore");
        check(disk.restore(imported)&&save(path).load().value==409,"Explicit import can recover after a version mismatch");
        check(Files.readString(backup).contains("99"),"Explicit import preserves the original backup file");
        Files.delete(path);Files.writeString(backup,"{\"value\":17}");disk=save(path);value=disk.load();check(value.value==17,"Backup recovery when primary missing");check(disk.save(value),"Save after missing primary recovery");
        Files.write(path,new byte[]{(byte)0xc3,0x28});Files.delete(backup);disk=save(path);disk.load();check(disk.blocked(),"Malformed UTF-8 protected");
        Files.writeString(path,"{\"schema\":1,\"value\":-5}");disk=save(path);disk.load();check(disk.blocked(),"Invalid values protected");
        Path noDirectory=fixtures.resolve("not-a-directory");Files.writeString(noDirectory,"keep");disk=save(noDirectory.resolve("save.json"));disk.load();check(!disk.save(new Sample())&&Files.readString(noDirectory).equals("keep"),"Write failure preserves unrelated file");

        PhoneGameState games=new Gson().fromJson("{\"schema\":1}",PhoneGameState.class);games.validate();
        check(games.stopwatch!=null&&games.fitness!=null&&games.tiles!=null,"Older saves initialize new game fields");
        games.tiles.newGame(new Random(7));games.stopwatch.start(10000);games.stopwatch.lap(11000);
        games.fitness.walk(.75,.1,LocalDate.of(2026,12,15));games.wallet.balance=782;games.grower.level=4;
        String code=PhoneSaveCode.encode(games);PhoneGameState restored=PhoneSaveCode.decode(code);
        check(restored.wallet.balance==782&&restored.grower.level==4&&restored.stopwatch.laps.size()==1&&restored.fitness.totalSteps==1,"Code restores independent progress systems");
        check(Arrays.equals(games.tiles.board,restored.tiles.board),"Code preserves board");
        rejects(()->PhoneSaveCode.decode(code.substring(0,code.length()-1)),"Truncated code");
        rejects(()->PhoneSaveCode.decode(code.substring(0,7)+(code.charAt(7)=='a'?'b':'a')+code.substring(8)),"Damaged payload");
        rejects(()->PhoneSaveCode.decode("PULSE2.abc.123"),"Unsupported code prefix");
        rejects(()->PhoneSaveCode.decode("x".repeat(2*1024*1024+1)),"Oversized code");
        rejects(()->BoundedJson.check("[".repeat(65)+"0"+"]".repeat(65)),"Deep JSON rejected before parsing");
        check(BoundedJson.check("{\"text\":\"[ { \\\"quoted\\\" } ]\"}").contains("quoted"),"JSON depth check respects strings and escapes");
        WalletState invalid=new WalletState();invalid.dailyEarned.put("blocks:2026-12-15",-1L);rejects(invalid::validate,"Negative daily counter rejected");
        invalid.dailyEarned.clear();invalid.escrow.put("a",WalletState.LIMIT);invalid.escrow.put("b",WalletState.LIMIT);rejects(invalid::validate,"Held balances cannot overflow cap");
        Path versioned=fixtures.resolve("versioned-games.json");
        var currentStore=new LocalSaveFile<>(versioned,PhoneGameState.class,PhoneGameState::new,PhoneGameState::validate,PhoneGameState.SCHEMA);
        check(games.schema==PhoneGameState.SCHEMA&&currentStore.save(games),"Old game data migrates to current schema and saves");
        var oldStore=new LocalSaveFile<>(versioned,PhoneGameState.class,PhoneGameState::new,PhoneGameState::validate);oldStore.load();
        check(oldStore.blocked(),"An older client protects newer game fields instead of dropping them");
        check(currentStore.load().wallet.balance==games.wallet.balance&&!currentStore.blocked(),"Current client reopens migrated progress");
        games.schema=PhoneGameState.SCHEMA+1;rejects(()->PhoneSaveCode.encode(games),"Unsupported schema export");

        List<String> defaults=List.of("contacts","notes","settings","pulse_games","pulse_fitness");
        check(HomeLayout.merge(List.of("notes","contacts","settings"),defaults).equals(List.of("notes","contacts","settings","pulse_games","pulse_fitness")),"Home preserves old user order");
        var merged=HomeLayout.merge(List.of("notes","notes","removed"),defaults);check(new HashSet<>(merged).size()==defaults.size()&&!merged.contains("removed"),"Home removes stale and duplicate entries");
        check(HomeLayout.merge(merged,defaults).equals(merged),"Home migration is idempotent");
        check(HomeLayout.merge(null,defaults).equals(defaults),"Home default layout");
        check(HomeLayout.merge(List.of("pulse_2048","notes"),defaults,id->id.equals("pulse_2048")||defaults.contains(id)).getFirst().equals("pulse_2048"),"Registered custom game icon survives an update");
        var fullHome=new ArrayList<String>();for(int i=0;i<16;i++)fullHome.add("owned_"+i);
        check(HomeLayout.merge(fullHome,defaults,id->true).equals(fullHome),"A full customized home is kept without overflowing or crashing");
        FitnessState fitness=new FitnessState();LocalDate day=LocalDate.of(2026,12,15);
        check(fitness.walk(.75,.05,day)==1,"Walking yields estimated step");
        check(fitness.walk(100,.05,day)==0&&fitness.walk(1,.01,day)==0,"Teleports and excessive speed excluded");
        check(fitness.walk(Double.NaN,.05,day)==0&&fitness.walk(.5,-1,day)==0,"Nonfinite and invalid elapsed time excluded");
        check(fitness.walk(.5,.5,day)==0,"Long tick stalls excluded");fitness.validate();
        StopwatchState watch=new StopwatchState();watch.start(1000);watch.lap(1500);watch.lap(2500);watch.pause(3000);
        check(watch.elapsed(99999)==2000&&watch.lapDuration(0)==500&&watch.lapDuration(1)==1000,"Stopwatch lap and pause semantics");
        watch.start(5000);check(watch.elapsed(4000)==2000,"Clock rollback cannot make stopwatch negative");
        check(WordDictionary.words().size()>15000&&WordDictionary.words().contains(WordDictionary.answer(day)),"Complete daily word dictionary");
        windowsSharing(fixtures);
        System.out.println("Phone progress checks: "+checks+" passed");
    }
    private static void windowsSharing(Path fixtures)throws Exception{
        if(!System.getProperty("os.name").startsWith("Windows"))return;
        java.nio.file.OpenOption denyDelete=(java.nio.file.OpenOption)java.lang.Enum.valueOf((Class)Class.forName("com.sun.nio.file.ExtendedOpenOption"),"NOSHARE_DELETE");
        Path file=fixtures.resolve("sharing.json");LocalSaveFile<Sample> store=save(file);Sample sample=store.load();sample.value=17;check(store.save(sample),"Sharing fixture saved");
        var temporary=java.nio.channels.FileChannel.open(file,Set.of(StandardOpenOption.READ,denyDelete));
        Thread release=new Thread(()->{try{Thread.sleep(130);temporary.close();}catch(Exception e){throw new AssertionError(e);}});release.start();sample.value=18;
        check(store.save(sample),"Temporary Windows rename lock is retried");release.join();
        check(save(file).load().value==18,"Retried save persists exactly once");
        byte[] prior=Files.readAllBytes(file);
        try(var permanent=java.nio.channels.FileChannel.open(file,Set.of(StandardOpenOption.READ,denyDelete))){sample.value=19;check(!store.save(sample),"Persistent Windows lock reports failure");check(Arrays.equals(prior,Files.readAllBytes(file)),"Persistent lock preserves original bytes");}
        check(store.save(sample)&&save(file).load().value==19,"Saving recovers when the Windows lock releases");
    }
}
