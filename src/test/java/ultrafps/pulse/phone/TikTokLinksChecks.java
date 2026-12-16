package ultrafps.pulse.phone.apps.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Browser fallback links cannot turn a search term into another navigation target. */
public final class TikTokLinksChecks {
    private static int checks;
    private static void check(boolean value){if(!value)throw new AssertionError("TikTok link check "+checks);checks++;}
    public static void main(String[] args){
        check(TikTokSiteLinks.page("").toString().equals("https://www.tiktok.com/foryou"));
        check(TikTokSiteLinks.upload().toString().equals("https://www.tiktok.com/upload"));
        for(String term:List.of("minecraft","quartz + #café?","https://example.com/@name?redirect=x","@creators & music","💎")){
            var uri=TikTokSiteLinks.page(term);
            check(uri.getScheme().equals("https")&&uri.getHost().equals("www.tiktok.com")&&uri.getPath().equals("/search")&&uri.getFragment()==null&&uri.getUserInfo()==null);
            check(URLDecoder.decode(uri.getRawQuery().substring(2),StandardCharsets.UTF_8).equals(term));
        }
        for(String invalid:List.of("x".repeat(97),"a\nb","\ud800","\udfff")){
            boolean rejected=false;try{TikTokSiteLinks.page(invalid);}catch(IllegalArgumentException expected){rejected=true;}check(rejected);
        }
        System.out.println("TIKTOK LINKS "+checks+" PASS");
    }
}
