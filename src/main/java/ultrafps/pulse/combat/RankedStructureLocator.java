package ultrafps.pulse.combat;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.ArrayList;
import com.github.cubiomes.Cubiomes;
import com.github.cubiomes.Pos;
import com.github.cubiomes.StructureConfig;
import com.github.cubiomes.TerrainNoise;
import com.github.cubiomes.Generator;
import com.mojang.brigadier.StringReader;
import dev.xpple.seedmapper.command.arguments.BiomeArgument;
import dev.xpple.seedmapper.command.CustomClientCommandSource;
import dev.xpple.seedmapper.command.arguments.StructurePredicateArgument;
import dev.xpple.seedmapper.command.commands.LocateCommand;
import dev.xpple.seedmapper.feature.StructureChecks;
import dev.xpple.seedmapper.thread.LocatorThreadHelper;
import dev.xpple.seedmapper.util.ExtraComponentUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import ultrafps.pulse.Pulse;

public final class RankedStructureLocator {
    private RankedStructureLocator(){}
    public static void start(Minecraft mc,CustomClientCommandSource source,String name,int rank,long seed)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        start(mc,source,name,rank,seed,null);
    }
    public static void start(Minecraft mc,CustomClientCommandSource source,String name,int rank,long seed,String biome)throws com.mojang.brigadier.exceptions.CommandSyntaxException{
        int version=source.getVersion(),dimension=source.getDimension(),flags=source.getGeneratorFlags();
        var origin=source.getPosition();var connection=mc.getConnection();var level=mc.level;
        LocatorThreadHelper.submit(()->{
            try{
                NearestStructureSearch.Point result=find(name,rank,seed,version,dimension,flags,origin.x,origin.z,biome);
                long distance=Math.round(Math.sqrt(NearestStructureSearch.distanceSq(result,origin.x,origin.z)));
                mc.execute(()->{if(mc.getConnection()==connection&&mc.level==level&&mc.player!=null)
                    mc.gui.hud.getChat().addClientSystemMessage(Component.literal("[Pulse] "+StructureOrdinal.label(rank)+" nearest "+name+(biome==null?"":" in "+biome)+": ")
                        .append(ExtraComponentUtils.formatXZ(result.x(),result.z())).append(" ("+distance+" blocks away)"));});
                return 1;
            }catch(java.util.concurrent.CancellationException e){return 0;}
            catch(Exception e){
                Pulse.LOG.warn("Pulse numbered structure search",e);
                mc.execute(()->{if(mc.getConnection()==connection&&mc.level==level&&mc.player!=null)SeedFinder.say("Locate: "+e.getMessage());});return 0;
            }
        });
    }
    public static NearestStructureSearch.Point find(String name,int rank,long seed,int version,int dimension,int flags,double x,double z){
        return find(name,rank,seed,version,dimension,flags,x,z,null);
    }
    public static int biomeId(String name){
        try{return BiomeArgument.biome().parse(new StringReader(name));}
        catch(com.mojang.brigadier.exceptions.CommandSyntaxException e){throw new IllegalArgumentException("Unknown biome: "+name+". Use .locate biome list.");}
    }
    private static boolean matchesBiome(MemorySegment generator,int biome,int dimension,int x,int z){
        // Use SeedMapper's surface-map convention; the filter describes the biome
        // at the structure's X/Z, including the surface above underground structures.
        return biome<0||Cubiomes.getBiomeAt(generator,4,x>>2,dimension==Cubiomes.DIM_OVERWORLD()?80:16,z>>2)==biome;
    }
    public static NearestStructureSearch.Point find(String name,int rank,long seed,int version,int dimension,int flags,double x,double z,String biomeName){
        int biome=biomeName==null?-1:biomeId(biomeName);
        if(biome>=0&&(Cubiomes.getDimension(biome)!=dimension||Cubiomes.biomeExists(version,biome)==0))throw new IllegalArgumentException("That biome is not available in this dimension or world version.");
        if(name.equals("stronghold")){
            if(dimension!=Cubiomes.DIM_OVERWORLD())throw new IllegalArgumentException("Strongholds are only in the Overworld.");
            var tree=LocateCommand.calculateStrongholds(seed,version,flags);
            ArrayList<NearestStructureSearch.Point> points=new ArrayList<>();
            try(Arena arena=Arena.ofConfined()){
                MemorySegment generator=Generator.allocate(arena);Cubiomes.setupGenerator(generator,version,flags);Cubiomes.applySeed(generator,dimension,seed);
                if(tree!=null)for(var p:tree){LocatorThreadHelper.checkCancelled();if(matchesBiome(generator,biome,dimension,p.getX(),p.getZ()))points.add(new NearestStructureSearch.Point(p.getX(),p.getZ()));}
            }
            if(points.size()<rank)throw new IllegalArgumentException("Only "+points.size()+" predicted strongholds"+(biomeName==null?"":" in "+biomeName)+" were found; cannot return number "+rank+".");
            points.sort(NearestStructureSearch.order(x,z));return points.get(rank-1);
        }
        Integer structure=StructurePredicateArgument.STRUCTURES.get(name);
        if(structure==null)throw new IllegalArgumentException("Unknown structure: "+name);
        try(Arena arena=Arena.ofConfined()){
            MemorySegment config=StructureConfig.allocate(arena);
            if(Cubiomes.getStructureConfig(structure,version,config)==0)throw new IllegalArgumentException("That structure is not supported in this world version.");
            if(StructureConfig.dim(config)!=dimension)throw new IllegalArgumentException("That structure is in a different dimension.");
            int regionSize=StructureConfig.regionSize(config)*16;
            MemorySegment terrain=TerrainNoise.allocate(arena),pos=Pos.allocate(arena);
            Cubiomes.setupTerrainNoise(terrain,version,flags);Cubiomes.initTerrainNoise(terrain,seed,dimension);
            StructureChecks.GenerationCheck check=StructureChecks.getGenerationCheck(structure);
            long deadline=System.nanoTime()+30_000_000_000L;
            return NearestStructureSearch.find(x,z,regionSize,rank,(rx,rz)->{
                LocatorThreadHelper.checkCancelled();
                if(System.nanoTime()>deadline)throw new IllegalStateException("Search timed out before the nearest results could be confirmed. Try a smaller number or move closer to a matching biome.");
                if(!check.check(terrain,rx,rz,pos))return null;
                int px=Pos.x(pos),pz=Pos.z(pos);
                if(!matchesBiome(TerrainNoise.g(terrain),biome,dimension,px,pz))return null;
                return Math.abs((long)px)>30000000||Math.abs((long)pz)>30000000?null:new NearestStructureSearch.Point(px,pz);
            });
        }
    }
}
