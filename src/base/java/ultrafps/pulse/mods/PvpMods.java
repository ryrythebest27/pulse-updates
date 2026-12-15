/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.NativeImage
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.math.Axis
 *  net.minecraft.ChatFormatting
 *  net.minecraft.client.KeyMapping
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.multiplayer.ServerData
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.client.renderer.texture.DynamicTexture
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.network.chat.Component
 *  net.minecraft.tags.ItemTags
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.phys.EntityHitResult
 *  net.minecraft.world.phys.HitResult
 *  net.minecraft.world.phys.HitResult$Type
 */
package ultrafps.pulse.mods;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import ultrafps.mixin.OverlayTextureAccessor;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.TextHud;
import ultrafps.pulse.Track;
import ultrafps.pulse.gfx.Colors;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.mods.SurvivalMods;

public final class PvpMods {
    static Crosshair crosshair;
    static DynamicCrosshair dynamicCrosshair;
    static CrosshairColor crosshairColor;
    static HitColor hitColor;
    static Hitboxes hitboxes;
    static BlockOutline outline;
    static LowFire lowFire;
    static LowShield lowShield;
    static OldAnimations oldAnimations;
    static SwordAnimation swordAnimation;
    static HitParticles hitParticles;
    static ParticleMultiplier particleMultiplier;
    static UhcOverlay uhc;
    static AutoGG autoGG;
    static Nametags nametags;

    private PvpMods() {
    }

    public static void register() {
        Pulse.add(new ToggleSprint());
        Pulse.add(new ToggleSneak());
        crosshair = Pulse.add(new Crosshair());
        dynamicCrosshair = Pulse.add(new DynamicCrosshair());
        crosshairColor = Pulse.add(new CrosshairColor());
        hitColor = Pulse.add(new HitColor());
        hitboxes = Pulse.add(new Hitboxes());
        outline = Pulse.add(new BlockOutline());
        lowFire = Pulse.add(new LowFire());
        lowShield = Pulse.add(new LowShield());
        oldAnimations = Pulse.add(new OldAnimations());
        swordAnimation = Pulse.add(new SwordAnimation());
        hitParticles = Pulse.add(new HitParticles());
        particleMultiplier = Pulse.add(new ParticleMultiplier());
        uhc = Pulse.add(new UhcOverlay());
        autoGG = Pulse.add(new AutoGG());
        Pulse.add(new AutoTip());
        nametags = Pulse.add(new Nametags());
    }

    static Module crosshairOwner() {
        if (crosshair.active()) {
            return crosshair;
        }
        if (dynamicCrosshair.active()) {
            return dynamicCrosshair;
        }
        if (crosshairColor.active()) {
            return crosshairColor;
        }
        return null;
    }

    public static boolean customCrosshair() {
        return crosshair != null && crosshair.active() || dynamicCrosshair != null && dynamicCrosshair.active() || crosshairColor != null && crosshairColor.active();
    }

