package ultrafps.pulse.phone.spotify;

import java.net.URI;
import java.util.Locale;

/** Only user-supplied Spotify invitation URLs; never follows redirects or reads an account. */
public final class SpotifyLinks {
    public static final String PLAYER="https://open.spotify.com/", HELP="https://support.spotify.com/us/article/jam/";
    public static final int MAX=1024;
    private SpotifyLinks(){}
    public static String invite(String input){
        if(input==null||input.length()>MAX)throw new IllegalArgumentException("Paste a Spotify Jam share link.");
        String value=input.strip();if(value.isEmpty())throw new IllegalArgumentException("Paste a Spotify Jam share link.");
        for(int i=0;i<value.length();i++)if(value.charAt(i)<33||value.charAt(i)>126||value.charAt(i)=='\\'||value.charAt(i)=='%')throw new IllegalArgumentException("Invalid Spotify link.");
        try{
            URI uri=new URI(value);String host=uri.getHost();
            if(!"https".equalsIgnoreCase(uri.getScheme())||host==null||uri.getRawUserInfo()!=null||uri.getRawFragment()!=null||(uri.getPort()!=-1&&uri.getPort()!=443))throw new IllegalArgumentException();
            host=host.toLowerCase(Locale.ROOT);String path=uri.getRawPath();
            if(!(host.equals("spotify.link")&&path.matches("/[A-Za-z0-9_-]{4,128}")||host.equals("open.spotify.com")&&path.matches("/socialsession/[A-Za-z0-9_-]{8,256}")))throw new IllegalArgumentException();
            // These optional share/tracking fields are not needed by the session token.
            // Reject credentials/arbitrary redirects rather than sharing them with a contact.
            if(uri.getRawQuery()!=null){String[] fields=uri.getRawQuery().split("&",-1);if(fields.length>8)throw new IllegalArgumentException();for(String field:fields)if(!field.matches("(?:si|dlsi)=[A-Za-z0-9_-]{1,128}|utm_(?:source|medium|campaign)=[A-Za-z0-9_-]{1,64}|nd=[01]"))throw new IllegalArgumentException();}
            return "https://"+host+path;
        }catch(Exception invalid){throw new IllegalArgumentException("Use a spotify.link or open.spotify.com/socialsession Jam link.");}
    }
    public static boolean valid(String value){try{return invite(value).equals(value);}catch(RuntimeException invalid){return false;}}
}
