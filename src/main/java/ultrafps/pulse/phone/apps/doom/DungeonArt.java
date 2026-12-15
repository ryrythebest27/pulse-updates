package ultrafps.pulse.phone.apps.doom;

import java.awt.*;
import java.awt.geom.*;

/** Original lightweight block illustrations. No borrowed sprites or remote images. */
public final class DungeonArt {
    private DungeonArt(){}
    private static void rect(Graphics2D g,int color,double x,double y,double w,double h){g.setColor(new Color(color,true));g.fill(new Rectangle2D.Double(x,y,w,h));}
    private static void poly(Graphics2D g,int color,double... points){Path2D p=new Path2D.Double();p.moveTo(points[0],points[1]);for(int i=2;i<points.length;i+=2)p.lineTo(points[i],points[i+1]);p.closePath();g.setColor(new Color(color,true));g.fill(p);}
    private static void dot(Graphics2D g,int color,double x,double y,double r){g.setColor(new Color(color,true));g.fill(new Ellipse2D.Double(x-r,y-r,r*2,r*2));}
    private static void box(Graphics2D g,int color,double x,double y,double w,double h,double d){Color base=new Color(color,true);rect(g,color,x-w/2,y-h,w,h);poly(g,base.brighter().getRGB(),x-w/2,y-h,x-w/2+d,y-h-d,x+w/2+d,y-h-d,x+w/2,y-h);poly(g,base.darker().getRGB(),x+w/2,y-h,x+w/2+d,y-h-d,x+w/2+d,y-d,x+w/2,y);}
    private static void eyes(Graphics2D g,int color,double x,double y){rect(g,0xff16242b,x-12,y-4,9,7);rect(g,0xff16242b,x+5,y-4,9,7);rect(g,color,x-10,y-3,5,3);rect(g,color,x+7,y-3,5,3);}
    private static void legs(Graphics2D g,int color,int count,double y){for(int i=0;i<count;i++){double x=(i-(count-1)/2.0)*16;box(g,color,x,y,10,18,4);}}
    public static void stage(Graphics2D source,double x,double y,double w,double h,int floor,double time){
        Graphics2D g=(Graphics2D)source.create();g.clip(new RoundRectangle2D.Double(x,y,w,h,18,18));g.setPaint(new GradientPaint((float)x,(float)y,new Color(new int[]{0x2d4145,0x49373c,0x35364e}[floor]),(float)x,(float)(y+h),new Color(new int[]{0x17292d,0x28252f,0x1f2738}[floor])));g.fill(new Rectangle2D.Double(x,y,w,h));
        for(int row=0;row<5;row++)for(int col=0;col<9;col++){double bx=x+col*35-(row%2)*17,by=y+row*28;rect(g,0x123b5961,bx+2,by+2,32,25);}
        poly(g,0xff34494a,x,y+h-18,x+w,y+h-18,x+w+24,y+h+12,x-24,y+h+12);
        for(int i=0;i<7;i++){double px=x+19+i*(w-32)/6,py=y+h-18-i%2*3;poly(g,0xff49605d,px,py,px+14,py-5,px+29,py,px+15,py+5);}
        for(int side=0;side<2;side++){double px=x+10+side*(w-23);box(g,floor==1?0xff62464a:0xff45585c,px,y+h-13,16,h-13,5);if(floor<2){rect(g,0xff947557,px-3,y+24,5,18);dot(g,0x22f9c165,px,y+24,18);poly(g,0xffffd784,px-5,y+25,px-7,y+18,px-3,y+8,px+1,y+16,px+5,y+12,px+6,y+25);}}
        if(floor==0)for(int i=0;i<5;i++)rect(g,0xff76915a,x+w-26-i*5,y+8+i*7,5,13);
        if(floor==1)for(int i=0;i<5;i++){double px=x+w*.18+i*w*.15,py=y+h-9-Math.sin(time*2+i)*4;dot(g,0xaaf4ba72,px,py,1.5);}
        if(floor==2)for(int i=0;i<5;i++){double px=x+25+i*(w-50)/4,py=y+13+Math.sin(time+i)*5;poly(g,0x889d97d8,px,py-4,px+3,py,px,py+5,px-3,py);}
        g.dispose();
    }
    public static void foe(Graphics2D source,String id,double x,double y,double size,double time,int phase){
        var def=DungeonCatalog.ENEMIES.get(id);Graphics2D g=(Graphics2D)source.create();g.translate(x,y);g.scale(size/100,size/100);double bob=Math.sin(time*2.1+def.family())*2;dot(g,0x44000000,3,4,27);g.translate(0,bob);g.setStroke(new BasicStroke(3,BasicStroke.CAP_SQUARE,BasicStroke.JOIN_MITER));
        int f=def.family();
        switch(f){
            case 0->{legs(g,0xff728b59,2,0);box(g,0xff6a995f,0,-10,37,32,7);eyes(g,0xffe3c582,0,-28);rect(g,0xff334f43,-6,-13,14,3);poly(g,0xff9cbc6b,-8,-45,-12,-58,-2,-53,0,-65,7,-51,18,-58,10,-42);}
            case 1->{legs(g,0xff6b7b81,2,0);box(g,0xff99a7a2,0,-12,43,34,8);box(g,0xffbbc0af,0,-45,30,19,5);eyes(g,0xff8fc8be,0,-55);box(g,0xff6d929a,-27,-16,19,29,5);rect(g,0xffc8d4c7,-29,-38,4,18);}
            case 2,16->{int color=f==2?0xff9b799b:0xff6564a5;for(int side:new int[]{-1,1})for(int i=0;i<3;i++){double yy=-12-i*9;g.setColor(new Color(color));g.draw(new Line2D.Double(side*17,yy,side*(27+i*3),yy-7));g.draw(new Line2D.Double(side*(27+i*3),yy-7,side*(32+i*3),yy+8));}box(g,color,0,-7,35,29,6);eyes(g,f==2?0xffd3e983:0xffa9e6ef,0,-24);poly(g,0xffe3d3bf,-9,-13,-5,-5,-2,-13,5,-13,9,-5,12,-13);if(f==16){g.setColor(new Color(0xffa796d7));g.draw(new Ellipse2D.Double(-37,-60,76,45));}}
            case 3->{poly(g,0xffe29356,-21,-8,-26,-32,-14,-39,-9,-65,2,-47,13,-58,20,-38,29,-30,23,-8);box(g,0xfff5c56c,0,-12,28,25,4);eyes(g,0xffffedd0,0,-28);for(int i=0;i<3;i++)dot(g,0xfff5d78c,-27+i*24,-60+Math.sin(time*4+i)*6,2);}
            case 4->{poly(g,0xff566477,-8,-29,-33,-62,-50,-27,-34,-32,-24,-15,-13,-19);poly(g,0xff566477,8,-29,33,-62,50,-27,34,-32,24,-15,13,-19);box(g,0xff7a7180,0,-11,24,26,4);poly(g,0xffa28c96,-12,-40,-9,-55,-1,-40,3,-40,13,-54,14,-34);eyes(g,0xffeeb7b8,0,-28);}
            case 5->{box(g,0x996aaf83,0,-5,52,43,8);box(g,0xff88c796,0,-12,32,25,4);eyes(g,0xffe2efc5,0,-30);rect(g,0x44e2ffbf,-21,-43,29,5);}
            case 6,8->{int color=f==6?0xff9d8569:0xff65626b;legs(g,color,4,2);box(g,color,0,-15,54,25,6);box(g,color,21,-19,27,30,5);eyes(g,f==6?0xffe7d08a:0xffefab78,21,-38);poly(g,0xffe8d9b7,9,-17,14,-7,18,-20,31,-18,37,-8,40,-20);poly(g,f==6?0xff7b9762:0xffd68558,-18,-39,-20,-51,-9,-43,-3,-54,6,-40);}
            case 7,9,15,24->{int color=f==7?0xffb58a70:f==9?0xff6c687a:f==15?0xff615a72:0xff899b94;double wide=f==24?57:f==15?52:36;legs(g,color,2,3);box(g,color,0,-14,wide,39,8);box(g,new Color(color,true).brighter().getRGB(),0,-55,31,22,6);eyes(g,f==9?0xffdfb86a:f==24?0xffa3e2aa:0xfff6bd8d,0,-67);box(g,color,-wide/2-8,-20,15,31,5);box(g,color,wide/2+9,-20,15,31,5);for(int i=0;i<3;i++)rect(g,0x44546764,-wide/2+3,-45+i*10,wide-6,2);box(g,f==7?0xff76b9bd:0xff99b8a6,0,-29,10,13,3);if(f==9)poly(g,0xffc3c0cd,29,-21,36,-60,41,-62,37,-20);if(f==24){for(int i=0;i<3;i++)box(g,0xff657e78,-22+i*22,-81,12,18,4);if(phase>0){rect(g,0xffa8d992,-18,-49,4,29);rect(g,0xffa8d992,10,-43,4,19);}}}
            case 10->{for(int i=0;i<7;i++){double a=time*.6+i*Math.PI*2/7,rx=Math.cos(a)*30,ry=-26+Math.sin(a)*13;box(g,0xffd6ad61,rx,ry,7,25,3);}box(g,0xffe9c66b,0,-28,27,24,5);eyes(g,0xfffff1ab,0,-43);}
            case 11->{for(int i=0;i<5;i++)rect(g,0xffc4c4b6,-21+i*10,-11,6,15+Math.sin(time*2+i)*7);box(g,0xffdeded0,0,-14,50,39,8);eyes(g,0xffb97882,0,-33);rect(g,0xff9e7c81,-6,-23,12,4);}
            case 12->{for(int s:new int[]{-1,1}){rect(g,0xff9e665d,s*30-5,-21,11,7);box(g,0xffb97b60,s*39,-19,18,20,4);poly(g,0xffe9b878,s*39,-43,s*46,-31,s*34,-31);}box(g,0xff775e64,0,-8,46,26,6);rect(g,0xffe8a16a,-19,-26,38,4);eyes(g,0xfff4d196,0,-20);}
            case 13,22->{int color=f==13?0xff626879:0xff776c94;poly(g,color,-24,-5,-18,-51,0,-70,20,-51,27,-5,15,-11,5,-4,-4,-12,-17,-5);box(g,0xff414354,0,-35,27,24,4);eyes(g,f==13?0xffe3c69b:0xffb9e4d8,0,-49);if(f==13){poly(g,0xffe0c8a0,-26,-29,-4,-25,17,-34,18,-13,-3,-7,-25,-13);rect(g,0xffa9bca9,-19,-24,12,2);}else poly(g,0xffb4bfcc,25,-17,33,-42,38,-40,30,-14);}
            case 14->{legs(g,0xff645961,2,1);box(g,0xff77626c,0,-17,28,29,6);box(g,0xffb8786b,0,-48,25,20,5);eyes(g,0xfff0ca7c,0,-59);for(int s:new int[]{-1,1}){box(g,0xff9e6d66,s*22,-20,8,26,3);poly(g,0xffedbd74,s*20,-17,s*24,-5,s*29,-20);}poly(g,0xffa97c67,-17,-72,-13,-87,-3,-73,3,-73,13,-84,17,-69);}
            case 17->{poly(g,0xff8db4ce,0,-78,24,-48,15,-13,0,1,-20,-17,-26,-48);poly(g,0xffc6e7dc,0,-78,3,-45,0,1,-20,-17,-26,-48);dot(g,0xff304955,0,-37,13);dot(g,0xffe7efb7,0,-37,8);for(int i=0;i<3;i++){double a=time+i*2.1,rx=Math.cos(a)*36,ry=-37+Math.sin(a)*22;poly(g,0xffaaa4db,rx,ry-8,rx+5,ry,rx,ry+9,rx-5,ry);}}
            case 18->{box(g,0xffa48fae,0,-35,52,23,7);box(g,0xff7e718e,0,-4,52,18,7);box(g,0xffc6b6bc,0,-20,23,13,3);eyes(g,0xffefc878,0,-29);}
            case 19->{for(int i=2;i>=0;i--){double shift=Math.sin(time*2+i)*6-i*6;poly(g,i==0?0xffa3c5c5:0x44799caa,-20+shift,-6,-16+shift,-59,15+shift,-59,24+shift,-5,12+shift,-11,2+shift,-4,-7+shift,-12);if(i==0){box(g,0xffb9d4cd,shift,-39,30,24,5);eyes(g,0xffe8efb1,shift,-52);}}}
            case 20->{for(int i=0;i<4;i++){double px=(i-1.5)*16;rect(g,0xff667a72,px-3,-35-i%2*19,6,36+i%2*19);poly(g,0xffaa81a3,px-12,-37-i%2*19,px,-56-i%2*19,px+12,-37-i%2*19,px,-27-i%2*19);}dot(g,0xffe1c89a,0,-33,6);}
            case 21->{poly(g,0xffb4b1d0,-4,-32,-43,-66,-46,-23,-16,-5);poly(g,0xff98b9b0,4,-32,43,-66,46,-23,16,-5);poly(g,0xffd8b9be,-12,-31,-38,-54,-36,-27,-16,-12);poly(g,0xffdfcf9d,12,-31,38,-54,36,-27,16,-12);box(g,0xff7f7486,0,-8,14,41,3);eyes(g,0xffe7e9ba,0,-40);}
            case 23->{box(g,0xffa19ab4,0,-11,32,48,7);box(g,0xffc5bbcc,0,-58,28,22,6);eyes(g,0xffd2edc2,0,-69);for(int i=0;i<4;i++){double a=time*.4+i*Math.PI/2;box(g,0xff8f9fb8,Math.cos(a)*37,-38+Math.sin(a)*20,13,16,4);}rect(g,0xffd8d3a6,-8,-46,16,4);}
            case 25->{for(int s:new int[]{-1,1}){poly(g,0xffbd775c,s*10,-27,s*42,-72,s*50,-19,s*34,-28,s*28,-8);poly(g,0xffe5aa67,s*14,-25,s*36,-59,s*42,-26,s*28,-17);}box(g,0xffd08b68,0,-13,32,36,6);box(g,0xffe0b477,0,-50,32,26,5);eyes(g,0xffffedbb,0,-64);for(int i=0;i<5;i++)rect(g,0xffefcf7a,-20+i*10,-87+i%2*5,7,17);if(phase>0)dot(g,0x55f0b775,3,-36,31);}
            case 26->{g.setStroke(new BasicStroke(3));g.setColor(new Color(0xffa59ccc));g.draw(new Ellipse2D.Double(-49,-59,98,34));g.draw(new Ellipse2D.Double(-34,-88,68,82));box(g,0xff786d9b,0,-13,26,43,7);box(g,0xffc3b8dc,0,-56,36,28,7);eyes(g,0xffb0e3db,0,-69);for(int i=0;i<5;i++){double a=time*(.3+phase*.15)+i*Math.PI*2/5;box(g,0xffb29ac4,Math.cos(a)*43,-39+Math.sin(a)*22,10,12,3);}poly(g,0xffa8cbd1,0,-8,15,0,0,8,-15,0);}
            default->{}
        }
        g.dispose();
    }
    public static void emblem(Graphics2D source,String kind,double x,double y,double size,int color){
        Graphics2D g=(Graphics2D)source.create();g.translate(x,y);g.scale(size/32,size/32);g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(new Color(color,true));
        switch(kind){
            case "attack","elite","boss"->{poly(g,color,-9,10,-4,12,11,-9,11,-15,5,-14,-8,7);g.draw(new Line2D.Double(-11,2,-1,12));if(kind.equals("boss"))poly(g,0xffedca7c,-13,-10,-13,-21,-6,-16,0,-23,6,-16,13,-21,13,-10);}
            case "block"->{poly(g,color,-12,-12,12,-12,10,5,0,15,-10,5);poly(g,0x55ffffff,0,-9,9,-9,7,3,0,11);}
            case "rest"->{poly(g,0xff9c7758,-14,9,-11,14,14,5,11,1);poly(g,0xffb28b62,-14,2,-13,7,12,15,14,10);poly(g,0xffe9a366,-10,4,-12,-4,-6,-9,-3,-21,4,-11,9,-16,13,-2,8,7);poly(g,0xffffdc8c,-4,6,-5,-2,0,-12,5,0,3,7);}
            case "shop"->{rect(g,0xffa27c5b,-12,-1,4,16);rect(g,0xffa27c5b,8,-1,4,16);box(g,0xffb68e68,0,14,25,8,4);poly(g,0xffd7e1c2,-17,-1,-11,-13,12,-13,17,-1);for(int i=0;i<3;i++)poly(g,color,-14+i*11,-1,-9+i*8,-13,-4+i*8,-13,-7+i*11,-1);}
            case "treasure"->{box(g,0xffae8258,0,9,23,18,5);rect(g,color,-2,-7,4,16);rect(g,0xfff0d38e,-4,0,8,7);}
            case "event"->{g.draw(new Ellipse2D.Double(-9,-13,18,16));g.draw(new Line2D.Double(0,2,0,6));dot(g,color,0,12,2);}
            case "poison"->{dot(g,color,0,5,10);rect(g,color,-5,-14,10,14);rect(g,0xffdfdfbd,-7,-16,14,4);dot(g,0x66ffffff,-3,2,3);}
            default->{poly(g,color,0,-16,12,0,0,16,-12,0);poly(g,0x55ffffff,0,-16,0,16,-12,0);}
        }g.dispose();
    }
}
