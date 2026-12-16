package ultrafps.pulse.phone;

import ultrafps.pulse.phone.apps.autopets.*;
import com.google.gson.Gson;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/** Rules, cross-ability stress, reproducibility and strategy-vs-random economy simulations. */
public final class AutoPetsChecks {
    private static final Gson JSON=new Gson();private static int checks;
    private static void yes(boolean v,String message){checks++;if(!v)throw new AssertionError(message);}
    private static void rejects(Runnable r,String message){boolean failed=false;try{r.run();}catch(IllegalArgumentException e){failed=true;}yes(failed,message);}
    private static Pet pet(String id,int attack,int health,int xp){Pet p=new Pet(id,1);p.attack=attack;p.health=health;p.xp=xp;return p;}
    private static AutoPetsRun run(long seed){return new AutoPetsRun(UUID.randomUUID().toString(),seed,"");}
    private static void offer(AutoPetsRun r,int slot,String id){r.offers[slot]=new AutoPetsRun.Offer();r.offers[slot].id=id;}
    private static void food(AutoPetsRun r,String id){r.foods[0]=new AutoPetsRun.Offer();r.foods[0].id=id;}
    private static PetBattle.Result fight(Pet a,Pet b){return PetBattle.resolve(List.of(a),List.of(b),531);}
    private static PetBattle.View last(PetBattle.Result r,boolean left){var list=left?r.frames.getLast().left:r.frames.getLast().right;return list.isEmpty()?null:list.getFirst();}
    private static AutoPetsRun copy(AutoPetsRun r){AutoPetsRun next=JSON.fromJson(JSON.toJson(r),AutoPetsRun.class);next.validate();return next;}
    public static void main(String[] args)throws Exception{
        yes(PetCatalog.PETS.size()==30&&PetCatalog.FOODS.size()==12,"Complete original catalog");
        for(var p:PetCatalog.PETS.values())for(int l=1;l<=3;l++)yes(!PetCatalog.effect(p.id(),l).matches(".*\\b[234]?L\\b.*"),"Exact ability effect "+p.id());
        shop();combat();saves();duels();
        Random random=new Random(531);
        for(int n=0;n<500;n++){
            ArrayList<Pet>a=new ArrayList<>(),b=new ArrayList<>();var ids=new ArrayList<>(PetCatalog.PETS.keySet());for(int i=0;i<5;i++){a.add(pet(ids.get(random.nextInt(ids.size())),1+random.nextInt(60),1+random.nextInt(60),6));b.add(pet(ids.get(random.nextInt(ids.size())),1+random.nextInt(60),1+random.nextInt(60),6));}
            var result=PetBattle.resolve(a,b,n);result.validate();yes(result.frames.size()<=240&&result.summons<=64&&result.strikes<=300,"Battle budgets "+n);yes(JSON.toJson(result).equals(JSON.toJson(PetBattle.resolve(a,b,n))),"Seeded combat exact "+n);
        }
        int runs=args.length>0?Integer.parseInt(args[0]):80;int strategic=0,randomWins=0;
        for(int i=0;i<runs;i++){if(simulate(i*59+1,true))strategic++;if(simulate(i*59+1,false))randomWins++;}
        System.out.println("Auto Pets simulation: strategic "+strategic+"/"+runs+", random "+randomWins+"/"+runs+" arena clears (model policies, not human win rates)");
        yes(strategic>0,"Arena can be cleared");yes(strategic>randomWins,"Team and economy decisions affect results");
        if(args.length>1)gallery(Path.of(args[1]));System.out.println("AUTO PETS CHECKS="+checks+" PASS");
    }
    private static void shop(){
        AutoPetsRun r=run(17);r.validate();String initial=JSON.toJson(r);yes(!r.buy(0,5)&&r.gold==10&&r.count()==0,"Invalid purchase keeps economy");
        String frozen=r.offers[0].id;yes(r.freeze(false,0)&&r.reroll(true)&&r.offers[0].id.equals(frozen)&&r.gold==9,"Frozen offer survives paid roll");
        offer(r,0,"pebble_pup");yes(r.buy(0,0)&&r.gold==6&&r.team[0].xp==1,"Buy costs exactly three");long uid=r.team[0].uid;offer(r,0,"wax_bee");yes(!r.buy(0,0)&&r.gold==6&&r.team[0].uid==uid,"Cannot replace another species by buying");
        offer(r,0,"pebble_pup");yes(r.buy(0,0)&&r.team[0].xp==2,"Combine shop copy");offer(r,0,"pebble_pup");yes(r.buy(0,0)&&r.team[0].level()==2&&r.offers[5]!=null,"Level up reveals next tier");
        yes(PetCatalog.species(r.offers[5].id).tier()<=2,"Level-up find is at most next tier");r.gold=10;offer(r,0,"pebble_pup");r.buy(0,1);r.team[1].attack=20;r.team[1].food="shell";yes(r.combine(1,0)&&r.team[0].attack==21&&r.team[0].xp==4&&r.team[1]==null&&r.team[0].food.equals("shell"),"Owned merge retains stronger stats and equipment");
        yes(r.swap(0,4)&&r.team[4].uid==uid&&r.team[0]==null,"Position changes preserve creature identity");int balance=r.gold;yes(r.sell(4)&&r.gold==balance+2,"Sell value uses level");
        AutoPetsRun trigger=run(1);trigger.team[0]=new Pet("circuit_cat",trigger.nextUid++);offer(trigger,0,"mossling");yes(trigger.buy(0,1)&&trigger.team[0].attack==5&&trigger.team[0].health==7,"Buy triggers interact with friend-bought growth");
        trigger.gold=50;trigger.team[2]=new Pet("reed_deer",trigger.nextUid++);trigger.team[3]=new Pet("pebble_pup",trigger.nextUid++);
        for(var f:PetCatalog.FOODS.values()){trigger.gold=50;food(trigger,f.id());if(f.id().equals("training"))trigger.team[2].xp=2;yes(trigger.feed(0,2)&&trigger.gold==47,"Food applies and charges exact cost "+f.id());trigger.validate();}
        yes(trigger.team[3].attack>3&&trigger.team[3].health>2,"Eating synergy buffs the friend behind");trigger.team[0].buff(10000,10000);yes(trigger.team[0].attack==99&&trigger.team[0].health==99,"Permanent stats have finite caps");
        AutoPetsRun end=run(3);end.team[0]=new Pet("moss_mule",end.nextUid++);end.team[1]=new Pet("bloom_tortoise",end.nextUid++);end.team[2]=new Pet("lantern_moth",end.nextUid++);int hp=end.team[0].health;yes(end.fight()&&end.team[0].health>=hp+1&&end.nextGold==1,"End shop buffs and gold persist before combat");end.battle.outcome="draw";end.lives=10;end.trophies=0;end.continueRun();yes(end.gold==11&&end.round==2,"New shop resets unspent gold while retaining earned mule income");
        AutoPetsRun empty=run(0);yes(!empty.fight(),"Cannot enter an arena with an empty team");
        AutoPetsRun wren=run(5);offer(wren,0,"copper_wren");wren.buy(0,0);wren.sell(0);yes(wren.gold==9,"Buy-sell economy cannot mint profit");
    }
    private static void combat(){
        Pet vanilla=pet("copper_wren",1,20,1);Pet hog=pet("shell_hog",1,20,6);var armor=fight(hog,vanilla);yes(armor.frames.stream().anyMatch(f->f.text.contains("takes 1 (3 armor)")),"Armor leaves minimum one damage");
        Pet shield=pet("copper_wren",1,20,1);shield.food="melon";var block=fight(shield,pet("copper_wren",13,2,1));yes(block.frames.stream().anyMatch(f->f.text.contains("takes 1 (12 armor)")),"Melon consumes first-hit protection");
        Pet pepper=pet("copper_wren",1,2,1);pepper.food="pepper";var survive=fight(pepper,pet("copper_wren",50,2,1));yes(survive.frames.stream().anyMatch(f->f.left.stream().anyMatch(p->p.health==1&&p.food.isEmpty())),"Golden pepper prevents one lethal hit");
        Pet bee=pet("wax_bee",1,1,1);var summoned=fight(bee,pet("copper_wren",1,3,1));yes(summoned.summons==1&&summoned.frames.stream().anyMatch(f->f.kind.equals("summon")),"Faint summon resolves");
        Pet phoenix=pet("sun_phoenix",1,1,6);phoenix.food="mushroom";var revive=fight(phoenix,pet("shell_hog",50,99,6));yes(revive.summons==2,"Phoenix and food revive once each without recursion");
        Pet ray=pet("drift_ray",1,30,3);var rayBattle=PetBattle.resolve(List.of(bee,ray),List.of(pet("copper_wren",4,25,1)),3);yes(rayBattle.frames.stream().anyMatch(f->f.text.startsWith("Drift Ray → Wax Drone +4")),"Summon synergy uses observer level");
        var retaliation=fight(pet("iron_crab",1,30,3),pet("iron_crab",1,30,3));yes(retaliation.frames.size()<100&&retaliation.strikes<=30,"Counters cannot infinitely counter");
        var frost=fight(pet("frost_fox",1,50,6),pet("copper_wren",2,30,1));yes(frost.frames.stream().allMatch(f->f.right.stream().allMatch(p->p.attack>=1)),"Attack debuffs have lower bound");
        Pet original=pet("sprout_slime",1,20,6);String before=JSON.toJson(original);PetBattle.resolve(List.of(original),List.of(pet("copper_wren",1,20,1)),1);yes(JSON.toJson(original).equals(before),"Battle copies never damage permanent pets");
        var tie=fight(pet("copper_wren",5,5,1),pet("copper_wren",5,5,1));yes(tie.outcome.equals("draw"),"Front strikes resolve simultaneously");
        for(var def:PetCatalog.PETS.values()){
            Pet p=pet(def.id(),8,20,6);var result=PetBattle.resolve(List.of(p,pet("wax_bee",3,3,1),pet("copper_wren",3,9,1)),List.of(pet("wax_bee",3,3,1),pet("iron_crab",5,15,3),pet("copper_wren",6,20,1)),17);result.validate();yes(!result.frames.isEmpty(),"Every creature is playable "+def.id());
        }
    }
    private static void saves(){
        AutoPetsState s=new AutoPetsState();yes(s.start(LocalDate.of(2026,12,15),0),"Start daily");AutoPetsState other=new AutoPetsState();other.start(LocalDate.of(2026,12,15),123);yes(JSON.toJson(s.run.offers).equals(JSON.toJson(other.run.offers)),"Daily offers ignore external seed and meta");
        AutoPetsRun r=s.run;offer(r,0,"wax_bee");r.buy(0,0);var resumed=copy(r);r.reroll(true);resumed.reroll(true);yes(JSON.toJson(r).equals(JSON.toJson(resumed)),"Save preserves next reroll exactly");
        r.fight();resumed=copy(r);yes(JSON.toJson(r.battle).equals(JSON.toJson(resumed.battle)),"Saved battle playback exact");
        r.trophies=10;r.lives=10;r.continueRun();s.sync(1);s.sync(2);yes(s.wins==1&&s.history.size()==1&&s.dailyBest.size()==1,"Completed arena recorded once");s.validate();
        String oldId=r.id;s.start(null,88);yes(!s.run.id.equals(oldId)&&s.wins==1&&s.achievements.contains("arena_clear"),"New team keeps permanent unlocks");
        AutoPetsRun bad=copy(s.run);bad.gold=-1;rejects(bad::validate,"Reject negative gold");bad=copy(s.run);bad.offers[0].id="unknown";rejects(bad::validate,"Reject unknown shop pet");
        AutoPetsRun thirty=run(7);thirty.team[0]=new Pet("copper_wren",thirty.nextUid++);thirty.round=30;thirty.fight();thirty.continueRun();yes(thirty.finished(),"Long draw-heavy arenas still terminate");
    }
    private static void duels(){
        PetDuelState.Invitation invite=new PetDuelState.Invitation();invite.id=UUID.randomUUID().toString();invite.host="1111111111";invite.guest="2222222222";invite.expires=1000;invite.seed=77;invite.team.add(pet("wax_bee",4,5,3));invite.validate();
        var guest=List.of(pet("sprout_slime",3,8,3));var match=PetDuelState.accept(invite,guest,900);var mirror=PetDuelState.accept(PetDuelState.copy(invite),guest,900);
        yes(JSON.toJson(match.result).equals(JSON.toJson(mirror.result)),"Contacts independently compute exact same battle");
        invite.team.getFirst().attack=99;yes(match.invitation.team.getFirst().attack==4,"Challenge lineup frozen against later shop changes");guest.getFirst().attack=99;yes(match.guests.getFirst().attack==3,"Accepted guest lineup frozen");
        PetDuelState saved=new PetDuelState();saved.self="2222222222";saved.match=match;saved.validate();PetDuelState resumed=JSON.fromJson(JSON.toJson(saved),PetDuelState.class);resumed.validate();yes(resumed.match.awaitingAck&&resumed.match.invitation.digest().equals(match.invitation.digest()),"Pending handshake survives restart");
        String before=PetDuelState.teamHash(match.guests);match.guests.getFirst().health++;yes(!PetDuelState.teamHash(match.guests).equals(before),"Snapshot digest rejects changed stats");
        saved.self="3333333333";rejects(saved::validate,"Duel must belong to the saved phone identity");
        var bad=PetDuelState.copy(invite);bad.team.getFirst().health=100;rejects(bad::validate,"Remote team cannot exceed permanent stat caps");
    }
    private static boolean simulate(long seed,boolean strategic){return simulateRun(seed,strategic).phase.equals("won");}
    public static AutoPetsRun winningSample(){for(int i=0;i<300;i++){AutoPetsRun r=simulateRun(i*59L+1,true);if(r.phase.equals("won"))return copy(r);}throw new IllegalStateException("No winning arena sample");}
    private static AutoPetsRun simulateRun(long seed,boolean strategic){
        AutoPetsRun r=run(seed);Random random=new Random(seed);
        while(!r.finished()){
            if(r.phase.equals("battle")){r.continueRun();continue;}
            for(int actions=0;actions<50&&r.gold>0;actions++){
                boolean changed=false;
                if(strategic){
                    int offer=-1,slot=-1;double best=-1;
                    for(int j=0;j<6;j++)if(r.offers[j]!=null){var d=PetCatalog.species(r.offers[j].id);for(int i=0;i<5;i++){
                        Pet p=r.team[i];double score=p==null?d.attack()+d.health()+7:p.id.equals(d.id())&&p.xp<6?12+(p.xp==2||p.xp==5?20:0)+d.tier():-1;
                        if(Set.of("bloom_tortoise","ancient_panda","moss_mule","circuit_cat","prism_golem").contains(d.id()))score+=7;
                        if(score>best){best=score;offer=j;slot=i;}
                    }}
                    if(r.gold>=3&&best>=0&&offer>=0&&slot>=0)changed=r.buy(offer,slot);
                    if(!changed&&r.gold>=3&&r.count()==5){
                        int weakest=0;for(int i=1;i<5;i++)if(r.team[i].attack+r.team[i].health<r.team[weakest].attack+r.team[weakest].health)weakest=i;
                        int improved=-1;double improvement=3;
                        for(int j=0;j<6;j++)if(r.offers[j]!=null){var d=PetCatalog.species(r.offers[j].id);double n=d.attack()+d.health()-r.team[weakest].attack-r.team[weakest].health;if(Set.of("bloom_tortoise","ancient_panda","prism_golem").contains(d.id()))n+=12;if(n>improvement){improvement=n;improved=j;}}
                        if(improved>=0){r.sell(weakest);changed=r.buy(improved,weakest);}
                    }
                    if(!changed&&r.gold>=3){int target=0;for(int i=1;i<5;i++)if(r.team[i]!=null&&(r.team[target]==null||r.team[i].attack+r.team[i].health>r.team[target].attack+r.team[target].health))target=i;for(int f=0;f<2;f++)if(r.foods[f]!=null&&r.team[target]!=null){if(r.foods[f].id.equals("training")&&r.team[target].xp==6)continue;changed=r.feed(f,target);if(changed)break;}}
                    if(!changed)changed=r.reroll(true);
                }else{
                    int action=random.nextInt(5);if(action<2&&r.gold>=3)changed=r.buy(random.nextInt(6),random.nextInt(5));else if(action==2&&r.gold>=3)changed=r.feed(random.nextInt(2),random.nextInt(5));else if(action==3&&r.count()>2)changed=r.sell(random.nextInt(5));else changed=r.reroll(true);
                }
                if(!changed&&r.gold<3)r.reroll(true);
            }
            if(r.count()==0){for(int i=0;i<6;i++)if(r.offers[i]!=null&&r.gold>=3){r.buy(i,0);break;}if(r.count()==0){r.retire();break;}}
            if(strategic){Arrays.sort(r.team,Comparator.nullsLast(Comparator.<Pet>comparingInt(p->Set.of("wax_bee","pebble_pup","chorus_bat","anchor_turtle").contains(p.id)?0:1).thenComparingInt(p->-(p.attack+p.health))));}
            yes(r.fight(),"Simulation enters battle");r.validate();
            if(r.round%4==0){AutoPetsRun resumed=copy(r);yes(JSON.toJson(r).equals(JSON.toJson(resumed)),"Simulated arena survives save");r=resumed;}
        }
        return r;
    }
    private static void gallery(Path out)throws Exception{
        BufferedImage image=new BufferedImage(720,660,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);g.setColor(new Color(0xeaf1e9));g.fillRect(0,0,720,660);int i=0;for(var d:PetCatalog.PETS.values()){int x=60+i%6*120,y=96+i/6*128;PetArt.pet(g,d.id(),x,y,79,0,false);g.setColor(new Color(0x384c45));g.setFont(new Font(Font.SANS_SERIF,Font.BOLD,11));String name=d.name();g.drawString(name,x-g.getFontMetrics().stringWidth(name)/2,y+21);i++;}g.dispose();ImageIO.write(image,"png",out.toFile());
    }
}