    static void drawCrosshair(Crosshair crosshair, Draw draw, Minecraft minecraft, float f, float f2) {
        int n;
        int n2;
        if (minecraft.player == null || minecraft.gui.hud.isHidden()) {
            return;
        }
        if (!minecraft.options.getCameraType().isFirstPerson() && !crosshair.thirdPerson.v) {
            return;
        }
        if (minecraft.debugEntries.isOverlayVisible()) {
            return;
        }
        int n3 = n2 = crosshair.active() ? crosshair.color.get() : -1;
        if (crosshairColor.active()) {
            HitResult hitResult = minecraft.hitResult;
            if (hitResult instanceof EntityHitResult) {
                EntityHitResult entityHitResult = (EntityHitResult)hitResult;
                n2 = entityHitResult.getEntity() instanceof Player ? PvpMods.crosshairColor.playerColor.get() : PvpMods.crosshairColor.entityColor.get();
            } else if (hitResult != null && hitResult.getType() == HitResult.Type.BLOCK) {
                n2 = PvpMods.crosshairColor.blockColor.get();
            }
        }
        float f3 = crosshair.active() ? crosshair.size.f() : 5.0f;
        float f4 = crosshair.active() ? crosshair.gap.f() : 1.0f;
        float f5 = crosshair.active() ? crosshair.thickness.f() : 1.0f;
        int n4 = n = crosshair.active() ? crosshair.style.v : 0;
        if (dynamicCrosshair.active()) {
            double d = Math.min(1.0, Track.speed() / 6.0);
            float f6 = 1.0f - minecraft.player.getAttackStrengthScale(0.0f);
            f4 += (float)(d * PvpMods.dynamicCrosshair.spread.v) + f6 * PvpMods.dynamicCrosshair.spread.f();
        }
        float f7 = (float)Math.floor(f / 2.0f);
        float f8 = (float)Math.floor(f2 / 2.0f);
        boolean bl = !crosshair.active() || crosshair.outlineOn.v;
        float f9 = f5 / 2.0f;
        switch (n) {
            case 1: {
                PvpMods.box(draw, f7 - f5, f8 - f5, f7 + f5, f8 + f5, n2, bl);
                break;
            }
            case 2: {
                double d;
                double d2;
                int n5;
                int n6 = 24;
                float f10 = Math.max(2.0f, f3);
                for (n5 = 0; n5 < n6; ++n5) {
                    d2 = (double)n5 * Math.PI * 2.0 / (double)n6;
                    d = (double)(n5 + 1) * Math.PI * 2.0 / (double)n6;
                    if (!bl) continue;
                    draw.line(f7 + (float)Math.cos(d2) * f10, f8 + (float)Math.sin(d2) * f10, f7 + (float)Math.cos(d) * f10, f8 + (float)Math.sin(d) * f10, f5 + 1.5f, -1728053248);
                }
                for (n5 = 0; n5 < n6; ++n5) {
                    d2 = (double)n5 * Math.PI * 2.0 / (double)n6;
                    d = (double)(n5 + 1) * Math.PI * 2.0 / (double)n6;
                    draw.line(f7 + (float)Math.cos(d2) * f10, f8 + (float)Math.sin(d2) * f10, f7 + (float)Math.cos(d) * f10, f8 + (float)Math.sin(d) * f10, f5, n2);
                }
                break;
            }
            case 5: {
                float f11 = f4 + f3;
                if (bl) {
                    draw.outline(f7 - f11 - 1.0f, f8 - f11 - 1.0f, f7 + f11 + 1.0f, f8 + f11 + 1.0f, f5 + 2.0f, -1728053248);
                }
                draw.outline(f7 - f11, f8 - f11, f7 + f11, f8 + f11, f5, n2);
                break;
            }
            case 6: {
                if (bl) {
                    draw.tri(f7, f8 - 1.0f, f7 - f3 - 1.0f, f8 + f3 + 1.0f, f7 + f3 + 1.0f, f8 + f3 + 1.0f, -1728053248);
                }
                draw.tri(f7, f8 + f4, f7 - f3, f8 + f4 + f3, f7 + f3, f8 + f4 + f3, n2);
                break;
            }
            default: {
                if (n != 4) {
                    PvpMods.box(draw, f7 - f9, f8 - f4 - f3, f7 + f9, f8 - f4, n2, bl);
                }
                PvpMods.box(draw, f7 - f9, f8 + f4, f7 + f9, f8 + f4 + f3, n2, bl);
                PvpMods.box(draw, f7 - f4 - f3, f8 - f9, f7 - f4, f8 + f9, n2, bl);
                PvpMods.box(draw, f7 + f4, f8 - f9, f7 + f4 + f3, f8 + f9, n2, bl);
                if (n != 3 && (!crosshair.active() || !crosshair.dot.v)) break;
                PvpMods.box(draw, f7 - f9, f8 - f9, f7 + f9, f8 + f9, n2, bl);
            }
        }
    }

    private static void box(Draw draw, float f, float f2, float f3, float f4, int n, boolean bl) {
        if (bl) {
            draw.fill(f - 1.0f, f2 - 1.0f, f3 + 1.0f, f4 + 1.0f, -1728053248);
        }
        draw.fill(f, f2, f3, f4, n);
    }

    public static int hitboxColor(int n) {
        return hitboxes != null && hitboxes.active() ? PvpMods.hitboxes.box.get() : n;
    }

