package ultrafps.pulse.phone.clips;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;

/** Original high-resolution vector film icon; no third-party asset dependency. */
public final class ClipsIcon {
    private ClipsIcon(){}
    public static BufferedImage draw(){
        var image=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();
        try{
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);g.clip(new RoundRectangle2D.Double(0,0,256,256,56,56));
            g.setPaint(new GradientPaint(22,8,new Color(0xFFB18F),222,248,new Color(0xDA537F)));g.fillRect(0,0,256,256);g.setColor(new Color(255,255,255,31));g.fill(new Ellipse2D.Double(-54,-94,264,264));
            g.setColor(new Color(0x1C2938));g.fill(new RoundRectangle2D.Double(36,63,185,151,24,24));g.setColor(new Color(0xFFF0E2));g.fill(new RoundRectangle2D.Double(31,56,185,151,24,24));g.setColor(new Color(0x233544));g.fill(new RoundRectangle2D.Double(49,86,149,104,11,11));
            g.setColor(new Color(0xFF8E9C));g.fill(new Ellipse2D.Double(174,66,13,13));g.setColor(new Color(0x405269));for(int i=0;i<5;i++)g.fill(new RoundRectangle2D.Double(48+i*29,65,17,10,3,3));
            g.setColor(new Color(0x70E3BD));var play=new Path2D.Double();play.moveTo(107,111);play.lineTo(107,163);play.lineTo(151,137);play.closePath();g.fill(play);
            g.setColor(new Color(0xFFF0E2));g.fill(new RoundRectangle2D.Double(58,217,142,6,3,3));
        }finally{g.dispose();}
        return image;
    }
}
