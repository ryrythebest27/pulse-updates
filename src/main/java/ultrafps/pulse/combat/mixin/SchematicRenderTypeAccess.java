package ultrafps.pulse.combat.mixin;
import net.minecraft.client.renderer.rendertype.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(RenderType.class)
public interface SchematicRenderTypeAccess {@Accessor("state") RenderSetup pulse$setup();}
