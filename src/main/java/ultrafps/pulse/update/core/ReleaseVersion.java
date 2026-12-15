package ultrafps.pulse.update.core;

import java.util.*;
import java.util.regex.*;

public final class ReleaseVersion implements Comparable<ReleaseVersion> {
    private static final Pattern FORM=Pattern.compile("(0|[1-9][0-9]{0,5})\\.(0|[1-9][0-9]{0,5})\\.(0|[1-9][0-9]{0,5})(?:-([0-9A-Za-z-]+(?:\\.[0-9A-Za-z-]+)*))?");
    public final String value;
    private final int[] parts;
    private final String[] pre;
    public ReleaseVersion(String value){
        if(value==null||value.length()>80)throw new IllegalArgumentException("Invalid version");
        Matcher m=FORM.matcher(value);if(!m.matches())throw new IllegalArgumentException("Invalid version");
        this.value=value;parts=new int[]{Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2)),Integer.parseInt(m.group(3))};
        pre=m.group(4)==null?new String[0]:m.group(4).split("\\.");
        for(String s:pre)if(s.matches("[0-9]+")&&(s.length()>9||(s.length()>1&&s.charAt(0)=='0')))throw new IllegalArgumentException("Invalid prerelease");
    }
    public int compareTo(ReleaseVersion other){
        for(int i=0;i<3;i++){int c=Integer.compare(parts[i],other.parts[i]);if(c!=0)return c;}
        if(pre.length==0||other.pre.length==0)return pre.length==other.pre.length?0:pre.length==0?1:-1;
        for(int i=0;i<Math.min(pre.length,other.pre.length);i++){
            String a=pre[i],b=other.pre[i];boolean an=a.matches("[0-9]+"),bn=b.matches("[0-9]+");
            int c=an&&bn?Integer.compare(Integer.parseInt(a),Integer.parseInt(b)):an!=bn?an?-1:1:a.compareTo(b);
            if(c!=0)return c;
        }return Integer.compare(pre.length,other.pre.length);
    }
    @Override public String toString(){return value;}
}
