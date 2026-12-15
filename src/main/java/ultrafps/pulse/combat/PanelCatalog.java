package ultrafps.pulse.combat;
import java.util.Locale;
import java.util.Set;
import ultrafps.pulse.Module;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
/** Views over the same module instances, keeping toggles and settings shared. */
public final class PanelCatalog {
    public static final String[] LABELS={"ALL","HUD","CAMERA","PVP","SURVIVAL","MOVEMENT","CHEATS","FUN","FPS BOOST"};
    private static final Module.Cat[] CATEGORIES={null,Module.Cat.HUD,Module.Cat.CAMERA,Module.Cat.PVP,Module.Cat.SURVIVAL,null,null,null,Module.Cat.FPS};
    private static final Set<String> MOVEMENT=Set.of("nofall","spider","flight","airjump","movespeed","jesus","inventorymove","scaffold","freecam","freelook","togglesprint","togglesneak","tacspeed","aircurve","stepassist","dolphinhop","parkour","dash","wallkick","glider","chargedleap","voidguard");
    private static final Set<String> FUN=Set.of("superspear","superpearl","railgun","macros","spider","tacspeed","aircurve","stepassist","dolphinhop","parkour","freecam","freelook","lootbeams","projectilepreview","dash","wallkick","glider","chargedleap");
    private static final Set<String> CHEATS=Set.of("superspear","superpearl","railgun","criticalmass","macros","comboassist","spinassist","aimassist","autohit","attributeswap","silentaim","backslap","attackreach","shieldbreaker","autototem","autotrap","falldefense","autocrystal","anticrystal","autoanchor","autotool","hotbarrefill","missguard","nuker","stashfinder","blockesp","entityesp","playeresp","esp","tracers","seedfinder","fullbright","impactcanopy","projectileguard","autocleanse","disarmrecover","gemintel");
    private PanelCatalog() {}
    public static Module.Cat category(int panel){return CATEGORIES[panel];}
    public static Item icon(int panel){return switch(panel){
        case 1->Items.ITEM_FRAME;case 2->Items.SPYGLASS;case 3->Items.IRON_SWORD;case 4->Items.MAP;
        case 5->Items.FEATHER;case 6->Items.ENDER_EYE;case 7->Items.FIREWORK_ROCKET;case 8->Items.REDSTONE;default->Items.REDSTONE_LAMP;};}
    public static boolean includes(int panel,Module module){return switch(panel){
        case 0->true;case 5->MOVEMENT.contains(module.id);case 6->module.id.equals("antiantixray")||module.id.equals("clearscreen")||CHEATS.contains(module.id)||MOVEMENT.contains(module.id);
        case 7->module.id.equals("phone")||module.id.equals("pulsevoice")||module.id.equals("emeraldascension")||module.id.equals("chess")||FUN.contains(module.id);default->module.in(category(panel));};}
    public static boolean matches(int panel,Module module,String search){
        String term=search.trim().toLowerCase(Locale.ROOT);
        return includes(panel,module)&&(term.isEmpty()||module.name.toLowerCase(Locale.ROOT).contains(term)||module.desc.toLowerCase(Locale.ROOT).contains(term));
    }
}
