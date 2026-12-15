import ultrafps.pulse.combat.StructureWorkCache;
public final class StructureCacheChecks {
    private static int calls;
    private static String run(){calls++;return "found";}
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);System.out.println("PASS "+message);}
    public static void main(String[] args){
        StructureWorkCache<String,String> c=new StructureWorkCache<>(2);
        c.begin(1,1000000000L);
        check(c.get("absent",()->{calls++;return null;})==null,"failed generation returns no marker");
        c.begin(1,1000000000L);
        c.get("absent",StructureCacheChecks::run);
        check(calls==1,"failed generation is cached across frames");
        check("found".equals(c.get("city",StructureCacheChecks::run)),"negative cache hit preserves new-check budget");
        check(c.get("ship",StructureCacheChecks::run)==null&&calls==2,"budget defers further generation");
        c.begin(1,1000000000L);
        check("found".equals(c.get("ship",StructureCacheChecks::run))&&calls==3,"deferred check runs next frame");
        c.begin(1,1000000000L);c.get("absent",StructureCacheChecks::run);
        check(calls==4,"bounded cache evicts least recently used entry");
        c.begin(10,-1);c.get("expired",StructureCacheChecks::run);
        check(calls==4,"time budget defers new work");
        check("found".equals(c.get("absent",StructureCacheChecks::run)),"cached markers remain available after time budget");
        System.out.println("ALL 8 STRUCTURE CACHE CHECKS PASSED");
    }
}
