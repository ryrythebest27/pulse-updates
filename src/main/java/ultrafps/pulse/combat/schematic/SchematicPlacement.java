package ultrafps.pulse.combat.schematic;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** Separate player-chosen orientation from state produced by neighbors and fluid updates. */
public final class SchematicPlacement {
    private SchematicPlacement() {}
    public static boolean waterlogged(BlockState state) {
        return state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
    }
    public static boolean water(BlockState state) { return state.is(Blocks.WATER) || waterlogged(state); }
    public static boolean source(BlockState state) {
        return state.is(Blocks.WATER) && state.getValue(BlockStateProperties.LEVEL) == 0;
    }
    public static BlockState dry(BlockState state) {
        return waterlogged(state) ? state.setValue(BlockStateProperties.WATERLOGGED,false) : state;
    }
    private static boolean derived(Block block,String property) {
        if(block instanceof StairBlock && property.equals("shape"))return true;
        if(block instanceof ChestBlock && property.equals("type"))return true;
        if(property.equals("powered")&&!(block instanceof LeverBlock))return true;
        if(block instanceof HopperBlock&&property.equals("enabled"))return true;
        if(property.equals("snowy")||block instanceof FenceGateBlock&&property.equals("in_wall"))return true;
        if(property.equals("age")&&(block instanceof CropBlock||block instanceof StemBlock||block instanceof CocoaBlock))return true;
        if(block instanceof LeavesBlock && (property.equals("distance")||property.equals("persistent")))return true;
        if(block instanceof FenceBlock || block instanceof WallBlock || block instanceof IronBarsBlock || block==Blocks.REDSTONE_WIRE)
            return property.equals("north")||property.equals("south")||property.equals("east")||property.equals("west")||property.equals("up")||property.equals("power");
        return false;
    }
    public static boolean matches(BlockState expected,BlockState actual) {
        return compare(expected,actual,false);
    }
    private static boolean configurable(Block block,String property){
        return block instanceof RepeaterBlock&&property.equals("delay")||block instanceof ComparatorBlock&&property.equals("mode")
            ||block instanceof LeverBlock&&property.equals("powered")
            ||property.equals("open")&&(block instanceof FenceGateBlock||block instanceof DoorBlock&&block!=Blocks.IRON_DOOR||block instanceof TrapDoorBlock&&block!=Blocks.IRON_TRAPDOOR);
    }
    public static boolean placementMatches(BlockState expected,BlockState actual){return compare(expected,actual,true);}
    public static boolean needsAdjustment(BlockState expected,BlockState actual){return placementMatches(expected,actual)&&!matches(expected,actual);}
    private static boolean compare(BlockState expected,BlockState actual,boolean placing){
        if(expected.getBlock()!=actual.getBlock())return false;
        for(var property:expected.getProperties())
            if(!derived(expected.getBlock(),property.getName()) && !(placing&&configurable(expected.getBlock(),property.getName()))
                    && !expected.getValue(property).equals(actual.getValue(property)))return false;
        return true;
    }
}
