/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.Hud
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.core.Holder
 *  net.minecraft.resources.Identifier
 *  net.minecraft.tags.ItemTags
 *  net.minecraft.world.effect.MobEffect
 *  net.minecraft.world.effect.MobEffectInstance
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.item.BowItem
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 */
package ultrafps.pulse.mods;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import ultrafps.pulse.HudModule;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.TextHud;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;

public final class PlayerHuds {
    static final EquipmentSlot[] ARMOR = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    static final Item[] SAMPLE_ARMOR = new Item[]{Items.GOLDEN_HELMET, Items.IRON_CHESTPLATE, Items.IRON_BOOTS, Items.LEATHER_BOOTS};

    private PlayerHuds() {
    }

    public static void register() {
        Pulse.add(new ArmorStatus());
        Pulse.add(new ArmorHotbar());
        Pulse.add(new ToolDurability());
        Pulse.add(new PotionEffects());
        Pulse.add(new PotionTimers());
        Pulse.add(new Health());
        Pulse.add(new Hunger());
        Pulse.add(new Saturation());
        Pulse.add(new AttackCooldown());
        Pulse.add(new BowCharge());
        Pulse.add(new Counter("totems", "Totem Counter", "Totems of undying in your inventory and offhand.", Items.TOTEM_OF_UNDYING, itemStack -> itemStack.getItem() == Items.TOTEM_OF_UNDYING, 0.72f, 0.78f, Module.Cat.HUD, Module.Cat.PVP, Module.Cat.SURVIVAL));
        Pulse.add(new Counter("potions", "Potion Counter", "Potions (normal, splash and lingering) in your inventory.", Items.SPLASH_POTION, itemStack -> itemStack.getItem() == Items.POTION || itemStack.getItem() == Items.SPLASH_POTION || itemStack.getItem() == Items.LINGERING_POTION, 0.72f, 0.84f, Module.Cat.PVP));
        Pulse.add(new ItemCounter());
        Pulse.add(new ItemTracker());
        Pulse.add(new InventoryHud());
        Pulse.add(new EquipmentHud());
    }

    public static boolean hideVanillaEffects() {
        return PotionEffects.hidingVanilla();
    }

    static ItemStack slot(Minecraft minecraft, EquipmentSlot equipmentSlot, boolean bl, int n) {
        ItemStack itemStack;
        ItemStack itemStack2 = itemStack = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getItemBySlot(equipmentSlot);
        if (itemStack.isEmpty() && bl) {
            return new ItemStack((ItemLike)SAMPLE_ARMOR[n]);
        }
        return itemStack;
    }

    static String durability(ItemStack itemStack, int n) {
        if (!itemStack.isDamageableItem()) {
            return itemStack.getCount() > 1 ? Integer.toString(itemStack.getCount()) : "";
        }
        int n2 = itemStack.getMaxDamage() - itemStack.getDamageValue();
        return n == 1 ? n2 * 100 / Math.max(1, itemStack.getMaxDamage()) + "%" : Integer.toString(n2);
    }

    static int durColor(ItemStack itemStack) {
        if (!itemStack.isDamageableItem()) {
            return -1;
        }
        float f = 1.0f - (float)itemStack.getDamageValue() / (float)Math.max(1, itemStack.getMaxDamage());
        return f > 0.5f ? -7536786 : (f > 0.2f ? -11654 : -42422);
    }

