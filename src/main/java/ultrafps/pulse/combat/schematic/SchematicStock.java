package ultrafps.pulse.combat.schematic;
import java.util.*;
import java.util.function.IntFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** Slot selection only. Actual transfers use the vanilla inventory SWAP action. */
public final class SchematicStock {
    private SchematicStock(){}
    public static int menuSlot(int inventorySlot){return inventorySlot<9?inventorySlot+36:inventorySlot;}
    public static int destination(IntFunction<ItemStack> stacks,int selected,Set<Item> needed,boolean replace,Map<Integer,ItemStack> staged,boolean held){
        // SWAP preserves the complete displaced stack in the source slot, even with a full inventory.
        return held?selected:destination(stacks,selected,needed,replace,staged);
    }
    public static int source(IntFunction<ItemStack> stacks,Item item){
        int best=-1,count=0;for(int i=9;i<36;i++){ItemStack stack=stacks.apply(i);if(stack.is(item)&&stack.getCount()>count){best=i;count=stack.getCount();}}return best;
    }
    public static boolean protectedItem(ItemStack stack){
        return stack.getMaxStackSize()==1||stack.has(DataComponents.CUSTOM_NAME)||stack.has(DataComponents.EQUIPPABLE)
            ||!stack.getOrDefault(DataComponents.ENCHANTMENTS,ItemEnchantments.EMPTY).isEmpty()
            ||stack.is(Items.ENDER_PEARL)||stack.is(Items.WIND_CHARGE)||stack.is(Items.FIREWORK_ROCKET)
            ||stack.is(Items.GOLDEN_APPLE)||stack.is(Items.ENCHANTED_GOLDEN_APPLE)||stack.is(Items.END_CRYSTAL);
    }
    public static int destination(IntFunction<ItemStack> stacks,int selected,Set<Item> needed,boolean replace,Map<Integer,ItemStack> staged){
        for(int i=0;i<9;i++)if(i!=selected&&stacks.apply(i).isEmpty())return i;
        if(stacks.apply(selected).isEmpty())return selected;
        int best=-1,score=Integer.MAX_VALUE;
        for(int i=0;i<9;i++){
            ItemStack stack=stacks.apply(i),owned=staged.get(i);
            // Reuse a slot previously stocked by this builder, even for >9 materials.
            boolean ours=owned!=null&&ItemStack.isSameItemSameComponents(owned,stack);
            int rank=ours?4:Integer.MAX_VALUE;
            if(replace&&i!=selected&&!protectedItem(stack)&&!needed.contains(stack.getItem()))
                rank=stack.has(DataComponents.FOOD)?1:stack.getItem() instanceof BlockItem?3:2;
            if(rank<score){best=i;score=rank;}
        }
        return best;
    }
}
