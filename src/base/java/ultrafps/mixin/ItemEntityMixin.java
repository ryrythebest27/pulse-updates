/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.item.ItemEntity
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Unique
 */
package ultrafps.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import ultrafps.duck.ItemLanding;

@Mixin(value={ItemEntity.class})
public abstract class ItemEntityMixin
implements ItemLanding {
    @Unique
    private float ultrafps$landAge = -1.0f;
    @Unique
    private float ultrafps$restAngle;

    @Override
    public float ultrafps$landAge() {
        return this.ultrafps$landAge;
    }

    @Override
    public void ultrafps$setLandAge(float f) {
        this.ultrafps$landAge = f;
    }

    @Override
    public float ultrafps$restAngle() {
        return this.ultrafps$restAngle;
    }

    @Override
    public void ultrafps$setRestAngle(float f) {
        this.ultrafps$restAngle = f;
    }
}

