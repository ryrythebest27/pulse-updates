package ultrafps.pulse.combat;

import java.util.Locale;

/** Both filtered command orders resolve to one structure-and-biome request. */
public record LocateTarget(String kind,String name,int rank,String biome) {
    public static LocateTarget parse(String kind,String primary,String secondary){
        if(!kind.equals("structure")&&!kind.equals("biome"))throw new IllegalArgumentException("Use .locate structure <name> [biome] or .locate biome <name> [structure].");
        if(kind.equals("biome")&&secondary==null)return new LocateTarget(kind,normalize(primary),1,null);
        String structure=kind.equals("structure")?primary:secondary;
        String biome=secondary==null?null:normalize(kind.equals("structure")?secondary:primary);
        StructureOrdinal ordinal=StructureOrdinal.parse(structure);
        return new LocateTarget("structure",normalize(ordinal.name()),ordinal.rank(),biome);
    }
    public static String normalize(String name){
        name=name.toLowerCase(Locale.ROOT);
        if(name.startsWith("minecraft:"))name=name.substring(10);
        if(!name.matches("[a-z0-9_]+"))throw new IllegalArgumentException("Use a vanilla biome or structure name, with underscores instead of spaces.");
        return name;
    }
}
