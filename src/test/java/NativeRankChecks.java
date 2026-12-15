package rankednativetests;
import java.lang.foreign.*;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import com.github.cubiomes.*;
import dev.xpple.seedmapper.feature.StructureChecks;
import ultrafps.pulse.combat.*;
public final class NativeRankChecks implements ClientModInitializer {
    private int checks;
    private void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;System.out.println("NATIVE_RANK_TEST PASS "+message);}
    public void onInitializeClient(){try{
        Class.forName("dev.xpple.seedmapper.SeedMapper");
        long seed=2146498512700296557L;int version=Cubiomes.MC_26_3(),dim=Cubiomes.DIM_OVERWORLD();double x=-2745.25,z=-529.5;
        var second=RankedStructureLocator.find("village",2,seed,version,dim,0,x,z);
        var third=RankedStructureLocator.find("village",3,seed,version,dim,0,x,z);
        check(!second.equals(third),"village2 and village3 find distinct predicted villages");
        check(NearestStructureSearch.distanceSq(second,x,z)<=NearestStructureSearch.distanceSq(third,x,z),"Numbered villages increase in horizontal distance");
        ArrayList<NearestStructureSearch.Point> reference=new ArrayList<>();
        try(Arena arena=Arena.ofConfined()){
            var config=StructureConfig.allocate(arena);Cubiomes.getStructureConfig(Cubiomes.Village(),version,config);
            int size=StructureConfig.regionSize(config)*16,cx=(int)Math.floor(x/size),cz=(int)Math.floor(z/size);
            var terrain=TerrainNoise.allocate(arena);Cubiomes.setupTerrainNoise(terrain,version,0);Cubiomes.initTerrainNoise(terrain,seed,dim);
            var pos=Pos.allocate(arena);var generation=StructureChecks.getGenerationCheck(Cubiomes.Village());
            for(int rx=cx-6;rx<=cx+6;rx++)for(int rz=cz-6;rz<=cz+6;rz++)if(generation.check(terrain,rx,rz,pos))reference.add(new NearestStructureSearch.Point(Pos.x(pos),Pos.z(pos)));
            reference.sort(NearestStructureSearch.order(x,z));
            check(reference.size()>=3,"Independent native scan found enough villages");
            check(reference.get(1).equals(second)&&reference.get(2).equals(third),"Native ranked results match an independent exhaustive region scan");
        }
        var firstStronghold=RankedStructureLocator.find("stronghold",1,seed,version,dim,0,x,z);
        var secondStronghold=RankedStructureLocator.find("stronghold",2,seed,version,dim,0,x,z);
        check(!firstStronghold.equals(secondStronghold)&&NearestStructureSearch.distanceSq(firstStronghold,x,z)<=NearestStructureSearch.distanceSq(secondStronghold,x,z),"stronghold2 selects a distinct second-nearest stronghold");
        var desertFirst=RankedStructureLocator.find("village",1,seed,version,dim,0,x,z,"desert");
        var desertSecond=RankedStructureLocator.find("village",2,seed,version,dim,0,x,z,"desert");
        check(!desertFirst.equals(desertSecond),"Biome-filtered ranks return distinct matching villages");
        try(Arena arena=Arena.ofConfined()){
            var generator=Generator.allocate(arena);Cubiomes.setupGenerator(generator,version,0);Cubiomes.applySeed(generator,dim,seed);
            check(Cubiomes.getBiomeAt(generator,4,desertFirst.x()>>2,80,desertFirst.z()>>2)==Cubiomes.desert(),"First filtered village is in the requested desert map biome");
            check(Cubiomes.getBiomeAt(generator,4,desertSecond.x()>>2,80,desertSecond.z()>>2)==Cubiomes.desert(),"Second filtered village is in the requested desert map biome");
            int strongholdBiome=Cubiomes.getBiomeAt(generator,4,firstStronghold.x()>>2,80,firstStronghold.z()>>2);
            String biomeName=dev.xpple.seedmapper.command.arguments.BiomeArgument.biome().listSuggestions(null,new com.mojang.brigadier.suggestion.SuggestionsBuilder("",0)).join().getList().stream().map(s->s.getText()).filter(n->RankedStructureLocator.biomeId(n)==strongholdBiome).findFirst().orElseThrow();
            check(RankedStructureLocator.find("stronghold",1,seed,version,dim,0,x,z,biomeName).equals(firstStronghold),"Stronghold filters retain the nearest matching surface biome");
        }
        check(NearestStructureSearch.distanceSq(desertFirst,x,z)<=NearestStructureSearch.distanceSq(desertSecond,x,z),"Filtered results are ranked among matching structures only");
        try{RankedStructureLocator.biomeId("not_a_real_biome");throw new AssertionError("Unknown biome accepted");}catch(IllegalArgumentException expected){check(expected.getMessage().contains("Unknown biome"),"Unknown biomes give a clear error before searching");}
        try{RankedStructureLocator.find("village",1,seed,version,dim,0,x,z,"crimson_forest");throw new AssertionError("Wrong-dimension biome accepted");}catch(IllegalArgumentException expected){check(expected.getMessage().contains("dimension"),"Wrong-dimension biome filters fail immediately");}
        try{RankedStructureLocator.find("village",2,seed,version,Cubiomes.DIM_NETHER(),0,x,z);throw new AssertionError("Wrong dimension accepted");}catch(IllegalArgumentException expected){check(expected.getMessage().contains("dimension"),"Wrong-dimension searches give a clear error");}
        Thread.currentThread().interrupt();
        try{RankedStructureLocator.find("village",2,seed,version,dim,0,x,z);throw new AssertionError("Cancellation ignored");}catch(java.util.concurrent.CancellationException expected){check(true,"Ranked searches honor cancellation");}finally{Thread.interrupted();}
        System.out.println("NATIVE_RANK_TEST RESULT=true CHECKS="+checks);System.exit(0);
    }catch(Throwable error){error.printStackTrace();System.out.println("NATIVE_RANK_TEST RESULT=false");System.exit(1);}}
}
