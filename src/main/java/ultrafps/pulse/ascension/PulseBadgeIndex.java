package ultrafps.pulse.ascension;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Short-lived identities announced in the Pulse-only relay room for this server. */
public final class PulseBadgeIndex {
    public static final long TTL=15000;
    public record Identity(String uuid,String name,boolean online){}
    private final Map<UUID,String> identities=new HashMap<>();
    private long expires;

    public static String serverKey(String address){
        if(address==null||address.isBlank())return null;
        String host=address.trim().toLowerCase(Locale.ROOT);
        if(host.endsWith(":25565"))host=host.substring(0,host.length()-6);
        if(host.endsWith("."))host=host.substring(0,host.length()-1);
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(("pulse-presence-v1|"+host).getBytes(StandardCharsets.UTF_8)),0,16);}
        catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    public void update(Collection<Identity> claims,long now){
        clear();int count=0;
        for(var claim:claims){if(++count>50)break;if(!claim.online()||claim.name()==null||!claim.name().matches("[A-Za-z0-9_]{1,16}"))continue;
            try{String raw=claim.uuid().replace("-","");if(!raw.matches("[0-9a-fA-F]{32}"))continue;
                UUID id=UUID.fromString(raw.substring(0,8)+"-"+raw.substring(8,12)+"-"+raw.substring(12,16)+"-"+raw.substring(16,20)+"-"+raw.substring(20));identities.put(id,claim.name());
            }catch(RuntimeException ignored){}
        }
        expires=now+TTL;
    }
    public boolean has(UUID id,String rosterName,long now){
        if(now>=expires)return false;if(identities.containsKey(id))return true;
        // Offline-mode servers assign a different UUID to the same authenticated relay account.
        if(rosterName==null||!UUID.nameUUIDFromBytes(("OfflinePlayer:"+rosterName).getBytes(StandardCharsets.UTF_8)).equals(id))return false;
        return identities.values().stream().anyMatch(name->name.equalsIgnoreCase(rosterName));
    }
    public int size(long now){return now<expires?identities.size():0;}
    public void clear(){identities.clear();expires=0;}
}
