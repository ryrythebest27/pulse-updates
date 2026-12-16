package ultrafps.pulse.phone.apps.autopets;

import java.awt.*;
import java.awt.geom.*;

/** Original voxel creature portraits, generated from simple colored geometry. */
public final class PetArt {
    private PetArt(){}
    private static Color shade(Color c,double scale){return new Color((int)Math.clamp(c.getRed()*scale,0,255),(int)Math.clamp(c.getGreen()*scale,0,255),(int)Math.clamp(c.getBlue()*scale,0,255));}
    private static void cube(Graphics2D g,Color color,double x,double y,double w,double h){
        g.setColor(shade(color,.64));g.fill(new Rectangle2D.Double(x+3,y+2,w,h));g.setColor(color);g.fill(new Rectangle2D.Double(x,y,w,h));
        g.setColor(shade(color,1.14));g.fill(new Path2D.Double(){{moveTo(x,y);lineTo(x+3,y-2);lineTo(x+w+3,y-2);lineTo(x+w,y);closePath();}});
        g.setColor(shade(color,.79));g.fill(new Path2D.Double(){{moveTo(x+w,y);lineTo(x+w+3,y-2);lineTo(x+w+3,y+h-2);lineTo(x+w,y+h);closePath();}});
    }
    public static void pet(Graphics2D g,String id,double x,double bottom,double size,double time,boolean flip){
        var d=PetCatalog.species(id);Color body=new Color(d.color()),dark=shade(body,.61),light=shade(body,1.16);String shape=d.shape();
        double bounds=switch(shape){case "moth","bat","dragon"->62;case "ray","crab"->60;case "hydra"->55;case "deer"->45;case "bird","phoenix"->43;default->38;};
        AffineTransform old=g.getTransform();g.translate(x,bottom);g.scale((flip?-1:1)*size/bounds,size/bounds);
        g.setColor(new Color(0,0,0,38));g.fill(new Ellipse2D.Double(-16,-3,34,6));
        double bounce=Math.sin(time*2.2+(id.hashCode()&31))*.8;g.translate(0,bounce);
        if(shape.equals("serpent")){cube(g,dark,-19,-8,12,5);cube(g,body,-13,-18,17,12);cube(g,light,-9,-28,18,12);}
        else if(shape.equals("ray")){cube(g,body,-12,-22,23,15);cube(g,dark,-25,-18,13,6);cube(g,dark,12,-18,13,6);cube(g,light,-3,-8,5,8);}
        else if(shape.equals("bee")){cube(g,body,-12,-22,24,17);cube(g,dark,-6,-23,5,18);cube(g,dark,5,-23,4,18);cube(g,new Color(0xcbdde8),-16,-28,13,7);cube(g,new Color(0xd9e8ee),2,-29,14,7);}
        else{
            cube(g,dark,-12,-7,7,6);cube(g,dark,6,-7,7,6);cube(g,body,-14,-24,28,19);
            if(shape.equals("bird")||shape.equals("phoenix")){cube(g,light,-19,-19,6,12);cube(g,light,15,-19,5,12);cube(g,new Color(0xe6b46a),-2,-15,8,5);}
            if(shape.equals("turtle")||shape.equals("hog")){cube(g,dark,-15,-27,26,12);cube(g,light,10,-20,9,12);}
            if(shape.equals("golem")){cube(g,dark,-20,-23,7,20);cube(g,dark,15,-23,7,20);cube(g,light,-10,-30,20,9);}
            if(shape.equals("crab")){cube(g,dark,-24,-17,11,7);cube(g,dark,15,-17,11,7);cube(g,light,-27,-24,8,9);cube(g,light,21,-24,8,9);}
            if(shape.equals("toad")){cube(g,light,-14,-29,10,10);cube(g,light,6,-29,10,10);}
            if(shape.equals("moth")||shape.equals("bat")||shape.equals("dragon")){cube(g,light,-28,-28,15,20);cube(g,light,16,-28,15,20);cube(g,dark,-24,-10,10,6);cube(g,dark,18,-10,10,6);}
            if(shape.equals("dog")||shape.equals("fox")||shape.equals("cat")||shape.equals("horse")||shape.equals("panda")){cube(g,dark,-14,-33,8,10);cube(g,dark,8,-33,8,10);}
            if(shape.equals("deer")){cube(g,dark,-13,-35,4,14);cube(g,dark,11,-35,4,14);cube(g,dark,-19,-35,10,4);cube(g,dark,11,-35,11,4);cube(g,light,-13,-24,28,9);}
            if(shape.equals("owl")){cube(g,light,-15,-27,30,12);cube(g,dark,-16,-34,7,8);cube(g,dark,11,-34,7,8);}
            if(shape.equals("sprout")||shape.equals("slime")){cube(g,new Color(0x4a9b65),-3,-34,5,13);cube(g,new Color(0xa3ce74),-13,-35,12,6);cube(g,new Color(0x76ae70),1,-39,12,7);}
            if(shape.equals("hydra")){cube(g,light,-22,-29,13,14);cube(g,light,13,-29,13,14);cube(g,dark,-7,-36,15,11);}
            if(shape.equals("phoenix")){cube(g,new Color(0xf4d17d),-2,-39,6,15);cube(g,new Color(0xf09a6d),-8,-37,4,11);}
        }
        int eyeY=shape.equals("serpent")?-23:shape.equals("ray")?-17:-20;
        g.setColor(new Color(0xfff7df));g.fillRect(-7,eyeY,5,6);g.fillRect(6,eyeY,5,6);g.setColor(new Color(0x303c4b));g.fillRect(-5,eyeY+2,3,4);g.fillRect(8,eyeY+2,3,4);
        if(id.equals("circuit_cat")){g.setColor(new Color(0xf9df81));g.fillRect(-1,-26,4,4);g.fillRect(-13,-10,6,2);}
        if(id.equals("crystal_stag")||id.equals("prism_golem")){cube(g,new Color(0xe8d3f0),-4,-35,8,9);}
        if(id.equals("ender_lynx")){g.setColor(new Color(0xefb4ea));g.fillRect(-6,eyeY+2,3,3);g.fillRect(8,eyeY+2,3,3);}
        if(id.equals("ancient_panda")){g.setColor(new Color(0x4e6661));g.fillRect(-10,-21,8,8);g.fillRect(5,-21,8,8);g.setColor(Color.WHITE);g.fillRect(-7,-19,3,3);g.fillRect(8,-19,3,3);}
        g.setTransform(old);
    }
    public static void stage(Graphics2D g,double x,double y,double w,double h,int theme,double time){
        Color[] sky={new Color(0xdbeee3),new Color(0xf3d7c2),new Color(0x29394f),new Color(0xf2dfc2)};
        Color[] grass={new Color(0x87b47b),new Color(0xd99e72),new Color(0x7f9cac),new Color(0xb7ba7b)};
        Shape clip=g.getClip();g.clip(new RoundRectangle2D.Double(x,y,w,h,20,20));
        g.setColor(sky[theme%4]);g.fill(new Rectangle2D.Double(x,y,w,h));
        for(int i=0;i<5;i++){double cx=x+(i*73+time*2)% (w+90)-40,cy=y+14+(i%3)*17;g.setColor(new Color(255,255,255,theme==2?20:90));g.fill(new Rectangle2D.Double(cx,cy,40,8));g.fill(new Rectangle2D.Double(cx+9,cy-7,27,7));}
        g.setColor(shade(grass[theme%4],.65));g.fill(new Rectangle2D.Double(x,y+h*.70,w,h*.30));g.setColor(grass[theme%4]);g.fill(new Rectangle2D.Double(x,y+h*.65,w,h*.12));
        for(int i=0;i<16;i++){g.setColor(new Color(255,255,255,17+(i%3)*9));g.fill(new Rectangle2D.Double(x+(i*37)%w,y+h*.78+(i%2)*9,8,6));}
        g.setClip(clip);
    }
}
