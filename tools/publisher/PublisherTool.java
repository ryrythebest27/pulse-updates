package pulse.publisher;

import com.google.gson.*;
import ultrafps.pulse.update.core.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.security.spec.*;
import java.time.Instant;
import java.util.*;

/** Local release tooling. Never packaged with the client; never prints private key material. */
public final class PublisherTool {
    public static void main(String[] a)throws Exception {
        if(a.length==2&&a[0].equals("keygen")){
            Path file=Path.of(a[1]);
            if(Files.exists(file,LinkOption.NOFOLLOW_LINKS))throw new IllegalStateException("Publisher key already exists; refusing to replace it");
            KeyPair pair=KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
            SafeUpdateFiles.create(file,pair.getPrivate().getEncoded());
            SafeUpdateFiles.create(file.resolveSibling("release-public.der"),pair.getPublic().getEncoded());
            System.out.println("PUBLIC_KEY="+Base64.getEncoder().encodeToString(pair.getPublic().getEncoded()));return;
        }
        if(a.length!=6||!a[0].equals("sign"))throw new IllegalArgumentException("sign <private.pk8> <pulse.jar> <notes.txt> <output.json> <public.der>");
        Path jar=Path.of(a[2]);String version=SignedRelease.jarVersion(jar,null);
        String file="pulse-"+version+"+26.3.jar";
        if(!jar.getFileName().toString().equals(file))throw new IllegalArgumentException("Unexpected artifact file name");
        String notes=Files.readString(Path.of(a[3]),StandardCharsets.UTF_8);if(notes.length()>3000)throw new IllegalArgumentException("Release notes exceed limit");
        JsonObject p=new JsonObject();p.addProperty("schema",1);p.addProperty("modId","pulse");p.addProperty("minecraft","26.3");p.addProperty("version",version);p.addProperty("fileName",file);
        p.addProperty("url","https://github.com/"+SignedRelease.REPOSITORY+"/releases/download/v"+version+"/"+file);
        p.addProperty("sha256",SignedRelease.hash(jar));p.addProperty("size",Files.size(jar));p.addProperty("releasedAt",Instant.now().getEpochSecond());p.addProperty("notes",notes);
        byte[] payload=p.toString().getBytes(StandardCharsets.UTF_8);
        PrivateKey key=KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(SafeUpdateFiles.read(Path.of(a[1]),1024)));
        Signature signer=Signature.getInstance("Ed25519");signer.initSign(key);signer.update(payload);
        JsonObject envelope=new JsonObject();envelope.addProperty("signed",Base64.getEncoder().encodeToString(payload));envelope.addProperty("signature",Base64.getEncoder().encodeToString(signer.sign()));
        byte[] out=envelope.toString().getBytes(StandardCharsets.UTF_8);
        PublicKey publicKey=KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(SafeUpdateFiles.read(Path.of(a[5]),1024)));
        SignedRelease.verify(out,publicKey).checkJar(jar);SafeUpdateFiles.create(Path.of(a[4]),out);
        System.out.println("Verified signed release "+version+" SHA256="+SignedRelease.hash(jar));
    }
}
