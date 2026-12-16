package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.AffineTransform;
import fr.zeffut.mcphone.client.ui.*;

/** Earned game tokens; the existing MC Phone bank remains available with its original balance. */
public final class PulseWalletApp extends GameApp {
    public PulseWalletApp(){super("pulse_wallet","Pulse Wallet");}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Pulse Wallet",null,null);var wallet=PhoneGameStore.get().wallet;
        AppPaint.center(g,AppPaint.number(wallet.balance)+" EM",140,135,34,AppPaint.GREEN);
        AppPaint.center(g,"Earned through games and walking",140,163,11,Ui.text2());
        boolean claimed=wallet.lastDaily.compareTo(EMRewards.today().toString())>=0;
        pill(g,c,claimed?"Daily bonus claimed":"Claim daily bonus · 250 EM",18,192,244,39,claimed?Ui.card2():AppPaint.GREEN,claimed?Ui.text2():Color.WHITE,()->EMRewards.daily());
        pill(g,c,"Grow emeralds",18,246,116,32,Ui.card2(),Ui.text(),()->PhoneOS.get().open("pulse_grower"));
        pill(g,c,"Walking goals",146,246,116,32,Ui.card2(),Ui.text(),()->PhoneOS.get().open("pulse_fitness"));
        pill(g,c,"Browse cosmetics",18,283,244,25,Ui.card2(),Ui.text(),()->PhoneOS.get().open("pulse_cosmetics"));
        AppPaint.text(g,"RECENT ACTIVITY",18,317,10,Ui.text2());
        Shape clip=g.getClip();AffineTransform transform=g.getTransform();g.clipRect(12,334,256,202);g.translate(0,-scroll.offset());int shown=0;
        for(var row:wallet.history){double y=337+shown++*48;AppPaint.card(g,16,y,248,42);Ui.text(g,Ui.ellipsize(g,row.label,Ui.font(500,10),151),26,y+25,Ui.font(500,10),Ui.text());Ui.text(g,(row.amount>=0?"+":"")+AppPaint.number(row.amount),253,y+25,Ui.font(600,11),row.amount>=0?AppPaint.GREEN:Ui.text2(),Ui.Align.RIGHT);}
        g.setTransform(transform);g.setClip(clip);scroll.setMax(shown*48,202);
        if(shown==0)AppPaint.center(g,"Your first rewards will appear here.",140,378,12,Ui.text2());
        AppPaint.center(g,"Game tokens have no cash value.",140,560,10,Ui.text2());
    }
}
