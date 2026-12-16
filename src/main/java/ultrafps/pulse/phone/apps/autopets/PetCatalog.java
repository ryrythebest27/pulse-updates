package ultrafps.pulse.phone.apps.autopets;

import java.util.*;

/** Original creatures and transparent, finite ability rules. */
public final class PetCatalog {
    public record Species(String id,String name,int tier,int attack,int health,int color,String shape,String trigger,String rule){}
    public record Food(String id,String name,int tier,String rule){}
    public static final LinkedHashMap<String,Species> PETS=new LinkedHashMap<>();
    public static final LinkedHashMap<String,Food> FOODS=new LinkedHashMap<>();
    static{
        pet("mossling","Mossling",1,2,3,0x71b768,"sprout","Buy","Give two random friends +L health.");
        pet("pebble_pup","Pebble Pup",1,3,2,0x9b9baf,"dog","Faint","Give one random friend +2L attack and +L health.");
        pet("copper_wren","Copper Wren",1,2,2,0xcd916b,"bird","Sell","Earn L extra shop gold. Selling normally gives your level in gold.");
        pet("sprout_slime","Sprout Slime",1,1,3,0x82c59c,"slime","Hurt","After surviving damage, gain +2L attack. Three times per battle.");
        pet("wax_bee","Wax Bee",1,2,2,0xf0c563,"bee","Faint","Summon one 2L / 2L Wax Drone in this position, if there is space.");
        pet("redstone_finch","Redstone Finch",2,2,4,0xe27e78,"bird","Battle start","Deal 2L damage to the last enemy.");
        pet("shell_hog","Shell Hog",2,2,5,0x849c95,"hog","Passive","Take L less damage from each hit, with a minimum of 1 damage.");
        pet("reed_deer","Reed Deer",2,4,3,0xc3aa74,"deer","Eat","Give the friend immediately behind +L attack and +L health.");
        pet("spore_toad","Spore Toad",2,3,3,0xa893c5,"toad","Faint","Deal 3L damage to every enemy.");
        pet("lantern_moth","Lantern Moth",2,2,5,0xe8b968,"moth","End shop","Give the other friend with lowest health +2L health permanently.");
        pet("quartz_owl","Quartz Owl",3,4,4,0xdacbdd,"owl","Battle start","Give the friend immediately behind +2L attack and +2L health.");
        pet("ember_cub","Ember Cub",3,5,3,0xe99367,"dog","Before attack","Deal 2L damage to the last enemy. Three times per battle.");
        pet("iron_crab","Iron Crab",3,3,7,0xa5b2c6,"crab","Hurt","After surviving damage, deal 2L damage back to the attacker. Three times per battle; counters do not counter counters.");
        pet("drift_ray","Drift Ray",3,3,5,0x7cb9ce,"ray","Friend summoned","Give that friend +2L attack. Five times per battle.");
        pet("moss_mule","Moss Mule",3,4,5,0xa89b79,"horse","End shop","Add L gold to the next shop. Combined next-shop bonuses are capped at 10.");
        pet("frost_fox","Frost Fox",4,6,5,0xb8daec,"fox","Before attack","Reduce the front enemy's attack by L, to a minimum of 1. Three times per battle.");
        pet("chorus_bat","Chorus Bat",4,5,5,0xab8ebd,"bat","Faint","Give two random friends +3L attack and +3L health.");
        pet("blaze_kite","Blaze Kite",4,5,5,0xe4b06b,"bird","Friend faints","Deal 3L damage to a random enemy. Five times per battle.");
        pet("anchor_turtle","Anchor Turtle",4,4,8,0x6fb2a8,"turtle","Faint","Give the first friend 2L extra armor for this battle. Armor leaves at least 1 damage.");
        pet("circuit_cat","Circuit Cat",4,4,6,0xe1a1a0,"cat","Friend bought","After another pet is bought, gain +L attack permanently. Five times per shop.");
        pet("crystal_stag","Crystal Stag",5,7,7,0x97cbd7,"deer","Battle start","Give the last other friend 20% × L of this pet's attack and health, rounded up.");
        pet("prism_golem","Prism Golem",5,5,10,0x9fb8ce,"golem","Battle start","Give every friend, including itself, +L attack and +L health for this battle.");
        pet("rune_wolf","Rune Wolf",5,7,6,0xa9a0c7,"dog","After attack","While surviving, deal 4L damage to the second enemy. Three times per battle.");
        pet("honey_drake","Honey Drake",5,6,6,0xdeac68,"dragon","Faint","Summon two 4L / 4L Wax Drones here, up to the five-pet team limit.");
        pet("bloom_tortoise","Bloom Tortoise",5,4,10,0x91bc88,"turtle","End shop","Give every friend, including itself, +L attack and +L health permanently.");
        pet("ender_lynx","Ender Lynx",6,9,8,0xaa91cd,"cat","Battle start","Swap the first and last enemies, then give the first friend +4L attack.");
        pet("sun_phoenix","Sun Phoenix",6,8,8,0xe6b36b,"phoenix","Faint","Return as a 4L / 4L phoenix once per battle. Its returned form cannot revive again.");
        pet("storm_serpent","Storm Serpent",6,9,7,0x91b5d3,"serpent","Before attack","Deal 2L damage to every enemy. Three times per battle.");
        pet("amethyst_hydra","Amethyst Hydra",6,8,9,0xb29bd7,"hydra","Friend faints","Gain +3L attack and +3L health. Five times per battle.");
        pet("ancient_panda","Ancient Panda",6,7,11,0xb8c3ae,"panda","End shop","Give the two other friends with the lowest levels +2L attack and +2L health permanently.");
        food("acorn","Acorn",1,"Give one pet +1 attack and +2 health permanently.");
        food("berry","Sweet Berries",1,"Give one pet +2 attack permanently.");
        food("pumpkin","Baked Pumpkin",1,"Give one pet +4 health permanently.");
        food("honey","Honey",2,"Equip: on faint, summon one 1 / 1 Wax Drone. Replaces equipped food.");
        food("shell","Stone Shell",2,"Equip: reduce each hit by 2, minimum 1 damage. Replaces equipped food.");
        food("chili","Blaze Pepper",3,"Equip: after an attack while surviving, deal 5 damage to the second enemy. Replaces equipped food.");
        food("feast","Village Feast",3,"Give every pet +1 attack and +1 health permanently.");
        food("training","Training Treat",4,"Give one pet +1 experience, +1 attack and +1 health. Level 2 needs 3 total XP; level 3 needs 6.");
        food("melon","Melon Guard",4,"Equip: reduce the first incoming hit by 12, minimum 1 damage. Replaces equipped food.");
        food("pepper","Golden Pepper",5,"Equip: survive one lethal hit at 1 health. Replaces equipped food.");
        food("mushroom","Revival Mushroom",5,"Equip: return once as the same species at 3 / 3, without food or revival ability. Replaces equipped food.");
        food("banquet","Royal Banquet",6,"Give every pet +2 attack and +2 health permanently.");
    }
    private static void pet(String id,String name,int tier,int a,int h,int color,String shape,String trigger,String rule){PETS.put(id,new Species(id,name,tier,a,h,color,shape,trigger,rule));}
    private static void food(String id,String name,int tier,String rule){FOODS.put(id,new Food(id,name,tier,rule));}
    public static Species species(String id){if(id.equals("wax_drone"))return new Species(id,"Wax Drone",0,1,1,0xe9c66d,"bee","Token","No creature ability.");Species d=PETS.get(id);if(d==null)throw new IllegalArgumentException("Unknown creature");return d;}
    public static List<Species> available(int tier){return PETS.values().stream().filter(p->p.tier<=tier).toList();}
    public static String effect(String id,int level){return species(id).rule.replace("2L",Integer.toString(2*level)).replace("3L",Integer.toString(3*level)).replace("4L",Integer.toString(4*level)).replace(" L "," "+level+" ").replace("+L","+"+level).replace("by L","by "+level).replace("Take L","Take "+level).replace("Earn L","Earn "+level).replace("Add L","Add "+level).replace("× L","× "+level);}
    private PetCatalog(){}
}
