package ultrafps.pulse.phone.apps.blockymon;

import java.util.*;

public final class BlockymonCreature {
    public String id,species,nickname="",inherited="";
    public int level=1,xp,hp,energy=6,passive,held;
    public int[] genes=new int[6];
    public ArrayList<String> moves=new ArrayList<>();
    public boolean alternate;
    public long breedReady;
    public BlockymonCreature(){}
    public static BlockymonCreature create(String species,int level,BlockymonRandom random){
        BlockymonCreature c=new BlockymonCreature();c.id=random.id();c.species=species;c.level=Math.clamp(level,1,100);c.passive=BlockymonCatalog.species(species).passive();for(int i=0;i<6;i++)c.genes[i]=random.pick(16);c.alternate=random.pick(512)==0;
        List<String> learn=BlockymonCatalog.learnset(c.def(),c.level);for(String move:learn)if(c.moves.size()<4)c.moves.add(move);c.heal();return c;
    }
    public BlockymonCatalog.Species def(){return BlockymonCatalog.species(species);}
    public String name(){return nickname.isEmpty()?def().name():nickname;}
    public int stat(int index){var s=def();int base=switch(index){case 0->s.hp();case 1->s.attack();case 2->s.defense();case 3->s.special();case 4->s.resistance();default->s.speed();};return index==0?20+level*3+(base*2+genes[0])*level/100:7+level+(base*2+genes[index])*level/100;}
    public int maxHp(){return stat(0);}
    public void heal(){hp=maxHp();energy=passive==15?10:6;}
    public int xpNeed(){return 25+level*9;}
    public boolean gain(int amount){if(amount<0||amount>100000)throw new IllegalArgumentException("Experience");int before=level;xp=Math.min(100000,xp+amount);while(level<100&&xp>=xpNeed()){xp-=xpNeed();int old=maxHp();level++;if(hp>0)hp=Math.min(maxHp(),hp+maxHp()-old);}if(level==100)xp=0;return level>before;}
    public boolean canEvolve(){return !def().next().isEmpty()&&level>=def().evolveLevel();}
    public boolean evolve(){if(!canEvolve())return false;int old=maxHp();species=def().next();if(hp>0)hp=Math.min(maxHp(),hp+maxHp()-old);return true;}
    public boolean equipMove(int slot,String move){if(slot<0||slot>=4||!learned().contains(move))return false;int current=moves.indexOf(move);if(current==slot)return true;if(current>=0){String old=moves.get(slot);moves.set(current,old);}moves.set(slot,move);return true;}
    public List<String> learned(){ArrayList<String> set=new ArrayList<>(BlockymonCatalog.learnset(def(),level));if(!inherited.isEmpty()&&!set.contains(inherited))set.add(inherited);return set;}
    public BlockymonCreature copy(){BlockymonCreature c=new BlockymonCreature();c.id=id;c.species=species;c.nickname=nickname;c.inherited=inherited;c.level=level;c.xp=xp;c.hp=hp;c.energy=energy;c.passive=passive;c.held=held;c.genes=genes.clone();c.moves=new ArrayList<>(moves);c.alternate=alternate;c.breedReady=breedReady;return c;}
    public void validate(){
        if(id==null||!id.matches("[0-9a-f-]{36}")||!BlockymonCatalog.SPECIES.containsKey(species)||nickname==null||nickname.length()>20||inherited==null||!inherited.isEmpty()&&!BlockymonCatalog.MOVES.containsKey(inherited)||level<1||level>100||xp<0||xp>100000||genes==null||genes.length!=6||moves==null||moves.size()!=4||new HashSet<>(moves).size()!=4||passive<0||passive>=18||held<0||held>=7||breedReady<0)throw new IllegalArgumentException("Invalid Blockymon");
        for(int gene:genes)if(gene<0||gene>15)throw new IllegalArgumentException("Invalid genes");for(String move:moves)if(!learned().contains(move))throw new IllegalArgumentException("Unavailable move");
        if(hp<0||hp>maxHp()||energy<0||energy>10)throw new IllegalArgumentException("Invalid creature health/energy");
    }
}
