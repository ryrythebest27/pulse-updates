package ultrafps.pulse.combat.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import ultrafps.pulse.gfx.Batch;
import ultrafps.pulse.gfx.Draw;

/** Match rectangle winding so Minecraft's GUI pipeline does not cull lines. */
@Mixin(value = Draw.class, remap = false)
public abstract class DrawLineMixin {
    @Shadow private Batch base;
    @Shadow private Batch top;
    @Shadow private float s;

    @Inject(method = "line(FFFFFIZ)V", at = @At("HEAD"), cancellable = true)
    private void pulse$visibleLine(float x0, float y0, float x1, float y1, float width, int color, boolean onTop, CallbackInfo ci) {
        Draw draw = (Draw) (Object) this;
        float ax = draw.sx(x0), ay = draw.sy(y0), bx = draw.sx(x1), by = draw.sy(y1);
        float dx = bx - ax, dy = by - ay;
        float length = (float) Math.hypot(dx, dy);
        if (length >= 0.0001f && width > 0 && color >>> 24 != 0) {
            float px = -dy / length * width * s / 2;
            float py = dx / length * width * s / 2;
            // Previous order traced the opposite face, which was culled by RenderPipelines.GUI.
            (onTop ? top : base).quad(ax + px, ay + py, bx + px, by + py,
                bx - px, by - py, ax - px, ay - py, color, color, color, color);
        }
        ci.cancel();
    }
}
