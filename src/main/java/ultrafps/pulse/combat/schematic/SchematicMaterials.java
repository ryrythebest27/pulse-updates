package ultrafps.pulse.combat.schematic;
import java.util.*;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

public final class SchematicMaterials {
    private SchematicMaterials(){}
    public static String name(Item item){return new ItemStack(item).getHoverName().getString();}
    public record Cost(Item item,int count){}
    public record Row(Item item,int total,int remaining,int inventory,int shulkers){public int available(){return inventory+shulkers;}public int missing(){return Math.max(0,remaining-available());}}
    public static Cost cost(BlockState state){
        if(state.isAir())return new Cost(Items.AIR,0);
        if(state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)&&state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF)==DoubleBlockHalf.UPPER)return new Cost(Items.AIR,0);
        if(state.hasProperty(BlockStateProperties.BED_PART)&&state.getValue(BlockStateProperties.BED_PART)==BedPart.HEAD)return new Cost(Items.AIR,0);
        Item item=state.getBlock().asItem();int count=1;
        if(state.hasProperty(BlockStateProperties.SLAB_TYPE)&&state.getValue(BlockStateProperties.SLAB_TYPE)==SlabType.DOUBLE)count=2;
        for(var p:List.of(BlockStateProperties.CANDLES,BlockStateProperties.PICKLES,BlockStateProperties.LAYERS))if(state.hasProperty(p))count=state.getValue(p);
        if(state.is(Blocks.WHEAT))item=Items.WHEAT_SEEDS;else if(state.is(Blocks.CARROTS))item=Items.CARROT;else if(state.is(Blocks.POTATOES))item=Items.POTATO;
        else if(state.is(Blocks.BEETROOTS))item=Items.BEETROOT_SEEDS;else if(state.is(Blocks.COCOA))item=Items.COCOA_BEANS;
        else if(state.is(Blocks.MELON_STEM)||state.is(Blocks.ATTACHED_MELON_STEM))item=Items.MELON_SEEDS;
        else if(state.is(Blocks.PUMPKIN_STEM)||state.is(Blocks.ATTACHED_PUMPKIN_STEM))item=Items.PUMPKIN_SEEDS;
        else if(state.is(Blocks.REDSTONE_WIRE))item=Items.REDSTONE;else if(state.is(Blocks.TRIPWIRE))item=Items.STRING;
        else if(state.is(Blocks.WATER)){item=Items.WATER_BUCKET;if(!SchematicPlacement.source(state))count=0;}else if(state.is(Blocks.LAVA))item=Items.LAVA_BUCKET;
        return new Cost(item,count);
    }
    public static List<Cost> costs(BlockState state){
        Cost base=cost(state);
        return SchematicPlacement.waterlogged(state)?List.of(base,new Cost(Items.WATER_BUCKET,1)):List.of(base);
    }
    public static Map<Item,Integer> inventory(LocalPlayer player,boolean shulkers){
        Map<Item,Integer> result=new HashMap<>();if(player==null)return result;
        for(int i=0;i<player.getInventory().getContainerSize();i++){
            ItemStack stack=player.getInventory().getItem(i);if(stack.isEmpty())continue;
            if(!shulkers)result.merge(stack.getItem(),stack.getCount(),Integer::sum);
            else if(stack.getItem() instanceof BlockItem item&&item.getBlock() instanceof ShulkerBoxBlock)
                stack.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).nonEmptyItemCopyStream().forEach(s->result.merge(s.getItem(),s.getCount()*stack.getCount(),Integer::sum));
        }return result;
    }
}
