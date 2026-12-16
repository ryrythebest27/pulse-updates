package ultrafps.pulse.cosmetics;

import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

/** A real projection of the same meshes used in-world, rather than separate catalogue thumbnails. */
public final class CosmeticPreview {
    private CosmeticPreview(){}
    private record Face(Path2D shape,double depth,int color){}
    public static void draw(Graphics2D source,double x,double y,double width,double height,List<CosmeticMesh.Quad> quads,double yaw,boolean petOnly){
        Graphics2D g=(Graphics2D)source.create();g.clip(new Rectangle2D.Double(x,y,width,height));
        g.setPaint(new GradientPaint(0,(float)y,new Color(0xdde6dc),0,(float)(y+height),new Color(0xb9ccc9)));g.fill(new Rectangle2D.Double(x,y,width,height));
        double size=Math.min(width/(petOnly?1.4:2.4),height/(petOnly?1.1:2.8)),ox=x+width*.46,oy=y+height*(petOnly?.78:.88),cos=Math.cos(yaw),sin=Math.sin(yaw);
        g.setColor(new Color(0x2882948e,true));g.fill(new Ellipse2D.Double(ox-size*.45,oy-3,size*.9,size*.17));
        ArrayList<Face> faces=new ArrayList<>(quads.size());
        for(var q:quads){Path2D p=new Path2D.Double();double depth=0;for(int i=0;i<4;i++){double xx=q.coordinate(i,0),yy=q.coordinate(i,1),zz=q.coordinate(i,2),rx=xx*cos-zz*sin,rz=xx*sin+zz*cos;double px=ox+rx*size,py=oy-yy*size*.92+rz*size*.35;if(i==0)p.moveTo(px,py);else p.lineTo(px,py);depth+=(-rz+yy*.35)/4;}p.closePath();faces.add(new Face(p,depth,q.color));}
        faces.sort(Comparator.comparingDouble(Face::depth));for(Face f:faces){g.setColor(new Color(f.color,true));g.fill(f.shape);}g.dispose();
    }
}
