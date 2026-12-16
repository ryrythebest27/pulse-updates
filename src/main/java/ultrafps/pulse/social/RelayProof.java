package ultrafps.pulse.social;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** A single fixed-domain challenge signature. Never sends a Minecraft access token or private key. */
public final class RelayProof {
    private RelayProof(){}
    public static JsonObject sign(UUID account,PrivateKey key,byte[] publicDer,byte[] certificate,long expires,String nonce,long now)throws GeneralSecurityException{
        if(account==null||key==null||!"RSA".equals(key.getAlgorithm())||publicDer==null||publicDer.length<128||publicDer.length>1024||certificate==null||certificate.length<128||certificate.length>1024||expires<=now||expires-now>7*86400000L||nonce==null||!nonce.matches("[A-Za-z0-9_-]{43}")||Base64.getUrlDecoder().decode(nonce).length!=32)throw new InvalidKeyException("A valid Minecraft signed profile key is required");
        byte[] bytes=("pulse-relay:v1:"+nonce).getBytes(StandardCharsets.UTF_8);Signature signer=Signature.getInstance("SHA256withRSA");signer.initSign(key);signer.update(bytes);byte[] proof=signer.sign();
        JsonObject message=RelayProtocol.type("auth");message.addProperty("v",1);message.addProperty("uuid",account.toString());message.addProperty("key",Base64.getEncoder().encodeToString(publicDer));message.addProperty("keySig",Base64.getEncoder().encodeToString(certificate));message.addProperty("keyExpires",expires);message.addProperty("sig",Base64.getEncoder().encodeToString(proof));return message;
    }
}
