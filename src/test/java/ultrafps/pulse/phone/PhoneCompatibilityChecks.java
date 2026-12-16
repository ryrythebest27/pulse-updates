package ultrafps.pulse.phone.apps;

import com.google.gson.*;
import java.nio.file.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.DeflaterOutputStream;
import ultrafps.pulse.phone.spotify.*;

/** Synthetic previous-release saves and real save-code migration, without personal files. */
public final class PhoneCompatibilityChecks {
    private static final Gson JSON=new Gson();
    private static int checks;
    private static void check(boolean value,String label){if(!value)throw new AssertionError(label);checks++;}
    private static JsonObject progress(PhoneGameState state){var json=JSON.toJsonTree(state).getAsJsonObject();json.remove("spotify");return json;}
    public static void main(String[] args)throws Exception{
        Path fixture=Path.of(args[0]);var oldJson=JsonParser.parseString(Files.readString(fixture.resolve("legacy-schema3.json"))).getAsJsonObject();
        check(!oldJson.has("spotify"),"Fixture is from the previous release");
        var migrated=JSON.fromJson(oldJson,PhoneGameState.class);migrated.validate();
        check(migrated.schema==3&&migrated.spotify!=null&&migrated.spotify.incoming.isEmpty(),"Missing new state migrates with the same save schema");
        check(progress(migrated).equals(oldJson),"Every previous game field is preserved exactly");
        var fromCode=PhoneSaveCode.decode(Files.readString(fixture.resolve("legacy-save-code.txt")));
        check(progress(fromCode).equals(oldJson)&&fromCode.spotify.jamLink.isEmpty(),"Previous release save code restores all game fields");
        var disk=new LocalSaveFile<>(fixture.resolve("new-autosave.json"),PhoneGameState.class,PhoneGameState::new,PhoneGameState::validate,PhoneGameState.SCHEMA);
        migrated.spotify.bind("1111111111");migrated.spotify.jamLink="https://open.spotify.com/socialsession/SYNTHETIC0000";migrated.spotify.linkSetAt=1_800_000_000_000L;
        migrated.spotify.outgoing.add(new SpotifyState.Invite("00000000-0000-0000-0000-000000000099","1111111111","2222222222",migrated.spotify.jamLink,migrated.spotify.linkSetAt));
        check(disk.save(migrated),"New local autosave accepts migrated progress and private invitations");
        var reloaded=disk.load();check(!disk.blocked()&&reloaded.spotify.outgoing.size()==1&&reloaded.spotify.jamLink.equals(migrated.spotify.jamLink),"Local invitation state persists");
        check(progress(reloaded).equals(oldJson),"Local save leaves all existing game fields intact");
        var exported=PhoneSaveCode.decode(PhoneSaveCode.encode(reloaded));
        check(exported.spotify.jamLink.isEmpty()&&exported.spotify.self.isEmpty()&&exported.spotify.incoming.isEmpty()&&exported.spotify.outgoing.isEmpty()&&exported.spotify.seen.isEmpty(),"Backup code excludes private links and contact invitation receipts");
        check(progress(exported).equals(oldJson),"Private invitation omission preserves all game progress");
        // A valid transport checksum must not authorize invitation replay on import.
        var packed=new ByteArrayOutputStream();try(var zip=new DeflaterOutputStream(packed)){zip.write(JSON.toJson(reloaded).getBytes(StandardCharsets.UTF_8));}
        byte[] bytes=packed.toByteArray();String supplied="PULSE1."+Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)+"."+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes),0,12);
        var untrusted=PhoneSaveCode.decode(supplied);
        check(untrusted.spotify.outgoing.isEmpty()&&untrusted.spotify.jamLink.isEmpty()&&progress(untrusted).equals(oldJson),"A supplied save code cannot inject invitations to be resent automatically");
        System.out.println("PHONE SAVE COMPATIBILITY "+checks+" PASS");
    }
}
