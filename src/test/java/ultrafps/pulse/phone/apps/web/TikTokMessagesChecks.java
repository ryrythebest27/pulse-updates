package ultrafps.pulse.phone.apps.web;

import com.google.gson.JsonObject;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import ultrafps.pulse.phone.apps.TikTokApp;

/** Pure fixed-link and status-revision regressions; no PhoneOS/Minecraft instance,
 * real account, helper constructor, clipboard, browser or network is used. */
public final class TikTokMessagesChecks {
    private static int checks;
    private static void yes(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
    private static Field f(Class<?> c,String n)throws Exception{for(;c!=null;c=c.getSuperclass())try{var r=c.getDeclaredField(n);r.setAccessible(true);return r;}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(n);}
    private static Object get(Object o,String n)throws Exception{return f(o.getClass(),n).get(o);}
    private static void set(Object o,String n,Object v)throws Exception{f(o.getClass(),n).set(o,v);}
    private static void sync(PhoneWebApp app,WebProcess process)throws Exception{var m=PhoneWebApp.class.getDeclaredMethod("syncFeedback",WebProcess.class);m.setAccessible(true);m.invoke(app,process);}
    private static String notice(PhoneWebApp app,WebProcess process,long now)throws Exception{var m=PhoneWebApp.class.getDeclaredMethod("noticeText",WebProcess.class,long.class);m.setAccessible(true);return (String)m.invoke(app,process,now);}
    private static WebProcess fake()throws Exception{var type=Class.forName("sun.misc.Unsafe");var field=type.getDeclaredField("theUnsafe");field.setAccessible(true);var value=(WebProcess)type.getMethod("allocateInstance",Class.class).invoke(field.get(null),WebProcess.class);set(value,"commands",new ArrayBlockingQueue<JsonObject>(32));yes(get(value,"process")==null&&get(value,"reader")==null&&get(value,"writer")==null,"no IO/process constructor");return value;}
    public static void main(String[] args)throws Exception{
        yes(TikTokSiteLinks.messages().toString().equals("https://www.tiktok.com/messages"),"fixed Messages fallback");yes(TikTokSiteLinks.settings().toString().equals("https://www.tiktok.com/setting"),"fixed Account settings fallback");
        for(String query:new String[]{"","minecraft","secret search stays local here",null,"bad\nquery"}){yes(TikTokSiteLinks.page(query,"messages").equals(TikTokSiteLinks.messages()),"Messages never falls back to feed/search");yes(TikTokSiteLinks.page(query,"account").equals(TikTokSiteLinks.settings()),"Account never constructs username route");}
        yes(TikTokSiteLinks.page("hello world","https://evil.invalid").toString().equals("https://www.tiktok.com/search?q=hello+world"),"untrusted route never becomes URL");yes(TikTokSiteLinks.upload().toString().equals("https://www.tiktok.com/upload"),"creation route unchanged");yes(TikTokSiteLinks.page("",null).getPath().equals("/foryou"),"feed fallback unchanged");
        var p=fake();var app=new TikTokApp();set(app,"route","messages");
        p.acceptStatus("ready","messages-redirected");long prior=p.statusSequence();p.acceptStatus("ready","messages-redirected");yes(p.statusSequence()==prior,"identical heartbeat does not increment status revision");
        set(app,"requestedRouteRevision",prior);set(app,"lastFeedbackRevision",prior);sync(app,p);yes(get(app,"messagesState").equals("opening"),"new manual attempt ignores stale prior redirect heartbeat");
        yes(notice(app,p,Long.MAX_VALUE).contains("Opening TikTok Messages"),"Messages opening feedback does not time out while old feed remains");
        p.acceptStatus("loading","messages-opening");p.acceptStatus("ready","messages-redirected");yes(p.statusSequence()==prior+2,"opening then same final outcome changes revision twice");sync(app,p);yes(get(app,"messagesState").equals("redirected"),"latest changed revision detects redirect even when opening frame was missed");yes(((ArrayBlockingQueue<?>)get(p,"commands")).isEmpty(),"status does not trigger recursive navigation/retry");
        for(String[] test:new String[][]{{"messages-ready","ready"},{"messages-login-required","login"},{"messages-redirected","redirected"}}){p.acceptStatus("ready",test[0]);sync(app,p);yes(get(app,"messagesState").equals(test[1]),"fixed Messages outcome tracked");}
        p.acceptStatus("ready","photo-selected");sync(app,p);yes(get(app,"photoNotice").equals("Picture selected for TikTok."),"photo notice claims selection only");long until=(long)get(app,"photoNoticeUntil");p.acceptStatus("ready","photo-selected");sync(app,p);yes((long)get(app,"photoNoticeUntil")==until,"heartbeat never extends photo toast");set(app,"photoNoticeUntil",1L);p.acceptStatus("ready","photo-selecting");sync(app,p);yes(notice(app,p,Long.MAX_VALUE).contains("Windows dialog"),"active photo selection feedback stays until status changes");p.acceptStatus("ready","photo-selected");sync(app,p);yes((long)get(app,"photoNoticeUntil")>1,"new explicit photo lease can show fresh notice");p.acceptStatus("ready","photo-canceled");sync(app,p);yes(get(app,"photoNotice").equals("Picture selection cancelled."),"photo cancellation visible without sent claim");
        set(app,"inputNotice","Busy input");set(app,"inputNoticeUntil",Long.MAX_VALUE);p.acceptStatus("blocked","photo-invalid-image");sync(app,p);yes(notice(app,p,0).contains("PNG")&&!notice(app,p,0).contains("Busy input"),"blocked photo error has priority over paste notice");
        set(app,"route","account");set(app,"requestedRouteRevision",p.statusSequence());p.acceptStatus("loading","account-opening");sync(app,p);yes(notice(app,p,Long.MAX_VALUE).contains("Opening TikTok Account"),"Account opening feedback stays until outcome");for(String[] test:new String[][]{{"account-ready","ready"},{"account-login-required","login"},{"account-redirected","redirected"}}){p.acceptStatus("ready",test[0]);sync(app,p);yes(get(app,"accountState").equals(test[1]),"fixed Account outcome tracked without profile identity");}
        set(app,"route","messages");set(app,"lastFeedbackRevision",1000L);set(app,"requestedRouteRevision",1000L);set(app,"messagesState","redirected");var reset=PhoneWebApp.class.getDeclaredMethod("resetFeedbackForBrowser");reset.setAccessible(true);reset.invoke(app);yes((long)get(app,"lastFeedbackRevision")==-1&&(long)get(app,"requestedRouteRevision")==-1&&get(app,"messagesState").equals("opening"),"fresh helper clears old instance revisions before publication");
        var replacement=fake();replacement.acceptStatus("ready","messages-ready");sync(app,replacement);yes(get(app,"messagesState").equals("ready"),"fresh low revision is not suppressed by previous helper history");set(replacement,"closed",true);
        set(p,"closed",true);System.out.println("TIKTOK MESSAGES PASS "+checks+" fixed-link/status cases; no game/helper/account/network");
    }
}