    public static int hitboxEyeColor(int n) {
        if (hitboxes == null || !hitboxes.active()) {
            return n;
        }
        return PvpMods.hitboxes.showEye.v ? PvpMods.hitboxes.eye.get() : 0;
    }

    public static int hitboxLookColor(int n) {
        if (hitboxes == null || !hitboxes.active()) {
            return n;
        }
        return PvpMods.hitboxes.showLook.v ? PvpMods.hitboxes.look.get() : 0;
    }

    public static int outlineColor(int n) {
        return outline != null && outline.active() ? PvpMods.outline.color.get() : n;
    }

    public static float outlineWidth(float f) {
        return outline != null && outline.active() ? PvpMods.outline.width.f() : f;
    }

    public static float lowFireOffset() {
        return lowFire != null && lowFire.active() ? PvpMods.lowFire.amount.f() : 0.0f;
    }

    public static void heldItemTransform(PoseStack poseStack, ItemStack itemStack, boolean bl, boolean bl2) {
        boolean bl3;
        float f;
        if (itemStack == null || itemStack.isEmpty() || lowShield == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        float f2 = f = bl2 ? 1.0f : -1.0f;
        if (lowShield.active() && itemStack.getItem() == Items.SHIELD) {
            poseStack.translate(0.0f, -PvpMods.lowShield.amount.f(), 0.0f);
        }
        boolean bl4 = bl3 = itemStack.is(ItemTags.SWORDS) || itemStack.is(ItemTags.AXES);
        if (oldAnimations.active()) {
            if (PvpMods.oldAnimations.oldPosition.v && bl) {
                poseStack.translate(0.0f, 0.05f, -0.05f);
            }
            if (PvpMods.oldAnimations.blockHit.v && bl && itemStack.is(ItemTags.SWORDS) && minecraft.options.keyUse.isDown() && minecraft.gui.screen() == null) {
                poseStack.translate(-0.14f * f, 0.12f, 0.08f);
                poseStack.rotateDegrees(Axis.YP, -10.0f * f);
                poseStack.rotateDegrees(Axis.XP, -25.0f);
                poseStack.rotateDegrees(Axis.ZP, 55.0f * f);
            }
        }
        if (swordAnimation.active() && bl && (bl3 || PvpMods.swordAnimation.allItems.v)) {
            float f3;
            poseStack.translate(PvpMods.swordAnimation.x.f() * f, PvpMods.swordAnimation.y.f(), PvpMods.swordAnimation.z.f());
            if (PvpMods.swordAnimation.tilt.v != 0.0) {
                poseStack.rotateDegrees(Axis.ZP, PvpMods.swordAnimation.tilt.f() * f);
            }
            if ((f3 = PvpMods.swordAnimation.scale.f()) != 1.0f) {
                poseStack.scale(f3, f3, f3);
            }
        }
    }

    public static void onAttack(Minecraft minecraft, Entity entity) {
        int n;
        int n2;
        int n3;
        Track.onAttack(minecraft, entity);
        if (minecraft.player == null || entity == null || hitParticles == null) {
            return;
        }
        boolean bl = hitParticles.active();
        boolean bl2 = particleMultiplier.active();
        if (!bl && !bl2) {
            return;
        }
        LocalPlayer localPlayer = minecraft.player;
        boolean bl3 = localPlayer.fallDistance > 0.0 && !localPlayer.onGround() && !localPlayer.isInWater() && !localPlayer.isPassenger();
        boolean bl4 = localPlayer.getMainHandItem().isEnchanted();
        int n4 = bl2 ? PvpMods.particleMultiplier.times.i() : 1;
        int n5 = n3 = bl2 ? n4 - 1 : 0;
        int n6 = bl && PvpMods.hitParticles.crits.v ? (bl3 ? n3 : n4) : (n2 = bl3 ? n3 : 0);
        int n7 = bl && PvpMods.hitParticles.sharpness.v ? (bl4 ? n3 : n4) : (bl4 ? n3 : 0);
        for (n = 0; n < Math.min(n6, 10); ++n) {
            minecraft.particleEngine.createTrackingEmitter(entity, (ParticleOptions)ParticleTypes.CRIT);
        }
        for (n = 0; n < Math.min(n7, 10); ++n) {
            minecraft.particleEngine.createTrackingEmitter(entity, (ParticleOptions)ParticleTypes.ENCHANTED_HIT);
        }
    }

    public static float droppedItemScale(ItemStack itemStack) {
        if (uhc == null || !uhc.active() || itemStack.isEmpty()) {
            return 1.0f;
        }
        Item item = itemStack.getItem();
        boolean bl = item == Items.GOLD_INGOT || item == Items.GOLD_NUGGET || item == Items.RAW_GOLD || item == Items.GOLD_ORE || item == Items.GOLD_BLOCK || item == Items.APPLE || item == Items.GOLDEN_APPLE || item == Items.ENCHANTED_GOLDEN_APPLE || item == Items.PLAYER_HEAD;
        return bl ? PvpMods.uhc.scale.f() : 1.0f;
    }

    public static void onChatLine(Component component) {
        if (autoGG != null && autoGG.active()) {
            autoGG.onChat(component.getString());
        }
    }

    public static boolean showOwnNametag() {
        return nametags != null && nametags.active() && PvpMods.nametags.own.v;
    }

    public static Component decorateNametag(Entity entity, Component component) {
        Player player;
        block3: {
            block2: {
                if (nametags == null || !nametags.active() || !PvpMods.nametags.health.v || !(entity instanceof Player)) break block2;
                player = (Player)entity;
                if (component != null) break block3;
            }
            return component;
        }
        float f = player.getHealth() + player.getAbsorptionAmount();
        return component.copy().append((Component)Component.literal((String)(" \u2764 " + String.valueOf(f >= 10.0f ? Integer.valueOf(Math.round(f)) : String.format(Locale.ROOT, "%.1f", Float.valueOf(f))))).withStyle(ChatFormatting.RED));
    }

    static int dim(int n) {
        return Colors.mix(n, -16777216, 0.5f);
    }

    static final class ToggleSprint
    extends TextHud {
        boolean toggled = true;
        final Setting.Bool showStatus = this.bool("status", "Show status", "Show [Sprinting (Toggled)] on screen.", true);

        ToggleSprint() {
            super("togglesprint", "Toggle Sprint", "Sprint all the time without holding the key. Tap your sprint key to switch it off/on.", Items.SUGAR, false, 0.0f, 0.55f, Module.Cat.PVP);
        }

        @Override
        public boolean shouldShow(Minecraft minecraft, boolean bl) {
            return this.showStatus.v && (bl || this.toggled);
        }

        @Override
        protected String text(Minecraft minecraft, boolean bl) {
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && localPlayer.isShiftKeyDown()) {
                return "Sneaking";
            }
            return "Sprinting (Toggled)";
        }

        @Override
        public void tick(Minecraft minecraft) {
            KeyMapping keyMapping = minecraft.options.keySprint;
            while (keyMapping.consumeClick()) {
                this.toggled = !this.toggled;
            }
            if (this.toggled && minecraft.gui.screen() == null) {
                keyMapping.setDown(true);
            }
        }

        @Override
        protected void onDisable() {
            Minecraft.getInstance().options.keySprint.setDown(false);
        }
    }