    static int count(Minecraft minecraft, Predicate<ItemStack> predicate) {
        if (minecraft.player == null) {
            return 0;
        }
        Inventory inventory = minecraft.player.getInventory();
        int n = 0;
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack itemStack = inventory.getItem(i);
            if (itemStack.isEmpty() || !predicate.test(itemStack)) continue;
            n += itemStack.getCount();
        }
        return n;
    }

    static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            case 6 -> "VI";
            case 7 -> "VII";
            case 8 -> "VIII";
            case 9 -> "IX";
            case 10 -> "X";
            default -> Integer.toString(n);
        };
    }

    static final class ArmorStatus
    extends HudModule {
        final Setting.Choice layout;
        final Setting.Choice value;
        final Setting.Bool hand;
        final Setting.Bool bg;
        private final List<ItemStack> items = new ArrayList<ItemStack>();

        ArmorStatus() {
            super("armorstatus", "Armor Status", "Your armour pieces (and held item) with how much durability is left.", Items.IRON_CHESTPLATE, false, 1.0f, 0.62f, Module.Cat.HUD, Module.Cat.PVP);
            this.layout = this.choice("layout", "Layout", "Stack the items up/down or left/right.", 0, "Vertical", "Horizontal");
            this.value = this.choice("value", "Show", "Durability as a number or a percentage.", 0, "Number", "Percent");
            this.hand = this.bool("hand", "Held item", "Also show the item in your hand.", true);
            this.bg = this.bool("background", "Background", "Dark box behind it.", false);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.items.clear();
            if (this.hand.v) {
                ItemStack itemStack;
                ItemStack itemStack2 = itemStack = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
                if (!itemStack.isEmpty() || bl) {
                    this.items.add(itemStack.isEmpty() ? new ItemStack((ItemLike)Items.DIAMOND_SWORD) : itemStack);
                }
            }
            for (int i = 0; i < 4; ++i) {
                ItemStack itemStack = PlayerHuds.slot(minecraft, ARMOR[i], bl, i);
                if (itemStack.isEmpty()) continue;
                this.items.add(itemStack);
            }
            if (this.layout.v == 0) {
                float f = 0.0f;
                for (ItemStack itemStack : this.items) {
                    f = Math.max(f, (float)draw.width(PlayerHuds.durability(itemStack, this.value.v)));
                }
                this.w = 18.0f + f + 4.0f;
                this.h = Math.max(16, this.items.size() * 18);
            } else {
                this.w = Math.max(16, this.items.size() * 34);
                this.h = 26.0f;
            }
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            if (this.bg.v) {
                draw.fill(-2.0f, -2.0f, this.w + 2.0f, this.h + 2.0f, 0x5F000000);
            }
            for (int i = 0; i < this.items.size(); ++i) {
                ItemStack itemStack = this.items.get(i);
                String string = PlayerHuds.durability(itemStack, this.value.v);
                if (this.layout.v == 0) {
                    draw.item(itemStack, 0.0f, i * 18);
                    draw.text(string, 20.0f, (float)(i * 18 + 4), PlayerHuds.durColor(itemStack), true);
                    continue;
                }
                draw.item(itemStack, i * 34 + 9, 0.0f);
                draw.textCentered(string, i * 34 + 17, 18.0f, PlayerHuds.durColor(itemStack), true);
            }
        }
    }

    static final class ArmorHotbar
    extends HudModule {
        final Setting.Choice value = this.choice("value", "Show", "Durability as a number or a percentage.", 1, "Number", "Percent");
        final Setting.Choice side;
        final Setting.Bool attach = this.bool("attach", "Stick to hotbar", "Always sit right next to the hotbar (turn off to drag it anywhere).", true);

        ArmorHotbar() {
            super("armorhotbar", "Armor Durability Display", "Your four armour pieces beside the hotbar, each with its durability.", Items.IRON_BOOTS, false, 0.75f, 1.0f, Module.Cat.HUD, Module.Cat.SURVIVAL);
            this.side = this.choice("side", "Side", "Which side of the hotbar.", 0, "Right", "Left");
        }

        @Override
        public boolean draggable() {
            return !this.attach.v;
        }

        @Override
        public float screenX(float f) {
            if (!this.attach.v) {
                return super.screenX(f);
            }
            float f2 = this.scale.f();
            return this.side.v == 0 ? f / 2.0f + 91.0f + 6.0f : f / 2.0f - 91.0f - 32.0f - this.w * f2;
        }

        @Override
        public float screenY(float f) {
            if (!this.attach.v) {
                return super.screenY(f);
            }
            return f - 22.0f * this.scale.f() - 1.0f;
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = 88.0f;
            this.h = 22.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            for (int i = 0; i < 4; ++i) {
                ItemStack itemStack = PlayerHuds.slot(minecraft, ARMOR[i], bl, i);
                float f = i * 22;
                draw.fill(f, 0.0f, f + 20.0f, 22.0f, 0x60000000);
                if (itemStack.isEmpty()) continue;
                draw.item(itemStack, f + 2.0f, 0.0f);
                if (itemStack.isDamageableItem()) {
                    float f2 = 1.0f - (float)itemStack.getDamageValue() / (float)Math.max(1, itemStack.getMaxDamage());
                    draw.fill(f + 2.0f, 18.0f, f + 18.0f, 20.0f, -15066598);
                    draw.fill(f + 2.0f, 18.0f, f + 2.0f + 16.0f * f2, 20.0f, PlayerHuds.durColor(itemStack));
                }
                String string = PlayerHuds.durability(itemStack, this.value.v);
                draw.textCentered(string, f + 10.0f, -9.0f, PlayerHuds.durColor(itemStack), true);
            }
        }
    }

    static final class ToolDurability
    extends TextHud {
        ToolDurability() {
            super("tooldurability", "Tool Durability", "Durability of the item in your hand.", Items.DIAMOND_PICKAXE, false, 0.5f, 0.86f, Module.Cat.HUD, Module.Cat.SURVIVAL);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            ItemStack itemStack;
            ItemStack itemStack2 = itemStack = minecraft.player == null ? ItemStack.EMPTY : minecraft.player.getMainHandItem();
            if (!itemStack.isDamageableItem()) {
                return bl ? "1450 / 1561" : null;
            }
            return itemStack.getMaxDamage() - itemStack.getDamageValue() + " / " + itemStack.getMaxDamage();
        }

        @Override
        protected int color(Minecraft minecraft) {
            return minecraft.player == null ? this.textColor.get() : PlayerHuds.durColor(minecraft.player.getMainHandItem());
        }
    }

    static class PotionEffects
    extends HudModule {
        final Setting.Bool names;
        final Setting.Bool hideVanilla;
        final Setting.Bool bg;
        protected final boolean compact;
        protected final List<MobEffectInstance> list = new ArrayList<MobEffectInstance>();

        PotionEffects() {
            this("potions_hud", "Potion Effects", "Your active effects with icon, level and time left.", Items.POTION, false);
        }

        PotionEffects(String string, String string2, String string3, Item item, boolean bl) {
            super(string, string2, string3, item, false, 1.0f, 0.08f, Module.Cat.HUD, Module.Cat.PVP);
            this.compact = bl;
            this.names = this.bool("names", "Effect names", "Show the effect name next to the icon.", !bl);
            this.hideVanilla = this.bool("hideVanilla", "Hide vanilla icons", "Hide the game's own effect icons in the top-right.", true);
            this.bg = this.bool("background", "Background", "Dark box behind it.", false);
        }

        public static boolean hidingVanilla() {
            for (HudModule hudModule : Pulse.HUDS) {
                PotionEffects potionEffects;
                if (!(hudModule instanceof PotionEffects) || !(potionEffects = (PotionEffects)hudModule).active() || !potionEffects.hideVanilla.v) continue;
                return true;
            }
            return false;
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.list.clear();
            if (minecraft.player != null) {
                Collection<MobEffectInstance> collection = minecraft.player.getActiveEffects();
                for (MobEffectInstance object : collection) {
                    if (!object.showIcon()) continue;
                    this.list.add((MobEffectInstance)object);
                }
            }
            float f = 0.0f;
            int n = Math.max(this.list.size(), bl && this.list.isEmpty() ? 2 : 0);
            for (MobEffectInstance mobEffectInstance : this.list) {
                f = Math.max(f, (float)draw.width(this.label(mobEffectInstance)));
            }
            if (this.list.isEmpty()) {
                f = draw.width("Speed II  1:30");
            }
            this.w = 20.0f + f;
            this.h = Math.max(18, n * 20);
        }

        protected String label(MobEffectInstance mobEffectInstance) {
            String string;
            String string2 = string = mobEffectInstance.isInfiniteDuration() ? "**:**" : String.format(Locale.ROOT, "%d:%02d", mobEffectInstance.getDuration() / 1200, mobEffectInstance.getDuration() / 20 % 60);
            if (!this.names.v) {
                return string;
            }
            String string3 = mobEffectInstance.getAmplifier() > 0 ? " " + PlayerHuds.roman(mobEffectInstance.getAmplifier() + 1) : "";
            return ((MobEffect)mobEffectInstance.getEffect().value()).getDisplayName().getString() + string3 + "  " + string;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            if (this.bg.v) {
                draw.fill(-2.0f, -2.0f, this.w + 2.0f, this.h + 2.0f, 0x5F000000);
            }
            if (this.list.isEmpty() && bl) {
                draw.sprite(Identifier.withDefaultNamespace((String)"mob_effect/speed"), 0.0f, 0.0f, 18, 18);
                draw.text("Speed II  1:30", 20.0f, 5.0f, -1, true);
                draw.sprite(Identifier.withDefaultNamespace((String)"mob_effect/strength"), 0.0f, 20.0f, 18, 18);
                draw.text("Strength  0:45", 20.0f, 25.0f, -1, true);
                return;
            }
            for (int i = 0; i < this.list.size(); ++i) {
                MobEffectInstance mobEffectInstance = this.list.get(i);
                draw.sprite(Hud.getMobEffectSprite((Holder)mobEffectInstance.getEffect()), 0.0f, i * 20, 18, 18);
                int n = mobEffectInstance.endsWithin(200) && System.currentTimeMillis() / 250L % 2L == 0L ? -42422 : -1;
                draw.text(this.label(mobEffectInstance), 20.0f, (float)(i * 20 + 5), n, true);
            }
        }
    }

    static final class PotionTimers
    extends PotionEffects {
        PotionTimers() {
            super("potion_timers", "Potion Timers", "Compact list: just the effect icons and how long is left.", Items.BREWING_STAND, true);
        }
    }

    static final class Health
    extends HudModule {
        private String text = "";

        Health() {
            super("health", "Health Display", "Your exact health as a number (plus absorption).", Items.GOLDEN_APPLE, false, 0.35f, 0.8f, Module.Cat.HUD, Module.Cat.PVP);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            LocalPlayer localPlayer = minecraft.player;
            float f = localPlayer == null ? 20.0f : localPlayer.getHealth();
            float f2 = localPlayer == null ? 20.0f : localPlayer.getMaxHealth();
            float f3 = localPlayer == null ? 0.0f : localPlayer.getAbsorptionAmount();
            this.text = String.format(Locale.ROOT, "%.1f / %.0f", Float.valueOf(f), Float.valueOf(f2)) + (f3 > 0.0f ? String.format(Locale.ROOT, " +%.0f", Float.valueOf(f3)) : "");
            this.w = 12 + draw.width(this.text);
            this.h = 10.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            draw.sprite(Identifier.withDefaultNamespace((String)"hud/heart/full"), 0.0f, 0.0f, 9, 9);
            draw.text(this.text, 12.0f, 1.0f, -38037, true);
        }
    }

    static final class Hunger
    extends HudModule {
        private String text = "";

        Hunger() {
            super("hunger", "Hunger Display", "Your food level as a number.", Items.COOKED_BEEF, false, 0.65f, 0.8f, Module.Cat.HUD, Module.Cat.SURVIVAL);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            int n = minecraft.player == null ? 20 : minecraft.player.getFoodData().getFoodLevel();
            this.text = n + " / 20";
            this.w = 12 + draw.width(this.text);
            this.h = 10.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            draw.sprite(Identifier.withDefaultNamespace((String)"hud/food_full"), 0.0f, 0.0f, 9, 9);
            draw.text(this.text, 12.0f, 1.0f, -1526166, true);
        }
    }

    static final class Saturation
    extends HudModule {
        private String text = "";

        Saturation() {
            super("saturation", "Saturation Display", "Hidden saturation: how long until you start getting hungry.", Items.BREAD, false, 0.65f, 0.75f, Module.Cat.HUD, Module.Cat.SURVIVAL);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            float f = minecraft.player == null ? 5.0f : minecraft.player.getFoodData().getSaturationLevel();
            this.text = String.format(Locale.ROOT, "Saturation %.1f", Float.valueOf(f));
            this.w = 12 + draw.width(this.text);
            this.h = 10.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            draw.sprite(Identifier.withDefaultNamespace((String)"hud/food_full"), 0.0f, 0.0f, 9, 9);
            draw.fill(0.0f, 9.0f, 9.0f, 10.0f, -10166);
            draw.text(this.text, 12.0f, 1.0f, -10166, true);
        }
    }

    static final class AttackCooldown
    extends HudModule {
        final Setting.Bool onlyCharging = this.bool("onlyCharging", "Hide when ready", "Only show while recharging.", true);
        final Setting.Color bar = this.color("bar", "Bar colour", "Colour of the charge bar.", -1890790);

        AttackCooldown() {
            super("cooldown", "Attack Cooldown", "A bar showing when your next hit is fully charged.", Items.IRON_SWORD, false, 0.5f, 0.56f, Module.Cat.HUD, Module.Cat.PVP);
        }

        @Override
        public boolean shouldShow(Minecraft minecraft, boolean bl) {
            return minecraft.player != null && (!this.onlyCharging.v || minecraft.player.getAttackStrengthScale(0.0f) < 1.0f);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = 40.0f;
            this.h = 4.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            float f = minecraft.player == null ? 0.6f : minecraft.player.getAttackStrengthScale(0.0f);
            draw.fill(0.0f, 0.0f, this.w, this.h, -1879048192);
            draw.fill(0.0f, 0.0f, this.w * f, this.h, f >= 1.0f ? -7536786 : this.bar.get());
        }
    }

    static final class BowCharge
    extends HudModule {
        BowCharge() {
            super("bowcharge", "Bow Charge Indicator", "Shows how charged your bow is while drawing it.", Items.BOW, false, 0.5f, 0.6f, Module.Cat.HUD, Module.Cat.PVP);
        }

        private float charge() {
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer == null || !localPlayer.isUsingItem() || localPlayer.getUseItem().getItem() != Items.BOW) {
                return -1.0f;
            }
            return BowItem.getPowerForTime((int)localPlayer.getTicksUsingItem());
        }

        @Override
        public boolean shouldShow(Minecraft minecraft, boolean bl) {
            return this.charge() >= 0.0f;
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = 50.0f;
            this.h = 12.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            float f = bl ? 0.7f : Math.max(0.0f, this.charge());
            draw.fill(0.0f, 8.0f, this.w, 12.0f, -1879048192);
            draw.fill(0.0f, 8.0f, this.w * f, 12.0f, f >= 1.0f ? -7536786 : Colors.mix(-11654, -1890790, f));
            draw.textCentered(Math.round(f * 100.0f) + "%", this.w / 2.0f, 0.0f, f >= 1.0f ? -7536786 : -1, true);
        }
    }

    static final class Counter
    extends HudModule {
        private final Item item;
        private final Predicate<ItemStack> match;
        private int n;

        Counter(String string, String string2, String string3, Item item, Predicate<ItemStack> predicate, float f, float f2, Module.Cat ... catArray) {
            super(string, string2, string3, item, false, f, f2, catArray);
            this.item = item;
            this.match = predicate;
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.n = PlayerHuds.count(minecraft, this.match);
            this.w = 18 + draw.width(Integer.toString(this.n));
            this.h = 16.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            draw.item(new ItemStack((ItemLike)this.item), 0.0f, 0.0f);
            draw.text(Integer.toString(this.n), 18.0f, 4.0f, this.n == 0 ? -42422 : -1, true);
        }
    }

    static final class ItemCounter
    extends HudModule {
        private ItemStack held = ItemStack.EMPTY;
        private int n;

        ItemCounter() {
            super("itemcounter", "Item Counter", "How many of the item you're holding you have across your whole inventory.", Items.CHEST, false, 0.5f, 0.78f, Module.Cat.HUD, Module.Cat.SURVIVAL);
        }

        @Override
        public boolean shouldShow(Minecraft minecraft, boolean bl) {
            return minecraft.player != null && !minecraft.player.getMainHandItem().isEmpty();
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.held = minecraft.player == null || minecraft.player.getMainHandItem().isEmpty() ? new ItemStack((ItemLike)Items.ARROW) : minecraft.player.getMainHandItem();
            Item item = this.held.getItem();
            this.n = minecraft.player == null ? 64 : PlayerHuds.count(minecraft, itemStack -> itemStack.getItem() == item);
            this.w = 18 + draw.width("x" + this.n);
            this.h = 16.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            draw.item(this.held, 0.0f, 0.0f);
            draw.text("x" + this.n, 18.0f, 4.0f, -1, true);
        }
    }

    static final class ItemTracker
    extends HudModule {
        private final List<Tracked> all = new ArrayList<Tracked>();
        private final List<Setting.Bool> toggles = new ArrayList<Setting.Bool>();
        private final List<int[]> shown = new ArrayList<int[]>();
        final Setting.Bool hideZero;

        ItemTracker() {
            super("itemtracker", "Item Tracker", "Keeps count of the items you care about (gapples, pearls, arrows...).", Items.BUNDLE, false, 1.0f, 0.74f, Module.Cat.HUD, Module.Cat.SURVIVAL, Module.Cat.PVP);
            this.all.add(new Tracked("gapple", "Golden apples", Items.GOLDEN_APPLE, itemStack -> itemStack.getItem() == Items.GOLDEN_APPLE || itemStack.getItem() == Items.ENCHANTED_GOLDEN_APPLE));
            this.all.add(new Tracked("pearl", "Ender pearls", Items.ENDER_PEARL, itemStack -> itemStack.getItem() == Items.ENDER_PEARL));
            this.all.add(new Tracked("arrow", "Arrows", Items.ARROW, itemStack -> itemStack.is(ItemTags.ARROWS)));
            this.all.add(new Tracked("totem", "Totems", Items.TOTEM_OF_UNDYING, itemStack -> itemStack.getItem() == Items.TOTEM_OF_UNDYING));
            this.all.add(new Tracked("xp", "XP bottles", Items.EXPERIENCE_BOTTLE, itemStack -> itemStack.getItem() == Items.EXPERIENCE_BOTTLE));
            this.all.add(new Tracked("rocket", "Rockets", Items.FIREWORK_ROCKET, itemStack -> itemStack.getItem() == Items.FIREWORK_ROCKET));
            this.all.add(new Tracked("wind", "Wind charges", Items.WIND_CHARGE, itemStack -> itemStack.getItem() == Items.WIND_CHARGE));
            for (int i = 0; i < this.all.size(); ++i) {
                Tracked tracked = this.all.get(i);
                this.toggles.add(this.bool(tracked.id, tracked.name, "Track " + tracked.name.toLowerCase(Locale.ROOT) + ".", i < 3));
            }
            this.hideZero = this.bool("hideZero", "Hide when 0", "Don't show items you have none of.", true);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.shown.clear();
            for (int i = 0; i < this.all.size(); ++i) {
                int n;
                if (!this.toggles.get((int)i).v) continue;
                int n2 = n = bl && minecraft.player == null ? 16 : PlayerHuds.count(minecraft, this.all.get((int)i).match);
                if (n == 0 && this.hideZero.v && !bl) continue;
                this.shown.add(new int[]{i, n});
            }
            this.w = 44.0f;
            this.h = Math.max(16, this.shown.size() * 18);
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            for (int i = 0; i < this.shown.size(); ++i) {
                int[] nArray = this.shown.get(i);
                draw.item(new ItemStack((ItemLike)this.all.get((int)nArray[0]).item), 0.0f, i * 18);
                draw.text(Integer.toString(nArray[1]), 19.0f, (float)(i * 18 + 4), nArray[1] == 0 ? -42422 : -1, true);
            }
        }

        record Tracked(String id, String name, Item item, Predicate<ItemStack> match) {
        }
    }

    static final class InventoryHud
    extends HudModule {
        final Setting.Bool bg = this.bool("background", "Background", "Dark box behind the slots.", true);

        InventoryHud() {
            super("inventoryhud", "Inventory HUD", "Shows the 27 main inventory slots on screen.", Items.CHEST, false, 1.0f, 1.0f, Module.Cat.HUD, Module.Cat.SURVIVAL);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            this.w = 164.0f;
            this.h = 56.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            if (this.bg.v) {
                draw.fill(0.0f, 0.0f, this.w, this.h, 0x7F000000);
                draw.fill(0.0f, this.h - 1.0f, this.w, this.h, Colors.alpha(-1890790, 0.8f));
            }
            if (minecraft.player == null) {
                return;
            }
            Inventory inventory = minecraft.player.getInventory();
            for (int i = 0; i < 27; ++i) {
                ItemStack itemStack = inventory.getItem(9 + i);
                float f = 1 + i % 9 * 18;
                float f2 = 1 + i / 9 * 18;
                draw.fill(f, f2, f + 17.0f, f2 + 17.0f, 0x30FFFFFF);
                draw.item(itemStack, f + 0.5f, f2 + 0.5f, 1.0f, true);
            }
        }
    }

    static final class EquipmentHud
    extends HudModule {
        private final ItemStack[] items = new ItemStack[6];

        EquipmentHud() {
            super("equipment", "Equipment HUD", "Both hands and all armour in one compact strip.", Items.ARMOR_STAND, false, 0.0f, 0.62f, Module.Cat.HUD, Module.Cat.PVP);
        }

        @Override
        public void layout(Draw draw, Minecraft minecraft, boolean bl) {
            LocalPlayer localPlayer = minecraft.player;
            this.items[0] = localPlayer == null ? new ItemStack((ItemLike)Items.DIAMOND_SWORD) : localPlayer.getMainHandItem();
            this.items[1] = localPlayer == null ? new ItemStack((ItemLike)Items.SHIELD) : localPlayer.getOffhandItem();
            for (int i = 0; i < 4; ++i) {
                this.items[2 + i] = PlayerHuds.slot(minecraft, ARMOR[i], bl, i);
            }
            this.w = 108.0f;
            this.h = 16.0f;
        }

        @Override
        public void draw(Draw draw, Minecraft minecraft, boolean bl) {
            for (int i = 0; i < 6; ++i) {
                draw.fill(i * 18, 0.0f, i * 18 + 16, 16.0f, 0x40000000);
                draw.item(this.items[i], i * 18, 0.0f, 1.0f, true);
            }
        }
    }
}

