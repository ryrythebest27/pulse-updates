package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.*;
import fr.zeffut.mcphone.client.ui.*;

public final class EmeraldGrowerApp extends GameApp {
    private long tapped;
    public EmeraldGrowerApp(){super("pulse_grower","Emerald Grower");}
    @Override public boolean animating(){return true;}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Emerald Grower",null,null);var s=PhoneGameStore.get().grower;var wallet=PhoneGameStore.get().wallet;
        AppPaint.center(g,AppPaint.number(wallet.balance)+" EM available",140,112,16,AppPaint.GREEN);
        double bob=Math.sin(c.time*2)*3,pop=1+Math.max(0,1-(System.nanoTime()-tapped)/180_000_000.0)*.08;
        GradientPaint light=new GradientPaint(40,130,new Color(0x264a41),220,344,new Color(0x102c2f));Paint previous=g.getPaint();g.setPaint(light);g.fill(new RoundRectangle2D.Double(14,135,252,219,24,24));g.setPaint(previous);
        Ui.fill(g,new Color(0x324b41),44,299,192,14,7);
        for(int x=61;x<235;x+=23){g.setColor(new Color(0x73b76c));g.setStroke(new BasicStroke(2));g.draw(new Line2D.Double(x,298,x+3,286));}
        AffineTransform transform=g.getTransform();g.translate(140,225+bob);g.scale(pop,pop);
        Path2D gem=new Path2D.Double();gem.moveTo(-30,-31);gem.lineTo(30,-31);gem.lineTo(45,-10);gem.lineTo(0,47);gem.lineTo(-45,-10);gem.closePath();g.setColor(new Color(0x46d693));g.fill(gem);
        Path2D shine=new Path2D.Double();shine.moveTo(-30,-31);shine.lineTo(-13,-10);shine.lineTo(0,47);shine.lineTo(-45,-10);shine.closePath();g.setColor(new Color(0x1f9d77));g.fill(shine);
        Path2D top=new Path2D.Double();top.moveTo(-30,-31);top.lineTo(30,-31);top.lineTo(13,-10);top.lineTo(-13,-10);top.closePath();g.setColor(new Color(0x9af6c2));g.fill(top);g.setTransform(transform);
        c.button(24,145,232,198,()->{if(PhoneGameStore.get().grower.tap(System.currentTimeMillis()))tapped=System.nanoTime();});
        AppPaint.center(g,"Tap the emerald to help it grow",140,334,10,new Color(0xc7ecda));
        AppPaint.text(g,"NEXT EM",17,381,10,Ui.text2());
        Ui.fill(g,Ui.card2(),16,395,248,9,5);Ui.fill(g,AppPaint.GREEN,16,395,248*Math.min(1,s.progress/60),9,5);
        AppPaint.text(g,String.format(java.util.Locale.ROOT,"%.1f EM/hour",s.emPerHour()),17,432,14,Ui.text());
        Ui.text(g,"Level "+s.level+" / 15",263,432,Ui.font(500,12),Ui.text2(),Ui.Align.RIGHT);
        long cost=s.upgradeCost();boolean available=s.level<15&&wallet.balance>=cost;
        pill(g,c,s.level==15?"Garden fully upgraded":"Upgrade · "+AppPaint.number(cost)+" EM",16,452,248,39,available?AppPaint.GREEN:Ui.card2(),available?Color.WHITE:Ui.text2(),()->PhoneGameStore.transaction(v->v.grower.upgrade(v.wallet)));
        AppPaint.center(g,s.todayEarned+" / "+EmeraldGrowerState.DAILY_LIMIT+" EM earned today",140,515,12,Ui.text2());
        AppPaint.center(g,"Offline: up to 2 hours at 35% speed",140,543,10,Ui.text2());
        AppPaint.center(g,"Daily cap resets at midnight UTC",140,560,9,Ui.text2());
    }
}
