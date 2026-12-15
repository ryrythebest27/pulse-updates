/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.Font
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.world.inventory.tooltip.TooltipComponent
 *  net.minecraft.world.item.BlockItem
 *  net.minecraft.world.item.DyeColor
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.component.ItemContainerContents
 *  net.minecraft.world.level.block.ShulkerBoxBlock
 */
package ultrafps.pulse.mods;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.mods.SurvivalMods;

public final class ShulkerTooltip
implements TooltipComponent,
ClientTooltipComponent {
    private final List<ItemStack> items;
    private final int tint;

    private ShulkerTooltip(List<ItemStack> list, int n) {
        this.items = list;
        this.tint = n;
    }

    public static ShulkerTooltip of(ItemStack itemStack) {
        if (!SurvivalMods.shulkerPreview()) return null;
        if (!(itemStack.getItem() instanceof BlockItem blockItem)
                || !(blockItem.getBlock() instanceof ShulkerBoxBlock shulkerBoxBlock)) return null;
        ItemContainerContents contents = itemStack.get(DataComponents.CONTAINER);
        if (contents == null) return null;
        List<ItemStack> list = contents.itemCopies().toList();
        boolean bl = false;
        for (ItemStack itemStack2 : list) {
            if (itemStack2.isEmpty()) continue;
            bl = true;
        }
        if (!bl) {
            return null;
        }
        DyeColor dyeColor = shulkerBoxBlock.getColor();
        int n = dyeColor == null ? -7643492 : 0xFF000000 | dyeColor.getTextureDiffuseColor();
        return new ShulkerTooltip(list, SurvivalMods.shulkerTint() ? n : -7631989);
    }

    public int getHeight(Font font) {
        return 60;
    }

    public int getWidth(Font font) {
        return 166;
    }

    public void extractImage(Font font, int n, int n2, int n3, int n4, GuiGraphicsExtractor guiGraphicsExtractor) {
        int n5 = Colors.mix(this.tint, -16777216, 0.55f);
        guiGraphicsExtractor.fill(n, n2, n + 162 + 4, n2 + 54 + 4, n5);
        guiGraphicsExtractor.fill(n, n2 + 54 + 3, n + 162 + 4, n2 + 54 + 4, -1890790);
        for (int i = 0; i < 27; ++i) {
            ItemStack itemStack;
            int n6 = n + 2 + i % 9 * 18;
            int n7 = n2 + 2 + i / 9 * 18;
            guiGraphicsExtractor.fill(n6, n7, n6 + 17, n7 + 17, Colors.mix(this.tint, -16777216, 0.75f));
            if (i >= this.items.size() || (itemStack = this.items.get(i)).isEmpty()) continue;
            guiGraphicsExtractor.item(itemStack, n6, n7);
            guiGraphicsExtractor.itemDecorations(font, itemStack, n6, n7);
        }
    }
}

