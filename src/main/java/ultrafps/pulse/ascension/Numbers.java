package ultrafps.pulse.ascension;
import io.github.ad417.BreakInfinity.BigDouble;
import java.util.Locale;
public final class Numbers {
 public static final BigDouble Z=BigDouble.ZERO,O=BigDouble.ONE,CEILING=BigDouble.pow10(1e12);
 public static BigDouble n(double x){return clean(new BigDouble(x));}
 public static BigDouble clean(BigDouble x){if(x==null||BigDouble.isNaN(x)||x.lt(0))return Z;if(BigDouble.isInfinite(x)||x.gt(CEILING))return CEILING;return x;}
 public static BigDouble parse(String x){try{return clean(new BigDouble(x));}catch(Exception e){return Z;}}
 public static double log(BigDouble x){return Math.max(0,clean(x).plus(1).log10());}
 public static String format(BigDouble x,boolean scientific){x=clean(x);long e=x.getExponent();if(e<3)return String.format(Locale.ROOT,"%.2f",x.toDouble());String[] s={"","K","M","B","T","Qa","Qi","Sx","Sp","Oc","No"};if(!scientific&&e<33){int i=(int)e/3;return String.format(Locale.ROOT,"%.2f%s",x.div(BigDouble.pow10(i*3)).toDouble(),s[i]);}return String.format(Locale.ROOT,"%.3fe%d",x.getMantissa(),e);}
 public static BigDouble soft(BigDouble x,double start,double power){return x.log10()>start?BigDouble.pow10(start).times(x.div(BigDouble.pow10(start)).pow(power)):x;}
}
