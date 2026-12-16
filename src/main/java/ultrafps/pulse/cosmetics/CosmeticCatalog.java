package ultrafps.pulse.cosmetics;

import java.util.*;

/** Original, fixed-price cosmetics. Prices are earned local Pulse EM; no random rewards or trading. */
public final class CosmeticCatalog {
    public enum Slot {HAT("Hats"),GLASSES("Glasses"),CAPE("Capes"),PET("Pets");public final String label;Slot(String label){this.label=label;}}
    public record Item(String id,String name,Slot slot,long price,int color,String description){}
    public static final List<Item> ITEMS=List.of(
        new Item("fern_cap","Fern & Feather",Slot.HAT,350,0x79ad91,"A soft forest cap with a cream feather that sways as you move."),
        new Item("circuit_crown","Circuit Crown",Slot.HAT,1400,0xd69d6d,"Gold voxel spires and a pulsing redstone jewel."),
        new Item("cloud_bucket","Cloud Bucket",Slot.HAT,650,0x97c3dc,"A blue bucket hat wrapped in little cotton clouds."),
        new Item("meadow_bloom","Meadow Bloom",Slot.HAT,900,0xddb478,"A tiny flower garden, complete with a wandering pixel bee."),
        new Item("copper_rounds","Copper Rounds",Slot.GLASSES,450,0xc9a175,"Warm copper frames, dark blue lenses and little highlights."),
        new Item("sunset_shades","Sunset Shades",Slot.GLASSES,600,0xe79d82,"Chunky peach frames and amber sunset lenses."),
        new Item("circuit_visor","Circuit Visor",Slot.GLASSES,1100,0x8bd1b8,"A mint visor with a gentle traveling light pattern."),
        new Item("starlight_specs","Starlight Specs",Slot.GLASSES,850,0xc5b4e5,"Playful purple star frames with a soft shimmer."),
        new Item("sunrise_cape","Sunrise Cape",Slot.CAPE,800,0xe7a18b,"Coral cloth, pale sunrise stripes and a little heartbeat crest."),
        new Item("tidal_cape","Tidal Cape",Slot.CAPE,950,0x7fb9ca,"Ocean-colored cloth with moving embroidered waves."),
        new Item("moss_cape","Moss Cape",Slot.CAPE,1000,0x8eb78b,"A forest cape with little golden leaf stitches."),
        new Item("orbit_cape","Orbit Cape",Slot.CAPE,1400,0xa292d0,"A deep lilac night sky with a bright orbital star."),
        new Item("pocket_fox","Pocket Fox",Slot.PET,2200,0xdd9b69,"A small clockwork fox. It follows, trots and swishes its striped tail."),
        new Item("honey_drone","Honey Drone",Slot.PET,1600,0xe3be70,"A round little voxel bee with animated wings and a tiny satchel."),
        new Item("moss_golem","Moss Golem",Slot.PET,2600,0xa7b8a3,"A friendly stone toy with moss patches and a glowing redstone heart."),
        new Item("prism_wisp","Prism Wisp",Slot.PET,1900,0x9fd7d3,"A floating crystal creature surrounded by orbiting block sparks."));
    private static final Map<String,Item> BY_ID;
    static {LinkedHashMap<String,Item> by=new LinkedHashMap<>();for(Item item:ITEMS)if(by.put(item.id,item)!=null)throw new AssertionError("Duplicate cosmetic");BY_ID=Map.copyOf(by);}
    private CosmeticCatalog(){}
    public static Item find(String id){return id==null?null:BY_ID.get(id);}
    public static boolean valid(Slot slot,String id){Item item=find(id);return id!=null&&(id.isEmpty()||item!=null&&item.slot==slot);}
    public static List<Item> in(Slot slot){return ITEMS.stream().filter(i->i.slot==slot).toList();}
}
