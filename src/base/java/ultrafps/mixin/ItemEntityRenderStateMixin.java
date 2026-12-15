/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.entity.state.ItemEntityRenderState
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Unique
 */
package ultrafps.mixin;

import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import ultrafps.duck.ItemPose;

@Mixin(value={ItemEntityRenderState.class})
public abstract class ItemEntityRenderStateMixin
implements ItemPose {
    @Unique
    private float ultrafps$angle;
    @Unique
    private float ultrafps$settle;
    @Unique
    private float ultrafps$scale = 1.0f;

    @Override
    public float ultrafps$angle() {
        return this.ultrafps$angle;
    }

    @Override
    public void ultrafps$setAngle(float f) {
        this.ultrafps$angle = f;
    }

    @Override
    public float ultrafps$settle() {
        return this.ultrafps$settle;
    }

    @Override
    public void ultrafps$setSettle(float f) {
        this.ultrafps$settle = f;
    }

    @Override
    public float ultrafps$scale() {
        return this.ultrafps$scale;
    }

    @Override
    public void ultrafps$setScale(float f) {
        this.ultrafps$scale = f;
    }
}

