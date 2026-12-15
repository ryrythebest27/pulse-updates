package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;

/** Original vector artwork rendered at high resolution, including the phone's dark theme. */
public final class PhoneAppIcons {
    private static final Map<String,BufferedImage> CACHE=new HashMap<>();
    private static final Set<String> IDS=Set.of("pulse_games","pulse_stopwatch","pulse_fitness","pulse_2048","pulse_wordle","pulse_blocks","pulse_grower","pulse_connect4","pulse_mines","pulse_uno","pulse_saves","pulse_chess","pulse_flight","pulse_ascension","pulse_wallet","pulse_dungeon");
    private PhoneAppIcons(){}
    public static BufferedImage icon(String id){return IDS.contains(id)?CACHE.computeIfAbsent(id,PhoneAppIcons::draw):null;}
    private static void round(Graphics2D g,Color c,double x,double y,double w,double h,double r){g.setColor(c);g.fill(new RoundRectangle2D.Double(x,y,w,h,r,r));}
    private static void dot(Graphics2D g,Color c,double x,double y,double r){g.setColor(c);g.fill(new Ellipse2D.Double(x-r,y-r,r*2,r*2));}
    private static BufferedImage draw(String id){
        BufferedImage image=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
        int base=switch(id){case "pulse_fitness","pulse_grower"->0x127b60;case "pulse_wordle"->0x527b55;case "pulse_2048"->0xb87939;case "pulse_stopwatch"->0xe6a134;case "pulse_uno"->0xb53758;case "pulse_mines"->0x586a84;default->0x4568be;};
        Shape shape=new RoundRectangle2D.Double(0,0,256,256,56,56);g.clip(shape);g.setPaint(new GradientPaint(20,0,new Color(base).brighter(),226,256,new Color(base).darker()));g.fillRect(0,0,256,256);
        dot(g,new Color(255,255,255,16),48,25,140);g.setStroke(new BasicStroke(12,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        switch(id){
            case "pulse_dungeon"->{g.setColor(new Color(0x263745));g.fillRoundRect(49,37,158,189,18,18);for(int y=0;y<4;y++)for(int x=0;x<2;x++){round(g,new Color(0x87999a),39+x*149,43+y*44,32,39,4);}round(g,new Color(0xbdc3a5),70,27,118,23,5);ultrafps.pulse.phone.apps.doom.DungeonArt.emblem(g,"attack",129,133,117,0xffe8c477);dot(g,new Color(0xefb96c),32,102,11);dot(g,new Color(0xefb96c),224,102,11);}
            case "pulse_games"->{round(g,new Color(0,0,0,35),34,88,192,116,42);round(g,new Color(0xf1f3ff),30,77,196,111,42);round(g,new Color(0x5872ac),66,100,16,61,5);round(g,new Color(0x5872ac),44,123,61,16,5);dot(g,new Color(0xf17f92),177,111,13);dot(g,new Color(0x6dcfba),199,139,13);dot(g,new Color(0xeab765),155,139,13);}
            case "pulse_stopwatch"->{round(g,Color.WHITE,105,33,46,15,7);round(g,Color.WHITE,120,47,16,19,4);g.setColor(Color.WHITE);g.draw(new Ellipse2D.Double(54,66,148,148));g.draw(new Line2D.Double(128,142,128,96));g.draw(new Line2D.Double(128,142,159,157));g.draw(new Line2D.Double(189,62,203,77));}
            case "pulse_fitness"->{g.setStroke(new BasicStroke(23,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.setColor(new Color(0x6ce7b4));g.draw(new Arc2D.Double(40,40,176,176,90,-304,Arc2D.OPEN));g.setColor(new Color(0xf8df77));g.draw(new Arc2D.Double(73,73,110,110,90,-262,Arc2D.OPEN));dot(g,Color.WHITE,128,128,17);}
            case "pulse_2048"->{for(int row=0;row<2;row++)for(int col=0;col<2;col++){round(g,new Color(row==col?0xffe6ad:0xfff1d6),40+col*91,40+row*91,85,85,15);g.setColor(new Color(0x996434));g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,48));String n=new String[]{"2","4","8","16"}[row*2+col];g.drawString(n,82+col*91-g.getFontMetrics().stringWidth(n)/2,99+row*91);}}
            case "pulse_wordle"->{for(int row=0;row<3;row++)for(int col=0;col<3;col++){round(g,new Color(row==0?0xb7d6a5:row==1&&col==2?0xe6ce75:0xf0f6df),43+col*59,43+row*59,52,52,8);}g.setColor(new Color(0x4a7658));g.draw(new Line2D.Double(57,184,66,193));g.draw(new Line2D.Double(66,193,82,172));}
            case "pulse_blocks"->{int[][] pieces={{0,0,0,0xe1ae58},{1,0,0,0xe1ae58},{1,1,0,0xe1ae58},{2,1,0,0xa48bdf},{2,2,0,0xa48bdf},{1,2,0,0xa48bdf},{0,2,0,0x72d3b0}};for(int[] p:pieces){round(g,new Color(p[3]),41+p[0]*59,41+p[1]*59,53,53,10);round(g,new Color(255,255,255,55),48+p[0]*59,47+p[1]*59,39,6,3);}}
            case "pulse_connect4"->{round(g,new Color(0xd4e3ff),36,39,184,178,18);for(int y=0;y<3;y++)for(int x=0;x<4;x++)dot(g,new Color(x+y>3?0x3f66ad:(x+y)%2==0?0xef7974:0xf4ca64),62+x*44,77+y*51,17);}
            case "pulse_mines"->{dot(g,new Color(0xeff5ff),128,137,49);for(int i=0;i<8;i++){double a=i*Math.PI/4;g.setColor(new Color(0xeff5ff));g.draw(new Line2D.Double(128+Math.cos(a)*44,137+Math.sin(a)*44,128+Math.cos(a)*70,137+Math.sin(a)*70));}dot(g,new Color(0x94a5bf),114,122,10);dot(g,new Color(0xf4d470),193,55,11);}
            case "pulse_uno"->{for(int i=0;i<3;i++){var old=g.getTransform();g.rotate((i-1)*.23,128,139);round(g,Color.WHITE,76,48,111,161,19);round(g,new Color(new int[]{0x6e8edc,0xe5b550,0xd85370}[i]),83,55,97,147,15);g.setColor(Color.WHITE);g.setStroke(new BasicStroke(8));g.draw(new Ellipse2D.Double(103,80,58,99));g.setTransform(old);}}
            case "pulse_saves"->{round(g,Color.WHITE,54,43,148,170,16);round(g,new Color(base),82,43,84,64,4);round(g,new Color(0xbad2fc),78,139,100,74,6);round(g,Color.WHITE,136,52,16,44,2);}
            case "pulse_wallet"->{round(g,new Color(0xcedcf0),42,57,166,139,18);round(g,new Color(0xf3f7ff),42,75,166,121,18);round(g,new Color(0x7699bb),144,108,75,52,15);dot(g,new Color(0xdbeafa),164,134,7);dot(g,new Color(0xecc76a),90,122,26);dot(g,new Color(0xffe5a1),90,116,23);g.setColor(new Color(0xc49d43));g.setStroke(new BasicStroke(5));g.draw(new Line2D.Double(84,102,84,130));g.draw(new Line2D.Double(96,102,96,130));}
            case "pulse_chess"->{for(int y=0;y<4;y++)for(int x=0;x<4;x++)round(g,new Color((x+y)%2==0?0xf2e6c5:0x93a982),36+x*46,36+y*46,46,46,0);Path2D knight=new Path2D.Double();knight.moveTo(92,191);knight.lineTo(164,191);knight.lineTo(158,153);knight.lineTo(171,115);knight.lineTo(147,79);knight.lineTo(146,65);knight.lineTo(125,82);knight.lineTo(101,92);knight.lineTo(81,131);knight.lineTo(108,139);knight.lineTo(126,117);knight.lineTo(122,153);knight.closePath();g.setColor(new Color(0x344839));g.fill(knight);dot(g,new Color(0xf2e6c5),133,103,5);}
            case "pulse_flight"->{Path2D wing=new Path2D.Double();wing.moveTo(128,124);wing.lineTo(43,60);wing.lineTo(69,177);wing.lineTo(115,152);wing.lineTo(128,124);wing.lineTo(213,60);wing.lineTo(187,177);wing.lineTo(141,152);wing.closePath();g.setColor(new Color(0xd8e7ff));g.fill(wing);round(g,new Color(0x4c8e98),115,93,26,76,6);round(g,new Color(0xf1ce7d),117,180,22,36,6);dot(g,new Color(0xffe9ad),128,225,8);}
            default->{Path2D gem=new Path2D.Double();gem.moveTo(87,47);gem.lineTo(169,47);gem.lineTo(206,106);gem.lineTo(128,219);gem.lineTo(50,106);gem.closePath();g.setColor(new Color(0x67e8af));g.fill(gem);g.setColor(new Color(0xb4ffcf));Path2D top=new Path2D.Double();top.moveTo(87,47);top.lineTo(169,47);top.lineTo(150,106);top.lineTo(105,106);top.closePath();g.fill(top);g.setColor(new Color(0x25a88b));Path2D side=new Path2D.Double();side.moveTo(50,106);side.lineTo(105,106);side.lineTo(128,219);side.closePath();g.fill(side);}
        }
        g.dispose();return image;
    }
}
