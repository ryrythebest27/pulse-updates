package ultrafps.pulse.phone.apps.party;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** Sender identity comes from the authenticated phone route, never from this body. */
public final class PartyCommand {
    public String id=UUID.randomUUID().toString(),kind="";
    public long sequence;
    public int card=-1,color,target=-1;
    public boolean uno,ready;
    public void validate(){if(!PartyHost.uuid(id)||sequence<1||sequence>1_000_000_000L||!Set.of("play","draw","pass","uno","catch","ready","leave").contains(kind)||card< -1||card>107||color<0||color>3||target< -1||target>7)throw new IllegalArgumentException("Invalid party command");}
    public String digest(){validate();try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((id+"|"+sequence+"|"+kind+"|"+card+"|"+color+"|"+target+"|"+uno+"|"+ready).getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}}
}