    static final class ToggleSneak
    extends Module {
        boolean toggled;

        ToggleSneak() {
            super("togglesneak", "Toggle Sneak", "Tap your sneak key to stay crouched, tap again to stand.", Items.LEATHER_BOOTS, false, -1, Module.Cat.PVP);
        }

        @Override
        public void tick(Minecraft minecraft) {
            KeyMapping keyMapping = minecraft.options.keyShift;
            while (keyMapping.consumeClick()) {
                this.toggled = !this.toggled;
            }
            if (this.toggled && minecraft.gui.screen() == null) {
                keyMapping.setDown(true);
            }
        }

        @Override
        protected void onDisable() {
            this.toggled = false;
            Minecraft.getInstance().options.keyShift.setDown(false);
        }
    }

    static final class Crosshair
    extends Module
    implements Pulse.Overlay {
        final Setting.Choice style = this.choice("style", "Shape", "Crosshair shape.", 0, "Cross", "Dot", "Circle", "Cross + dot", "T", "Square", "Arrow");
        final Setting.Num size = this.num("size", "Length", "How long the lines are.", 5.0, 1.0, 20.0, 1.0, "px");
        final Setting.Num gap = this.num("gap", "Gap", "Space in the middle.", 2.0, 0.0, 12.0, 1.0, "px");
        final Setting.Num thickness = this.num("thickness", "Thickness", "Line thickness.", 1.0, 1.0, 5.0, 1.0, "px");
        final Setting.Color color = this.color("color", "Colour", "Crosshair colour.", -1);
        final Setting.Bool outlineOn = this.bool("outline", "Outline", "Thin dark outline so it shows on bright blocks.", true);
        final Setting.Bool dot = this.bool("dot", "Centre dot", "Add a dot in the middle.", false);
        final Setting.Bool thirdPerson = this.bool("thirdPerson", "Show in third person", "Keep the crosshair in F5.", false);

        Crosshair() {
            super("crosshair", "Custom Crosshair", "Your own crosshair: cross, dot, circle and more, any size and colour.", Items.TARGET, false, -1, Module.Cat.PVP);
        }

        @Override
        public void overlay(Draw draw, Minecraft minecraft, float f, float f2) {
            PvpMods.drawCrosshair(this, draw, minecraft, f, f2);
        }
    }

