package ultrafps.pulse.combat;

import java.util.Comparator;
import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;

/** Expanding region search with a distance bound, rather than counting spiral hits. */
public final class NearestStructureSearch {
    public record Point(int x,int z) {}
    @FunctionalInterface public interface Lookup { Point at(int regionX,int regionZ); }
    private NearestStructureSearch(){}
    public static double distanceSq(Point p,double x,double z){double dx=p.x-x,dz=p.z-z;return dx*dx+dz*dz;}
    public static Comparator<Point> order(double x,double z){return Comparator.<Point>comparingDouble(p->distanceSq(p,x,z)).thenComparingInt(Point::x).thenComparingInt(Point::z);}
    public static Point find(double x,double z,int regionSize,int rank,Lookup lookup){
        if(regionSize<1||rank<1||rank>1000)throw new IllegalArgumentException("Invalid structure search parameters");
        int cx=(int)Math.floor(x/regionSize),cz=(int)Math.floor(z/regionSize),checks=0;
        Comparator<Point> nearest=order(x,z);
        PriorityQueue<Point> found=new PriorityQueue<>(nearest.reversed());
        Set<Point> unique=new HashSet<>();
        for(int ring=0;;ring++){
            for(int i=0,count=ring==0?1:ring*8;i<count;i++){
                int edge=ring==0?0:i/(ring*2),offset=ring==0?0:i%(ring*2);
                int dx=ring==0?0:switch(edge){case 0->-ring+offset;case 1->ring;case 2->ring-offset;default->-ring;};
                int dz=ring==0?0:switch(edge){case 0->-ring;case 1->-ring+offset;case 2->ring;default->ring-offset;};
                if(++checks>250000)throw new IllegalStateException("Search limit reached before the nearest results could be confirmed. Try a smaller number or move closer to a matching biome.");
                Point p=lookup.at(cx+dx,cz+dz);
                if(p==null||!unique.add(p))continue;
                if(found.size()<rank)found.add(p);
                else if(nearest.compare(p,found.peek())<0){found.poll();found.add(p);}
            }
            if(found.size()<rank)continue;
            // Allow a two-chunk margin for generated starts offset from region edges.
            double outside=Math.max(0,Math.min(Math.min(x-(long)(cx-ring)*regionSize,(long)(cx+ring+1)*regionSize-x),
                Math.min(z-(long)(cz-ring)*regionSize,(long)(cz+ring+1)*regionSize-z))-32);
            if(outside*outside>distanceSq(found.peek(),x,z))return found.peek();
        }
    }
}
