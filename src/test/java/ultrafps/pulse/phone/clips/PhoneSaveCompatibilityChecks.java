package ultrafps.pulse.phone.clips;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.DeflaterOutputStream;
import ultrafps.pulse.phone.apps.*;
import ultrafps.pulse.phone.spotify.SpotifyState;

/** Reads synthetic previous-release fixtures only; every mutation stays in a new supplied test folder. */
public final class PhoneSaveCompatibilityChecks {
    private static final Gson JSON=new Gson();
    private static int checks;
    private static void check(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
    private static JsonObject game(PhoneGameState state){var object=JSON.toJsonTree(state).getAsJsonObject();object.remove("spotify");return object;}
    private static void known(PhoneGameState state){
        check(state.schema==3&&state.wallet.balance==4321,"Previous schema and wallet retained");
        check(state.grower.level==7&&state.grower.lifetimeEarned==9876,"Previous garden levels/lifetime retained");
        check(state.minesWins==12&&state.connectBot==3,"Previous game statistics retained");
        check(state.stopwatch.elapsedMillis==123456&&state.stopwatch.laps.equals(List.of(12345L)),"Previous stopwatch and laps retained");
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("Read-only synthetic fixture and new disposable output required");
        Path source=Path.of(args[0]).toRealPath(),output=Path.of(args[1]).toAbsolutePath().normalize();
        if(output.startsWith(source)||source.startsWith(output))throw new IllegalArgumentException("Output must be separate from previous fixtures");
        Files.createDirectories(output);Path work=Files.createDirectory(output.resolve("compatibility-"+UUID.randomUUID()));
        byte[] oldBytes=Files.readAllBytes(source.resolve("legacy-schema3.json")),oldCode=Files.readAllBytes(source.resolve("legacy-save-code.txt"));
        JsonObject previous=JsonParser.parseString(new String(oldBytes,StandardCharsets.UTF_8)).getAsJsonObject();check(!previous.has("spotify"),"Genuine supplied synthetic previous state has no new private state");
        Path local=work.resolve("phone.json");Files.write(local,oldBytes,StandardOpenOption.CREATE_NEW);
        var disk=new LocalSaveFile<>(local,PhoneGameState.class,PhoneGameState::new,PhoneGameState::validate,PhoneGameState.SCHEMA);
        var migrated=disk.load();check(!disk.blocked(),"Actual LocalSaveFile loads old schema3 without protection/clearing");known(migrated);check(game(migrated).equals(previous),"Every old game field survives the actual disk load");
        check(migrated.spotify!=null&&migrated.spotify.jamLink.isEmpty()&&migrated.spotify.outgoing.isEmpty(),"New private state defaults empty");
        migrated.spotify.bind("1111111111");migrated.spotify.jamLink="https://open.spotify.com/socialsession/HEADLESS5400000";migrated.spotify.linkSetAt=1_800_000_000_000L;
        migrated.spotify.outgoing.add(new SpotifyState.Invite("00000000-0000-4000-8000-000000000540","1111111111","2222222222",migrated.spotify.jamLink,migrated.spotify.linkSetAt));
        check(disk.save(migrated),"Migrated progress saves atomically in new test fixture");
        var restarted=new LocalSaveFile<>(local,PhoneGameState.class,PhoneGameState::new,PhoneGameState::validate,PhoneGameState.SCHEMA);var reloaded=restarted.load();
        check(!restarted.blocked()&&reloaded.spotify.outgoing.size()==1,"Fresh LocalSaveFile instance reloads private local receipt");known(reloaded);check(game(reloaded).equals(previous),"All game fields remain exact after atomic save/reload");
        var legacy=PhoneSaveCode.decode(new String(oldCode,StandardCharsets.UTF_8));known(legacy);check(game(legacy).equals(previous),"Old save code restores every previous game field");
        var exported=PhoneSaveCode.decode(PhoneSaveCode.encode(reloaded));check(exported.spotify.self.isEmpty()&&exported.spotify.jamLink.isEmpty()&&exported.spotify.outgoing.isEmpty()&&exported.spotify.incoming.isEmpty()&&exported.spotify.seen.isEmpty(),"New portable code omits private Spotify data");check(game(exported).equals(previous),"Private omission does not alter old game progress");
        // A valid unkeyed transport checksum does not authorize replaying contact invitations.
        var compressed=new ByteArrayOutputStream();try(var zip=new DeflaterOutputStream(compressed)){zip.write(JSON.toJson(reloaded).getBytes(StandardCharsets.UTF_8));}byte[] packed=compressed.toByteArray();
        String supplied="PULSE1."+Base64.getUrlEncoder().withoutPadding().encodeToString(packed)+"."+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(packed),0,12);
        var crafted=PhoneSaveCode.decode(supplied);check(crafted.spotify.outgoing.isEmpty()&&crafted.spotify.jamLink.isEmpty()&&game(crafted).equals(previous),"Crafted checksum-correct code cannot restore pending invites");
        check(Arrays.equals(oldBytes,Files.readAllBytes(source.resolve("legacy-schema3.json")))&&Arrays.equals(oldCode,Files.readAllBytes(source.resolve("legacy-save-code.txt"))),"Previous fixture bytes were never modified");
        System.out.println("PHONE SAVE COMPATIBILITY "+checks+" PASS; legacy fixture read-only; new disposable directory only");
    }
}
