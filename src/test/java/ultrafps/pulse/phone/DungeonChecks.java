package ultrafps.pulse.phone;

import java.util.*;
import java.time.LocalDate;
import com.google.gson.Gson;
import ultrafps.pulse.phone.apps.doom.*;

public final class DungeonChecks {
    private static int checks;
    private static final Gson JSON=new Gson();
    private static void check(boolean pass,String label){if(!pass)throw new AssertionError(label);checks++;}
    private static DungeonRun run(long seed,int hero,int asc){return new DungeonRun(UUID.randomUUID().toString(),seed,hero,asc,3,"");}
    private static DungeonRun combat(String enemy,String... cards){
        DungeonRun r=run(57,0,0);r.deck.clear();r.nextUid=1;for(String id:cards)r.addCard(id,false);while(r.deck.size()<8)r.addCard("strike",false);
        r.phase="combat";r.fight=new DungeonBattle(r,enemy,null);r.fight.hand.clear();r.fight.draw.clear();for(var slot:r.deck)r.fight.hand.add(slot.uid);return r;
    }
    private static int uid(DungeonRun run,String id){return run.deck.stream().filter(c->c.id.equals(id)).findFirst().orElseThrow().uid;}
    public static void main(String[] args){
        check(DungeonCatalog.CARDS.size()>=36,"Original card variety");check(DungeonCatalog.ENEMIES.size()>=23,"Enemy variety");
        for(var c:DungeonCatalog.CARDS.values()){check(c.cost()>=0&&c.cost()<=3,"Card energy bound");check(!DungeonCatalog.description(c,false).contains("{"),"Every card has complete readable text");}
        for(var e:DungeonCatalog.ENEMIES.values())check(e.pattern().length>=2&&Arrays.stream(e.pattern()).anyMatch(i->i.hits()>0),"Every enemy has an active distinct attack cycle");
        for(var card:DungeonCatalog.CARDS.values()){DungeonRun test=combat("pebble",card.id());test.fight.energy=10;test.fight.lastAttackBase=8;test.hp=70;test.fight.foes.get(0).maxHp=test.fight.foes.get(0).hp=1000;check(test.fight.play(test,uid(test,card.id()),0),"Implemented card: "+card.id());test.validate();}
        DungeonRun fresh=run(9,0,0);fresh.validate();check(fresh.hp==100&&fresh.gold==50&&fresh.deck.size()==8,"Starting resources");check(fresh.map.stream().filter(fresh::reachable).count()==3,"Three initial branches");
        DungeonRun attack=combat("pebble","strike","block");attack.fight.foes.get(0).block=3;attack.fight.block=0;int before=attack.fight.foes.get(0).hp;
        check(attack.fight.play(attack,uid(attack,"strike"),0),"Play attack");check(before-attack.fight.foes.get(0).hp==4,"Armor and block absorb in fixed order");attack.validate();
        DungeonRun pierce=combat("pebble","shatter");pierce.fight.foes.get(0).block=100;before=pierce.fight.foes.get(0).hp;pierce.fight.play(pierce,uid(pierce,"shatter"),0);check(before-pierce.fight.foes.get(0).hp==10,"Piercing bypasses armor and block");
        DungeonRun critical=combat("pebble","critical");critical.fight.foes.get(0).weak=2;critical.fight.foes.get(0).armor=0;before=critical.fight.foes.get(0).hp;critical.fight.play(critical,uid(critical,"critical"),0);check(before-critical.fight.foes.get(0).hp==28,"Weakened target doubles printed critical power");
        DungeonRun poison=combat("pebble","poison");poison.fight.foes.get(0).hp=4;poison.fight.foes.get(0).block=100;poison.fight.play(poison,uid(poison,"poison"),0);poison.fight.endTurn(poison);check(poison.phase.equals("reward")&&poison.markers.contains("poisoner"),"Poison bypasses block and wins before enemy action");
        DungeonRun energy=combat("golem","surge","escape","ward");int surge=uid(energy,"surge");energy.fight.play(energy,surge,0);check(energy.fight.energy==5&&energy.fight.exhaust.contains(surge),"Surge grants energy and exhausts");energy.fight.play(energy,uid(energy,"escape"),0);energy.validate();check(energy.fight.hand.size()<=10,"Draw conserves bounded hand");
        DungeonRun boss=combat("golem","execute");boss.fight.foes.get(0).hp=81;boss.fight.play(boss,uid(boss,"execute"),0);check(boss.fight.foes.get(0).phase==1,"First boss phase transition");
        DungeonRun forecast=combat("architect","block");forecast.fight.foes.get(0).hp=80;forecast.fight.foes.get(0).poison=10;forecast.fight.turn=12;var predicted=forecast.fight.forecast(forecast.fight.foes.get(0));forecast.fight.block=0;int loss=forecast.hp;forecast.fight.endTurn(forecast);check(loss-forecast.hp==predicted.hitDamage()*predicted.intent().hits(),"Intent includes upcoming damage-over-time phases and enrage");
        DungeonRun apple=combat("mossling","block");apple.addRelic("apple");apple.hp=1;apple.fight.block=0;apple.fight.endTurn(apple);check(apple.appleUsed&&apple.hp==25,"Apple revives once");apple.hp=1;apple.fight.block=0;apple.fight.foes.get(0).step=0;apple.fight.endTurn(apple);check(apple.phase.equals("lost"),"Apple cannot revive repeatedly");
        DungeonRun original=combat("golem","fire","rally","block");original.fight.play(original,uid(original,"fire"),0);DungeonRun restored=JSON.fromJson(JSON.toJson(original),DungeonRun.class);restored.validate();original.fight.endTurn(original);restored.fight.endTurn(restored);check(JSON.toJson(original).equals(JSON.toJson(restored)),"Save and resume preserve RNG and combat exactly");
        DungeonRun healing=combat("pebble","regeneration","regeneration");healing.hp=40;healing.fight.play(healing,healing.deck.get(0).uid,0);healing.fight.endTurn(healing);int second=healing.deck.get(1).uid;
        healing.fight.hand.remove(Integer.valueOf(second));healing.fight.draw.remove(Integer.valueOf(second));healing.fight.discard.remove(Integer.valueOf(second));healing.fight.hand.add(second);healing.fight.play(healing,second,0);
        check(Arrays.equals(healing.fight.healing,new int[]{8,8,4}),"Overlapping regeneration keeps each card's exact duration");healing.validate();
        DungeonRun blood=combat("pebble","blood","revenge");blood.fight.lastDamage=7;blood.fight.play(blood,uid(blood,"blood"),0);check(blood.fight.lastDamage==7,"Self-damage does not inflate last enemy-turn damage");
        DungeonRun coil=combat("pebble","ward","shout","purity");coil.relics.clear();coil.addRelic("coil");coil.fight.play(coil,uid(coil,"ward"),0);coil.fight.play(coil,uid(coil,"shout"),0);coil.fight.play(coil,uid(coil,"purity"),0);check(coil.fight.skills==3&&coil.fight.energy==4,"Artificer coil grants energy on each third skill");
        DungeonState dailyA=new DungeonState(),dailyB=new DungeonState();dailyA.start(0,0,LocalDate.of(2026,12,15),1);dailyB.start(2,0,LocalDate.of(2026,12,15),99);check(JSON.toJson(dailyA.run.map).equals(JSON.toJson(dailyB.run.map))&&dailyA.run.seed==dailyB.run.seed&&dailyB.run.hero==0,"Daily seed and class match for all players");
        DungeonState meta=new DungeonState();meta.start(0,0,null,4);meta.run.markers.add("first_battle");meta.run.finish(false,"Defeated");meta.sync(1);check(meta.achievements.contains("first_battle")&&meta.history.size()==1,"Defeat retains discoveries and history");meta.sync(2);check(meta.history.size()==1,"Run result records are idempotent");
        int[] wins=new int[21],floors=new int[21];int count=args.length>0?Integer.parseInt(args[0]):12;
        for(int asc=0;asc<=20;asc++)for(int seed=0;seed<count;seed++){
            DungeonRun game=simulate(91873L+seed*731L,seed%3,asc,false);game.validate();if(game.phase.equals("won"))wins[asc]++;floors[asc]+=game.bossesCleared;
        }
        for(int asc=0;asc<=20;asc++)System.out.println("DUNGEON_BALANCE asc="+asc+" wins="+wins[asc]+"/"+count+" meanBosses="+String.format(Locale.ROOT,"%.2f",floors[asc]/(double)count));
        check(wins[0]>0,"A legal strategy clears all three floors");
        if(count>=96)for(int asc=0;asc<=20;asc++)check(wins[asc]>0,"Every difficulty can be completed by a legal strategy");
        int randomWins=0;for(int seed=0;seed<96;seed++)if(simulate(91873L+seed*731L,seed%3,0,true).phase.equals("won"))randomWins++;
        System.out.println("DUNGEON_STRATEGY randomWins="+randomWins+"/96 greedyWins="+wins[0]+"/"+count);
        if(count>=96)check(wins[0]>randomWins,"Resource and card choices outperform random play");
        if(args.length>1){try{var image=new java.awt.image.BufferedImage(1260,840,java.awt.image.BufferedImage.TYPE_INT_ARGB);var g=image.createGraphics();g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,java.awt.RenderingHints.VALUE_ANTIALIAS_ON);int index=0;for(var enemy:DungeonCatalog.ENEMIES.values()){double x=index%7*180,y=index/7*205;DungeonArt.stage(g,x+4,y+4,172,166,Math.min(2,enemy.family()/9),1);DungeonArt.foe(g,enemy.id(),x+90,y+153,127,1,enemy.boss()?2:0);g.setColor(java.awt.Color.DARK_GRAY);g.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF,java.awt.Font.PLAIN,12));g.drawString(enemy.name(),(int)x+8,(int)y+185);index++;}g.dispose();javax.imageio.ImageIO.write(image,"png",new java.io.File(args[1]));checks++;}catch(Exception error){throw new AssertionError("Enemy art rendering",error);}}
        System.out.println("Dungeon checks: "+checks+" passed");
    }
    public static DungeonRun simulate(long seed,int hero,int asc,boolean randomPlay){
        return simulate(seed,hero,asc,randomPlay,null);
    }
    public static DungeonRun simulate(long seed,int hero,int asc,boolean randomPlay,java.util.function.Consumer<DungeonRun> observe){
        DungeonRun run=run(seed,hero,asc);if(asc==0)run.unlocks=0;Random random=new Random(seed);int actions=0;
        while(!run.finished()&&actions++<20000){
            switch(run.phase){
                case "map"->{List<Integer> available=new ArrayList<>();for(int i=0;i<run.map.size();i++)if(run.reachable(run.map.get(i)))available.add(i);if(available.isEmpty())throw new AssertionError("No route from "+run.floor+":"+run.row);int best=available.getFirst();double score=-1e9;for(int i:available){var node=run.map.get(i);double value=switch(node.kind){case "boss"->10;case "treasure"->20;case "rest"->run.hp<run.maxHp*.72?19:11;case "shop"->run.gold>=105?15:1;case "event"->10;case "elite"->run.hp>run.maxHp*.88?5:0;default->7;};if(randomPlay)value=random.nextDouble()*20;if(value>score){score=value;best=i;}}run.enter(best);}
                case "combat"->{var b=run.fight;int selected=-1,target=-1;double value=0;
                    for(int uid:new ArrayList<>(b.hand))for(int foe=0;foe<b.foes.size();foe++){if(b.foes.get(foe).hp<=0)continue;var slot=run.card(uid);var card=DungeonCatalog.CARDS.get(slot.id);if(b.cost(slot)>b.energy||card.kind().equals("echo")&&b.lastAttackBase==0||card.kind().equals("blood")&&run.hp<=card.extra(slot.upgraded))continue;double score=cardValue(run,slot,foe);if(randomPlay)score=random.nextDouble()*10;if(score>value){value=score;selected=uid;target=foe;}}
                    if(selected>=0){if(!b.play(run,selected,target))b.endTurn(run);}else b.endTurn(run);
                }
                case "reward"->{int best=-1;double value=run.deck.size()>22?8:0;for(int i=0;i<run.offers.size();i++){double v=run.rewardRelic?relicValue(run.offers.get(i)):draftValue(run,run.offers.get(i));if(v>value){value=v;best=i;}}run.chooseReward(best);}
                case "treasure"->{if(run.offers.isEmpty()){run.leaveRoom();break;}int best=0;for(int i=1;i<run.offers.size();i++)if(relicValue(run.offers.get(i))>relicValue(run.offers.get(best)))best=i;run.claimTreasure(best);}
                case "rest"->{if(run.hp<run.maxHp*.75)run.rest();else{DungeonRun.CardSlot best=null;double value=-1;for(var c:run.deck)if(!c.upgraded&&draftValue(run,c.id)>value){value=draftValue(run,c.id);best=c;}if(best==null)run.leaveRoom();else run.upgrade(best.uid);}}
                case "shop"->{if(!run.shopRelic.isEmpty()&&run.gold>=run.relicPrice())run.buyRelic();for(int i=0;i<run.stock.size();i++)if(!run.stock.get(i).isEmpty()&&run.gold>=run.cardPrice(run.stock.get(i))&&run.deck.size()<19&&draftValue(run,run.stock.get(i))>=10)run.buyCard(i);run.leaveRoom();}
                case "event"->{int option=switch(run.event){case 0->run.hp>65&&run.deck.size()<18?0:1;case 1->1;case 2->run.deck.stream().filter(c->!c.upgraded).count()>=2?0:1;default->1;};run.eventChoice(option);}
                default->throw new AssertionError("Unknown phase "+run.phase);
            }
            if(actions%7==0)run.validate();
            if(observe!=null)observe.accept(run);
        }
        if(!run.finished())throw new AssertionError("Nonterminating run: "+run.phase);return run;
    }
    public static Map<String,DungeonRun> samples(){
        LinkedHashMap<String,DungeonRun> samples=new LinkedHashMap<>();
        for(int seed=0;seed<18;seed++){
            simulate(91873L+seed*731,seed%3,0,false,run->{String key=run.phase;samples.computeIfAbsent(key,k->JSON.fromJson(JSON.toJson(run),DungeonRun.class));if(run.phase.equals("combat")&&DungeonCatalog.ENEMIES.get(run.fight.foes.getFirst().id).boss()){String boss="boss-"+run.floor+"-"+run.fight.foes.getFirst().phase;samples.computeIfAbsent(boss,k->JSON.fromJson(JSON.toJson(run),DungeonRun.class));}});
            if(samples.keySet().containsAll(List.of("shop","rest","event","treasure","reward","won","boss-0-2","boss-1-2","boss-2-2")))break;
        }
        for(int seed=0;seed<10&&!samples.containsKey("lost");seed++){DungeonRun lost=simulate(33+seed,0,0,true);if(lost.phase.equals("lost"))samples.put("lost",lost);}
        return samples;
    }
    private static double relicValue(String id){return switch(id){case "core"->20;case "bread","ink","buckler","apple","vial"->18;case "sun","glass","kettle","crown"->14;default->10;};}
    private static double draftValue(DungeonRun run,String id){var c=DungeonCatalog.CARDS.get(id);int copies=(int)run.deck.stream().filter(s->s.id.equals(id)).count();return switch(c.kind()){case "strength","regen","plating","ironheart","heal","energy"->18;case "storm","weaken","entangle","drain","critical","scry","volley"->14;case "attack"->id.equals("strike")?2:9;case "block"->id.equals("block")?3:12;default->10+c.rarity();}-copies*5;}
    private static double cardValue(DungeonRun r,DungeonRun.CardSlot slot,int target){
        var b=r.fight;var c=DungeonCatalog.CARDS.get(slot.id);var foe=b.foes.get(target);int p=c.power(slot.upgraded),x=c.extra(slot.upgraded),need=0;for(var f:b.foes)if(f.hp>0)need+=b.intentDamage(f)*b.forecast(f).intent().hits();need=Math.max(0,need-b.block);
        double value;
        if(DungeonCatalog.attack(c)){int hits=c.kind().equals("volley")?x:c.kind().equals("echo")?p:1;int damage=Math.max(0,b.attackPreview(r,slot,target)-foe.armor)*hits;value=Math.min(foe.hp,Math.max(0,damage-foe.block));if(damage>=foe.hp+foe.block)value+=18;if(c.kind().equals("weaken"))value+=Math.min(need,8);if(c.kind().equals("storm"))value*=b.living();if(c.kind().equals("fire"))value+=x*1.2;if(c.kind().equals("drain"))value+=Math.min(r.maxHp-r.hp,damage/(double)Math.max(1,x));if(foe.thorns>0)value-=foe.thorns*hits;}
        else value=switch(c.kind()){
            case "block","bastion"->Math.min(p,need)*1.15;
            case "thorns"->Math.min(p,need)+x*2.5;
            case "poison"->Math.min(foe.hp,p*(foe.hp>70?3:1.6));
            case "energy"->b.energy<7?16:1;case "blood"->r.hp>30&&b.energy<6?13:0;
            case "strength"->foe.hp>30?p*6:1;case "plating"->foe.hp>45?p*5:1;
            case "ironheart"->Math.min(p,need)+x*8;
            case "heal","phoenix"->Math.min(p,r.maxHp-r.hp)*1.1;
            case "regen"->Math.min(p*x,r.maxHp-r.hp)*.95;
            case "draw"->b.energy>1&&b.hand.size()<8?p*3:0;
            case "scry"->b.energy>1&&b.hand.size()<8?p*3+x:0;
            case "cleanse"->Math.min(p,need)+(b.weak+b.vulnerable+b.poison+b.burn)*2;
            case "shout"->Math.min(need,10);case "entangle"->Math.min(need,8)+6;
            case "voidpulse"->p*3*b.living();case "scrap"->Math.min(p*Math.max(0,b.discard.size()),need);
            case "glimmer"->b.hand.size()<8?10:0;case "purity"->3+(b.weak+b.vulnerable+b.poison+b.burn)*2;
            case "ancestral"->p*8;default->0;
        };
        return value/(1+c.cost()*.4);
    }
}
