package ultrafps.pulse.phone.apps.beddefense;

import java.util.*;

/** All balance numbers and content live here; resource order is iron, gold, diamond, emerald. */
public final class BedCatalog {
    private BedCatalog(){}
    public static final int SIZE=17,CELLS=SIZE*SIZE,MAX_ENEMIES=400,MAX_PROJECTILES=1600,MAX_TOWERS=100;
    public static final double STEP=.05,MAX_MONEY=1e120;
    public static final String[] MONEY={"Iron","Gold","Diamond","Emerald"};
    public static final int[] MONEY_COLORS={0xb8c9ce,0xe3b95b,0x70d8e9,0x65cb9b};
    public static final double[] GENERATOR_SECONDS={1.5,6,20,45};
    public static final double[][] GENERATOR_COST={{35,0,0,0},{60,5,0,0},{120,20,0,0},{0,40,12,0}};
    public record Block(String name,double hp,double[] cost,int color,boolean blastProof,double fire,double armor){}
    public static final Block[] BLOCKS={
        new Block("Wool",50,cost(4,0,0,0),0xcdd5e3,false,1.3,1),new Block("Wood",160,cost(0,4,0,0),0xa27a47,false,2,1),
        new Block("End stone",300,cost(24,0,0,0),0xd5d5a0,false,.6,.75),new Block("Blast glass",100,cost(35,0,0,0),0x9fdce4,true,1,1),
        new Block("Iron block",650,cost(0,12,0,0),0xb4c6cf,false,.5,.8),new Block("Obsidian",1800,cost(0,0,0,4),0x51406d,false,.25,.35)};
    public record Tower(String name,double damage,double cooldown,double range,double radius,double[] cost,int color,String role,String a,String aHelp,String b,String bHelp,int unlock){}
    public static final Tower[] TOWERS={
        new Tower("Archer",12,.8,7,0,cost(60,0,0,0),0x97ba72,"Reliable arrows.","Sniper","+4 range, 2.2× damage, armor piercing; +50% boss damage; 30% slower.","Multishot","Three arrows, 25% faster; each deals 65% damage.",0),
        new Tower("Crossbow",35,1.8,10,0,cost(100,5,0,0),0xb79766,"Long-range bolts.","Ballista","3× damage and +3 range; 40% slower, ignores armor.","Repeater","Two bolts at 80% damage; 35% faster.",20),
        new Tower("Dispenser",5,.15,5,0,cost(180,0,0,0),0x9ca3b1,"Fast, light shots.","Piercing nails","Arrows ignore armor and deal 40% extra damage.","Scattershot","Three targets at 70% damage; +1 range.",40),
        new Tower("Fireball",60,3,8,2.5,cost(150,15,0,0),0xef9d5b,"Explosive area damage.","Inferno","Adds 4 seconds of burn; +1 blast radius.","Meteor","2.6× impact damage and +2 range; 50% slower.",65),
        new Tower("Frost",8,.6,7,0,cost(120,8,0,0),0x91dce8,"35% slow; strongest slow wins.","Absolute zero","60% slow; every third hit freezes for 1 second.","Shatter","Chilled foes take 30% more damage; their deaths cause a 45-damage blast.",40),
        new Tower("TNT catapult",180,5,12,3,cost(0,30,0,0),0xe5776d,"Heavy area damage.","Siege shells","Double damage; armor piercing; +2 range.","Cluster bombs","+2 blast radius and 30% faster; 20% lower damage.",85),
        new Tower("Lightning",45,1.5,8,0,cost(0,0,8,0),0xb6a4ee,"Chains to four enemies.","Storm chain","Chains to eight; every hit slows 30%.","Thunder spear","Triple damage and stuns the primary target for .4 seconds.",120),
        new Tower("Golem station",28,8,7,0,cost(200,20,0,0),0xc9d0bd,"Summons at most two interceptors.","Sentinels","Three golems; double HP and 35% stronger attacks.","Juggernauts","Two armored golems; cleaving attacks and 2.4× damage.",150),
        new Tower("Beacon",0,1,6,0,cost(0,0,10,0),0x8ce2c3,"Non-stacking +20% tower damage.","War beacon","Aura becomes +45% damage; +2 radius.","Time beacon","+20% damage and 25% faster nearby attacks.",180),
        new Tower("End crystal",650,8,9,3.5,cost(0,0,0,12),0xdb9be2,"Late-game explosive power.","Singularity","Pulls foes into its blast; +2 radius.","Annihilation","3× damage versus bosses and armored enemies.",250),
        new Tower("Guardian laser",100,.2,9,0,cost(0,0,0,15),0x7ad8bd,"100 DPS; ramps to 3× on one foe.","Focus lens","Ramps to 6×; +2 range; full armor penetration.","Prism","Two beams; each deals 75% damage.",300),
        new Tower("Repair station",14,1,5,0,cost(150,10,0,0),0xb2d38a,"Repairs 14 HP per iron; no bed repair in combat.","Mason","Twice the repair amount per iron and +2 range.","Emergency ward","Repairs three targets at once; 20% less repair per target.",100)};
    public record Enemy(String name,double hp,double speed,double damage,double cooldown,int budget,double armor,boolean player,boolean fly,boolean boss,int color,String mechanic){}
    public static final Enemy[] ENEMIES={
        new Enemy("Zombie",60,1.2,8,1,3,0,false,false,false,0x7eaa70,"basic"),new Enemy("Baby zombie",35,3.5,5,.8,3,0,false,false,false,0x8bba61,"rush"),
        new Enemy("Skeleton",80,1.4,10,1.5,5,0,false,false,false,0xe3dbc2,"ranged"),new Enemy("Spider",110,2.8,9,.9,6,0,false,false,false,0x896b82,"climb"),
        new Enemy("Creeper",90,1.5,140,2,7,0,false,false,false,0x8fc97a,"explode"),new Enemy("Armored zombie",350,1,16,1.2,11,.4,false,false,false,0x9cb2b6,"armor"),
        new Enemy("Enderman",220,2,16,1.2,12,0,false,false,false,0x715894,"teleport"),new Enemy("Witch",180,1.1,9,2,14,0,false,false,false,0xb08ac9,"healer"),
        new Enemy("Blaze",250,1.8,22,1.6,15,0,false,true,false,0xf1ad55,"fire"),new Enemy("Piglin brute",700,1.3,55,1.4,22,.15,false,false,false,0xd7ac88,"breaker"),
        new Enemy("Ravager",2500,.8,100,1.8,50,.2,false,false,true,0x9993a1,"knockback"),new Enemy("Warden",15000,.65,220,2,180,.25,false,false,true,0x478f99,"disable"),
        new Enemy("Rusher",90,3.1,12,.9,7,.05,true,false,false,0xe07c77,"rush"),new Enemy("Miner",260,1.6,35,.8,14,.12,true,false,false,0x73c8dc,"miner"),
        new Enemy("TNT rusher",160,2.3,210,2.5,17,.05,true,false,false,0xe79c76,"tnt"),new Enemy("Bridger",210,1.9,16,1,15,.1,true,false,false,0x739ed0,"bridge"),
        new Enemy("Archer raider",150,1.5,24,1.2,13,.05,true,false,false,0xbaa178,"ranged"),new Enemy("Tank",1400,.85,28,1.2,34,.55,true,false,false,0x879aaf,"tank"),
        new Enemy("Support raider",330,1.5,12,1.5,22,.1,true,false,false,0x75cba5,"support"),new Enemy("Endgame raider",2400,2.3,85,.85,65,.4,true,false,false,0x85dce7,"adaptive"),
        new Enemy("Veil walker",420,2.2,25,1,20,.1,false,false,false,0x9c88bd,"invisible"),new Enemy("Magma burster",900,1.15,190,2.2,28,.2,false,false,false,0xdf7d54,"fireexplode"),
        new Enemy("Sky phantom",650,2.9,30,1,25,.05,false,true,false,0x98a9dc,"dive"),new Enemy("Ancient Warden",24000,.75,300,1.6,250,.35,false,false,true,0x7d91c5,"ancient")};
    public record Trap(String name,double[] cost,double cooldown,int uses,int color,String help){}
    public static final Trap[] TRAPS={new Trap("Cobweb",cost(12,0,0,0),7,8,0xd8ded7,"70% slow for 3 seconds."),new Trap("Ice",cost(18,0,0,0),5,12,0x91d8e9,"55% slow and a short sideways slide."),new Trap("Slime launcher",cost(25,3,0,0),9,7,0x99d187,"Launches enemies three blocks back."),new Trap("Piston",cost(35,4,0,0),6,10,0xafa17c,"Pushes foes away from the bed."),new Trap("Lava",cost(0,8,0,0),4,10,0xeb8b55,"Burns for 20 damage/s for 4 seconds."),new Trap("Frost mine",cost(0,5,1,0),8,6,0xbce5ef,"Freezes nearby foes for 1.8 seconds."),new Trap("TNT mine",cost(0,10,0,0),10,4,0xe9867c,"180 explosion damage in a 2.5 radius."),new Trap("Alarm",cost(10,2,0,0),6,20,0xead38a,"Reveals concealed enemies and marks them for 25% extra damage."),new Trap("Weakness",cost(0,6,1,0),7,10,0xbba0d9,"Halves enemy damage for 5 seconds.")};
    public static final String[] TEAM={"Sharpness","Protection","Haste","Forge","Regeneration","Extended range","Salvage","Reinforced bed"};
    public static final String[] TEAM_HELP={"+10% tower damage per level.","+15% block HP per level, including existing blocks.","+8% attack rate per level.","+12% generator production per level.","Heal 2 HP/s per level between waves.","+5% tower range per level.","+15% enemy drops per level.","+40% maximum bed HP per level, healing the added HP."};
    public static final int[] TEAM_MAX={20,20,15,15,10,10,15,20};
    public static final String[] MAP_NAMES={"Single Bridge","Crossroads","Twin Islands","Fortress","Sky Ring","Nether Fortress","End Islands"};
    public static final int[] MAP_XP={0,40,100,180,300,450,650};
    public static final String[] DIFFICULTIES={"Easy","Normal","Hard","Nightmare","Endless"};
    public static final double[] DIFFICULTY={.65,1,1.35,1.85,1};
    public static final String[] CHALLENGES={"Double enemy speed","Half production","Flying only","Players only","Small building area","No drops","One tower type"};
    public static final String[] TARGETS={"First","Last","Strongest","Weakest","Closest","Flying","Players","Bosses"};
    public static double[] cost(double i,double g,double d,double e){return new double[]{i,g,d,e};}
    public static double[] scale(double[] c,double n){double[] out=c.clone();for(int i=0;i<4;i++)out[i]=Math.ceil(out[i]*n);return out;}
    public static String price(double[] c){StringJoiner s=new StringJoiner(" · ");for(int i=0;i<4;i++)if(c[i]>0)s.add(format(c[i])+" "+MONEY[i]);return s.length()==0?"Free":s.toString();}
    public static String format(double n){if(n>=1e9)return String.format(Locale.ROOT,"%.2e",n);if(n>=1e6)return String.format(Locale.ROOT,"%.1fM",n/1e6);if(n>=10000)return String.format(Locale.ROOT,"%.1fk",n/1000);return Long.toString((long)n);}
    public static double hpScale(int wave){return Math.pow(1.075,Math.min(3000,Math.max(0,wave-1)));}
    public static double damageScale(int wave){return Math.pow(1.045,Math.min(3000,Math.max(0,wave-1)));}
    public static double budget(int wave){return 10+wave*3+Math.pow(wave,1.35);}
}
