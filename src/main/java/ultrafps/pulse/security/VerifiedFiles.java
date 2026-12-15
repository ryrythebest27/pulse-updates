package ultrafps.pulse.security;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Hash checks for the fixed, bundled chess executable. No network or shell access. */
public final class VerifiedFiles {
    public static final String STOCKFISH_SHA256 =
            "9bde420202717ce083412027fbfb8c5c935b537591d712be8a8a8bae92f6e8d6";

    private VerifiedFiles() {}

    public static String sha256(Path file) throws IOException {
        final MessageDigest digest;
        try { digest = MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException impossible) { throw new IOException(impossible); }
        try (InputStream input = Files.newInputStream(file)) {
            byte[] buffer = new byte[65536];
            for (int count; (count = input.read(buffer)) != -1;) digest.update(buffer, 0, count);
        }
        return HexFormat.of().formatHex(digest.digest());
    }

    public static boolean matches(Path file, String expected) throws IOException {
        return Files.isRegularFile(file) && expected.equalsIgnoreCase(sha256(file));
    }

    public static void require(Path file, String expected) throws IOException {
        if (!matches(file, expected)) throw new IOException("Bundled chess engine failed its SHA-256 check");
    }
}
