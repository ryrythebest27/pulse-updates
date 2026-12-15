package ultrafps.pulse.combat.schematic;

import java.util.*;
import java.util.function.*;
import net.minecraft.core.*;
import net.minecraft.world.level.block.state.BlockState;

/** Conservative spill check: every horizontal/downward exit of the planned water area must be sealed. */
public final class SchematicWater {
    private SchematicWater() {}
    public record Result(boolean safe,String reason,BlockPos position) {}
    public static Result containment(BlockPos source,Function<BlockPos,BlockState> expected,
            Function<BlockPos,BlockState> actual,Predicate<BlockPos> loaded,BiPredicate<BlockPos,Direction> sealed) {
        Set<BlockPos> seen=new HashSet<>();ArrayDeque<BlockPos> queue=new ArrayDeque<>();queue.add(source);seen.add(source);
        while(!queue.isEmpty()) {
            BlockPos pos=queue.removeFirst();
            if(!loaded.test(pos))return new Result(false,"Water area is not loaded",pos);
            BlockState want=expected.apply(pos),now=actual.apply(pos);
            if(SchematicPlacement.waterlogged(want)&&!SchematicPlacement.matches(SchematicPlacement.dry(want),SchematicPlacement.dry(now)))
                return new Result(false,"Build waterlogged blocks first",pos);
            for(Direction direction:new Direction[]{Direction.DOWN,Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST}) {
                BlockPos next=pos.relative(direction);
                if(!loaded.test(next))return new Result(false,"Water boundary is not loaded",next);
                if(sealed.test(next,direction.getOpposite()))continue;
                if(!SchematicPlacement.water(expected.apply(next)))return new Result(false,"Finish water containment",next);
                if(seen.add(next)) {
                    if(seen.size()>4096)return new Result(false,"Water area exceeds automatic spill-check limit",next);
                    queue.add(next);
                }
            }
        }
        return new Result(true,"Contained",source);
    }
}
