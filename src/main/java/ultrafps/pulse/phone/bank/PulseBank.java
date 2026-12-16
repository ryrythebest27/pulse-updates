package ultrafps.pulse.phone.bank;
import java.awt.*;import java.util.Map;import com.google.gson.*;
import fr.zeffut.mcphone.client.ui.*;import ultrafps.pulse.phone.apps.*;
/** UI-only bridge. Original bank data remains untouched and is never treated as Pulse EM. */
public final class PulseBank {
    private PulseBank(){}
    public static PulseWalletApp app(){var app=PhoneOS.get().app("pulse_wallet");if(!(app instanceof PulseWalletApp bank))throw new IllegalStateException("Pulse Bank was not registered");return bank;}
    public static void open(){PhoneOS.get().open("pulse_wallet");}
    public static void payTo(String number){open();app().prepareRecipient(number);}
    public static boolean upstreamPayment(Object message){Object type=message instanceof Map<?,?> map?map.get("t"):null;if(message instanceof JsonObject o){var value=o.get("t");if(value!=null&&value.isJsonPrimitive()&&value.getAsJsonPrimitive().isString())type=value.getAsString();}return "pay".equals(type)||"daily".equals(type);}
    public static void widget(Graphics2D g,Ctx c){
        double y=236;Ui.fill(g,new Color(0x1e8e3e),14,y,120,120,20);Ui.text(g,"Pulse Bank",28,y+26,Ui.font(600,11),new Color(255,255,255,215));
        String balance=AppPaint.number(PhoneGameStore.get().wallet.balance)+" EM";Ui.text(g,balance,28,y+70,Ui.fit(g,balance,700,18,11,96),Color.WHITE);
        Ui.text(g,PhoneGameStore.blocked?"Save protected":"Saved game EM",28,y+98,Ui.font(400,10),new Color(255,255,255,190));c.button(14,y,120,120,PulseBank::open);
    }
    public static void privacyRow(Graphics2D g,Ctx c,double y){
        Ui.fill(g,Ui.card(),12,y,256,44,0);Ui.glyph(g,"money",AppPaint.GREEN,25,y+13,18);Ui.text(g,"Pulse EM gifts",54,y+27,Ui.font(400,13),Ui.text());
        Ui.text(g,PhoneGameStore.get().bank.receiveGifts?"Friends":"Off",247,y+27,Ui.font(400,11),Ui.text2(),Ui.Align.RIGHT);c.button(12,y,256,44,()->{open();app().openSettings();});
    }
}
