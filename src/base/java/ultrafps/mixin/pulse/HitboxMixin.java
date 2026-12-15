/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.ModifyArg
 */
package ultrafps.mixin.pulse;

import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import ultrafps.pulse.mods.PvpMods;

@Mixin(value={EntityHitboxDebugRenderer.class})
public abstract class HitboxMixin {
    private static final String STROKE = "Lnet/minecraft/gizmos/GizmoStyle;stroke(I)Lnet/minecraft/gizmos/GizmoStyle;";
    private static final String ARROW = "Lnet/minecraft/gizmos/Gizmos;arrow(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;I)Lnet/minecraft/gizmos/GizmoProperties;";

    @ModifyArg(method={"showHitboxes"}, at={@At(value="INVOKE", target="Lnet/minecraft/gizmos/GizmoStyle;stroke(I)Lnet/minecraft/gizmos/GizmoStyle;", ordinal=0)}, require=0)
    private int pulse$box(int n) {
        return PvpMods.hitboxColor(n);
    }

    @ModifyArg(method={"showHitboxes"}, at={@At(value="INVOKE", target="Lnet/minecraft/gizmos/GizmoStyle;stroke(I)Lnet/minecraft/gizmos/GizmoStyle;", ordinal=2)}, require=0)
    private int pulse$eye(int n) {
        return PvpMods.hitboxEyeColor(n);
    }

    @ModifyArg(method={"showHitboxes"}, at={@At(value="INVOKE", target="Lnet/minecraft/gizmos/Gizmos;arrow(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;I)Lnet/minecraft/gizmos/GizmoProperties;", ordinal=0)}, index=2, require=0)
    private int pulse$look(int n) {
        return PvpMods.hitboxLookColor(n);
    }
}

