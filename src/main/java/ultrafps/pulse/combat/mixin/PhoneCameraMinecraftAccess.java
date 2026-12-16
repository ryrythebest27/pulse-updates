package ultrafps.pulse.combat.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(Minecraft.class)
public interface PhoneCameraMinecraftAccess {
    @Mutable @Accessor("gameRenderer") void pulse$cameraRenderer(GameRenderer renderer);
    @Mutable @Accessor("levelRenderer") void pulse$cameraLevelRenderer(LevelRenderer renderer);
    @Mutable @Accessor("levelExtractor") void pulse$cameraExtractor(LevelExtractor extractor);
}
