package ultrafps.pulse.combat.mixin;
import dev.xpple.seedmapper.seedmap.*;
import dev.xpple.seedmapper.feature.StructureChecks;
import dev.xpple.seedmapper.util.*;
import java.lang.foreign.MemorySegment;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.combat.*;
@Mixin(value=SeedMapData.class,remap=false)
public class MapDataMixin implements MapDataAccess {
    @Unique private final StructureWorkCache<String,StructureData> pulse$cache=new StructureWorkCache<>(8192);
    @Shadow @Final private SeedIdentifierWithDimension seedIdentifierWithDimension;
    @WrapMethod(method="getStructureData")
    private StructureData pulse$structure(ChunkStructureData chunk,MapFeature feature,RegionPos region,MemorySegment pos,StructureChecks.GenerationCheck check,Operation<StructureData> original){
        if(!MapPerformance.enabledNow())return original.call(chunk,feature,region,pos,check);
        return pulse$cache.get(feature.name()+":"+region.x()+":"+region.z(),()->{
            StructureData data=original.call(chunk,feature,region,pos,check);
            // End ship generation needs no biome: do not permanently cache the generic city
            // icon just because the asynchronous biome tile was still pending.
            if(data!=null&&feature==MapFeature.END_CITY){
                data=new StructureData(data.pos(),feature.getVariantTexture(null,seedIdentifierWithDimension,data.pos().getX(),data.pos().getZ(),0));
                chunk.structures().put(feature.getStructureId(),data);
            }
            return data;
        });
    }
    @Unique public void pulse$begin(){MapPerformance m=MapPerformance.instance;pulse$cache.begin(m==null?4:m.checks.i(),(m==null?2:m.budget.i())*1000000L);}
}
