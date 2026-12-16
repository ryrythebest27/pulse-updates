package ultrafps.pulse.phone.call;

import net.fabricmc.fabric.impl.client.rendering.LevelRendererExtensions;
import net.minecraft.client.DeltaTracker;

/** Mirrors Fabric's GameRenderer.extract HEAD contract for the manually extracted independent scene. */
public final class CameraFabricContext {
    private CameraFabricContext(){}
    public static void extract(LevelRendererExtensions extractor,DeltaTracker delta,Runnable extraction){
        extractor.fabric_prepareLevelExtractionContext(delta);
        CameraTerrainAudit.fabricPreparations++;
        extraction.run();
    }
}
