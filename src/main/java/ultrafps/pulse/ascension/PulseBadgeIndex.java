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
        if(claims==null)return;
        for(var claim:claims){if(++count>50)break;if(claim==null||!claim.online()||!validName(claim.name()))continue;
            UUID id=parseUuid(claim.uuid());if(id!=null)identities.put(id,claim.name());
        }
        expires=now+TTL;
    }
    /** UUID identity survives a cached phone name changing. Names are used only for
     * Minecraft's explicitly derived offline UUID, never for an arbitrary UUID. */
    public static boolean samePlayer(String authenticatedUuid,String authenticatedName,UUID rosterUuid,String rosterName){
        UUID account=parseUuid(authenticatedUuid);
        if(account==null||rosterUuid==null||!validName(authenticatedName))return false;
        if(account.equals(rosterUuid))return true;
        return validName(rosterName)&&authenticatedName.equalsIgnoreCase(rosterName)&&
            UUID.nameUUIDFromBytes(("OfflinePlayer:"+rosterName).getBytes(StandardCharsets.UTF_8)).equals(rosterUuid);
    }
    private static boolean validName(String name){return name!=null&&name.matches("[A-Za-z0-9_]{1,16}");}
    private static UUID parseUuid(String value){
        if(value==null)return null;String raw=value.replace("-","");if(!raw.matches("[0-9a-fA-F]{32}"))return null;
        return UUID.fromString(raw.substring(0,8)+"-"+raw.substring(8,12)+"-"+raw.substring(12,16)+"-"+raw.substring(16,20)+"-"+raw.substring(20));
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
