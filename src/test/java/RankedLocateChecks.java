import java.util.ArrayList;
import java.util.List;
import ultrafps.pulse.combat.StructureOrdinal;
import ultrafps.pulse.combat.LocateTarget;
import ultrafps.pulse.combat.NearestStructureSearch;
import ultrafps.pulse.combat.NearestStructureSearch.Point;

public class RankedLocateChecks {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;System.out.println("PASS "+message);}
    private static void invalid(String input){try{StructureOrdinal.parse(input);throw new AssertionError(input+" should be rejected");}catch(IllegalArgumentException expected){checks++;}}
    public static void main(String[] args){
        check(LocateTarget.parse("structure","village","desert").equals(LocateTarget.parse("biome","desert","village")),"Both structure-biome command orders resolve to the same search");
        check(LocateTarget.parse("structure","village2","desert").equals(new LocateTarget("structure","village",2,"desert")),"Numbered structures retain their biome filter");
        check(LocateTarget.parse("biome","minecraft:desert","minecraft:village3").equals(new LocateTarget("structure","village",3,"desert")),"Reversed commands normalize namespaced biome and structure names");
        check(LocateTarget.parse("biome","cherry_grove",null).equals(new LocateTarget("biome","cherry_grove",1,null)),"Plain biome searches remain unchanged");
        check(LocateTarget.parse("structure","mansion3",null).equals(new LocateTarget("structure","mansion",3,null)),"Existing numbered locate commands remain unchanged");
        check(StructureOrdinal.parse("village2").equals(new StructureOrdinal("village",2)),"village2 selects rank 2");
        check(StructureOrdinal.parse("MANSION3").equals(new StructureOrdinal("mansion",3)),"mansion3 selects rank 3 regardless of case");
        check(StructureOrdinal.parse("minecraft:end_city12").equals(new StructureOrdinal("minecraft:end_city",12)),"Namespaced structures keep their names");
        check(StructureOrdinal.parse("stronghold").rank()==1,"Bare names keep nearest behavior");
        check(StructureOrdinal.parse("village1000").rank()==1000,"Larger ranks are supported");
        invalid("village0");invalid("mansion1001");invalid("village99999999999999999999");invalid("2");
        check(StructureOrdinal.label(2).equals("2nd")&&StructureOrdinal.label(3).equals("3rd")&&StructureOrdinal.label(11).equals("11th")&&StructureOrdinal.label(112).equals("112th"),"Ordinal labels handle teens correctly");
        // The first region contains a distant start; the adjacent region is much closer.
        var adversarial=(NearestStructureSearch.Lookup)(rx,rz)->rx==0&&rz==0?new Point(0,0):rx==1&&rz==0?new Point(100,99):rx==0&&rz==1?new Point(99,100):null;
        check(NearestStructureSearch.find(99,99,100,1,adversarial).equals(new Point(99,100)),"Ranking checks closer starts in adjacent regions and resolves ties consistently");
        check(NearestStructureSearch.find(99,99,100,3,adversarial).equals(new Point(0,0)),"Third closest differs from the third spiral hit");
        var lookup=(NearestStructureSearch.Lookup)(rx,rz)->Math.abs(rx)>12||Math.abs(rz)>12||(rx*31+rz*17)%3==0?null:new Point(rx*128+16+Math.floorMod(rx*13+rz*29,96),rz*128+16+Math.floorMod(rx*23-rz*11,96));
        for(double[] origin:List.of(new double[]{45.25,-63.5},new double[]{-257.75,-129.125},new double[]{0,0},new double[]{511.9,127.9})){
            ArrayList<Point> all=new ArrayList<>();
            for(int rx=-12;rx<=12;rx++)for(int rz=-12;rz<=12;rz++){Point p=lookup.at(rx,rz);if(p!=null)all.add(p);}
            all.sort(NearestStructureSearch.order(origin[0],origin[1]));
            for(int n=1;n<=20;n++)check(NearestStructureSearch.find(origin[0],origin[1],128,n,lookup).equals(all.get(n-1)),"Exact rank "+n+" at "+origin[0]+", "+origin[1]);
        }
        System.out.println("ALL "+checks+" RANKED LOCATE CHECKS PASSED");
    }
}
