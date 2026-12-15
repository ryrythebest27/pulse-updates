package ultrafps.pulse.phone.apps;
import java.awt.*;import fr.zeffut.mcphone.client.ui.*;
public final class AppPaint {
    public static final Color GREEN=new Color(0x38B978),ORANGE=new Color(0xEEA34D),PINK=new Color(0xF16B8B),BLUE=new Color(0x548DE5);
    private AppPaint(){}
    public static void bg(Graphics2D g){Ui.fill(g,Ui.bg(),0,0,Ui.W,Ui.H,0);}
    public static String number(long n){return String.format(java.util.Locale.ROOT,"%,d",n);}
    public static void text(Graphics2D g,String text,double x,double y,int size,Color color){Ui.text(g,text,x,y,Ui.font(600,size),color);}
    public static void center(Graphics2D g,String text,double x,double y,int size,Color color){Ui.text(g,text,x,y,Ui.font(600,size),color,Ui.Align.CENTER);}
    public static void card(Graphics2D g,double x,double y,double w,double h){Ui.fill(g,Ui.card(),x,y,w,h,18);}
    public static String time(long ms,boolean hundredths){long sec=ms/1000;String out=sec>=3600?String.format(java.util.Locale.ROOT,"%d:%02d:%02d",sec/3600,sec/60%60,sec%60):String.format(java.util.Locale.ROOT,"%02d:%02d",sec/60,sec%60);return out+(hundredths?String.format(java.util.Locale.ROOT,".%02d",ms/10%100):"");}
    public static void line(Graphics2D g,double x,double y,double w){Ui.fill(g,Ui.separator(),x,y,w,.6,0);}
    public static void button(Graphics2D g,Ctx c,String label,double x,double y,double w,double h,Color bg,Color fg,Runnable action){
        Ui.fill(g,bg,x,y,w,h,w<36?7:h/2);
        Font font=Ui.fit(g,label,600,14,9,w-(w<36?5:12));Ui.text(g,Ui.ellipsize(g,label,font,w-(w<36?5:12)),x+w/2,y+h/2+5,font,fg,Ui.Align.CENTER);c.button(x,y,w,h,action);
    }
}
