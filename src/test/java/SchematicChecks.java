import java.nio.file.*;
import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import ultrafps.pulse.combat.schematic.*;

public final class SchematicChecks {
    static int checks;
    static void check(boolean pass,String name){if(!pass)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static CompoundTag vector(int x,int y,int z){var t=new CompoundTag();t.putInt("x",x);t.putInt("y",y);t.putInt("z",z);return t;}
    static CompoundTag region(BlockPos pos,BlockPos size,List<String> states,int[] cells){
        var r=new CompoundTag();r.put("Position",vector(pos.getX(),pos.getY(),pos.getZ()));r.put("Size",vector(size.getX(),size.getY(),size.getZ()));var palette=new ListTag();for(String s:states)palette.add(SchematicParser.stateTag(s));r.put("BlockStatePalette",palette);
        int bits=Math.max(2,32-Integer.numberOfLeadingZeros(states.size()-1));long[] data=new long[(cells.length*bits+63)/64];
        // Independent per-bit encoder exercises entries spanning two 64-bit words.
        for(int i=0;i<cells.length;i++)for(int bit=0;bit<bits;bit++)if((cells[i]&(1<<bit))!=0){int offset=i*bits+bit;data[offset/64]|=1L<<(offset%64);}
        r.putLongArray("BlockStates",data);return r;
    }
    static CompoundTag fixture(){
        var root=new CompoundTag();root.putInt("Version",6);var meta=new CompoundTag();meta.putString("Name","Negative multiregion fixture");root.put("Metadata",meta);var regions=new CompoundTag();
        int[] cells=new int[30];for(int i=0;i<cells.length;i++)cells[i]=i%5;
        regions.put("Negative",region(new BlockPos(-4,3,-2),new BlockPos(-5,-2,3),List.of("minecraft:air","minecraft:stone","minecraft:oak_stairs[facing=north,half=top,shape=straight,waterlogged=false]","minecraft:oak_log[axis=x]","minecraft:red_wool"),cells));
        regions.put("Second",region(new BlockPos(2,-2,5),new BlockPos(1,1,1),List.of("minecraft:air","minecraft:glass"),new int[]{1}));root.put("Regions",regions);return root;
    }
    static void rejects(Runnable action,String name){boolean rejected=false;try{action.run();}catch(RuntimeException e){rejected=true;}check(rejected,name);}
    public static void main(String[]args)throws Exception{
        SharedConstants.tryDetectVersion();Bootstrap.bootStrap();var tag=fixture();var data=SchematicParser.parse(tag,"fallback");
        check(data.regions.size()==2&&data.volume==31,"Real NBT schema parses multiple named regions");
        check(data.min.equals(new BlockPos(-8,-2,-2))&&data.max.equals(new BlockPos(2,3,5)),"Negative signed dimensions preserve absolute region bounds");
        var first=data.regions.getFirst();check(first.min().equals(new BlockPos(-8,2,-2)),"Negative size anchors at position plus signed size plus one");
        for(int i=0;i<30;i++)check(first.cells()[i]==i%5,"Packed palette entry "+i+" decoded across word boundaries");
        check(first.pos(5).equals(new BlockPos(-8,2,-1))&&first.pos(15).equals(new BlockPos(-8,3,-2)),"Storage order is X then Z then Y");
        check(data.state(new BlockPos(2,-2,5)).is(Blocks.GLASS),"Second region keeps its independent offset");
        check(first.palette()[2].getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.NORTH&&first.palette()[2].getValue(BlockStateProperties.HALF)==Half.TOP,"Stair facing and half properties survive parsing");
        for(int turns=0;turns<4;turns++)for(boolean x:new boolean[]{false,true})for(boolean z:new boolean[]{false,true}){
            var t=new SchematicData.Transform(new BlockPos(-120,64,243),turns,x,z);var p=new BlockPos(-7,-2,11);check(t.inverse(t.apply(p)).equals(p),"Coordinate transform inverse "+turns+"/"+x+"/"+z);
        }
        var north=Blocks.OAK_STAIRS.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.NORTH);
        check(new SchematicData.Transform(BlockPos.ZERO,1,false,false).apply(north).getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.EAST,"Quarter-turn rotates actual stair state to east");
        check(new SchematicData.Transform(BlockPos.ZERO,0,false,true).apply(north).getValue(BlockStateProperties.HORIZONTAL_FACING)==Direction.SOUTH,"Z mirror reverses north/south facing");
        check(new SchematicData.Transform(BlockPos.ZERO,1,false,false).apply(Blocks.OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS,Direction.Axis.X)).getValue(BlockStateProperties.AXIS)==Direction.Axis.Z,"Log axis rotates with geometry");
        var door=Blocks.OAK_DOOR.defaultBlockState();check(new SchematicData.Transform(BlockPos.ZERO,0,true,false).apply(door).getValue(BlockStateProperties.DOOR_HINGE)!=door.getValue(BlockStateProperties.DOOR_HINGE),"Mirror flips door hinge");
        var sponge=new CompoundTag();sponge.putInt("Version",3);sponge.putShort("Width",(short)2);sponge.putShort("Height",(short)1);sponge.putShort("Length",(short)1);sponge.putIntArray("Offset",new int[]{-3,2,-5});var blocks=new CompoundTag();var palette=new CompoundTag();palette.putInt("minecraft:stone",0);palette.putInt("minecraft:oak_log[axis=z]",130);blocks.put("Palette",palette);blocks.putByteArray("Data",new byte[]{0,(byte)0x82,1});sponge.put("Blocks",blocks);var wrapper=new CompoundTag();wrapper.put("Schematic",sponge);var sd=SchematicParser.parse(wrapper,"Sponge");
        check(sd.state(new BlockPos(-2,2,-5)).is(Blocks.OAK_LOG),"Sponge v3 nested Blocks and multibyte VarInts parse");
        var v2=sponge.copy();v2.putInt("Version",2);v2.remove("Blocks");v2.put("Palette",palette);v2.putByteArray("BlockData",new byte[]{0,(byte)0x82,1});check(SchematicParser.parse(v2,"v2").volume==2,"Sponge v2 root palette layout parses");
        var legacy=new CompoundTag();legacy.putShort("Width",(short)2);legacy.putShort("Height",(short)1);legacy.putShort("Length",(short)1);legacy.putByteArray("Blocks",new byte[]{1,17});legacy.putByteArray("Data",new byte[]{1,4});var old=SchematicParser.parse(legacy,"old");check(old.state(BlockPos.ZERO).is(Blocks.GRANITE),"Legacy stone metadata maps to granite");check(old.state(new BlockPos(1,0,0)).getValue(BlockStateProperties.AXIS)==Direction.Axis.X,"Legacy log metadata retains axis");
        rejects(()->SchematicParser.unpack(new long[0],3,30,5),"Truncated long array rejected");
        rejects(()->SchematicParser.unpack(new long[]{7},3,1,5),"Out-of-range packed index rejected");
        rejects(()->SchematicParser.varints(new byte[]{(byte)0x80},1,3),"Truncated VarInt rejected");
        rejects(()->SchematicParser.varints(new byte[]{0,0},1,3),"Trailing Sponge block bytes rejected");
        var malformed=fixture();malformed.getCompoundOrEmpty("Regions").getCompoundOrEmpty("Negative").put("Size",vector(0,2,3));rejects(()->SchematicParser.parse(malformed,"bad"),"Zero region dimension rejected");
        var unknown=fixture();unknown.getCompoundOrEmpty("Regions").getCompoundOrEmpty("Second").getListOrEmpty("BlockStatePalette").set(1,SchematicParser.stateTag("custom:missing_block"));var missing=SchematicParser.parse(unknown,"unknown");check(!missing.warnings.isEmpty()&&missing.state(new BlockPos(2,-2,5)).is(Blocks.BARRIER),"Unknown mod blocks are visible warnings, not silently air");
        var upper=Blocks.OAK_DOOR.defaultBlockState().setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,DoubleBlockHalf.UPPER);check(SchematicMaterials.cost(upper).count()==0,"Door upper half does not double-count materials");
        var slab=Blocks.STONE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE,SlabType.DOUBLE);check(SchematicMaterials.cost(slab).count()==2,"Double slab needs two items");
        check(SchematicMaterials.cost(Blocks.CARROTS.defaultBlockState()).item()==Items.CARROT,"Crop materials resolve planting items");
        check(SchematicBuilder.acceptable(slab,Blocks.STONE_SLAB.defaultBlockState(),Blocks.AIR.defaultBlockState()),"Double slab can be placed in two ordinary steps");
        check(!SchematicBuilder.acceptable(north,north.setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.WEST),Blocks.AIR.defaultBlockState()),"Wrong facing is refused by placement prediction");
        Path compressed=Files.createTempFile("pulse-fixture-",".litematic");try{NbtIo.writeCompressed(tag,compressed);check(SchematicParser.read(compressed).regions.size()==2,"Gzip NBT file round-trip through actual file reader");}finally{Files.delete(compressed);}
        var session=new SchematicSession(Path.of("fixture.litematic"),data,new SchematicData.Transform(BlockPos.ZERO,0,false,false));while(!session.requirementsReady)session.countRequirements(1000);check(session.total==25,"Incremental checklist counts nonair cells across regions");
        var overlap=fixture();var regions=overlap.getCompoundOrEmpty("Regions");var later=regions.getCompoundOrEmpty("Second").copy();later.put("Position",vector(-7,2,-2));regions.put("Z_Override",later);var overlapData=SchematicParser.parse(overlap,"overlap");check(overlapData.state(new BlockPos(-7,2,-2)).is(Blocks.GLASS),"Overlapping region replaces earlier stone with later glass");
        var overlapSession=new SchematicSession(Path.of("overlap.litematic"),overlapData,new SchematicData.Transform(BlockPos.ZERO,0,false,false));while(!overlapSession.requirementsReady)overlapSession.countRequirements(1000);check(overlapSession.total==25&&overlapSession.required.get(Items.GLASS)==2&&overlapSession.required.get(Items.STONE)==5,"Overlapping region materials exclude the replaced stone");
        rejects(()->new SchematicData.Transform(new BlockPos(Integer.MAX_VALUE,64,0),0,false,false),"Out-of-world placement coordinates are rejected");
        var invalidPosition=fixture();invalidPosition.getCompoundOrEmpty("Regions").getCompoundOrEmpty("Negative").put("Position",vector(Integer.MAX_VALUE,64,0));rejects(()->SchematicParser.parse(invalidPosition,"bad position"),"Overflowing file coordinates are rejected");
        var stacks=new ArrayList<net.minecraft.world.item.ItemStack>(Collections.nCopies(36,net.minecraft.world.item.ItemStack.EMPTY));
        var protectedStack=org.mockito.Mockito.mock(net.minecraft.world.item.ItemStack.class);org.mockito.Mockito.when(protectedStack.getMaxStackSize()).thenReturn(1);
        for(int i=0;i<36;i++)stacks.set(i,protectedStack);
        check(SchematicStock.destination(stacks::get,3,Set.of(Items.STONE),true,new HashMap<>(),true)==3,"Held-slot mode uses the selected slot even with a full equipment hotbar");
        check(SchematicStock.destination(stacks::get,3,Set.of(Items.STONE),true,new HashMap<>(),false)==-1,"Optional legacy slot protection remains available");
        check(SchematicStock.menuSlot(0)==36&&SchematicStock.menuSlot(8)==44&&SchematicStock.menuSlot(9)==9&&SchematicStock.menuSlot(35)==35,"Inventory SWAP maps hotbar and main-inventory slots correctly");
        var fence=Blocks.OAK_FENCE.defaultBlockState();
        check(SchematicPlacement.matches(fence.setValue(BlockStateProperties.NORTH,true),fence),"Neighbor-dependent fence connections do not prevent initial placement");
        check(SchematicPlacement.matches(north.setValue(BlockStateProperties.STAIRS_SHAPE,StairsShape.INNER_LEFT),north),"Neighbor-dependent stair corners do not prevent initial placement");
        check(!SchematicPlacement.matches(north,north.setValue(BlockStateProperties.HALF,Half.TOP)),"Top and bottom stair orientation remain distinct");
        check(!SchematicPlacement.matches(door,door.setValue(BlockStateProperties.DOOR_HINGE,DoorHingeSide.RIGHT)),"Door hinge remains a required placement property");
        var trap=Blocks.OAK_TRAPDOOR.defaultBlockState();var openTrap=trap.setValue(BlockStateProperties.OPEN,true);
        check(SchematicPlacement.placementMatches(openTrap,trap)&&SchematicPlacement.needsAdjustment(openTrap,trap)&&!SchematicPlacement.matches(openTrap,trap),"Open trapdoors can be placed closed, then must be adjusted before completion");
        check(!SchematicPlacement.placementMatches(openTrap,trap.setValue(BlockStateProperties.HORIZONTAL_FACING,trap.getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite())),"Configurable open state never excuses the wrong trapdoor facing");
        check(SchematicPlacement.needsAdjustment(Blocks.REPEATER.defaultBlockState().setValue(BlockStateProperties.DELAY,3),Blocks.REPEATER.defaultBlockState()),"Repeater delay is an interaction step rather than an impossible initial placement");
        var wet=Blocks.OAK_SLAB.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,true);
        check(!SchematicPlacement.matches(wet,SchematicPlacement.dry(wet)),"A dry waterlogged target is not marked complete");
        check(SchematicMaterials.costs(wet).size()==2&&SchematicMaterials.costs(wet).get(1).item()==Items.WATER_BUCKET,"Waterlogged materials include the block and a water bucket");
        check(SchematicMaterials.cost(Blocks.WATER.defaultBlockState()).count()==1&&SchematicMaterials.cost(Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL,4)).count()==0,"Only source water requires buckets; flowing cells are not individually bucket-filled");
        Map<BlockPos,net.minecraft.world.level.block.state.BlockState> planned=new HashMap<>(),world=new HashMap<>();
        planned.put(BlockPos.ZERO,Blocks.WATER.defaultBlockState());
        for(Direction direction:Direction.values())if(direction!=Direction.UP)world.put(BlockPos.ZERO.relative(direction),Blocks.STONE.defaultBlockState());
        java.util.function.Function<BlockPos,net.minecraft.world.level.block.state.BlockState> want=p->planned.getOrDefault(p,Blocks.AIR.defaultBlockState());
        java.util.function.Function<BlockPos,net.minecraft.world.level.block.state.BlockState> real=p->world.getOrDefault(p,Blocks.AIR.defaultBlockState());
        java.util.function.BiPredicate<BlockPos,Direction> sealed=(p,d)->real.apply(p).is(Blocks.STONE);
        check(SchematicWater.containment(BlockPos.ZERO,want,real,p->true,sealed).safe(),"Open-topped basin with four sides and floor is safe to fill");
        for(Direction direction:Direction.values())if(direction!=Direction.UP){BlockPos leak=BlockPos.ZERO.relative(direction);world.remove(leak);check(!SchematicWater.containment(BlockPos.ZERO,want,real,p->true,sealed).safe(),"Water waits for missing containment: "+direction);world.put(leak,Blocks.STONE.defaultBlockState());}
        check(!SchematicWater.containment(BlockPos.ZERO,want,real,p->!p.equals(BlockPos.ZERO.north()),sealed).safe(),"Unloaded containment is never assumed safe");
        planned.put(BlockPos.ZERO,wet);
        check(!SchematicWater.containment(BlockPos.ZERO,want,real,p->true,sealed).safe(),"Waterlogging waits for its physical block");world.put(BlockPos.ZERO,SchematicPlacement.dry(wet));
        check(SchematicWater.containment(BlockPos.ZERO,want,real,p->true,sealed).safe(),"Dry target block in a contained basin can be waterlogged");
        System.out.println("ALL "+checks+" SCHEMATIC CHECKS PASSED");
    }
}
