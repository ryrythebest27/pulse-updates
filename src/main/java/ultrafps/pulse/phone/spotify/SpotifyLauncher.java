package ultrafps.pulse.phone.spotify;

import java.net.URI;
import fr.zeffut.mcphone.compat.Sys;

/** Explicit user clicks dispatch to the normal official website/app, never a shell. */
public final class SpotifyLauncher {
    private SpotifyLauncher(){}
    public static boolean openPlayer(){return open(SpotifyLinks.PLAYER);}
    public static boolean openHelp(){return open(SpotifyLinks.HELP);}
    public static boolean openInvite(String link){try{return open(SpotifyLinks.invite(link));}catch(RuntimeException invalid){return false;}}
    private static boolean open(String fixedOrValidatedUrl){try{Sys.openUri(URI.create(fixedOrValidatedUrl));return true;}catch(RuntimeException unavailable){return false;}}
}
