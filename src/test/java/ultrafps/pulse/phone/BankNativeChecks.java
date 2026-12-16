package ultrafps.pulse.phone;
import java.util.*;import com.google.gson.JsonObject;import java.lang.reflect.*;import fr.zeffut.mcphone.client.ui.*;import fr.zeffut.mcphone.client.apps.BankApp;import fr.zeffut.mcphone.client.net.*;import ultrafps.pulse.phone.bank.*;import ultrafps.pulse.phone.apps.PulseWalletApp;
/** Handoff only: root invokes this in an isolated fake-account native test, never a real online session. */
public final class BankNativeChecks {
    private static int checks;private static void yes(boolean okay,String why){checks++;if(!okay)throw new AssertionError(why);System.out.println("PULSE BANK NATIVE PASS "+why);}
    public static int run()throws Exception{
        Method marker=PhoneNet.class.getDeclaredMethod("pulse$bankReadOnly");marker.setAccessible(true);yes(Boolean.TRUE.equals(marker.invoke(null)),"Bank transport mixin active before any payment probe");
        for(String type:List.of("auth","dsig","call","video","sms","privacy","bank"))yes(!PulseBank.upstreamPayment(Map.of("t",type)),"Bank-only guard leaves "+type+" traffic eligible");
        PhoneOS os=PhoneOS.get();Object retained=os.app("bank");yes(retained instanceof BankApp,"Typed upstream bank retained for contact compatibility");yes(((App)retained).label().equals("Pulse Bank"),"Everyday bank label is Pulse Bank");
        long original=Online.get().balance;yes(!PhoneNet.send(Map.of("t","pay","to","0000000000","amount",1)),"Upstream pay is blocked before network send");JsonObject daily=new JsonObject();daily.addProperty("t","daily");yes(!PhoneNet.send(daily),"Upstream daily mint is blocked before network send");
        os.open("bank");yes(os.current() instanceof PulseWalletApp&&os.current().id.equals("pulse_wallet"),"Home Bank opens the Pulse wallet");((BankApp)retained).payTo("0000000000");yes(os.current() instanceof PulseWalletApp,"Contact payment shortcut opens Pulse gift screen");yes(Online.get().balance==original,"Opening/adapting bank never changes upstream balance");
        Field apps=PhoneOS.class.getDeclaredField("apps");apps.setAccessible(true);@SuppressWarnings("unchecked")List<App> registered=(List<App>)apps.get(os);yes(registered.stream().noneMatch(app->app.id.equals("pulse_wallet")),"App drawer has one Bank instead of duplicate wallet entry");
        os.home();return checks;
    }
}
