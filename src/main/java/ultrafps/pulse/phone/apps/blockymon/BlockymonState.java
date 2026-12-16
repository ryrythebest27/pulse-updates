package ultrafps.pulse.phone.apps.blockymon;

import java.time.*;
import java.util.*;

/** Account-owned campaign. Every action can be wrapped by PhoneGameStore.transaction. */
public final class BlockymonState {
    public int schema=1,coins=80,region,unlockedRegion,wins,captures,evolutions,breeds,tournaments,tournamentRound;
    public long steps;
    public int[] trails=new int[8],championWins=new int[8];
    public ArrayList<BlockymonCreature> creatures=new ArrayList<>();
    public ArrayList<String> team=new ArrayList<>();
    public HashSet<String> seen=new HashSet<>(),ownedSpecies=new HashSet<>(),achievements=new HashSet<>(),dailyWins=new HashSet<>();
    public HashMap<String,Integer> bag=new HashMap<>(Map.of("berry",3,"remedy",2,"revive",1,"bond",8));
    public HashSet<Integer> heldOwned=new HashSet<>(Set.of(0));
    public BlockymonRandom random=new BlockymonRandom(0x6c796d6f6eL);
    public BlockymonBattle battle;
    public BlockymonContactState contacts=new BlockymonContactState();
    public int friendWins,friendLosses,friendDraws;
    public ArrayList<History> history=new ArrayList<>();
    public String dailyKey="",message="Choose a companion and begin your adventure.";
    public static final class History {public String id,opponent,result;public int turns,region;public long at;public History(){}History(BlockymonBattle b){id=b.id;opponent=b.opponent;result=b.result;turns=b.turn;region=b.region;at=System.currentTimeMillis();}}
    public BlockymonState(){}
    public boolean started(){return !creatures.isEmpty();}
    public boolean busy(){return battle!=null&&!battle.finished();}
    public BlockymonCreature creature(String id){return creatures.stream().filter(c->c.id.equals(id)).findFirst().orElse(null);}
    public List<BlockymonCreature> party(){ArrayList<BlockymonCreature> out=new ArrayList<>();for(String id:team){var c=creature(id);if(c!=null)out.add(c);}return out;}
    public boolean chooseStarter(int family,long seed){
        if(started()||family<0||family>2)return false;random=new BlockymonRandom(seed);var c=BlockymonCreature.create("f"+family+"s0",5,random);add(c);team.add(c.id);message="Meet "+c.name()+"! Explore the Grasslands, then visit camp to heal.";return true;
    }
    private void add(BlockymonCreature c){creatures.add(c);seen.add(c.species);ownedSpecies.add(c.species);if(c.alternate)achievements.add("alternate");}
    public boolean travel(int destination){if(busy()||destination<0||destination>unlockedRegion)return false;region=destination;message=BlockymonCatalog.REGIONS[region]+" · explore to meet local creatures.";return true;}
    public boolean heal(){if(busy()||!started())return false;for(var c:creatures)c.heal();message="Your companions are rested. Healing at camp is free.";return true;}
    public boolean setTeam(String id){
        if(busy()||creature(id)==null)return false;
        if(team.contains(id)){if(team.size()==1){message="Keep at least one companion in your team.";return false;}team.remove(id);}else{if(team.size()>=6){message="Your team has six. Move one companion to the reserve first.";return false;}team.add(id);}return true;
    }
    public boolean moveTeam(String id,int direction){if(busy())return false;int i=team.indexOf(id),next=i+direction;if(i<0||next<0||next>=team.size())return false;Collections.swap(team,i,next);return true;}
    private static int increment(int value){return value==Integer.MAX_VALUE?value:value+1;}
    public boolean evolve(String id){var c=creature(id);if(busy()||c==null||!c.evolve())return false;seen.add(c.species);ownedSpecies.add(c.species);evolutions=increment(evolutions);achievements.add("evolution");message="A new form: "+c.name()+"!";return true;}
    public boolean train(String id){var c=creature(id);if(busy()||c==null||coins<40||c.level>=100)return false;coins-=40;c.gain(65+region*20);message=c.name()+" gains training experience.";return true;}
    public boolean buy(String item,int quantity){
        if(busy()||quantity<1||quantity>10)return false;var def=BlockymonCatalog.ITEMS.stream().filter(i->i.id().equals(item)).findFirst().orElse(null);if(def==null||coins<def.cost()*quantity||bag.getOrDefault(item,0)>999-quantity)return false;coins-=def.cost()*quantity;bag.merge(item,quantity,Integer::sum);return true;
    }
    public boolean buyHeld(int item){int cost=120+item*35;if(busy()||item<1||item>=7||heldOwned.contains(item)||coins<cost)return false;coins-=cost;heldOwned.add(item);message=BlockymonCatalog.HELD[item]+" unlocked; equip it on any companion.";return true;}
    public boolean equipHeld(String id,int item){var c=creature(id);if(busy()||c==null||!heldOwned.contains(item))return false;c.held=item;return true;}
    public boolean equipMove(String id,int slot,String move){var c=creature(id);return !busy()&&c!=null&&c.equipMove(slot,move);}
    public boolean useOutside(String item,String id){
        var c=creature(id);if(busy()||c==null||bag.getOrDefault(item,0)<1)return false;
        if(item.equals("revive")&&c.hp==0)c.hp=Math.max(1,c.maxHp()*35/100);else if(item.equals("berry")&&c.hp>0&&c.hp<c.maxHp())c.hp=Math.min(c.maxHp(),c.hp+c.maxHp()*4/10);else return false;
        bag.merge(item,-1,Integer::sum);return true;
    }
    private List<BlockymonCatalog.Species> regional(int at){
        return BlockymonCatalog.SPECIES.values().stream().filter(s->s.region()==at).toList();
    }
    private BlockymonCreature wild(){
        List<BlockymonCatalog.Species> pool=regional(region);ArrayList<BlockymonCatalog.Species> tickets=new ArrayList<>();
        int level=BlockymonCatalog.REGION_LEVEL[region]+random.pick(6);
        for(var s:pool){if(s.stage()==1&&level<18||s.stage()==2&&s.rarity()<4&&level<36||s.rarity()==4&&trails[region]<12)continue;int weight=s.rarity()==4?1:s.stage()==2?4:s.stage()==1?12:34;for(int i=0;i<weight;i++)tickets.add(s);}
        var def=tickets.get(random.pick(tickets.size()));return BlockymonCreature.create(def.id(),level,random);
    }
    private boolean healthy(){return started()&&party().stream().anyMatch(c->c.hp>0);}
    public boolean explore(){
        if(busy()||!healthy()){message="Visit camp to heal your team first.";return false;}if(steps<Long.MAX_VALUE)steps++;
        var enemy=wild();seen.add(enemy.species);battle=BlockymonBattle.create(party(),List.of(enemy),random.next(),"wild","Wild "+enemy.name(),region);message="Weaken it below half HP, then offer a Bondberry to invite it.";return true;
    }
    public boolean trainer(){return startTrainer(false,false);}
    public boolean champion(){if(trails[region]<6){message="Win six encounters here to find the champion.";return false;}return startTrainer(true,false);}
    public boolean tournament(){
        if(busy()||!healthy()||unlockedRegion<2){message="Reach the Sunstone Desert to unlock the tournament.";return false;}tournamentRound=1;return startTrainer(false,true);
    }
    private boolean startTrainer(boolean champion,boolean tournament){
        if(busy()||!healthy())return false;ArrayList<BlockymonCreature> foes=new ArrayList<>();var pool=regional(region);
        int level=tournament?Math.min(95,BlockymonCatalog.CHAMPION_LEVEL[unlockedRegion]+tournamentRound*2):champion?BlockymonCatalog.CHAMPION_LEVEL[region]:BlockymonCatalog.REGION_LEVEL[region]+3;
        int count=tournament?3+Math.min(3,tournamentRound):champion?Math.min(6,3+region/2):Math.min(4,2+region/3);
        for(int i=0;i<count;i++){
            var options=pool.stream().filter(s->s.stage()==(level>=36?2:level>=18?1:0)&&s.rarity()<4).toList();
            var def=options.get(random.pick(options.size()));
            if(champion&&i>0||tournament){int family=tournament?random.pick(18):(region*2+i*5)%18;def=BlockymonCatalog.species("f"+family+"s"+(level>=36?2:level>=18?1:0));}
            var c=BlockymonCreature.create(def.id(),level,random);if(champion||tournament)c.held=1+random.pick(6);foes.add(c);seen.add(c.species);
        }
        String title=tournament?"Tournament round "+tournamentRound:champion?BlockymonCatalog.CHAMPIONS[region]:new String[]{"Trail Scout","Patient Warden","Weather Scholar"}[random.pick(3)];
        battle=BlockymonBattle.create(party(),foes,random.next(),tournament?"tournament":champion?"champion":"trainer",title,region);return true;
    }
    public boolean daily(LocalDate day){
        if(busy()||!started())return false;dailyKey=day.toString();BlockymonRandom rng=new BlockymonRandom(day.toEpochDay()*0x6c8e9cf570932bd5L);ArrayList<BlockymonCreature> friends=new ArrayList<>(),foes=new ArrayList<>();
        for(int i=0;i<3;i++){friends.add(BlockymonCreature.create("f"+rng.pick(18)+"s2",40,rng));foes.add(BlockymonCreature.create("f"+rng.pick(18)+"s2",40,rng));}
        battle=BlockymonBattle.create(friends,foes,rng.next(),"daily","Daily expedition · "+day,0);message="Daily teams and random seed are identical for everyone. Your collection is unchanged.";return true;
    }
    public boolean act(String action,int slot){
        if(battle==null||battle.finished())return false;
        if(battle.kind.equals("daily")&&Set.of("berry","remedy","bond","flee").contains(action)){message="Daily expeditions use borrowed teams and moves only.";return false;}
        if(Set.of("berry","remedy","bond").contains(action)){
            if(bag.getOrDefault(action,0)==0||action.equals("bond")&&(creatures.size()>=1000||battle.enemy().creature.hp*2>battle.enemy().creature.maxHp())){message=action.equals("bond")?"Weaken it below half HP and keep room in your reserve.":"Buy more support items at camp.";return false;}
        }
        if(!battle.act(action,slot))return false;
        if(Set.of("berry","remedy","bond").contains(action))bag.merge(action,-1,Integer::sum);
        settle();return true;
    }
    public void settle(){
        if(battle==null||!battle.finished()||battle.settled)return;var b=battle;b.settled=true;
        if(!b.kind.equals("daily")&&!b.kind.equals("duel"))for(var fighter:b.allies){var owned=creature(fighter.creature.id);if(owned!=null){owned.hp=fighter.creature.hp;owned.energy=fighter.creature.energy;}}
        boolean win=b.result.equals("win")||b.result.equals("caught");
        if(win){
            wins=increment(wins);int average=(int)b.enemies.stream().mapToInt(f->f.creature.level).average().orElse(1);b.coins=15+average*3+b.enemies.size()*9;b.xp=18+average*5+b.enemies.size()*10;
            if(b.kind.equals("daily")){if(dailyWins.add(dailyKey)){coins=Math.min(1000000,coins+150);achievements.add("daily");}b.coins=0;b.xp=0;}
            else if(!b.kind.equals("duel")){coins=Math.min(1000000,coins+b.coins);for(var fighter:b.allies){var owned=creature(fighter.creature.id);if(owned!=null)owned.gain(b.xp);}trails[b.region]=Math.min(100000,trails[b.region]+1);}
            if(b.result.equals("caught")){var caught=b.enemy().creature.copy();caught.hp=Math.max(1,caught.hp);add(caught);captures=increment(captures);if(team.size()<6)team.add(caught.id);achievements.add("first_catch");}
            if(b.kind.equals("champion")){championWins[b.region]=Math.min(100000,championWins[b.region]+1);unlockedRegion=Math.max(unlockedRegion,Math.min(7,b.region+1));achievements.add("champion_"+b.region);if(b.region==7)achievements.add("world_champion");}
            if(b.kind.equals("tournament")&&tournamentRound==3){tournaments=increment(tournaments);achievements.add("tournament");coins=Math.min(1000000,coins+300);}
            if(captures>=10)achievements.add("collector");HashSet<Integer> types=new HashSet<>();for(var c:creatures){types.add(c.def().type());if(c.def().second()>=0)types.add(c.def().second());}if(types.size()==10)achievements.add("all_types");
        }
        history.add(0,new History(b));while(history.size()>40)history.removeLast();message=win?"Victory! Visit camp to heal, train or plan your next route.":"You can heal for free at camp and try a different team.";
    }
    public boolean nextTournament(){if(battle==null||!battle.kind.equals("tournament")||!battle.result.equals("win")||tournamentRound>=3)return false;tournamentRound++;for(var c:party())c.heal();return startTrainer(false,true);}
    public boolean clearResult(){if(busy())return false;battle=null;return true;}
    public boolean breed(String first,String second){
        var a=creature(first);var b=creature(second);
        if(busy()||a==null||b==null||a==b||a.level<20||b.level<20||a.def().family()!=b.def().family()||a.def().family()>=18||a.breedReady>steps||b.breedReady>steps||coins<200||creatures.size()>=1000){message="Two level 20 companions of one family, 200 coins, and 20 expeditions between eggs.";return false;}
        coins-=200;var child=BlockymonCreature.create("f"+a.def().family()+"s0",1,random);
        for(int i=0;i<6;i++)child.genes[i]=Math.clamp((random.chance(50)?a.genes[i]:b.genes[i])+(random.pick(8)==0?random.pick(3)-1:0),0,15);
        child.passive=random.chance(50)?a.passive:b.passive;child.alternate=random.pick(a.alternate||b.alternate?128:512)==0;
        child.inherited=b.moves.get(random.pick(4));if(!child.moves.contains(child.inherited))child.moves.set(3,child.inherited);child.heal();a.breedReady=b.breedReady=Math.min(Long.MAX_VALUE-20,steps)+20;add(child);breeds=increment(breeds);achievements.add("breeder");message="An egg hatched into "+child.name()+". Genes and one move were inherited.";return true;
    }
    public void validate(){
        if(schema!=1||coins<0||coins>1000000||region<0||region>unlockedRegion||unlockedRegion>7||wins<0||captures<0||evolutions<0||breeds<0||tournaments<0||tournamentRound<0||tournamentRound>3||steps<0||trails==null||trails.length!=8||championWins==null||championWins.length!=8||creatures==null||creatures.size()>1000||team==null||team.size()>6||started()&&team.isEmpty()||seen==null||ownedSpecies==null||achievements==null||dailyWins==null||dailyWins.size()>10000||bag==null||heldOwned==null||random==null||random.state==0||history==null||history.size()>40||dailyKey==null||message==null||message.length()>240)throw new IllegalArgumentException("Invalid Blockymon campaign");
        HashSet<String> ids=new HashSet<>();for(var c:creatures){c.validate();if(!ids.add(c.id))throw new IllegalArgumentException("Duplicate companion");}if(new HashSet<>(team).size()!=team.size()||!ids.containsAll(team))throw new IllegalArgumentException("Invalid team");
        for(int n:trails)if(n<0||n>100000)throw new IllegalArgumentException("Invalid trail");for(int n:championWins)if(n<0||n>100000)throw new IllegalArgumentException("Invalid champion record");
        if(!BlockymonCatalog.SPECIES.keySet().containsAll(seen)||!BlockymonCatalog.SPECIES.keySet().containsAll(ownedSpecies)||achievements.size()>50)throw new IllegalArgumentException("Invalid discoveries");
        for(var e:bag.entrySet())if(!Set.of("berry","remedy","revive","bond").contains(e.getKey())||e.getValue()==null||e.getValue()<0||e.getValue()>999)throw new IllegalArgumentException("Invalid supplies");for(Integer i:heldOwned)if(i==null||i<0||i>=7)throw new IllegalArgumentException("Invalid held item");
        for(String date:dailyWins)LocalDate.parse(date);if(!dailyKey.isEmpty())LocalDate.parse(dailyKey);
        for(History h:history)if(h==null||h.id==null||!h.id.matches("[0-9a-f-]{36}")||h.opponent==null||h.opponent.length()>80||h.result==null||!Set.of("win","loss","tie","caught","fled").contains(h.result)||h.turns<0||h.turns>80||h.region<0||h.region>7||h.at<0)throw new IllegalArgumentException("Invalid battle record");
        if(battle!=null)battle.validate();if(contacts==null||friendWins<0||friendWins>100000||friendLosses<0||friendLosses>100000||friendDraws<0||friendDraws>100000)throw new IllegalArgumentException("Invalid friend history");contacts.validate();
    }
}
