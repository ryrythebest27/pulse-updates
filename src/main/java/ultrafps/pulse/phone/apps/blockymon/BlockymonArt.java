package ultrafps.pulse.phone.apps.blockymon;

import java.awt.*;
import java.awt.geom.*;

/** Original voxel silhouettes, drawn at native phone resolution without external assets. */
public final class BlockymonArt {
    private BlockymonArt(){}
    private static void poly(Graphics2D g,Color color,double... p){g.setColor(color);Path2D path=new Path2D.Double();path.moveTo(p[0],p[1]);for(int i=2;i<p.length;i+=2)path.lineTo(p[i],p[i+1]);path.closePath();g.fill(path);}
    private static void box(Graphics2D g,Color c,double x,double y,double w,double h,double d){g.setColor(c);g.fill(new Rectangle2D.Double(x-w/2,y-h,w,h));poly(g,c.brighter(),x-w/2,y-h,x-w/2+d,y-h-d,x+w/2+d,y-h-d,x+w/2,y-h);poly(g,c.darker(),x+w/2,y-h,x+w/2+d,y-h-d,x+w/2+d,y-d,x+w/2,y);}
    public static void creature(Graphics2D source,String id,boolean alternate,double x,double y,double size,double time,boolean known){
        var s=BlockymonCatalog.species(id);Graphics2D g=(Graphics2D)source.create();g.translate(x,y);g.scale(size/100,size/100);
        Color c=new Color(BlockymonCatalog.COLORS[s.type()]);if(alternate){float[] h=Color.RGBtoHSB(c.getRed(),c.getGreen(),c.getBlue(),null);c=Color.getHSBColor((h[0]+.31f)%1,h[1]*.85f,Math.min(1,h[2]*1.08f));}if(!known)c=new Color(0x6b7682);
        Color accent=new Color(s.second()<0?BlockymonCatalog.COLORS[(s.type()+3)%10]:BlockymonCatalog.COLORS[s.second()]);if(!known)accent=c.darker();
        g.setColor(new Color(0x251d3541,true));g.fill(new Ellipse2D.Double(-31,0,68,12));g.translate(0,Math.sin(time*2+s.family())*2);
        double tall=28+s.stage()*5,wide=32+s.stage()*7;int shape=s.family()%9;
        if(shape==1||shape==7){poly(g,accent,-12,-15,-41,-5,-26,-31,-12,-29);poly(g,accent,18,-25,42,-40,48,-4,25,-12);}
        if(shape==0||shape==4){for(int side:new int[]{-1,1})box(g,c.darker(),side*17,1,13,18,4);box(g,c,0,-11,wide,tall,7);box(g,c.brighter(),14,-tall,wide*.75,tall*.7,6);for(int side:new int[]{-1,1})poly(g,accent,14+side*9,-tall*1.55,14+side*19,-tall*2.1,14+side*16,-tall*1.3);poly(g,accent,-wide/2,-15,-wide*.95,-33,-wide*.85,-8,-wide/2+7,-7);}
        else if(shape==2||shape==5){box(g,c,0,-5,wide+7,tall,7);box(g,c.brighter(),0,-tall-7,wide*.75,tall*.65,5);for(int i=0;i<3+s.stage();i++){double a=(i-(2+s.stage())*.5)*13;poly(g,accent,a-9,-tall*1.65,a,-tall*2.2-4*(i%2),a+8,-tall*1.65);}for(int side:new int[]{-1,1})box(g,accent,side*(wide/2+9),-9,13,22,4);}
        else if(shape==3||shape==8){for(int side:new int[]{-1,1})for(int i=0;i<3;i++){g.setColor(c.darker());g.setStroke(new BasicStroke(6));g.draw(new Line2D.Double(side*12,-8-i*5,side*(30+i*2),i*3));}box(g,c,0,-6,wide+8,tall,7);box(g,accent,0,-tall+3,wide*.6,tall*.65,5);}
        else {poly(g,c.darker(),-11,-17,-35,-61,-52,-22,-28,-27,-15,-5);poly(g,c.darker(),11,-17,35,-61,52,-22,28,-27,15,-5);box(g,c,0,-8,wide,tall+8,6);box(g,accent,0,-tall-13,wide*.7,19,5);}
        if(s.stage()>0){for(int i=0;i<s.stage()+1;i++)box(g,accent,-12+i*11,-tall*1.9,7,9+i%2*7,3);}
        double eyeY=-(shape==0||shape==4?tall*1.4:shape==3||shape==8?tall*1.05:tall*1.6),eyeX=shape==0||shape==4?14:0;
        g.setColor(known?new Color(0x192c3b):new Color(0x8c98a1));g.fill(new Rectangle2D.Double(eyeX-11,eyeY,7,7));g.fill(new Rectangle2D.Double(eyeX+7,eyeY,7,7));if(known){g.setColor(new Color(0xf5efce));g.fill(new Rectangle2D.Double(eyeX-10,eyeY,3,3));g.fill(new Rectangle2D.Double(eyeX+8,eyeY,3,3));}
        if(s.rarity()==4){g.setStroke(new BasicStroke(2));g.setColor(new Color(accent.getRed(),accent.getGreen(),accent.getBlue(),130));g.draw(new Ellipse2D.Double(-48,-65,97,33));for(int i=0;i<3;i++){double a=time*.6+i*2.094;box(g,accent,Math.cos(a)*46,-34+Math.sin(a)*20,7,10,3);}}
        if(alternate&&known){g.setColor(new Color(0xffe69a));for(int i=0;i<3;i++){double px=-37+i*35,py=-64+Math.sin(time*2+i)*7;g.fill(new Rectangle2D.Double(px,py,3,8));g.fill(new Rectangle2D.Double(px-2.5,py+2.5,8,3));}}
        g.dispose();
    }
    public static void landscape(Graphics2D source,double x,double y,double w,double h,int region,double time){
        Graphics2D g=(Graphics2D)source.create();g.clip(new RoundRectangle2D.Double(x,y,w,h,20,20));Color sky=new Color(new int[]{0xcce7e8,0xd9e4c6,0xf4deb2,0xc8e4ed,0xdfe8f1,0xe6bbb0,0xd5d0e8,0xcfc0e1}[region]);g.setPaint(new GradientPaint((float)x,(float)y,sky,(float)x,(float)(y+h),sky.darker()));g.fill(new Rectangle2D.Double(x,y,w,h));
        for(int i=0;i<6;i++){double xx=x+i*w/5-13,yy=y+h*.6+(i%2)*15;Color ground=new Color(new int[]{0x81ac6d,0x72946c,0xc3a478,0x6bafb7,0xb5c7cf,0x996c68,0x9392af,0x88749e}[region]);box(g,ground,xx,yy+h*.5,w/4,h*.45,11);if(region==0||region==1){box(g,new Color(0x8f7c62),xx,yy+20,7,35,3);box(g,new Color(0x679368),xx,yy,27,26,6);}else if(region==2||region==6||region==7)poly(g,ground.brighter(),xx-13,yy+12,xx-4,yy-37,xx+8,yy-12,xx+18,yy+12);}
        if(region==3){g.setColor(new Color(0x509ab38f,true));for(int i=0;i<6;i++)g.fill(new Rectangle2D.Double(x+8+i*43,y+h-20+Math.sin(time+i)*4,31,3));}g.dispose();
    }
}
