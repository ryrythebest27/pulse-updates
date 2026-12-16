package ultrafps.pulse.phone.apps.geo;
/** North-up map conversions, shared by input, pins, reveals and coordinate tests. */
public final class GeoMap {
 public record Point(double x,double z){}
 public static Point world(double px,double py,double left,double top,double width,double height,double x,double z,double zoom){double s=GeoRun.scale(zoom,width);return new Point(x+(px-left-width*.5)*s,z+(py-top-height*.5)*s);}
 public static Point screen(double wx,double wz,double left,double top,double width,double height,double x,double z,double zoom){double s=GeoRun.scale(zoom,width);return new Point(left+width*.5+(wx-x)/s,top+height*.5+(wz-z)/s);}
 public static String compass(double yaw){String[] points={"N","NE","E","SE","S","SW","W","NW"};return points[(int)Math.floor((GeoWorld.wrap(yaw)+22.5)/45)%8];}
 private GeoMap(){}
}