    static final class DynamicCrosshair
    extends Module
    implements Pulse.Overlay {
        final Setting.Num spread = this.num("spread", "Spread", "How much it opens.", 4.0, 1.0, 12.0, 1.0, "px");

        DynamicCrosshair() {
            super("dynamiccrosshair", "Dynamic Crosshair", "The crosshair opens up while you move or your attack recharges.", Items.TARGET, false, -1, Module.Cat.PVP);
        }

        @Override
        public void overlay(Draw draw, Minecraft minecraft, float f, float f2) {
            if (PvpMods.crosshairOwner() == this) {
                PvpMods.drawCrosshair(crosshair, draw, minecraft, f, f2);
            }
        }
    }

    static final class CrosshairColor
    extends Module
    implements Pulse.Overlay {
        final Setting.Color entityColor;
        final Setting.Color playerColor = this.color("player", "Aiming at a player", "Crosshair colour over players.", -50384);
        final Setting.Color blockColor;

        CrosshairColor() {
            super("crosshaircolor", "Crosshair Color Changer", "The crosshair changes colour when you aim at a player, mob or block.", Items.GLOW_INK_SAC, false, -1, Module.Cat.PVP);
            this.entityColor = this.color("entity", "Aiming at a mob", "Crosshair colour over other entities.", -19397);
            this.blockColor = this.color("block", "Aiming at a block", "Crosshair colour over blocks.", -1);
        }

        @Override
        public void overlay(Draw draw, Minecraft minecraft, float f, float f2) {
            if (PvpMods.crosshairOwner() == this) {
                PvpMods.drawCrosshair(crosshair, draw, minecraft, f, f2);
            }
        }
    }

    static final class HitColor
    extends Module {
        final Setting.Color color = this.color("color", "Hit colour", "Colour and strength (transparency) of the hit flash.", -1291911168);
        private int applied = 0;

        HitColor() {
            super("hitcolor", "Hit Color", "Change the red flash players and mobs get when they're hit.", Items.REDSTONE_BLOCK, false, -1, Module.Cat.PVP);
        }

        @Override
        public void tick(Minecraft minecraft) {
            int n = this.color.get();
            if (n != this.applied) {
                this.apply(minecraft, n);
            }
        }

        @Override
        protected void onDisable() {
            this.apply(Minecraft.getInstance(), -1291911168);
            this.applied = 0;
        }

        void apply(Minecraft minecraft, int n) {
            DynamicTexture dynamicTexture = ((OverlayTextureAccessor)minecraft.gameRenderer.overlayTexture()).ultrafps$texture();
            NativeImage nativeImage = dynamicTexture.getPixels();
            if (nativeImage == null) {
                return;
            }
            for (int i = 0; i < 8; ++i) {
                for (int j = 0; j < 16; ++j) {
                    nativeImage.setPixel(j, i, n);
                }
            }
            dynamicTexture.upload();
            this.applied = n;
        }
    }

