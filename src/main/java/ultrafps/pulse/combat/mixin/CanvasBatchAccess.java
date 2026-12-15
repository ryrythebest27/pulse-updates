package ultrafps.pulse.combat.mixin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Batch;
@Mixin(value=Draw.class,remap=false)
public interface CanvasBatchAccess {@Accessor("base") Batch pulse$base();}
