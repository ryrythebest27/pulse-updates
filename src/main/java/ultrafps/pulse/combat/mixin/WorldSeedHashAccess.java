package ultrafps.pulse.combat.mixin;
import net.minecraft.world.level.biome.BiomeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(BiomeManager.class)
public interface WorldSeedHashAccess {
    @Accessor("biomeZoomSeed") long pulse$seedHash();
}
