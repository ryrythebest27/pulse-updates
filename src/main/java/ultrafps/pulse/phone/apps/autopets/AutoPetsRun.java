package ultrafps.pulse.phone.apps.autopets;

import java.util.*;

/** Saved arena decisions. Shop actions commit before their outcome is shown. */
public final class AutoPetsRun {
    public static final double BOT_GROWTH=.65;
    public static final class Offer {public String id;public boolean frozen;public Offer(){}Offer(String id){this.id=id;}}
    public String id,dailyKey="",phase="shop",result="";
    public long randomState,nextUid=1;
    public int round=1,gold=10,lives=10,trophies,nextGold,savedGold,battles,rolls;
    /** Missing on older saves: those runs keep their original shop economy. */
    public int rulesVersion;
    public Pet[] team=new Pet[5];
    public Offer[] offers=new Offer[6],foods=new Offer[2];
    public PetBattle.Result battle;
    public ArrayList<Pet> opponent=new ArrayList<>();
    public HashSet<String> seen=new HashSet<>(),markers=new HashSet<>();
    public AutoPetsRun(){}
    public AutoPetsRun(String id,long seed,String daily){this.id=id;randomState=seed;dailyKey=daily;rulesVersion=1;reroll(false);}
    public int tier(){return Math.min(6,(round+1)/2);}
    public int regularSlots(){return rulesVersion==0?(round>=8?5:round>=4?4:3):(round>=9?5:round>=5?4:3);}
    public boolean finished(){return phase.equals("won")||phase.equals("lost");}
    public int count(){int n=0;for(Pet p:team)if(p!=null)n++;return n;}
    private int rand(int bound){PetRandom r=new PetRandom(randomState);int n=r.bound(bound);randomState=r.state;return n;}
    private long seed(){PetRandom r=new PetRandom(randomState);long n=r.next();randomState=r.state;return n;}
    private String rollPet(int tier){var all=PetCatalog.available(tier);var highest=all.stream().filter(p->p.tier()==tier).toList();var pool=highest.isEmpty()||rand(100)<45?all:highest;return pool.get(rand(pool.size())).id();}
    public boolean reroll(boolean paid){
        if(!phase.equals("shop")||paid&&gold<1||rolls>=10000)return false;if(paid)gold--;
        rolls++;for(int i=0;i<regularSlots();i++)if(offers[i]==null||!offers[i].frozen){offers[i]=new Offer(rollPet(tier()));seen.add(offers[i].id);}
        var pool=PetCatalog.FOODS.values().stream().filter(f->f.tier()<=tier()).toList();for(int i=0;i<foods.length;i++)if(foods[i]==null||!foods[i].frozen)foods[i]=new Offer(pool.get(rand(pool.size())).id());return true;
    }
    public boolean freeze(boolean food,int index){Offer[] row=food?foods:offers;if(!phase.equals("shop")||index<0||index>=row.length||row[index]==null)return false;row[index].frozen=!row[index].frozen;return true;}
    private void levelBonus(Pet p,int before){if(p.level()>before){if(p.level()==3)markers.add("max_level");offers[5]=new Offer(rollPet(Math.min(6,tier()+1)));seen.add(offers[5].id);}}
    private void merge(Pet destination,Pet source){int level=destination.level();destination.attack=Math.max(destination.attack,source.attack);destination.health=Math.max(destination.health,source.health);int gain=rulesVersion==0?source.xp:1;destination.buff(gain,gain);destination.xp=Math.min(6,destination.xp+source.xp);if(destination.food.isEmpty())destination.food=source.food;levelBonus(destination,level);}
    public boolean buy(int offer,int slot){
        if(!phase.equals("shop")||offer<0||offer>=offers.length||offers[offer]==null||slot<0||slot>=5||gold<3)return false;
        Pet bought=new Pet(offers[offer].id,nextUid++),target=team[slot];
        if(target!=null&&(!target.id.equals(bought.id)||target.xp>=6)){nextUid--;return false;}
        gold-=3;offers[offer]=null;if(target==null){team[slot]=bought;target=bought;}else merge(target,bought);
        seen.add(target.id);
        if(bought.id.equals("mossling")){ArrayList<Pet> friends=new ArrayList<>();for(Pet p:team)if(p!=null&&p!=target)friends.add(p);for(int n=0;n<2&&!friends.isEmpty();n++)friends.remove(rand(friends.size())).buff(0,target.level());}
        for(Pet p:team)if(p!=null&&p!=target&&p.id.equals("circuit_cat")&&p.buyTriggers<5){p.buyTriggers++;p.buff(p.level(),0);}
        if(count()==5)markers.add("all_five");return true;
    }
    public boolean combine(int source,int destination){
        if(!phase.equals("shop")||source<0||source>=5||destination<0||destination>=5||source==destination||team[source]==null||team[destination]==null||!team[source].id.equals(team[destination].id)||team[destination].xp>=6)return false;
        merge(team[destination],team[source]);team[source]=null;return true;
    }
    public boolean swap(int a,int b){if(!phase.equals("shop")||a<0||a>=5||b<0||b>=5||a==b)return false;Pet p=team[a];team[a]=team[b];team[b]=p;return true;}
    public boolean sell(int slot){
        if(!phase.equals("shop")||slot<0||slot>=5||team[slot]==null)return false;Pet p=team[slot];gold=Math.min(50,gold+p.level()*(p.id.equals("copper_wren")?2:1));team[slot]=null;return true;
    }
    public boolean feed(int offer,int slot){
        if(!phase.equals("shop")||offer<0||offer>=foods.length||foods[offer]==null||slot<0||slot>=5||team[slot]==null||gold<3)return false;
        String food=foods[offer].id;Pet target=team[slot];if(food.equals("training")&&target.xp>=6)return false;
        gold-=3;foods[offer]=null;
        switch(food){
            case "acorn"->target.buff(1,2);case "berry"->target.buff(2,0);case "pumpkin"->target.buff(0,4);
            case "feast","banquet"->{int n=food.equals("feast")?1:2;for(Pet p:team)if(p!=null)p.buff(n,n);}
            case "training"->{int before=target.level();target.xp++;target.buff(1,1);levelBonus(target,before);}
            default->target.food=food;
        }
        if(target.id.equals("reed_deer")&&slot<4&&team[slot+1]!=null)team[slot+1].buff(target.level(),target.level());return true;
    }
    private void endShop(){
        nextGold=0;savedGold=rulesVersion==0?Math.min(3,gold/3):0;
        for(Pet p:team)if(p!=null){int l=p.level();switch(p.id){
            case "lantern_moth"->Arrays.stream(team).filter(q->q!=null&&q!=p).min(Comparator.comparingInt(q->q.health)).ifPresent(q->q.buff(0,2*l));
            case "moss_mule"->nextGold=Math.min(10,nextGold+l);
            case "bloom_tortoise"->{for(Pet q:team)if(q!=null)q.buff(l,l);}
            case "ancient_panda"->{Arrays.stream(team).filter(q->q!=null&&q!=p).sorted(Comparator.comparingInt(Pet::level).thenComparingLong(q->q.uid)).limit(2).forEach(q->q.buff(2*l,2*l));}
            default->{}
        }}
    }
    public boolean fight(){
        if(!phase.equals("shop")||count()==0)return false;endShop();opponent=opponent(seed(),round);
        battle=PetBattle.resolve(Arrays.asList(team),opponent,seed());phase="battle";battles++;
        if(battle.summons>=5)markers.add("summoner");
        if(battle.outcome.equals("win")){trophies++;markers.add("first_win");if(lives<=3)markers.add("comeback");}
        else if(battle.outcome.equals("loss"))lives=Math.max(0,lives-(round<=3?1:round<=7?2:3));
        return true;
    }
    public boolean continueRun(){
        if(!phase.equals("battle"))return false;
        if(trophies>=10){phase="won";result="Ten trophies! Your team wins the arena.";markers.add("arena_clear");if(lives==10)markers.add("perfect");if(!dailyKey.isEmpty())markers.add("daily_clear");return true;}
        if(lives<=0||round>=30){phase="lost";result=lives<=0?"Out of hearts. Your discoveries remain.":"Thirty rounds completed. Try another team.";return true;}
        round++;gold=10+savedGold+nextGold;nextGold=savedGold=0;phase="shop";battle=null;opponent.clear();
        for(Pet p:team)if(p!=null)p.buyTriggers=0;
        if(offers[5]!=null&&!offers[5].frozen)offers[5]=null;reroll(false);return true;
    }
    public void retire(){if(!finished()){phase="lost";result="Retired this team. Discoveries remain.";}}
    public static ArrayList<Pet> opponent(long seed,int round){
        if(round<1||round>30)throw new IllegalArgumentException("Invalid arena round");PetRandom r=new PetRandom(seed);int tier=Math.min(6,(round+1)/2),count=Math.min(5,2+round/2);var available=PetCatalog.available(tier);
        String[][] plans={{"wax_bee","drift_ray","blaze_kite","honey_drake","amethyst_hydra"},{"shell_hog","iron_crab","anchor_turtle","prism_golem","crystal_stag"},{"sprout_slime","quartz_owl","frost_fox","rune_wolf","ancient_panda"},{"redstone_finch","ember_cub","spore_toad","storm_serpent","sun_phoenix"}};
        String[] plan=plans[r.bound(plans.length)];var focus=Arrays.stream(plan).filter(id->PetCatalog.species(id).tier()<=tier).toList();ArrayList<Pet> out=new ArrayList<>();
        for(int i=0;i<count;i++){
            String id=!focus.isEmpty()&&r.bound(100)<65?focus.get(r.bound(focus.size())):available.get(r.bound(available.size())).id();Pet p=new Pet(id,i+1);p.buff((int)((round-1)*BOT_GROWTH)+(i==0?round/4:0),(int)((round-1)*BOT_GROWTH));p.xp=round>=15?6:round>=8?3:1;
            if(tier>=3&&r.bound(100)<40)p.food=tier>=5&&i==0?"pepper":tier>=4?"melon":"shell";out.add(p);
        }return out;
    }
    public void validate(){
        if(rulesVersion<0||rulesVersion>1)throw new IllegalArgumentException("Unknown pet arena rules");
        if(!AutoPetsState.uuid(id)||dailyKey==null||!dailyKey.isEmpty()&&!AutoPetsState.date(dailyKey)||phase==null||!Set.of("shop","battle","won","lost").contains(phase)||result==null||result.length()>140||nextUid<1||nextUid>1000000||round<1||round>30||gold<0||gold>50||lives<0||lives>10||trophies<0||trophies>10||nextGold<0||nextGold>10||savedGold<0||savedGold>3||battles<0||battles>30||rolls<0||rolls>10000||team==null||team.length!=5||offers==null||offers.length!=6||foods==null||foods.length!=2||seen==null||!PetCatalog.PETS.keySet().containsAll(seen)||markers==null||!AutoPetsState.FEATS.containsAll(markers)||opponent==null||opponent.size()>5)throw new IllegalArgumentException("Invalid pet arena save");
        HashSet<Long> ids=new HashSet<>();for(Pet p:team)if(p!=null){p.validate();if(!ids.add(p.uid)||p.uid>=nextUid)throw new IllegalArgumentException("Duplicate pet identity");}
        for(Offer o:offers)if(o!=null&&!PetCatalog.PETS.containsKey(o.id))throw new IllegalArgumentException("Invalid pet shop");for(Offer o:foods)if(o!=null&&!PetCatalog.FOODS.containsKey(o.id))throw new IllegalArgumentException("Invalid food shop");
        for(Pet p:opponent){if(p==null)throw new IllegalArgumentException("Invalid opponent");p.validate();}
        if(phase.equals("battle")&&battle==null)throw new IllegalArgumentException("Missing arena battle");if(battle!=null)battle.validate();
        if(phase.equals("won")&&trophies!=10)throw new IllegalArgumentException("Invalid arena victory");
    }
}
