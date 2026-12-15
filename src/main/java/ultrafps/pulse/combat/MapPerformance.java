package ultrafps.pulse.combat;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;
import ultrafps.pulse.Pulse;
import net.minecraft.world.item.Items;
import dev.xpple.seedmapper.config.Configs;
import dev.xpple.seedmapper.seedmap.MapFeature;
public final class MapPerformance extends Module {
    public static MapPerformance instance;
    public final Setting.Num threads=num("threads","Map workers","Maximum biome generation threads for newly opened maps.",2,1,4,1,"");
    public final Setting.Num checks=num("checks","New structures per frame","Spread new structure checks over frames. Existing icons stay visible.",4,1,16,1,"");
    public final Setting.Num budget=num("budget","Structure time budget","Stop starting new checks after this budget. A running check finishes normally.",2,1,8,1," ms");
    public final Setting.Bool ships=bool("ships","End cities and elytra ships","Keep End cities enabled and distinguish predicted End ships with the ship icon. Already looted elytras cannot be predicted.",true);
    public MapPerformance(){
        super("mapperformance","Seed Map Performance","Reduces M-key seed map stalls with bounded workers, cached failed structure checks and gradual structure discovery. End ships use a separate icon.",Items.FILLED_MAP,true,-1,Cat.SURVIVAL,Cat.FPS);
        action("restoreStructures","Restore structure icons","Show all structure types on the M map and restore a zoom level where icons are visible. Other map layers keep their current settings.",()->"Restore icons",()->{restoreAndSave();SeedFinder.say("Structure icons restored. Open the M map; use its top-row icons to hide individual types.");});
    }
    public static boolean enabledNow(){return instance==null||instance.active();}
    public static void restoreStructureIcons(){
        for(MapFeature feature:MapFeature.values())if(feature.getStructureId()!=-1)Configs.ToggledFeatures.add(feature);
        // SeedMapper hides structure icons beyond four blocks per pixel.
        Configs.BlocksPerPixel=Math.min(Configs.BlocksPerPixel,4);
    }
    private static void restoreAndSave(){
        restoreStructureIcons();Configs.save();
        Pulse.EXTRA.put("map.structureIconsRestored.v1","true");Pulse.markDirty();
    }
    public static void configure(){
        // Restore the missing icons once for existing profiles; later manual choices persist.
        if(!Boolean.parseBoolean(Pulse.EXTRA.get("map.structureIconsRestored.v1")))restoreAndSave();
        if(!enabledNow())return;
        Configs.SeedMapThreads=instance==null?2:instance.threads.i();
        if(instance==null||instance.ships.v)Configs.ToggledFeatures.add(MapFeature.END_CITY);
    }
}
