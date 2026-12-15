package ultrafps.pulse.phone.apps.doom;

import java.util.*;

/** Bounded turn resolution. References to the owning run are passed, never stored in the save graph. */
public final class DungeonBattle {
    public static final class Foe {
        public String id;public int hp,maxHp,block,strength,armor,weak,vulnerable,poison,burn,regen,thorns,step,phase;
        public Foe(){}
        public Foe(String id,int ascension,double scale,boolean charged){var def=DungeonCatalog.ENEMIES.get(id);this.id=id;maxHp=Math.max(1,(int)Math.ceil(def.hp()*scale*(1+DungeonCatalog.ASCENSION_HP*ascension)));hp=maxHp;armor=def.armor();strength=(charged?1:0)+(int)Math.floor(ascension*DungeonCatalog.ASCENSION_STRENGTH);}
    }
    public ArrayList<Foe> foes=new ArrayList<>();
    public ArrayList<Integer> draw=new ArrayList<>(),hand=new ArrayList<>(),discard=new ArrayList<>(),exhaust=new ArrayList<>();
    public int energy=3,block,strength,plating,weak,vulnerable,poison,burn,regen,regenTurns,thorns,turn=1,played,attacks,skills,lastAttackBase,nextAttack,skillDiscount,energyDrain,lastDamage,totalDamage;
    public boolean retain;
    public int[] healing=new int[3];
    private transient boolean resolvingEnemy;
    public DungeonBattle(){}
    public DungeonBattle(DungeonRun run,String enemy,String minion){
        foes.add(new Foe(enemy,run.ascension,1,run.has("core")));if(minion!=null)foes.add(new Foe(minion,run.ascension,.66,run.has("core")));
        for(var card:run.deck)draw.add(card.uid);run.shuffle(draw);
        strength=run.has("glass")?3:0;thorns=run.has("crown")?2:0;
        startTurn(run);if(run.has("stout"))block=cap(block+7);
    }
    private static int cap(int value){return Math.clamp(value,0,999);}
    public int living(){return (int)foes.stream().filter(e->e.hp>0).count();}
    public int cost(DungeonRun.CardSlot slot){var c=DungeonCatalog.CARDS.get(slot.id);return Math.max(0,c.cost()-(skillDiscount>0&&!DungeonCatalog.attack(c)&&c.cost()>0?1:0));}
    public DungeonCatalog.Intent intent(Foe foe){
        return intentAtPhase(foe,foe.phase);
    }
    private DungeonCatalog.Intent intentAtPhase(Foe foe,int phase){
        var def=DungeonCatalog.ENEMIES.get(foe.id);var base=def.pattern()[foe.step%def.pattern().length];int hits=base.hits();
        if(foe.id.equals("architect")&&phase==2&&hits>0)hits++;
        int extra=foe.id.equals("regent")&&base.effect().equals("burn")?phase:0;
        return new DungeonCatalog.Intent(base.name(),base.damage()+(base.damage()>0?phase*2:0),hits,base.block()+phase*3,base.effect(),base.amount()+extra);
    }
    public record Forecast(DungeonCatalog.Intent intent,int hitDamage,int phase,boolean defeatedByEffects){}
    public Forecast forecast(Foe foe){
        int hp=Math.max(0,foe.hp-foe.poison-foe.burn),phase=foe.phase;
        if(DungeonCatalog.ENEMIES.get(foe.id).boss()&&hp>0)phase=Math.max(phase,hp*3<=foe.maxHp?2:hp*3<=foe.maxHp*2?1:0);
        var action=intentAtPhase(foe,phase);int strength=Math.min(999,foe.strength+(phase-foe.phase)*2+(turn>10?(turn>20?3:1):0));
        return new Forecast(action,hp==0?0:attackValue(action.damage()+strength,foe.weak>0,vulnerable>0),phase,hp==0);
    }
    public int intentDamage(Foe foe){return forecast(foe).hitDamage();}
    public static int attackValue(int raw,boolean weak,boolean vulnerable){return Math.max(0,(int)Math.floor(raw*(weak?.75:1)*(vulnerable?1.5:1)));}
    public int printedPower(DungeonRun run,DungeonRun.CardSlot slot,int target){
        var card=DungeonCatalog.CARDS.get(slot.id);int p=card.power(slot.upgraded),x=card.extra(slot.upgraded);
        return switch(card.kind()){
            case "chain"->p+x*played;
            case "critical"->p*(target>=0&&target<foes.size()&&foes.get(target).weak>0?2:1);
            case "execute"->p*(target>=0&&target<foes.size()&&foes.get(target).hp*10<foes.get(target).maxHp*3?2:1);
            case "revenge"->p+Math.min(x,lastDamage);
            case "echo"->lastAttackBase;
            default->p;
        };
    }
    public int attackPreview(DungeonRun run,DungeonRun.CardSlot card,int target){return attackValue(printedPower(run,card,target)+strength+nextAttack+(attacks==0&&run.has("quiver")?3:0),weak>0,target>=0&&target<foes.size()&&foes.get(target).vulnerable>0);}
    private void draw(DungeonRun run,int count){
        for(int i=0;i<count&&hand.size()<10;i++){
            if(draw.isEmpty()){if(discard.isEmpty())return;draw.addAll(discard);discard.clear();run.shuffle(draw);}
            hand.add(draw.removeLast());
        }
    }
    private void startTurn(DungeonRun run){
        block=cap((retain?block/2:0)+plating+(run.has("buckler")?2:0));retain=false;played=attacks=0;nextAttack=skillDiscount=0;
        energy=Math.max(1,3+(run.has("core")?1:0)-energyDrain);energyDrain=0;
        if(poison>0){hurtPlayer(run,poison,true);poison--;}
        if(burn>0){hurtPlayer(run,burn,true);burn/=2;}
        if(!run.phase.equals("combat"))return;
        if(healing[0]>0)run.heal(healing[0]);healing[0]=healing[1];healing[1]=healing[2];healing[2]=0;refreshHealing();
        draw(run,5+(run.has("ink")?1:0));
    }
    private void refreshHealing(){regen=healing[0];regenTurns=healing[2]>0?3:healing[1]>0?2:healing[0]>0?1:0;}
    private void hurtPlayer(DungeonRun run,int amount,boolean bypass){
        int damage=Math.max(0,amount);if(!bypass){int absorbed=Math.min(block,damage);block-=absorbed;damage-=absorbed;}
        int loss=Math.min(run.hp,damage);run.hp-=loss;totalDamage=cap(totalDamage+loss);if(resolvingEnemy)lastDamage=cap(lastDamage+loss);
        if(run.hp<=0){if(run.has("apple")&&!run.appleUsed){run.appleUsed=true;run.hp=Math.min(25,run.maxHp);run.note="Your Golden Apple caught you.";}else run.finish(false,"Defeated in battle");}
    }
    private void hurtFoe(DungeonRun run,Foe foe,int raw,boolean bypass,String source){
        if(foe.hp<=0||!run.phase.equals("combat"))return;
        int amount=Math.max(0,raw);
        if(!bypass){amount=Math.max(0,amount-foe.armor);int absorbed=Math.min(foe.block,amount);foe.block-=absorbed;amount-=absorbed;}
        foe.hp=Math.max(0,foe.hp-amount);
        if(foe.hp==0){run.kills++;if(source.equals("poison"))run.markers.add("poisoner");return;}
        if(DungeonCatalog.ENEMIES.get(foe.id).boss()){
            int next=foe.hp*3<=foe.maxHp?2:foe.hp*3<=foe.maxHp*2?1:0;
            if(next>foe.phase){int crossed=next-foe.phase;foe.strength=cap(foe.strength+2*crossed);foe.block=cap(foe.block+4*crossed);foe.phase=next;
                if(foe.id.equals("golem"))foe.armor=0;
                if(foe.id.equals("regent"))foe.thorns=cap(foe.thorns+crossed);
                if(foe.id.equals("architect"))foe.regen=cap(foe.regen+crossed);
                run.note=DungeonCatalog.ENEMIES.get(foe.id).name()+" enters phase "+(next+1)+"!";
            }
        }
    }
    private void attack(DungeonRun run,Foe foe,int power,int hits,boolean pierce){
        for(int i=0;i<hits&&foe.hp>0&&run.phase.equals("combat");i++){
            int value=attackValue(power,weak>0,foe.vulnerable>0);int thorns=foe.thorns;
            hurtFoe(run,foe,value,pierce,"attack");if(thorns>0)hurtPlayer(run,thorns,false);
        }
    }
    public boolean play(DungeonRun run,int uid,int target){
        if(!run.phase.equals("combat")||!hand.contains(uid)||played>=40)return false;
        var slot=run.card(uid);if(slot==null)return false;var card=DungeonCatalog.CARDS.get(slot.id);int pay=cost(slot),p=card.power(slot.upgraded),x=card.extra(slot.upgraded);
        boolean attack=DungeonCatalog.attack(card),aim=attack||Set.of("poison","entangle").contains(card.kind());
        if(energy<pay||aim&&(target<0||target>=foes.size()||foes.get(target).hp<=0)||card.kind().equals("echo")&&lastAttackBase==0||card.kind().equals("blood")&&run.hp<=x)return false;
        energy-=pay;if(!attack&&card.cost()>0&&skillDiscount>0)skillDiscount--;
        hand.remove(Integer.valueOf(uid));if(card.exhaust())exhaust.add(uid);else discard.add(uid);
        Foe foe=target>=0&&target<foes.size()?foes.get(target):null;
        if(attack){
            int base=printedPower(run,slot,target),bonus=strength+nextAttack+(attacks==0&&run.has("quiver")?3:0);nextAttack=0;
            if(!card.kind().equals("echo"))lastAttackBase=base;
            int hits=card.kind().equals("volley")?x:card.kind().equals("echo")?p:1;
            int before=foe.hp;
            if(card.kind().equals("storm")){for(Foe enemy:foes)if(enemy.hp>0){attack(run,enemy,base+bonus,1,false);if(enemy.hp>0)enemy.burn=cap(enemy.burn+x);}}
            else attack(run,foe,base+bonus,hits,card.kind().equals("pierce"));
            if(run.phase.equals("combat")&&foe.hp>0){
                if(card.kind().equals("fire"))foe.burn=cap(foe.burn+x);
                if(card.kind().equals("weaken"))foe.weak=cap(foe.weak+x);
                if(run.has("vial"))foe.poison=cap(foe.poison+1);
                if(attacks==0&&run.has("lantern"))foe.burn=cap(foe.burn+2);
            }
            if(card.kind().equals("drain"))run.heal(Math.max(0,before-foe.hp)/Math.max(1,x));attacks++;
        }else switch(card.kind()){
            case "block"->block=cap(block+p);
            case "poison"->foe.poison=cap(foe.poison+p);
            case "draw"->draw(run,p);
            case "energy"->energy=Math.min(10,energy+p);
            case "regen"->{for(int i=0;i<Math.min(healing.length,x);i++)healing[i]=cap(healing[i]+p);refreshHealing();}
            case "strength"->strength=cap(strength+p);
            case "cleanse"->{clearDebuffs();block=cap(block+p);}
            case "plating"->plating=cap(plating+p);
            case "blood"->{hurtPlayer(run,x,true);energy=Math.min(10,energy+p);draw(run,1);}
            case "heal"->run.heal(p);
            case "thorns"->{block=cap(block+p);thorns=cap(thorns+x);}
            case "shout"->{for(Foe enemy:foes)if(enemy.hp>0)enemy.weak=cap(enemy.weak+p);}
            case "scry"->{draw(run,p);nextAttack=cap(nextAttack+x);}
            case "ironheart"->{block=cap(block+p);strength=cap(strength+x);plating=cap(plating+x);}
            case "voidpulse"->{for(Foe enemy:foes)if(enemy.hp>0){enemy.poison=cap(enemy.poison+p);enemy.weak=cap(enemy.weak+x);}}
            case "scrap"->block=cap(block+p*Math.max(0,discard.size()-1));
            case "phoenix"->{run.heal(p);burn=0;}
            case "entangle"->{foe.weak=cap(foe.weak+p);foe.vulnerable=cap(foe.vulnerable+x);}
            case "glimmer"->{draw(run,p);skillDiscount=Math.min(3,skillDiscount+1);}
            case "bastion"->{block=cap(block+p);retain=true;}
            case "ancestral"->strength=cap(strength+p+run.relics.size()/Math.max(1,x));
            case "purity"->{clearDebuffs();draw(run,p);}
            default->throw new IllegalStateException("Unknown card effect");
        }
        if(!attack){skills++;if(run.has("coil")&&skills%3==0)energy=Math.min(10,energy+1);}
        played++;run.cardsPlayed++;if(played>=5)run.markers.add("combo");checkVictory(run);return true;
    }
    private void clearDebuffs(){weak=vulnerable=poison=burn=energyDrain=0;}
    private void checkVictory(DungeonRun run){if(run.phase.equals("combat")&&living()==0){if(totalDamage==0)run.markers.add("untouched");run.battleWon();}}
    public boolean endTurn(DungeonRun run){
        if(!run.phase.equals("combat"))return false;discard.addAll(hand);hand.clear();weak=Math.max(0,weak-1);lastDamage=0;
        int oldVulnerable=vulnerable;resolvingEnemy=true;
        for(Foe foe:foes){
            if(foe.hp<=0||!run.phase.equals("combat"))continue;foe.block=0;
            if(foe.poison>0){hurtFoe(run,foe,foe.poison,true,"poison");foe.poison--;}
            if(foe.burn>0){hurtFoe(run,foe,foe.burn,true,"burn");foe.burn/=2;}
            if(foe.hp<=0)continue;foe.hp=Math.min(foe.maxHp,foe.hp+foe.regen);
            if(turn>10)foe.strength=cap(foe.strength+(turn>20?3:1));
            var intent=intent(foe);foe.block=cap(intent.block());
            for(int hit=0;hit<intent.hits()&&foe.hp>0&&run.phase.equals("combat");hit++){
                hurtPlayer(run,attackValue(intent.damage()+foe.strength,foe.weak>0,vulnerable>0),false);
                if(thorns>0)hurtFoe(run,foe,thorns,true,"thorns");
            }
            if(run.phase.equals("combat")&&foe.hp>0)switch(intent.effect()){
                case "burn"->burn=cap(burn+intent.amount());case "poison"->poison=cap(poison+intent.amount());
                case "weak"->weak=cap(weak+intent.amount());case "vulnerable"->vulnerable=cap(vulnerable+intent.amount());
                case "strength"->foe.strength=cap(foe.strength+intent.amount());case "regen"->foe.regen=cap(foe.regen+intent.amount());
                case "thorns"->foe.thorns=cap(foe.thorns+intent.amount());case "heal"->foe.hp=Math.min(foe.maxHp,foe.hp+intent.amount());
                case "drain"->energyDrain=Math.min(2,energyDrain+intent.amount());default->{}
            }
            foe.weak=Math.max(0,foe.weak-1);foe.vulnerable=Math.max(0,foe.vulnerable-1);foe.step++;
        }
        resolvingEnemy=false;if(oldVulnerable>0)vulnerable=Math.max(0,vulnerable-1);run.turns++;checkVictory(run);
        if(run.phase.equals("combat")){turn++;if(turn>100)run.finish(false,"The encounter collapsed after 100 turns");else startTurn(run);}return true;
    }
    public void validate(DungeonRun run){
        if(foes==null||foes.isEmpty()||foes.size()>2||hand==null||draw==null||discard==null||exhaust==null||hand.size()>10||turn<1||turn>101||energy<0||energy>10||played<0||played>40)throw new IllegalArgumentException("Invalid dungeon battle");
        for(int stat:new int[]{block,strength,plating,weak,vulnerable,poison,burn,regen,regenTurns,thorns,nextAttack,skillDiscount,energyDrain,lastDamage,totalDamage,lastAttackBase,attacks,skills})if(stat<0||stat>10000)throw new IllegalArgumentException("Invalid combat stat");
        if(healing==null||healing.length!=3||regen!=healing[0]||regenTurns!=(healing[2]>0?3:healing[1]>0?2:healing[0]>0?1:0))throw new IllegalArgumentException("Invalid healing schedule");for(int heal:healing)if(heal<0||heal>999)throw new IllegalArgumentException("Invalid healing amount");
        Set<Integer> seen=new HashSet<>();for(var pile:List.of(hand,draw,discard,exhaust))for(Integer uid:pile)if(uid==null||run.card(uid)==null||!seen.add(uid))throw new IllegalArgumentException("Invalid card piles");
        if(seen.size()!=run.deck.size())throw new IllegalArgumentException("Dungeon card conservation failed");
        for(Foe foe:foes){if(foe==null||!DungeonCatalog.ENEMIES.containsKey(foe.id)||foe.maxHp<1||foe.maxHp>5000||foe.hp<0||foe.hp>foe.maxHp||foe.phase<0||foe.phase>2||foe.step<0||foe.step>101)throw new IllegalArgumentException("Invalid dungeon enemy");for(int stat:new int[]{foe.block,foe.strength,foe.armor,foe.weak,foe.vulnerable,foe.poison,foe.burn,foe.regen,foe.thorns})if(stat<0||stat>999)throw new IllegalArgumentException("Invalid enemy stat");}
    }
}
