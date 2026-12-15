package ultrafps.pulse.phone.apps.doom;

import java.util.*;

/** Original cards, relics and encounters. Gameplay values live here rather than in the UI. */
public final class DungeonCatalog {
    public static final double ASCENSION_HP=.065,ASCENSION_STRENGTH=.2;
    public static final Set<String> FEATS=Set.of("first_battle","untouched","combo","poisoner","boss_1","boss_2","boss_3","victory","daily","ascender","collector");
    public record Card(String id,String name,int cost,int rarity,String kind,int power,int upgradedPower,int extra,int upgradedExtra,boolean exhaust,int unlock,String text) {
        public int power(boolean upgraded){return upgraded?upgradedPower:power;}
        public int extra(boolean upgraded){return upgraded?upgradedExtra:extra;}
    }
    public record Relic(String id,String name,int rarity,String text,int color){}
    /** Intent effects: burn, poison, weak, vulnerable, strength, regen, thorns, drain, or none. */
    public record Intent(String name,int damage,int hits,int block,String effect,int amount){}
    public record Enemy(String id,String name,int family,int hp,int armor,boolean elite,boolean boss,Intent[] pattern){}
    public record Hero(String name,String title,String description,String relic,String[] deck){}
    public static final Map<String,Card> CARDS;
    public static final Map<String,Relic> RELICS;
    public static final Map<String,Enemy> ENEMIES;
    public static final Hero[] HEROES={
        new Hero("Vanguard","Stand your ground","A sturdy starting shield and a direct attack deck.","stout",new String[]{"strike","strike","strike","strike","block","block","block","rally"}),
        new Hero("Alchemist","Let the embers spread","Your first attack each turn burns. Mix fire with poison.","lantern",new String[]{"strike","strike","strike","block","block","fire","poison","escape"}),
        new Hero("Wayfarer","Find an opening","A stronger first attack, quick cards and careful timing.","quiver",new String[]{"strike","strike","strike","block","block","escape","quick","critical"}),
        new Hero("Artificer","Build a living circuit","Every third skill restores energy. Unlock by winning a run.","coil",new String[]{"strike","strike","block","block","surge","chain","ward","scry"})
    };
    public static final String[][] REGIONS={
        {"mossling","pebble","tick","cinder","bat","slime","boar"},
        {"hound","knight","wisp","ghast","crab","scribe","stalker"},
        {"mite","watcher","shulk","wraith","thorn","prism","rift"}
    };
    public static final String[] ELITES={"sentinel","brute","keeper"},BOSSES={"golem","regent","architect"};
    private DungeonCatalog(){}
    private static void card(Map<String,Card> m,String id,String name,int cost,int rarity,String kind,int p,int u,int x,int ux,boolean exhaust,int unlock,String text){m.put(id,new Card(id,name,cost,rarity,kind,p,u,x,ux,exhaust,unlock,text));}
    private static Intent hit(String name,int amount,int hits){return new Intent(name,amount,hits,0,"none",0);}
    private static Intent effect(String name,int amount,int hits,String effect,int stacks){return new Intent(name,amount,hits,0,effect,stacks);}
    private static Intent guard(String name,int block,String effect,int stacks){return new Intent(name,0,0,block,effect,stacks);}
    private static void enemy(Map<String,Enemy> m,String id,String name,int family,int hp,int armor,boolean elite,boolean boss,Intent... pattern){m.put(id,new Enemy(id,name,family,hp,armor,elite,boss,pattern));}
    static{
        Map<String,Card> c=new LinkedHashMap<>();
        card(c,"strike","Iron Strike",1,0,"attack",8,11,0,0,false,0,"Deal {p} damage.");
        card(c,"block","Shield Block",1,0,"block",10,14,0,0,false,0,"Gain {p} block. Block absorbs damage this turn.");
        card(c,"fire","Fire Charge",1,0,"fire",6,9,3,4,false,0,"Deal {p} damage. Apply {x} Burn; Burn halves after each tick.");
        card(c,"poison","Poison Arrow",1,0,"poison",4,7,0,0,false,0,"Apply {p} Poison. It bypasses block, then decreases by 1.");
        card(c,"escape","Ender Escape",1,0,"draw",2,3,0,0,false,0,"Draw {p} cards.");
        card(c,"critical","Critical Strike",2,1,"critical",14,18,0,0,false,0,"Deal {p} damage. Double it against a weakened enemy.");
        card(c,"surge","Redstone Surge",0,1,"energy",2,3,0,0,true,0,"Gain {p} energy. Exhaust for this battle.");
        card(c,"diamond","Diamond Guard",2,1,"block",18,26,0,0,false,0,"Gain {p} block.");
        card(c,"regeneration","Regeneration",1,1,"regen",4,6,3,3,true,0,"Heal {p} HP at the start of your next {x} turns. Exhaust.");
        card(c,"quick","Quick Shot",0,0,"attack",4,7,0,0,true,0,"Deal {p} damage. Exhaust for this battle.");
        card(c,"rally","Battle Standard",1,1,"strength",2,3,0,0,false,0,"Gain {p} Strength for this battle. Each attack hit becomes stronger.");
        card(c,"weaken","Dust Cloud",1,0,"weaken",4,7,2,3,false,0,"Deal {p} damage. Apply {x} Weak; attacks deal 25% less.");
        card(c,"shatter","Armor Shatter",1,2,"pierce",10,15,0,0,false,1,"Deal {p} damage, ignoring armor and block.");
        card(c,"volley","Triple Volley",2,1,"volley",5,7,3,3,false,0,"Deal {p} damage {x} times. Strength helps every hit.");
        card(c,"frost","Frost Shard",1,0,"weaken",6,9,1,2,false,0,"Deal {p} damage. Apply {x} Weak.");
        card(c,"cleanse","Milk & Honey",1,1,"cleanse",6,10,0,0,false,0,"Remove all your debuffs and gain {p} block.");
        card(c,"ward","Copper Ward",0,0,"block",6,10,0,0,true,0,"Gain {p} block. Exhaust for this battle.");
        card(c,"fortify","Layered Plates",1,2,"plating",2,3,0,0,true,1,"Gain {p} Plating: that much block at the start of each turn. Exhaust.");
        card(c,"blood","Blood Spark",0,1,"blood",1,2,3,2,true,0,"Lose {x} HP. Gain {p} energy and draw 1 card. Exhaust.");
        card(c,"chain","Circuit Strike",1,1,"chain",5,8,2,2,false,0,"Deal {p} + {x} damage for each card played earlier this turn.");
        card(c,"echo","Echo Blade",2,2,"echo",2,2,0,0,true,1,"Repeat your last attack's printed power {p} times. Strength applies to each hit. Exhaust.");
        card(c,"mend","Golden Carrot",1,1,"heal",8,12,0,0,true,0,"Heal {p} HP. Exhaust for this battle.");
        card(c,"drain","Siphon Fang",1,2,"drain",8,12,3,2,false,1,"Deal {p} damage. Heal 1 HP per {x} HP actually removed.");
        card(c,"bramble","Bramble Armor",1,1,"thorns",8,12,3,4,true,0,"Gain {p} block and {x} Thorns. Thorns strike attackers. Exhaust.");
        card(c,"shout","Rattling Cry",0,0,"shout",1,2,0,0,true,0,"Apply {p} Weak to every enemy. Exhaust.");
        card(c,"storm","Flame Sweep",2,2,"storm",12,16,2,3,false,1,"Deal {p} damage to every enemy and apply {x} Burn.");
        card(c,"scry","Scout Ahead",1,1,"scry",2,3,6,8,false,0,"Draw {p} cards. Your next attack gains {x} damage.");
        card(c,"ironheart","Ironheart",2,2,"ironheart",8,12,1,2,true,1,"Gain {p} block, {x} Strength and {x} Plating. Exhaust.");
        card(c,"execute","Diamond Verdict",3,2,"execute",30,40,0,0,false,1,"Deal {p} damage. Double it below 30% enemy HP.");
        card(c,"voidpulse","Void Bloom",2,2,"voidpulse",4,6,1,2,true,1,"Apply {p} Poison and {x} Weak to every enemy. Exhaust.");
        card(c,"secondwind","Scrap Shield",1,1,"scrap",3,4,0,0,false,0,"Gain {p} block for each card currently in your discard pile.");
        card(c,"meteor","Falling Star",3,3,"storm",24,32,5,7,true,2,"Deal {p} damage to all enemies and apply {x} Burn. Exhaust.");
        card(c,"phoenix","Phoenix Feather",2,3,"phoenix",15,22,0,0,true,2,"Heal {p} HP and remove your Burn. Exhaust.");
        card(c,"entangle","Tangle Roots",1,1,"entangle",2,3,2,3,false,0,"Apply {p} Weak and {x} Vulnerable. Vulnerable takes 50% more attack damage.");
        card(c,"glimmer","Bottled Glimmer",0,2,"glimmer",1,2,1,1,true,1,"Draw {p}. Your next paid skill costs 1 less energy. Exhaust.");
        card(c,"bastion","Obsidian Bastion",3,3,"bastion",30,40,0,0,false,2,"Gain {p} block. Keep half your remaining block next turn.");
        card(c,"ascend","Ancestral Banner",1,3,"ancestral",2,3,3,3,true,2,"Gain {p} Strength, plus 1 for every {x} relics carried. Exhaust.");
        card(c,"purity","Clear Water",0,1,"purity",1,2,0,0,true,0,"Remove your debuffs and draw {p}. Exhaust.");
        card(c,"revenge","Rebound Hammer",1,1,"revenge",8,11,12,16,false,0,"Deal {p} damage plus HP lost in the last enemy turn, up to +{x}.");
        CARDS=Collections.unmodifiableMap(c);
        Map<String,Relic> r=new LinkedHashMap<>();
        r.put("stout",new Relic("stout","Stout Charm",0,"Start each battle with 7 block.",0x8caac4));
        r.put("lantern",new Relic("lantern","Ember Lantern",0,"Your first attack each turn applies 2 Burn.",0xe7aa61));
        r.put("quiver",new Relic("quiver","Feather Quiver",0,"Your first attack each turn gains 3 damage.",0x8dc7ae));
        r.put("coil",new Relic("coil","Copper Coil",0,"Every third skill played in battle gives 1 energy.",0xc08c66));
        r.put("bread",new Relic("bread","Warm Bread",0,"Heal 5 HP after each battle.",0xe1ba73));
        r.put("buckler",new Relic("buckler","Iron Buckler",1,"Start every turn with 2 extra block.",0x9cafbf));
        r.put("sun",new Relic("sun","Sun Amulet",1,"Gain 15 maximum HP and heal 15 when found.",0xf1cc68));
        r.put("core",new Relic("core","Charged Core",2,"Gain 1 energy each turn. Enemies start with 1 extra Strength.",0xe78b82));
        r.put("ink",new Relic("ink","Scholar's Ink",1,"Draw 1 extra card each turn.",0xa797d3));
        r.put("glass",new Relic("glass","Glass Blade",2,"Start battles with 3 Strength. Lose 10 maximum HP when found.",0x9bddde));
        r.put("vial",new Relic("vial","Venom Vial",1,"Each attack card applies 1 Poison to its target.",0x9fbf72));
        r.put("kettle",new Relic("kettle","Camp Kettle",0,"Rest heals 8 more HP. Upgrading at camp also heals 10.",0xd99b7e));
        r.put("lens",new Relic("lens","Salvage Lens",1,"All shop prices are 20% lower.",0x84b9c7));
        r.put("apple",new Relic("apple","Golden Apple",2,"Once per run, survive lethal damage with 25 HP.",0xe9c165));
        r.put("crown",new Relic("crown","Thorn Crown",1,"Start battles with 2 Thorns.",0x83a77a));
        r.put("waystone",new Relic("waystone","Mossy Waystone",0,"Heal 15 additional HP when reaching a new floor.",0x91b9a0));
        RELICS=Collections.unmodifiableMap(r);
        Map<String,Enemy> e=new LinkedHashMap<>();
        enemy(e,"mossling","Mossling",0,28,0,false,false,hit("Root jab",6,1),guard("Gather moss",5,"regen",2),effect("Bramble lunge",9,1,"vulnerable",1));
        enemy(e,"pebble","Pebble Guard",1,38,1,false,false,guard("Stone wall",9,"none",0),hit("Hammer fist",9,1),hit("Gravel shower",4,2));
        enemy(e,"tick","Venom Tick",2,25,0,false,false,effect("Toxic bite",5,1,"poison",3),hit("Scuttle strike",8,1));
        enemy(e,"cinder","Cinder Sprite",3,24,0,false,false,effect("Sparks",4,1,"burn",2),effect("Ash puff",7,1,"weak",1));
        enemy(e,"bat","Tunnel Bat",4,23,0,false,false,hit("Wing buffet",3,2),guard("Hang back",4,"heal",4),hit("Dive",10,1));
        enemy(e,"slime","Moss Cube",5,37,0,false,false,hit("Slap",7,1),guard("Jelly shell",7,"regen",2),hit("Big bounce",10,1));
        enemy(e,"boar","Bramble Boar",6,42,0,false,false,guard("Stamp",0,"strength",2),hit("Tusks",12,1),effect("Charge",8,1,"vulnerable",1));
        enemy(e,"sentinel","Copper Sentinel",7,70,2,true,false,guard("Shield array",12,"none",0),effect("Dulling strike",12,1,"weak",1),hit("Twin cleave",7,2));
        enemy(e,"hound","Ash Hound",8,43,0,false,false,effect("Cinder bite",9,1,"burn",2),hit("Pounce",13,1));
        enemy(e,"knight","Basalt Knight",9,55,3,false,false,guard("Raise visor",14,"none",0),hit("Heavy cut",16,1),hit("Twin cut",7,2));
        enemy(e,"wisp","Blaze Wisp",10,36,0,false,false,effect("Fire darts",5,2,"burn",2),guard("Kindle",0,"strength",2),hit("Flare",15,1));
        enemy(e,"ghast","Ghast Bud",11,42,0,false,false,guard("Inhale",0,"none",0),hit("Fireball",22,1),effect("Soot sigh",0,0,"weak",2));
        enemy(e,"crab","Magma Crab",12,60,2,false,false,guard("Hot shell",15,"thorns",2),hit("Pincer",14,1),effect("Molten splash",8,1,"burn",3));
        enemy(e,"scribe","Soot Scribe",13,39,0,false,false,effect("Cursed ink",0,0,"poison",3),guard("Torn page",10,"none",0),effect("Black quill",12,1,"weak",2));
        enemy(e,"stalker","Ember Stalker",14,45,0,false,false,effect("Expose",10,1,"vulnerable",2),hit("Flame claws",8,2));
        enemy(e,"brute","Obsidian Brute",15,88,4,true,false,guard("Harden",12,"strength",2),hit("Slam",19,1),hit("Ruin",10,2));
        enemy(e,"mite","Rift Mite",16,52,0,false,false,effect("Rift bite",6,2,"poison",3),hit("Blink strike",16,1));
        enemy(e,"watcher","Crystal Watcher",17,63,3,false,false,guard("Facet wall",15,"none",0),hit("Prismatic ray",17,1),effect("Dazzle",7,1,"weak",2));
        enemy(e,"shulk","Shulk Bud",18,49,1,false,false,effect("Seeking bolt",14,1,"vulnerable",1),guard("Seal shell",10,"thorns",3),hit("Double bolt",8,2));
        enemy(e,"wraith","Echo Wraith",19,58,0,false,false,hit("Echoes",6,3),guard("Reform",5,"heal",8),effect("Dread",10,1,"drain",1));
        enemy(e,"thorn","Void Thorn",20,56,0,false,false,guard("Thorn crown",10,"thorns",4),effect("Bitter bloom",10,1,"poison",4),hit("Whip",17,1));
        enemy(e,"prism","Prism Moth",21,44,0,false,false,effect("Moon dust",0,0,"weak",2),hit("Wing blades",9,2),guard("Glass cocoon",12,"regen",3));
        enemy(e,"rift","Rift Scout",22,57,1,false,false,effect("Starve the spark",9,1,"drain",1),hit("Rift knife",18,1),effect("Expose",8,1,"vulnerable",2));
        enemy(e,"keeper","Rune Keeper",23,105,3,true,false,guard("Rune circle",17,"strength",2),effect("Unravel",13,1,"drain",1),hit("Ancient verdict",9,3));
        enemy(e,"golem","The Gate Golem",24,120,1,false,true,hit("Gate crusher",14,1),guard("Raise the gate",16,"strength",1),hit("Stone fists",7,2));
        enemy(e,"regent","The Cinder Regent",25,175,0,false,true,effect("Royal embers",7,2,"burn",3),guard("Molten throne",14,"heal",8),hit("Crownfall",24,1),guard("Fan the flames",0,"strength",3));
        enemy(e,"architect","The End Architect",26,235,2,false,true,effect("Rift tax",13,1,"drain",1),guard("Rewrite",17,"regen",2),effect("Unmake",10,2,"weak",2),effect("Event horizon",17,1,"vulnerable",2));
        ENEMIES=Collections.unmodifiableMap(e);
    }
    public static boolean attack(Card card){return Set.of("attack","fire","critical","weaken","pierce","volley","chain","echo","drain","storm","execute","revenge").contains(card.kind);}
    public static String description(Card card,boolean upgraded){return card.text.replace("{p}",Integer.toString(card.power(upgraded))).replace("{x}",Integer.toString(card.extra(upgraded)));}
    public static String rarity(int rarity){return new String[]{"Common","Uncommon","Rare","Legendary"}[Math.clamp(rarity,0,3)];}
}
