package ultrafps.pulse.ascension;

/** Authored winding routes. Small deterministic variations give each material its own map. */
public final class UpgradeMapLayout {
    public record Point(float x,float y) {}
    private static final float[][] ROUTE={
        {160,1250},{330,1050},{205,800},{465,620},{640,350},
        {590,1260},{750,1025},{950,860},{1110,605},{965,335},
        {1130,1240},{1320,1070},{1490,820},{1710,650},{1805,400},
        {1500,1460},{1760,1290},{1920,1055},{2115,800},{2110,530}
    };
    public static Point at(int material,int node) {
        float dx=node==0?0:((material*41+node*29)%57-28);
        float dy=node==0?0:((material*17+node*43)%43-21);
        return new Point(ROUTE[node][0]+dx,ROUTE[node][1]+dy);
    }
    public static Point reset(int layer,int node) { return at(layer+10,node); }
    private UpgradeMapLayout() {}
}
