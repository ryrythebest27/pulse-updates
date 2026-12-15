/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.renderpearl.api.pipeline.RenderPipeline
 *  net.minecraft.client.DeltaTracker
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.Hud
 *  net.minecraft.client.renderer.RenderPipelines
 *  net.minecraft.resources.Identifier
 *  net.minecraft.world.scores.Objective
 *  org.joml.Matrix3x2fStack
 *  org.spongepowered.asm.mixin.Final
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.Unique
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.ModifyArg
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package ultrafps.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.Objective;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.UltraFps;
import ultrafps.UltraFpsConfig;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.mods.CombatHuds;
import ultrafps.pulse.mods.PlayerHuds;
import ultrafps.pulse.mods.PvpMods;

@Mixin(value={Hud.class})
public abstract class HudMixin {
    @Unique
    private boolean pulse$bossPushed;
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method={"extractBossOverlay"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$hideBossBars(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        CombatHuds.BossBarHud bossBarHud = CombatHuds.bossBar;
        if (UltraFpsConfig.hideBossBars || bossBarHud != null && bossBarHud.active() && bossBarHud.hide.v) {
            callbackInfo.cancel();
            return;
        }
        this.pulse$bossPushed = false;
        if (bossBarHud != null && bossBarHud.active()) {
            float f = guiGraphicsExtractor.guiWidth();
            float f2 = guiGraphicsExtractor.guiHeight();
            bossBarHud.w = 182.0f;
            bossBarHud.h = 19.0f;
            float f3 = bossBarHud.screenX(f);
            float f4 = bossBarHud.screenY(f2);
            float f5 = bossBarHud.scale.f();
            Matrix3x2fStack matrix3x2fStack = guiGraphicsExtractor.pose();
            matrix3x2fStack.pushMatrix();
            matrix3x2fStack.translate(f3, f4);
            matrix3x2fStack.scale(f5);
            matrix3x2fStack.translate(-(f / 2.0f - 91.0f), -3.0f);
            this.pulse$bossPushed = true;
        }
    }

    @Inject(method={"extractBossOverlay"}, at={@At(value="RETURN")})
    private void pulse$bossPop(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (this.pulse$bossPushed) {
            guiGraphicsExtractor.pose().popMatrix();
            this.pulse$bossPushed = false;
        }
    }

    @Inject(method={"extractScoreboardSidebar"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$hideScoreboard(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideScoreboard) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"displayScoreboardSidebar"}, at={@At(value="HEAD")}, cancellable=true)
    private void pulse$customScoreboard(GuiGraphicsExtractor guiGraphicsExtractor, Objective objective, CallbackInfo callbackInfo) {
        CombatHuds.ScoreboardHud scoreboardHud = CombatHuds.scoreboard;
        if (scoreboardHud != null && scoreboardHud.capture(objective)) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"extractEffects"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$hideEffectIcons(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideEffectIcons || PlayerHuds.hideVanillaEffects()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"extractCrosshair"}, at={@At(value="HEAD")}, cancellable=true)
    private void pulse$customCrosshair(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        if (PvpMods.customCrosshair()) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"extractSelectedItemName"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$hideItemName(GuiGraphicsExtractor guiGraphicsExtractor, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideItemName) {
            callbackInfo.cancel();
        }
    }

    @Inject(method={"extractRenderState"}, at={@At(value="TAIL")})
    private void pulse$hud(GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker, CallbackInfo callbackInfo) {
        Pulse.renderHud(guiGraphicsExtractor, this.minecraft);
    }

    @Inject(method={"extractTextureOverlay"}, at={@At(value="HEAD")}, cancellable=true)
    private void ultrafps$skipTextureOverlay(GuiGraphicsExtractor guiGraphicsExtractor, Identifier identifier, float f, CallbackInfo callbackInfo) {
        if (UltraFpsConfig.hideScreenOverlays) {
            callbackInfo.cancel();
        }
    }

    @ModifyArg(method={"extractCrosshair"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V")}, index=0)
    private RenderPipeline ultrafps$solidCrosshair(RenderPipeline renderPipeline) {
        return UltraFps.solidCrosshair ? RenderPipelines.GUI_TEXTURED : renderPipeline;
    }

    @ModifyArg(method={"extractCrosshair"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIIIII)V")}, index=0)
    private RenderPipeline ultrafps$solidAttackIndicator(RenderPipeline renderPipeline) {
        return UltraFps.solidCrosshair ? RenderPipelines.GUI_TEXTURED : renderPipeline;
    }
}