    static final class Hitboxes
    extends Module {
        final Setting.Color box = this.color("box", "Box colour", "Colour of entity hitboxes.", -1);
        final Setting.Color eye;
        final Setting.Color look;
        final Setting.Bool showEye = this.bool("showEye", "Eye height line", "The red line at eye level.", true);
        final Setting.Bool showLook;

        Hitboxes() {
            super("hitboxes", "Hitbox Customization", "Colours for the F3+B hitboxes, and hide the eye line / look arrow.", Items.GLASS, false, -1, Module.Cat.PVP);
            this.eye = this.color("eye", "Eye line colour", "Colour of the eye line.", -65536);
            this.showLook = this.bool("showLook", "Look direction", "The blue arrow showing where it looks.", true);
            this.look = this.color("look", "Look arrow colour", "Colour of the look arrow.", -16776961);
        }
    }

    static final class BlockOutline
    extends Module {
        final Setting.Color color = this.color("color", "Outline colour", "Colour of the outline (try chroma!).", -1890790);
        final Setting.Num width = this.num("width", "Thickness", "How thick the outline lines are.", 3.0, 1.0, 10.0, 0.5, "");

        BlockOutline() {
            super("blockoutline", "Block Outline", "Colour and thickness of the outline on the block you're looking at.", Items.GLASS_PANE, false, -1, Module.Cat.PVP, Module.Cat.SURVIVAL);
        }
    }

    static final class LowFire
    extends Module {
        final Setting.Num amount = this.num("amount", "How low", "How far down the flames move.", 0.3, 0.05, 0.6, 0.05, "");

        LowFire() {
            super("lowfire", "Low Fire", "Moves the burning overlay down so you can see while on fire.", Items.FLINT_AND_STEEL, false, -1, Module.Cat.PVP);
        }
    }

    static final class LowShield
    extends Module {
        final Setting.Num amount = this.num("amount", "How low", "How far down the shield moves.", 0.2, 0.05, 0.5, 0.05, "");

        LowShield() {
            super("lowshield", "Low Shield", "Holds your shield lower so it blocks less of the screen.", Items.SHIELD, false, -1, Module.Cat.PVP);
        }
    }

    static final class OldAnimations
    extends Module {
        final Setting.Bool blockHit = this.bool("blockHit", "Sword block pose", "Right-clicking with a sword shows the old blocking pose.", true);
        final Setting.Bool oldPosition = this.bool("oldPosition", "Old item position", "Hold items slightly further forward like 1.7.", true);

        OldAnimations() {
            super("oldanimations", "1.7 Animations", "Old-school PvP look: sword block-hit pose when right-clicking, classic held-item position.", Items.STONE_SWORD, false, -1, Module.Cat.PVP);
        }
    }

    static final class SwordAnimation
    extends Module {
        final Setting.Num x = this.num("offsetX", "Left / right", "Move the item sideways.", 0.0, -0.6, 0.6, 0.02, "");
        final Setting.Num y = this.num("offsetY", "Up / down", "Move the item up or down.", 0.0, -0.6, 0.6, 0.02, "");
        final Setting.Num z = this.num("offsetZ", "Forward / back", "Move the item toward or away from you.", 0.0, -0.6, 0.6, 0.02, "");
        final Setting.Num scale = this.num("scale", "Size", "Item size.", 1.0, 0.3, 1.6, 0.05, "x");
        final Setting.Num tilt = this.num("tilt", "Tilt", "Rotate the item.", 0.0, -45.0, 45.0, 1.0, "\u00b0");
        final Setting.Bool allItems = this.bool("allItems", "All items", "Apply to every held item, not just swords and axes.", false);

        SwordAnimation() {
            super("swordanimation", "Sword Animation Customizer", "Move, tilt and resize the item in your hand.", Items.DIAMOND_SWORD, false, -1, Module.Cat.PVP);
        }
    }

