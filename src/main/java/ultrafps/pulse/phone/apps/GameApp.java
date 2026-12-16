package ultrafps.pulse.phone.apps;

import java.awt.Graphics2D;
import fr.zeffut.mcphone.client.ui.*;

/** Shared compact navigation keeps every game one tap away from Game Center. */
public abstract class GameApp extends App {
    protected final GameFeedback feedback=new GameFeedback();
    protected GameApp(String id,String name){super(id,name);}
    @Override protected double header(Graphics2D g,Ctx c,String title,String backLabel,Runnable back){
        Ui.glyph(g,"back",Ui.ACCENT,6,48,18);Ui.text(g,backLabel==null?"Games":backLabel,24,62,Ui.font(400,14),Ui.ACCENT);
        c.button(0,40,78,32,back==null?()->PhoneOS.get().open("pulse_games"):back);
        var font=Ui.fit(g,title,600,15,10,120);Ui.text(g,Ui.ellipsize(g,title,font,120),140,62,font,Ui.text(),Ui.Align.CENTER);return 78;
    }
    @Override public boolean back(){PhoneGameStore.save();PhoneOS.get().open("pulse_games");return true;}
    @Override public void onClose(){PhoneGameStore.save();}
    @Override public boolean animating(){return feedback.active();}
    @Override protected void pill(Graphics2D g,Ctx c,String label,double x,double y,double w,double h,java.awt.Color bg,java.awt.Color fg,Runnable action){AppPaint.button(g,c,label,x,y,w,h,bg,fg,action==null?null:()->{feedback.press(x,y,w,h,bg);action.run();});feedback.button(g,x,y,w,h);}
}
