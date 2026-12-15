/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Camera
 *  net.minecraft.client.CameraType
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.phys.Vec3
 *  org.joml.Quaternionf
 *  org.joml.Quaternionfc
 *  org.joml.Vector3f
 *  org.joml.Vector3fc
 *  org.spongepowered.asm.mixin.Final
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Constant
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.ModifyConstant
 *  org.spongepowered.asm.mixin.injection.Redirect
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package ultrafps.mixin.pulse;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ultrafps.pulse.mods.CameraMods;

@Mixin(value={Camera.class})
public abstract class CameraMixin {
    @Shadow
    private boolean detached;
    @Shadow
    @Final
    private Quaternionf rotation;
    @Shadow
    @Final
    private Vector3f forwards;
    @Shadow
    @Final
    private Vector3f up;
    @Shadow
    @Final
    private Vector3f left;
    @Shadow
    @Final
    private static Vector3fc FORWARDS;
    @Shadow
    @Final
    private static Vector3fc UP;
    @Shadow
    @Final
    private static Vector3fc LEFT;

    @Shadow
    protected abstract void setPosition(Vec3 var1);

    @Shadow
    protected abstract void setRotation(float var1, float var2);

    @Redirect(method={"alignWithEntity"}, at={@At(value="INVOKE", target="Lnet/minecraft/client/CameraType;isFirstPerson()Z")})
    private boolean pulse$detach(CameraType cameraType) {
        return cameraType.isFirstPerson() && !CameraMods.forceDetached();
    }

    @Redirect(method={"alignWithEntity"}, at={@At(value="INVOKE", target="Lnet/minecraft/world/entity/Entity;getViewYRot(F)F")})
    private float pulse$freelookYaw(Entity entity, float f) {
        return CameraMods.freelookYaw(entity.getViewYRot(f));
    }

    @Redirect(method={"alignWithEntity"}, at={@At(value="INVOKE", target="Lnet/minecraft/world/entity/Entity;getViewXRot(F)F")})
    private float pulse$freelookPitch(Entity entity, float f) {
        return CameraMods.freelookPitch(entity.getViewXRot(f));
    }

    @ModifyConstant(method={"alignWithEntity"}, constant={@Constant(floatValue=4.0f)})
    private float pulse$thirdPersonDistance(float f) {
        return CameraMods.thirdPersonDistance(f);
    }

    @Inject(method={"alignWithEntity"}, at={@At(value="RETURN")})
    private void pulse$override(float f, CallbackInfo callbackInfo) {
        float[] fArray = new float[2];
        Vec3 vec3 = CameraMods.overridePosition(f, fArray);
        if (vec3 != null) {
            this.setRotation(fArray[0], fArray[1]);
            this.setPosition(vec3);
            this.detached = true;
        }
    }

    @Inject(method={"getMaxZoom"}, at={@At(value="HEAD")}, cancellable=true)
    private void pulse$noClip(float f, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        if (CameraMods.thirdPersonNoClip()) {
            callbackInfoReturnable.setReturnValue(Float.valueOf(f));
        }
    }

    @Inject(method={"calculateFov"}, at={@At(value="RETURN")}, cancellable=true)
    private void pulse$fov(float f, CallbackInfoReturnable<Float> callbackInfoReturnable) {
        callbackInfoReturnable.setReturnValue(Float.valueOf(CameraMods.fov(callbackInfoReturnable.getReturnValueF())));
    }

    @Inject(method={"setRotation"}, at={@At(value="RETURN")})
    private void pulse$roll(float f, float f2, CallbackInfo callbackInfo) {
        float f3 = CameraMods.roll();
        if (f3 == 0.0f) {
            return;
        }
        this.rotation.rotateZ((float)Math.toRadians(f3));
        FORWARDS.rotate((Quaternionfc)this.rotation, this.forwards);
        UP.rotate((Quaternionfc)this.rotation, this.up);
        LEFT.rotate((Quaternionfc)this.rotation, this.left);
    }
}

