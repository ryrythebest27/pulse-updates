package ultrafps.pulse.phone.apps.blockymon;

import java.util.*;

/** Original creatures, balanced ten-element matchups and all numeric game definitions. */
public final class BlockymonCatalog {
    public static final String[] TYPES={"Fire","Water","Nature","Earth","Ice","Electric","Shadow","Light","Metal","Void"};
    public static final int[] COLORS={0xeb815a,0x5ea9dc,0x81b65c,0xb79769,0x8eced4,0xe5c55f,0x8c78b5,0xe9d79a,0x929fae,0xb08bd0};
    public static final String[] REGIONS={"Grasslands","Lantern Forest","Sunstone Desert","Coral Ocean","Frozen Mountains","Volcanic Caverns","Crystal Mines","Void Dimension"};
    public static final int[] REGION_LEVEL={4,12,21,30,40,50,62,75},CHAMPION_LEVEL={8,16,25,34,44,54,66,80};
    public static final String[] CHAMPIONS={"Mira the Gardener","Rowan the Pathfinder","Sola the Sandwright","Marin the Tidekeeper","Niva the Trailbreaker","Cinder the Forgemaster","Aster the Geologist","Echo the Gatekeeper"};
    public static final String[] PASSIVES={"Warmth","Tidal Guard","Sunleaf","Quarryhide","Frost Veil","Static Core","Twilight","Radiance","Tempered","Riftborn","Hunter","Thorns","Quickstep","Mender","Focus","Reservoir","Last Stand","Symbiosis"};
    public static final String[] PASSIVE_HELP={"Fire attacks restore 2 energy once per turn.","The first hit after switching deals 25% less damage.","Nature attacks heal 5% maximum HP.","Physical damage is reduced by 12%.","Ice attacks apply one turn of Weakness.","Taking a hit gives 1 energy.","Attacks gain 20% power against a status-afflicted enemy.","Heal 3% maximum HP at the end of every turn.","Cannot be Weakened.","The first successful attack after switching ignores resistance.","Deal 15% more damage to enemies below half HP.","Return 8% maximum HP damage after a physical hit.","Speed is 15% higher.","Healing moves are 35% stronger.","Accuracy is 10 percentage points higher.","Start battles with 10 energy.","Deal 25% more damage below one-third HP.","Regeneration also restores 1 energy."};
    public record Species(String id,String name,int family,int stage,int region,int type,int second,int rarity,int hp,int attack,int defense,int special,int resistance,int speed,int passive,String next,int evolveLevel){}
    public record Move(String id,String name,int type,int power,int accuracy,int cost,boolean special,String effect,int amount,String help){}
    public record Item(String id,String name,int cost,String help){}
    public static final Map<String,Species> SPECIES;
    public static final Map<String,Move> MOVES;
    public static final List<Item> ITEMS=List.of(new Item("berry","Heartberry",25,"Restore 40% maximum HP; three support items per battle."),new Item("remedy","Clearleaf",18,"Remove all statuses from the active creature."),new Item("revive","Glow Seed",65,"Revive a fainted teammate with 35% HP outside battle."),new Item("bond","Bondberry",12,"Invite a weakened wild creature to join you."));
    public static final String[] HELD={"None","Power Charm","Guard Shell","Speed Feather","Dew Pendant","Lucky Prism","Battery Pebble"};
    public static final String[] HELD_HELP={"No held item.","Attacks deal 10% more damage.","Incoming damage is reduced by 10%.","Speed is 12% higher.","Heal 3% HP at the end of each turn.","Critical-hit chance increases from 1/16 to 1/8.","Recover one extra energy each turn."};
    private static final String[][] NAMES={
        {"Embercub","Flarelynx","Solarmane"},{"Brookfin","Rivertail","Tidewarden"},{"Budlet","Bramblehart","Grovekeeper"},
        {"Pebblit","Cragback","Terradon"},{"Frostpup","Frostfang","Glacierhowl"},{"Sparknub","Voltstone","Stormcitadel"},
        {"Duskit","Gloomtail","Nightweaver"},{"Glimmeroo","Halofox","Dawnguard"},{"Cogmite","Gearclaw","Ironmantle"},
        {"Voidling","Riftling","Astraloom"},{"Cinderbeak","Blazewing","Pyrocrest"},{"Mosshell","Fernfort","Verdantress"},
        {"Skitterock","Dunescuttler","Monolithrax"},{"Pearlbit","Coralume","Reeforacle"},{"Snowmote","Icetern","Auroraven"},
        {"Glimspore","Luxcap","Luminarch"},{"Ferronib","Magnetusk","Titanrail"},{"Shadeseed","Vesperoot","Eclipsetree"}
    };
    private static final int[] FAMILY_TYPE={0,1,2,3,4,5,6,7,8,9,0,2,3,1,4,7,8,6};
    private static final int[] FAMILY_SECOND={-1,-1,-1,-1,-1,8,-1,-1,-1,6,7,3,8,7,7,2,5,9};
    private static final int[] FAMILY_REGION={0,0,0,0,4,6,1,1,6,7,5,1,2,3,4,3,6,7};
    // Every type has exactly two weaknesses, strengths and resistances in the attack table.
    private static final int[][] STRONG={{2,4},{0,3},{1,3},{5,8},{2,9},{1,8},{7,5},{6,9},{4,7},{0,6}};
    private static final int[][] RESIST={{1,3},{2,5},{0,4},{1,2},{0,8},{3,6},{9,2},{8,0},{3,5},{7,4}};
    static{
        LinkedHashMap<String,Move> moves=new LinkedHashMap<>();
        String[][] labels={{"Flame Bite","Ember Burst","Heat Up","Firestorm"},{"Bubble Tap","Tidal Crash","Water Mantle","Ocean Pulse"},{"Thorn Jab","Leaf Spiral","Root Rest","Canopy Crash"},{"Stone Fist","Quake Ring","Fortify","Fault Break"},{"Ice Claw","Frost Breath","Snow Barrier","Blizzard"},{"Spark","Thunder Crash","Overcharge","Chain Flash"},{"Shade Claw","Shadow Pulse","Rift Step","Midnight Fall"},{"Gleam Tap","Dawn Beam","Warm Light","Radiant Lance"},{"Rivet Rush","Steel Wave","Static Shield","Rail Breaker"},{"Void Touch","Energy Drain","Gravity Well","Dimensional Collapse"}};
        for(int t=0;t<10;t++){
            put(moves,"t"+t+"a",labels[t][0],t,40,100,2,false,"",0,"Reliable physical attack.");
            String effect=switch(t){case 0->"burn";case 1->"weak";case 2->"poison";case 3->"slow";case 4->"freeze";case 5->"stun";case 6->"weak";case 7->"cleanse";case 8->"break";default->"drain";};
            put(moves,"t"+t+"b",labels[t][1],t,t==9?50:60,92,3,true,effect,t==9?100:30,effect.equals("drain")?"Heal 40% of damage dealt.":"30% chance of the shown secondary effect.");
            String utility=switch(t){case 0->"attack";case 1->"guard";case 2->"regen";case 3->"defense";case 4->"guard";case 5->"surge";case 6->"evade";case 7->"heal";case 8->"defense";default->"slow";};
            put(moves,"t"+t+"c",labels[t][2],t,0,100,2,true,utility,utility.equals("heal")?30:2,"Use Details to see the exact status or stat change.");
            put(moves,"t"+t+"d",labels[t][3],t,t==9?110:90,t==9?80:78,5,true,t==9?"cooldown":"",0,"High power; limited accuracy. Dimensional Collapse needs one resting turn afterwards.");
        }
        put(moves,"charge","Second Wind",-1,0,100,0,true,"charge",4,"Gain 4 energy and heal 3% HP.");
        put(moves,"poison","Spore Dart",2,20,95,2,true,"poison",100,"Apply Poison for four turns.");
        put(moves,"cleanse","Clear Mind",7,0,100,1,true,"cleanse",100,"Remove all your statuses; gain 1 energy.");
        put(moves,"regen","Regeneration",2,0,100,3,true,"regen",3,"Heal 8% HP at the end of the next three turns.");
        put(moves,"break","Crack Armor",8,35,100,2,false,"break",100,"Lower both enemy defenses by one stage.");
        put(moves,"critical","Opening Strike",6,55,95,3,false,"critical",0,"Double power against a Weakened enemy.");
        MOVES=Collections.unmodifiableMap(moves);
        LinkedHashMap<String,Species> species=new LinkedHashMap<>();
        for(int f=0;f<NAMES.length;f++)for(int stage=0;stage<3;stage++){
            int hp=44+(f%4)*7+stage*17,atk=42+(f*7%25)+stage*15,def=38+(f*11%25)+stage*15,sp=40+(f*13%25)+stage*15,res=38+(f*17%25)+stage*15,speed=36+(f*19%33)+stage*12;
            String id="f"+f+"s"+stage;int second=stage==0&&f>=10?-1:FAMILY_SECOND[f];
            species.put(id,new Species(id,NAMES[f][stage],f,stage,FAMILY_REGION[f],FAMILY_TYPE[f],second,Math.min(3,(f>=10?1:0)+stage/2),hp,atk,def,sp,res,speed,f,stage<2?"f"+f+"s"+(stage+1):"",stage==0?18:stage==1?36:0));
        }
        String[] legendary={"Calyxion","Dunestar","Abyssalith","Borealisk","Crucibloom","Parallax"};int[] primary={2,3,1,4,0,9},secondary={7,8,6,5,2,7},region={1,2,3,4,5,7};
        for(int i=0;i<6;i++){String id="legend"+i;species.put(id,new Species(id,legendary[i],18+i,2,region[i],primary[i],secondary[i],4,95,91,94,98,95,90,9+i,"",0));}
        SPECIES=Collections.unmodifiableMap(species);
    }
    private static void put(Map<String,Move> m,String id,String name,int t,int power,int accuracy,int cost,boolean special,String effect,int amount,String help){m.put(id,new Move(id,name,t,power,accuracy,cost,special,effect,amount,help));}
    public static Species species(String id){Species s=SPECIES.get(id);if(s==null)throw new IllegalArgumentException("Unknown Blockymon");return s;}
    public static Move move(String id){Move m=MOVES.get(id);if(m==null)throw new IllegalArgumentException("Unknown move");return m;}
    public static double effectiveness(int attack,int defense){if(attack<0||defense<0)return 1;for(int t:STRONG[attack])if(t==defense)return 2;for(int t:RESIST[attack])if(t==defense)return .5;return 1;}
    public static double effectiveness(int type,Species target){return effectiveness(type,target.type)*effectiveness(type,target.second);}
    public static String types(Species s){return TYPES[s.type]+(s.second<0?"":" / "+TYPES[s.second]);}
    public static String rarity(int r){return new String[]{"Common","Uncommon","Rare","Epic","Legendary"}[r];}
    public static List<String> learnset(Species s,int level){
        ArrayList<String> ids=new ArrayList<>(List.of("t"+s.type+"a","t"+s.type+"b","t"+s.type+"c"));
        if(level>=12)ids.add("t"+s.type+"d");if(s.second>=0){ids.add("t"+s.second+"a");if(level>=22)ids.add("t"+s.second+"b");if(level>=35)ids.add("t"+s.second+"c");}
        ids.add("charge");if(s.family%3==0&&level>=15)ids.add("critical");if(s.family%3==1&&level>=15)ids.add("break");if(s.family%3==2&&level>=15)ids.add("regen");if(level>=25)ids.add("cleanse");return ids;
    }
    public static String effectHelp(Move m){return switch(m.effect){case "burn"->"Burn: lose 5% maximum HP after acting for 4 turns; physical damage ×0.8.";case "poison"->"Poison: lose 7% maximum HP after acting for 4 turns.";case "freeze"->"Freeze: 60% chance to miss the next action; expires after 2 actions.";case "stun"->"Stun: 35% chance to miss the next action; expires after 2 actions.";case "weak"->"Weakness: outgoing damage ×0.75 for 3 actions.";case "slow"->"Enemy Speed −1 stage.";case "break"->"Enemy Defense and Special Defense −1 stage.";case "attack"->"Attack and Special Attack +1 stage.";case "defense"->"Defense and Special Defense +1 stage.";case "surge"->"Speed and Special Attack +1 stage; gain 1 energy.";case "guard"->"Take 45% less damage until your next action.";case "evade"->"Evasion +1 stage (5 percentage points per stage).";case "regen"->"Regeneration heals 8% maximum HP for three actions.";case "heal"->"Restore 30% maximum HP.";case "cleanse"->"Remove your harmful statuses; gain 1 energy.";case "charge"->m.help;default->m.help;};}
}
