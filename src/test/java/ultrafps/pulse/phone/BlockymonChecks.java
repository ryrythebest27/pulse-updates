package ultrafps.pulse.phone;

import ultrafps.pulse.phone.apps.blockymon.*;
import com.google.gson.Gson;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

public final class BlockymonChecks {
    private static int checks;
    private static final Gson JSON=new Gson();
    private static void check(boolean okay,String label){if(!okay)throw new AssertionError(label);checks++;}
    private static BlockymonCreature mon(String id,int level,long seed){return BlockymonCreature.create(id,level,new BlockymonRandom(seed));}
    private static BlockymonBattle battle(String first,String second,int level,long seed){return BlockymonBattle.create(List.of(mon(first,level,seed+4)),List.of(mon(second,level,seed+7)),seed,"wild","Wild fixture",0);}
    private static BlockymonBattle.Action best(BlockymonBattle b,boolean ally){
        var a=ally?b.player():b.enemy();var d=ally?b.enemy():b.player();var team=ally?b.allies:b.enemies;
        if(a.creature.hp==0){for(int i=0;i<team.size();i++)if(team.get(i).creature.hp>0)return new BlockymonBattle.Action("switch",i);}
        int slot=-1;double value=-1;
        for(int i=0;i<4;i++){
            var action=new BlockymonBattle.Action("move",i);if(!b.legal(action,ally))continue;var m=BlockymonCatalog.move(a.creature.moves.get(i));double score=BlockymonBattle.expectedDamage(a,d,m)*m.accuracy()/100.0;
            if(m.power()==0)score=m.effect().equals("heal")&&a.creature.hp<a.creature.maxHp()/2?a.creature.maxHp()*.3:m.effect().equals("charge")&&a.creature.energy<3?15:0;
            if(score>value){value=score;slot=i;}
        }return slot<0?new BlockymonBattle.Action("rest",0):new BlockymonBattle.Action("move",slot);
    }
    public static void main(String[] args)throws Exception{
        catalog();rules();state();counterBoundaries();duels();contacts();campaign();int wins=0,losses=0,draws=0;
        for(int i=0;i<600;i++){
            int a=i%18,b=(i*7+3)%18,level=5+i%76,stage=level>=36?2:level>=18?1:0;
            BlockymonBattle fight=battle("f"+a+"s"+stage,"f"+b+"s"+stage,level,i*31+1);int safety=0;
            while(!fight.finished()&&safety++<170){var chosen=best(fight,true);check(fight.resolve(chosen,null),"Simulation action accepted");fight.validate();}
            check(fight.finished(),"Simulation terminates");if(fight.result.equals("win"))wins++;else if(fight.result.equals("loss"))losses++;else draws++;
        }
        System.out.println("Blockymon simulated battles: 600; strategic wins="+wins+", losses="+losses+", draws="+draws);
        if(args.length>0)gallery(Path.of(args[0]));
        System.out.println("BLOCKYMON CHECKS="+checks+" PASS");
    }
    private static void counterBoundaries(){
        var s=new BlockymonState();s.chooseStarter(0,13);var c=s.creatures.getFirst();c.level=18;c.heal();s.evolutions=Integer.MAX_VALUE;s.steps=Long.MAX_VALUE;s.validate();
        check(s.evolve(c.id)&&s.evolutions==Integer.MAX_VALUE,"Imported maximum evolution counter saturates");s.validate();
        check(s.explore()&&s.steps==Long.MAX_VALUE,"Imported maximum expedition counter saturates");s.validate();
        s.wins=Integer.MAX_VALUE;s.captures=Integer.MAX_VALUE;s.battle.result="caught";s.settle();check(s.wins==Integer.MAX_VALUE&&s.captures==Integer.MAX_VALUE&&s.creatures.size()==2,"Maximum battle counters preserve earned capture");s.validate();s.clearResult();
        s.creatures.getFirst().level=36;s.creatures.getFirst().heal();var second=mon("f0s0",30,99);s.creatures.add(second);s.seen.add(second.species);s.ownedSpecies.add(second.species);s.coins=1000;s.breeds=Integer.MAX_VALUE;
        check(s.breed(c.id,second.id)&&s.breeds==Integer.MAX_VALUE&&c.breedReady==Long.MAX_VALUE&&second.breedReady==Long.MAX_VALUE,"Maximum-step breeding keeps finite nonnegative cooldown and statistics");s.validate();
        s.battle=BlockymonBattle.create(s.party(),List.of(mon("f1s0",5,71)),4,"champion","Boundary champion",0);s.championWins[0]=100000;s.battle.result="win";s.settle();check(s.championWins[0]==100000,"Champion record saturates at its saved cap");s.validate();
        s.battle=BlockymonBattle.create(s.party(),List.of(mon("f1s0",5,75)),4,"tournament","Boundary tournament",0);s.tournamentRound=3;s.tournaments=Integer.MAX_VALUE;s.battle.result="win";s.settle();check(s.tournaments==Integer.MAX_VALUE,"Tournament statistic saturates");s.validate();
        var restored=JSON.fromJson(JSON.toJson(s),BlockymonState.class);restored.validate();check(restored.steps==Long.MAX_VALUE&&restored.breeds==Integer.MAX_VALUE,"Boundary campaign round-trips without losing progression");
    }
    private static void catalog(){
        check(BlockymonCatalog.SPECIES.size()==60,"Sixty original species");check(BlockymonCatalog.MOVES.size()==46,"Forty-six distinct moves");check(BlockymonCatalog.SPECIES.values().stream().map(BlockymonCatalog.Species::name).distinct().count()==60,"Unique creature names");
        for(int type=0;type<10;type++){int strong=0,resist=0;for(int other=0;other<10;other++){double effect=BlockymonCatalog.effectiveness(type,other);if(effect==2)strong++;if(effect==.5)resist++;}check(strong==2&&resist==2,"Balanced elemental attack profile");}
        for(var d:BlockymonCatalog.SPECIES.values()){
            for(int level:new int[]{1,18,36,100}){var c=mon(d.id(),level,91);c.validate();check(c.moves.size()==4&&c.maxHp()>0,"Species works across level range");}
            if(!d.next().isEmpty())check(BlockymonCatalog.species(d.next()).family()==d.family()&&BlockymonCatalog.species(d.next()).stage()==d.stage()+1,"Evolution preserves family");
        }
        for(int r=0;r<8;r++){int region=r;check(BlockymonCatalog.SPECIES.values().stream().anyMatch(s->s.region()==region),"Each region has exclusive species");}
    }
    private static void rules(){
        var fire=battle("f0s2","f2s2",40,4);check(BlockymonBattle.matchup(fire.player(),fire.enemy(),BlockymonCatalog.move("t0a"))>=2,"Fire counters nature");
        var regular=battle("f0s2","f0s2",40,8);var a=regular.player();var d=regular.enemy();int damage=BlockymonBattle.expectedDamage(a,d,BlockymonCatalog.move("t0a"));d.guard=true;check(BlockymonBattle.expectedDamage(a,d,BlockymonCatalog.move("t0a"))<damage,"Guard reduces actual damage formula");d.guard=false;a.status[4]=3;check(BlockymonBattle.expectedDamage(a,d,BlockymonCatalog.move("t0a"))<damage,"Weakness reduces damage");
        for(var move:BlockymonCatalog.MOVES.values()){
            var b=battle("f0s2","f1s2",40,93);int slot=b.player().creature.moves.indexOf(move.id());if(slot<0){slot=0;b.player().creature.inherited=move.id();b.player().creature.moves.set(0,move.id());}b.player().creature.energy=10;
            check(b.act("move",slot),"Every defined move resolves: "+move.name());b.player().creature.hp=Math.max(1,b.player().creature.hp);b.player().creature.validate();
        }
        var saved=battle("f9s2","f16s2",50,1234);saved.act("move",1);var resumed=JSON.fromJson(JSON.toJson(saved),BlockymonBattle.class);resumed.validate();
        for(int i=0;i<10&&!saved.finished();i++){var next=best(saved,true);check(saved.resolve(next,null)==resumed.resolve(next,null),"Resumed action matches");check(JSON.toJson(saved).equals(JSON.toJson(resumed)),"Save preserves exact RNG/status/combat state");}
        var turnLimit=battle("f2s2","f2s2",50,4);for(var f:List.of(turnLimit.player(),turnLimit.enemy())){f.creature.moves.set(0,"charge");}while(!turnLimit.finished())check(turnLimit.resolve(new BlockymonBattle.Action("move",0),new BlockymonBattle.Action("move",0)),"Stall action accepted");check(turnLimit.turn==80,"Stall limit terminates safely");
        var forced=BlockymonBattle.create(List.of(mon("f0s0",5,1),mon("f1s0",5,2)),List.of(mon("f2s0",5,3)),11,"trainer","Fixture",0);forced.player().creature.hp=0;check(!forced.act("move",0)&&forced.act("switch",1)&&forced.turn==0,"Forced switch does not grant a free enemy hit");
        var fainted=mon("f0s0",17,92);fainted.hp=0;fainted.gain(1000);check(fainted.hp==0&&fainted.evolve()&&fainted.hp==0,"Experience and evolution preserve fainting until healed");
        var poison=battle("f2s2","f0s2",40,44);poison.player().status[2]=2;int hp=poison.player().creature.hp;poison.resolve(new BlockymonBattle.Action("rest",0),new BlockymonBattle.Action("rest",0));check(poison.player().status[2]==1&&poison.player().creature.hp<hp,"Poison damages and expires predictably");
        var collapse=battle("f9s2","f0s2",40,91);collapse.player().creature.energy=10;collapse.act("move",3);check(!collapse.legal(new BlockymonBattle.Action("move",3),true),"Collapse cooldown prevents consecutive use");collapse.act("rest",0);check(collapse.player().cooldown==0,"One resting turn clears collapse cooldown");
    }
    private static void state(){
        var s=new BlockymonState();s.validate();check(s.chooseStarter(0,3489)&&!s.chooseStarter(1,9),"Starter chosen once");check(s.party().size()==1&&s.party().get(0).level==5,"Level-five starting companion");
        s.creatures.get(0).hp=1;check(s.heal()&&s.creatures.get(0).hp==s.creatures.get(0).maxHp(),"Free camp healing");check(s.explore()&&!s.explore(),"Cannot overlap encounters");var before=s.coins;
        s.battle.result="win";s.settle();int coins=s.coins;s.settle();check(coins>before&&s.coins==coins,"Battle reward settles once");s.clearResult();
        s.creatures.get(0).level=36;s.creatures.get(0).heal();check(s.evolve(s.team.get(0))&&s.evolve(s.team.get(0))&&!s.evolve(s.team.get(0)),"Both evolution stages are optional and permanent");s.validate();
        var second=mon("f0s2",30,99);s.creatures.add(second);s.seen.add(second.species);s.ownedSpecies.add(second.species);s.coins=1000;check(s.breed(s.team.get(0),second.id)&&s.creatures.size()==3,"Breeding hatches a new saved creature");check(!s.breed(s.team.get(0),second.id),"Breeding cooldown uses expeditions");s.validate();
        var child=s.creatures.get(2);check(!child.inherited.isEmpty()&&child.moves.contains(child.inherited),"Offspring inherits a usable move");
        for(int region=0;region<8;region++){
            s.unlockedRegion=region;s.region=region;s.trails[region]=6;s.heal();check(s.champion(),"Every regional champion can be reached");s.battle.result="win";s.settle();check(s.championWins[region]==1&&s.unlockedRegion==Math.min(7,region+1),"Champion unlocks next region");s.clearResult();s.validate();
        }
        check(s.achievements.contains("world_champion"),"Final region has a permanent achievement");
        s.heal();check(s.tournament(),"Tournament unlocks after Desert");for(int round=1;round<=3;round++){s.battle.result="win";s.settle();if(round<3)check(s.nextTournament(),"Tournament advances between distinct rounds");}check(s.tournaments==1,"Tournament final reward awarded once");s.clearResult();
        var daily=new BlockymonState();daily.chooseStarter(2,55);LocalDate date=LocalDate.of(2026,12,15);check(s.daily(date)&&daily.daily(date),"Daily challenge is available independent of progress");check(JSON.toJson(s.battle).equals(JSON.toJson(daily.battle)),"Daily teams and RNG normalized across accounts");s.battle.result="win";int wallet=s.coins;s.settle();check(s.coins==wallet+150,"Daily earned coins");s.clearResult();s.daily(date);s.battle.result="win";s.settle();check(s.coins==wallet+150,"Daily reward cannot duplicate");s.validate();
        var restored=JSON.fromJson(JSON.toJson(s),BlockymonState.class);restored.validate();check(JSON.toJson(s.creatures).equals(JSON.toJson(restored.creatures))&&JSON.toJson(s.battle).equals(JSON.toJson(restored.battle))&&s.achievements.equals(restored.achievements)&&s.dailyWins.equals(restored.dailyWins)&&s.ownedSpecies.equals(restored.ownedSpecies)&&s.coins==restored.coins&&s.unlockedRegion==restored.unlockedRegion,"Full collection, nursery and campaign resume");
    }
    private static void duels(){
        var a=List.of(mon("f0s2",80,9),mon("f2s2",62,4));var b=List.of(mon("f1s2",18,23),mon("f3s2",41,58));var duel=BlockymonDuel.create("1111111111","2222222222",a,b,123,true);check(duel.first.stream().allMatch(c->c.level==50&&Arrays.stream(c.genes).allMatch(v->v==7)),"Ranked preview normalizes levels and genes");
        int moves=0;while(!duel.battle().finished()&&moves++<160){var fight=duel.battle();var one=best(fight,true);var two=best(fight,false);String id=UUID.randomUUID().toString();check(duel.apply(id,one,two),"Friend round accepted");check(duel.apply(id,one,two),"Friend request idempotent");var copy=JSON.fromJson(JSON.toJson(duel),BlockymonDuel.class);copy.validate();check(JSON.toJson(copy.battle()).equals(JSON.toJson(duel.battle())),"Friend snapshots replay to identical combat");}
        check(duel.battle().finished(),"Friend duel completes");
    }
    private static void contacts(){
        var first=new BlockymonContactState();first.self="1111111111";first.previewReady=true;first.duel=BlockymonDuel.create(first.self,"2222222222",List.of(mon("f0s2",80,22)),List.of(mon("f1s2",10,8)),119,true);
        var second=JSON.fromJson(JSON.toJson(first),BlockymonContactState.class);second.self="2222222222";
        check(first.choose("move",0,"a".repeat(32)),"Own move persists before relay send");check(!first.choose("rest",0,"b".repeat(32)),"A committed action cannot be changed");
        check(second.commit(0,BlockymonContactState.hash(first.duel.id,first.pending)),"Peer commitment accepted");
        check(second.choose("move",0,"b".repeat(32)),"Second player commits a legal action");
        check(first.commit(0,BlockymonContactState.hash(second.duel.id,second.pending)),"Both commitments bind before reveal");
        var fake=new BlockymonContactState.Choice("rest",0,0,"a".repeat(32));check(!second.reveal(fake),"Changed action does not match commitment");check(!second.commit(0,"0".repeat(64)),"Commitment cannot be replaced");
        first=JSON.fromJson(JSON.toJson(first),BlockymonContactState.class);first.validate();second=JSON.fromJson(JSON.toJson(second),BlockymonContactState.class);second.validate();
        var revealA=first.pending;var revealB=second.pending;
        check(first.reveal(revealB)&&first.resolve(),"First peer resolves after reconnect");check(second.reveal(revealA)&&second.resolve(),"Dropped reveal can be retried from saved choice");
        first.validate();second.validate();check(JSON.toJson(first.duel.battle()).equals(JSON.toJson(second.duel.battle())),"Commit/reveal peers reconstruct identical result");
        check(first.lastOwn!=null&&first.lastOwn.round==0&&!first.choose("rest",0,"c".repeat(32)),"Unacknowledged turn retains durable retransmission proof");
        check(first.duel.forfeit(first.self)&&!first.duel.forfeit(second.self),"A finished duel cannot be overwritten by a later forfeit");first.validate();
    }
    private static void campaign(){
        BlockymonState state=new BlockymonState();state.chooseStarter(0,5381);
        // A legal six-companion collection fixture isolates combat progression from capture luck.
        for(int i=0;i<5;i++){var c=mon("f"+new int[]{1,2,3,4,5}[i]+"s0",5,812+i);state.creatures.add(c);state.team.add(c.id);state.seen.add(c.species);state.ownedSpecies.add(c.species);}
        int encounters=0,losses=0;
        for(int region=0;region<8;region++){
            check(state.travel(region),"Campaign reaches region "+region);
            int attempts=0;
            while(state.championWins[region]==0&&attempts++<400){
                state.heal();for(var c:state.party())while(c.canEvolve())state.evolve(c.id);
                boolean ready=state.trails[region]>=6&&state.party().stream().mapToInt(c->c.level).average().orElse(0)>=BlockymonCatalog.CHAMPION_LEVEL[region]+3;
                check(ready?state.champion():state.explore(),"Campaign starts a legal encounter");
                int turns=0;while(!state.battle.finished()&&turns++<170){var action=best(state.battle,true);check(state.act(action.kind(),action.slot()),"Campaign strategy acts legally");}
                check(state.battle.finished(),"Campaign encounter terminates");if(state.battle.result.equals("loss"))losses++;encounters++;state.clearResult();state.validate();
            }
            check(state.championWins[region]>0,"Simulated strategy defeats regional champion "+region);
        }
        System.out.println("Blockymon campaign: eight champions cleared in "+encounters+" battles; losses="+losses+"; final average level="+state.party().stream().mapToInt(c->c.level).average().orElse(0));
    }
    private static void gallery(Path file)throws Exception{
        BufferedImage image=new BufferedImage(1000,840,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();g.setColor(new Color(0xe7f0ed));g.fillRect(0,0,1000,840);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);int i=0;for(var d:BlockymonCatalog.SPECIES.values()){int x=50+i%10*100,y=95+i/10*138;BlockymonArt.creature(g,d.id(),i%13==0,x,y,75,1.8,true);g.setColor(new Color(0x304651));g.setFont(new Font("Dialog",Font.BOLD,10));int width=g.getFontMetrics().stringWidth(d.name());g.drawString(d.name(),x-width/2,y+24);i++;}g.dispose();ImageIO.write(image,"png",file.toFile());
    }
}
