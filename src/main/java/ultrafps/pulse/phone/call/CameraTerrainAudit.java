package ultrafps.pulse.phone.call;
/** Diagnostic counters for native regression checks; no per-frame logs or user data. */
public final class CameraTerrainAudit {
    public static long primaryExtracts,primaryFlips,blockedAuxiliaryFlips,primaryFrustums,auxiliaryFrustums,primaryGeometry,auxiliaryGeometry,primaryResets,auxiliaryResets,dirtyForwards,fabricPreparations;
    private CameraTerrainAudit(){}
    public record Snapshot(long extracts,long flips,long blocked,long frustums,long auxFrustums,long geometry,long auxGeometry,long resets,long auxResets,long dirty,long fabric){}
    public static Snapshot snapshot(){return new Snapshot(primaryExtracts,primaryFlips,blockedAuxiliaryFlips,primaryFrustums,auxiliaryFrustums,primaryGeometry,auxiliaryGeometry,primaryResets,auxiliaryResets,dirtyForwards,fabricPreparations);}
}
