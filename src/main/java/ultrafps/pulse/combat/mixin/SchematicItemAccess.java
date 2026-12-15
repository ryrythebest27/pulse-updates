package ultrafps.pulse.combat.mixin;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Invoke the actual item's placement prediction, including standing/wall variants. */
@Mixin(BlockItem.class)
public interface SchematicItemAccess {
    @Invoker("getPlacementState") BlockState pulse$placementState(BlockPlaceContext context);
}
