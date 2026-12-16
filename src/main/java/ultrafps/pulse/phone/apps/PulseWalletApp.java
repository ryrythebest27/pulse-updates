package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.AffineTransform;
import fr.zeffut.mcphone.client.ui.*;
import ultrafps.pulse.phone.bank.*;
import java.util.*;
import java.util.List;

/** One clear Pulse EM bank for earned game tokens and cosmetic spending. */
public final class PulseWalletApp extends GameApp {
    private String page="home",recipient="",notice="";private final StringBuilder digits=new StringBuilder();
    public PulseWalletApp(){super("pulse_wallet","Pulse Bank");}
    @Override public void onOpen(){page="home";recipient="";digits.setLength(0);notice="";}
    public void prepareRecipient(String number){page="send";recipient=PhonePeers.friend(number)!=null?number:"";digits.setLength(0);notice="";BankClient.select(recipient);}
    public void openSettings(){page="settings";}
    @Override public boolean back(){if(!page.equals("home")){page="home";return true;}return false;}
    @Override public boolean charTyped(char value){if(page.equals("send")&&value>='0'&&value<='9'){if(digits.length()<10)digits.append(value);return true;}return false;}
    @Override public boolean keyPressed(int key,int mods){if(!page.equals("send"))return false;if(key==259){if(!digits.isEmpty())digits.deleteCharAt(digits.length()-1);return true;}if(key==257||key==335){gift();return true;}return false;}
    private long amount(){try{return Long.parseLong(digits.toString());}catch(NumberFormatException invalid){return 0;}}
    private void gift(){if(BankClient.send(recipient,amount())){notice=BankClient.status;digits.setLength(0);}else notice=BankClient.status;}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Pulse Bank",page.equals("home")?"Phone":"Bank",()->{if(page.equals("home"))PhoneOS.get().home();else page="home";});var wallet=PhoneGameStore.get().wallet;
        if(page.equals("send")){sendPage(g,c);return;}if(page.equals("settings")){settings(g,c);return;}
        AppPaint.center(g,AppPaint.number(wallet.balance)+" EM",140,135,34,AppPaint.GREEN);
        AppPaint.center(g,"Earned through games and walking",140,163,11,Ui.text2());
        boolean claimed=wallet.lastDaily.compareTo(EMRewards.today().toString())>=0;
        pill(g,c,claimed?"Daily bonus claimed":"Claim daily bonus · 250 EM",18,192,244,39,claimed?Ui.card2():AppPaint.GREEN,claimed?Ui.text2():Color.WHITE,()->EMRewards.daily());
        pill(g,c,"Send to a friend",18,246,116,32,Ui.card2(),Ui.text(),()->prepareRecipient(""));
        pill(g,c,"Earn EM",146,246,116,32,Ui.card2(),Ui.text(),()->PhoneOS.get().open("pulse_grower"));
        pill(g,c,"Browse cosmetics",18,283,244,25,Ui.card2(),Ui.text(),()->PhoneOS.get().open("pulse_cosmetics"));
        AppPaint.text(g,"RECENT ACTIVITY",18,317,10,Ui.text2());
        Shape clip=g.getClip();AffineTransform transform=g.getTransform();g.clipRect(12,334,256,202);g.translate(0,-scroll.offset());int shown=0;
        for(var row:wallet.history){double y=337+shown++*48;AppPaint.card(g,16,y,248,42);Ui.text(g,Ui.ellipsize(g,row.label,Ui.font(500,10),151),26,y+25,Ui.font(500,10),Ui.text());Ui.text(g,(row.amount>=0?"+":"")+AppPaint.number(row.amount),253,y+25,Ui.font(600,11),row.amount>=0?AppPaint.GREEN:Ui.text2(),Ui.Align.RIGHT);}
        g.setTransform(transform);g.setClip(clip);scroll.setMax(shown*48,202);
        if(shown==0)AppPaint.center(g,"Your first rewards will appear here.",140,378,12,Ui.text2());
        AppPaint.center(g,wallet.held()>0?AppPaint.number(wallet.held())+" EM reserved · gifts retry until confirmed":"Game EM · autosaved per Minecraft account",140,544,9,Ui.text2());
        pill(g,c,"Gift settings",18,552,244,26,Ui.card2(),Ui.text2(),this::openSettings);
    }
    private void sendPage(Graphics2D g,Ctx c){
        AppPaint.center(g,"PULSE FRIEND GIFTS",140,111,13,Ui.text());AppPaint.center(g,"Available: "+AppPaint.number(PhoneGameStore.get().wallet.balance)+" EM",140,138,16,AppPaint.GREEN);
        var friends=PhonePeers.available()?fr.zeffut.mcphone.client.net.Online.get().friends.stream().limit(64).sorted(Comparator.comparing(fr.zeffut.mcphone.client.net.Online.Person::name)).toList():List.<fr.zeffut.mcphone.client.net.Online.Person>of();
        scroll.setMax(friends.size()*38,139);Shape clip=g.getClip();g.clipRect(12,158,256,139);for(int i=0;i<friends.size();i++){var friend=friends.get(i);double y=161+i*38-scroll.offset();if(y<124||y>297)continue;boolean selected=recipient.equals(friend.number());pill(g,c,friend.name(),18,y,244,33,selected?Ui.alpha(AppPaint.GREEN,.24):Ui.card(),Ui.text(),()->prepareRecipient(friend.number()));}g.setClip(clip);
        if(friends.isEmpty())AppPaint.center(g,"Connect to your phone contacts first.",140,199,11,Ui.text2());
        if(!recipient.isEmpty())BankClient.select(recipient);String amount=digits.isEmpty()?"0":digits.toString();AppPaint.center(g,amount+" EM",140,331,25,Ui.text());
        for(int i=0;i<12;i++){String label=i<9?Integer.toString(i+1):i==9?"Clear":i==10?"0":"⌫";double x=20+i%3*82,y=347+i/3*34;pill(g,c,label,x,y,76,29,Ui.card2(),Ui.text(),()->{if(label.equals("Clear"))digits.setLength(0);else if(label.equals("⌫")){if(!digits.isEmpty())digits.deleteCharAt(digits.length()-1);}else if(digits.length()<10)digits.append(label);});}
        boolean ready=BankClient.ready(recipient);String message=notice.isEmpty()?BankClient.status:notice;var lines=Ui.wrap(g,message,Ui.font(400,10),238);for(int i=0;i<Math.min(3,lines.size());i++)Ui.text(g,lines.get(i),21,499+i*12,Ui.font(400,10),Ui.text2());
        pill(g,c,ready?"Send saved Pulse EM gift":"Waiting for updated Pulse Bank",18,543,244,34,ready?AppPaint.GREEN:Ui.card2(),ready?Color.WHITE:Ui.text2(),()->{if(ready)gift();else notice="Your friend must be online with Pulse Bank and allow gifts.";});
    }
    private void settings(Graphics2D g,Ctx c){var root=PhoneGameStore.get();AppPaint.center(g,"YOUR PULSE BANK",140,117,20,Ui.text());pill(g,c,"Receive gifts from Pulse friends: "+(root.bank.receiveGifts?"ON":"OFF"),18,162,244,42,Ui.card2(),Ui.text(),()->BankClient.receiveGifts(!root.bank.receiveGifts));
        String explanation="Pulse EM is earned in your games and spent on cosmetics. Gifts use Pulse contacts and are saved before confirmation. No cash value. Your old MC Phone bank is preserved separately and is never converted or spent here.";var lines=Ui.wrap(g,explanation,Ui.font(400,12),237);for(int i=0;i<lines.size();i++)Ui.text(g,lines.get(i),22,237+i*17,Ui.font(400,12),Ui.text2());
        AppPaint.text(g,root.bank.sent.isEmpty()?"No gifts awaiting confirmation":root.bank.sent.size()+" gift confirmations queued",22,432,12,Ui.text());pill(g,c,"Walking rewards",18,467,244,33,Ui.card2(),Ui.text(),()->PhoneOS.get().open("pulse_fitness"));pill(g,c,"Save / export progress",18,510,244,33,Ui.card2(),Ui.text(),()->PhoneOS.get().open("pulse_saves"));
    }
}
