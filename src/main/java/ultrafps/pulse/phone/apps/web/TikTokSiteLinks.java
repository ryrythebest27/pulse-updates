package ultrafps.pulse.phone.apps.web;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Official browser fallbacks. Search text never becomes an arbitrary address. */
public final class TikTokSiteLinks {
    private TikTokSiteLinks(){}
    public static URI page(String query){
        if(query==null||query.isBlank())return URI.create("https://www.tiktok.com/foryou");
        if(query.length()>96||query.codePoints().anyMatch(c->Character.isISOControl(c)||c>=0xd800&&c<=0xdfff))throw new IllegalArgumentException("Search text");
        return URI.create("https://www.tiktok.com/search?q="+URLEncoder.encode(query.strip(),StandardCharsets.UTF_8));
    }
    public static URI upload(){return URI.create("https://www.tiktok.com/upload");}
}
