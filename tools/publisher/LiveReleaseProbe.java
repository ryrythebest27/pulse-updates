package pulse.publisher;
import ultrafps.pulse.update.core.*;
import java.nio.file.*;
import java.util.Locale;
public final class LiveReleaseProbe {
    public static void main(String[] args)throws Exception{
        if(args.length!=3)throw new IllegalArgumentException("Use output-directory expected-version expected-sha256");
        if(args[0]==null||args[0].isBlank())throw new IllegalArgumentException("Output directory is required");
        String expectedVersion=new ReleaseVersion(args[1]).value;
        if(args[2]==null||!args[2].matches("[0-9a-fA-F]{64}"))throw new IllegalArgumentException("Expected SHA-256 must contain 64 hexadecimal characters");
        String expectedHash=args[2].toLowerCase(Locale.ROOT);
        Path output=Path.of(args[0]).toAbsolutePath().normalize();
        Files.createDirectories(output);output=SafeUpdateFiles.directory(output);
        byte[] envelope=ReleaseDownload.manifest();
        SignedRelease release=SignedRelease.verify(envelope,TrustedReleaseKey.get());
        if(!release.version().equals(expectedVersion)||!release.sha256().equals(expectedHash))throw new IllegalStateException("Public release does not match the expected version and SHA-256");
        Path stage=Files.createTempDirectory(output,"live-probe-");
        ReleaseDownload.asset(release,stage.resolve("payload.jar"));
        System.out.println("LIVE SIGNED DOWNLOAD VERIFIED "+release.version()+" SHA256="+release.sha256()+" bytes="+release.size());
    }
}