    static final class HitParticles
    extends Module {
        final Setting.Bool crits = this.bool("crits", "Crit sparks", "White crit stars on every hit.", true);
        final Setting.Bool sharpness = this.bool("sharpness", "Sharpness sparks", "Blue enchant sparks on every hit.", false);

        HitParticles() {
            super("hitparticles", "Hit Particles", "Always see crit / sharpness sparks when you hit something.", Items.NETHER_STAR, false, -1, Module.Cat.PVP);
        }
    }

    static final class ParticleMultiplier
    extends Module {
        final Setting.Num times = this.num("times", "Multiplier", "How many times more hit particles.", 2.0, 1.0, 10.0, 1.0, "x");

        ParticleMultiplier() {
            super("particlemultiplier", "Particle Multiplier", "Multiply the hit sparks you see when attacking.", Items.FIREWORK_ROCKET, false, -1, Module.Cat.PVP);
        }
    }

    static final class UhcOverlay
    extends Module {
        final Setting.Num scale = this.num("scale", "Size", "How much bigger.", 2.0, 1.2, 4.0, 0.1, "x");

        UhcOverlay() {
            super("uhcoverlay", "UHC Overlay", "Makes dropped gold, apples, golden apples and heads bigger so they're easy to spot.", Items.GOLDEN_APPLE, false, -1, Module.Cat.PVP);
        }
    }

    static final class AutoGG
    extends Module {
        final Setting.Text message = this.text("message", "Message", "What to send.", "gg", 64);
        final Setting.Text triggers = this.text("triggers", "Game-end phrases", "Comma-separated chat phrases that mean a game ended.", "1st Killer -,Winner:,Winning Team,Your Overall Winstreak,You won,YOU WON,Reward Summary,Victory!", 400);
        final Setting.Num delay = this.num("delay", "Delay", "Wait before saying it.", 1.0, 0.0, 5.0, 0.5, "s");
        private long lastSent;
        private long pendingAt;

        AutoGG() {
            super("autogg", "AutoGG", "Says \"gg\" automatically when a game ends.", Items.EMERALD, false, -1, Module.Cat.PVP);
        }

        void onChat(String string) {
            long l = System.currentTimeMillis();
            if (l - this.lastSent < 10000L || this.pendingAt > 0L) {
                return;
            }
            for (String string2 : this.triggers.v.split(",")) {
                String string3 = string2.trim();
                if (string3.isEmpty() || !string.contains(string3)) continue;
                this.pendingAt = l + Math.round(this.delay.v * 1000.0);
                return;
            }
        }

        @Override
        public void tick(Minecraft minecraft) {
            if (this.pendingAt > 0L && System.currentTimeMillis() >= this.pendingAt) {
                this.pendingAt = 0L;
                this.lastSent = System.currentTimeMillis();
                SurvivalMods.send(minecraft, this.message.v);
            }
        }
    }

    static final class AutoTip
    extends Module {
        final Setting.Num minutes = this.num("minutes", "Every", "Minutes between tips.", 15.0, 5.0, 60.0, 1.0, " min");
        private long next;

        AutoTip() {
            super("autotip", "AutoTip", "On Hypixel, sends /tip all every so often to collect tip rewards.", Items.GOLD_NUGGET, false, -1, Module.Cat.PVP);
        }

        @Override
        public void tick(Minecraft minecraft) {
            ServerData serverData = minecraft.getCurrentServer();
            if (serverData == null || !serverData.ip.toLowerCase(Locale.ROOT).contains("hypixel")) {
                return;
            }
            long l = System.currentTimeMillis();
            if (this.next == 0L) {
                this.next = l + 60000L;
            }
            if (l >= this.next) {
                this.next = l + Math.round(this.minutes.v * 60000.0);
                SurvivalMods.send(minecraft, "/tip all");
            }
        }
    }

    static final class Nametags
    extends Module {
        final Setting.Bool own = this.bool("own", "Own nametag", "Show your name above you in third person.", true);
        final Setting.Bool health = this.bool("health", "Health in nametags", "Add a red heart with health after player names.", true);

        Nametags() {
            super("nametags", "Custom Nametags", "See your own nametag in third person and show players' health next to their names.", Items.NAME_TAG, false, -1, Module.Cat.PVP);
        }
    }
}

