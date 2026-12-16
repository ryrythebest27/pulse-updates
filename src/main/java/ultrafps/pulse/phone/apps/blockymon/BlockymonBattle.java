package ultrafps.pulse.phone.apps.blockymon;

import java.util.*;

/** Bounded deterministic combat; no real-time input or network authority is assumed. */
public final class BlockymonBattle {
    public static final class Fighter {
        public BlockymonCreature creature;
        // Attack, Defense, Special Attack, Special Defense, Speed, Evasion stages.
        public int[] stages=new int[6],status=new int[6]; // Burn, Freeze, Poison, Stun, Weakness, Regeneration
        public boolean guard,arrival=true;
        public int cooldown;
        public Fighter(){}
        Fighter(BlockymonCreature c){creature=c.copy();creature.energy=c.passive==15?10:6;}
        void validate(){if(creature==null||stages==null||stages.length!=6||status==null||status.length!=6||cooldown<0||cooldown>2)throw new IllegalArgumentException("Invalid fighter");creature.validate();for(int s:stages)if(s< -3||s>3)throw new IllegalArgumentException("Invalid stat stage");for(int s:status)if(s<0||s>5)throw new IllegalArgumentException("Invalid status");}
        public String conditions(){String[] names={"Burn","Freeze","Poison","Stun","Weakness","Regen"},stats={"Atk","Def","SpA","SpD","Speed","Evade"};ArrayList<String> text=new ArrayList<>();for(int i=0;i<6;i++)if(status[i]>0)text.add(names[i]+" "+status[i]);for(int i=0;i<6;i++)if(stages[i]!=0)text.add(stats[i]+(stages[i]>0?"+":"")+stages[i]);return String.join(" · ",text);}
    }
    public record Action(String kind,int slot){}
    public String id,kind="wild",opponent="Wild encounter",result="";
    public int region,turn,active,enemyActive,itemsUsed,coins,xp;
    public ArrayList<Fighter> allies=new ArrayList<>(),enemies=new ArrayList<>();
    public ArrayList<String> log=new ArrayList<>();
    public BlockymonRandom random=new BlockymonRandom();
    public boolean settled,ranked;
    public BlockymonBattle(){}
    public static BlockymonBattle create(List<BlockymonCreature> team,List<BlockymonCreature> foes,long seed,String kind,String opponent,int region){
        if(team.isEmpty()||foes.isEmpty()||team.size()>6||foes.size()>6)throw new IllegalArgumentException("Battle team");
        BlockymonBattle b=new BlockymonBattle();b.random=new BlockymonRandom(seed);b.id=b.random.id();b.kind=kind;b.opponent=opponent;b.region=region;
        for(var c:team)b.allies.add(new Fighter(c));for(var c:foes)b.enemies.add(new Fighter(c));b.active=b.living(b.allies);b.enemyActive=b.living(b.enemies);if(b.active<0||b.enemyActive<0)throw new IllegalArgumentException("No healthy team");
        b.note(opponent+" approaches. Choose an attack or switch.");return b;
    }
    public boolean finished(){return !result.isEmpty();}
    public Fighter player(){return allies.get(active);}
    public Fighter enemy(){return enemies.get(enemyActive);}
    public boolean needsSwitch(){return !finished()&&player().creature.hp==0;}
    private int living(List<Fighter> team){for(int i=0;i<team.size();i++)if(team.get(i).creature.hp>0)return i;return -1;}
    public void note(String line){log.add(line);while(log.size()>12)log.removeFirst();}
    private static double stage(int value){return value>=0?1+value*.25:1/(1+Math.abs(value)*.25);}
    public static double speed(Fighter f){double speed=f.creature.stat(5)*stage(f.stages[4]);if(f.creature.passive==12)speed*=1.15;if(f.creature.held==3)speed*=1.12;return speed;}
    public static double matchup(Fighter attacker,Fighter defender,BlockymonCatalog.Move move){return attacker.arrival&&attacker.creature.passive==9?Math.max(1,BlockymonCatalog.effectiveness(move.type(),defender.creature.def())):BlockymonCatalog.effectiveness(move.type(),defender.creature.def());}
    public static int expectedDamage(Fighter a,Fighter d,BlockymonCatalog.Move m){
        if(m.power()==0)return 0;double offense=a.creature.stat(m.special()?3:1)*stage(a.stages[m.special()?2:0]),defense=d.creature.stat(m.special()?4:2)*stage(d.stages[m.special()?3:1]);
        double value=((2*a.creature.level/5.0+2)*m.power()*offense/Math.max(1,defense)/30+3);
        var s=a.creature.def();if(m.type()==s.type()||m.type()==s.second())value*=1.2;value*=matchup(a,d,m);
        if(a.status[0]>0&&!m.special())value*=.8;if(a.status[4]>0)value*=.75;if(a.creature.passive==6&&Arrays.stream(d.status).anyMatch(v->v>0))value*=1.2;
        if(a.creature.passive==10&&d.creature.hp*2<d.creature.maxHp())value*=1.15;if(a.creature.passive==16&&a.creature.hp*3<a.creature.maxHp())value*=1.25;
        if(a.creature.held==1)value*=1.1;if(d.creature.held==2)value*=.9;if(d.creature.passive==3&&!m.special())value*=.88;if(d.arrival&&d.creature.passive==1)value*=.75;if(d.guard)value*=.55;
        if(m.effect().equals("critical")&&d.status[4]>0)value*=2;return Math.max(1,(int)Math.floor(value));
    }
    public Action enemyAction(){
        Fighter a=enemy(),d=player();double best=-1;int selected=-1;
        for(int i=0;i<4;i++){var m=BlockymonCatalog.move(a.creature.moves.get(i));if(m.cost()>Math.min(10,a.creature.energy+2)||a.cooldown>0&&m.effect().equals("cooldown"))continue;
            double value=expectedDamage(a,d,m)*m.accuracy()/100.0;
            if(m.power()==0)value=switch(m.effect()){case "heal"->a.creature.hp*2<a.creature.maxHp()?a.creature.maxHp()*.35:0;case "regen"->a.status[5]==0&&a.creature.hp<a.creature.maxHp()*.7?a.creature.maxHp()*.25:0;case "attack","surge"->turn<4?10:2;case "guard","defense"->a.creature.hp*2>a.creature.maxHp()&&turn<5?8:0;case "charge"->a.creature.energy<3?18:0;default->4;};
            if(m.power()>0&&!m.effect().isEmpty())value+=3;
            value*=.94+random.pick(13)/100.0;if(value>best){best=value;selected=i;}
        }
        return selected<0?new Action("rest",0):new Action("move",selected);
    }
    public boolean legal(Action action,boolean ally){
        if(action==null||action.kind()==null||finished())return false;var team=ally?allies:enemies;int index=ally?active:enemyActive;Fighter at=team.get(index);
        if(action.kind().equals("switch"))return action.slot()>=0&&action.slot()<team.size()&&action.slot()!=index&&team.get(action.slot()).creature.hp>0;
        if(at.creature.hp<=0)return false;
        return switch(action.kind()){
            case "move"->action.slot()>=0&&action.slot()<4&&BlockymonCatalog.move(at.creature.moves.get(action.slot())).cost()<=Math.min(10,at.creature.energy+2+(at.creature.held==6?1:0))&&!(at.cooldown>0&&BlockymonCatalog.move(at.creature.moves.get(action.slot())).effect().equals("cooldown"));
            case "rest"->true;
            case "berry"->ally&&itemsUsed<3&&at.creature.hp<at.creature.maxHp();
            case "remedy"->ally&&itemsUsed<3&&Arrays.stream(at.status).anyMatch(v->v>0);
            case "bond","flee"->ally&&kind.equals("wild");
            default->false;
        };
    }
    public boolean act(String kind,int slot){return resolve(new Action(kind,slot),null);}
    /** A supplied opposing action enables deterministic friend duels with simultaneous choices. */
    public boolean resolve(Action chosen,Action opposing){
        if(!legal(chosen,true))return false;
        if(needsSwitch()&&!kind.equals("duel")){
            if(!chosen.kind().equals("switch"))return false;switchTo(true,chosen.slot());return true;
        }
        Action foe=opposing==null?enemyAction():opposing;if(!legal(foe,false))return false;
        if(kind.equals("duel")&&(player().creature.hp==0||enemy().creature.hp==0)){
            if(player().creature.hp==0&&!chosen.kind().equals("switch")||enemy().creature.hp==0&&!foe.kind().equals("switch"))return false;
            if(player().creature.hp==0)switchTo(true,chosen.slot());if(enemy().creature.hp==0)switchTo(false,foe.slot());return true;
        }
        int playerIndex=active,foeIndex=enemyActive;turn++;
        int pPriority=chosen.kind().equals("switch")?3:Set.of("berry","remedy","bond","flee").contains(chosen.kind())?2:0;
        int ePriority=foe.kind().equals("switch")?3:0;
        boolean first=pPriority>ePriority||pPriority==ePriority&&(speed(player())>speed(enemy())||speed(player())==speed(enemy())&&random.chance(50));
        if(first){perform(true,chosen);if(!finished()&&enemies.get(foeIndex).creature.hp>0)perform(false,foe);}else{perform(false,foe);if(!finished()&&allies.get(playerIndex).creature.hp>0)perform(true,chosen);}
        finishCheck();
        if(!finished()&&!kind.equals("duel")&&enemy().creature.hp==0)switchTo(false,living(enemies));
        if(!finished()&&turn>=80){double a=healthRatio(allies),b=healthRatio(enemies);result=a==b?"tie":a>b?"win":"loss";note("The 80-turn limit ends this battle on remaining team health.");}
        return true;
    }
    private static double healthRatio(List<Fighter> team){return team.stream().mapToDouble(f->f.creature.hp/(double)f.creature.maxHp()).sum()/team.size();}
    private void finishCheck(){if(finished())return;if(living(allies)<0&&living(enemies)<0){result="tie";note("Both teams are exhausted. The battle is a draw.");}else if(living(allies)<0){result="loss";note("Your team is exhausted. The camp will help you recover.");}else if(living(enemies)<0){result="win";note("Victory! Your whole team gains experience.");}}
    private void switchTo(boolean ally,int index){if(index<0)return;var team=ally?allies:enemies;if(ally)active=index;else enemyActive=index;Fighter f=team.get(index);Arrays.fill(f.stages,0);f.arrival=true;f.guard=false;note((ally?"You send ":"Opponent sends ")+f.creature.name()+".");}
    private void perform(boolean ally,Action action){
        if(action.kind().equals("switch")){switchTo(ally,action.slot());return;}
        Fighter a=ally?player():enemy(),d=ally?enemy():player();BlockymonCreature c=a.creature;
        if(c.hp<=0)return;c.energy=Math.min(10,c.energy+2+(c.held==6?1:0));a.guard=false;if(a.cooldown>0)a.cooldown--;
        boolean skip=(action.kind().equals("move")||action.kind().equals("rest"))&&(a.status[1]>0&&random.chance(60)||a.status[3]>0&&random.chance(35));
        if(skip){note(c.name()+" cannot act this turn.");after(a);return;}
        switch(action.kind()){
            case "berry"->{itemsUsed++;heal(a,.4);note("Heartberry restores "+c.name()+".");}
            case "remedy"->{itemsUsed++;Arrays.fill(a.status,0);note("Clearleaf removes all statuses.");}
            case "bond"->{
                double missing=1-d.creature.hp/(double)d.creature.maxHp();double chance=(.2+missing*.65+(Arrays.stream(d.status).anyMatch(v->v>0)?.12:0))*(1-d.creature.def().rarity()*.13);
                if(d.creature.hp*2>d.creature.maxHp()){note("Weaken the wild creature below half HP first.");}
                else if(random.pick(10000)<chance*10000){result="caught";note(d.creature.name()+" accepts your Bondberry and joins you!");}
                else note("The wild creature is not ready to join yet.");
            }
            case "flee"->{if(random.pick(100)<Math.clamp((int)(65*speed(a)/Math.max(1,speed(d))),25,95)){result="fled";note("You return safely to camp.");}else note("The wild creature blocks your retreat.");}
            case "rest"->{c.energy=Math.min(10,c.energy+4);heal(a,.03);note(c.name()+" gathers energy.");}
            case "move"->{var move=BlockymonCatalog.move(c.moves.get(action.slot()));c.energy-=move.cost();int accuracy=move.accuracy()+(c.passive==14?10:0)-d.stages[5]*5;
                if(random.pick(100)>=Math.clamp(accuracy,20,100)){note(c.name()+" misses "+move.name()+".");break;}
                int damage=0;
                if(move.power()>0){damage=expectedDamage(a,d,move);boolean critical=random.pick(c.held==5?8:16)==0;damage=Math.max(1,(int)Math.floor(damage*(.92+random.pick(17)/100.0)*(critical?1.5:1)));damage=Math.min(d.creature.hp,damage);d.creature.hp-=damage;note(c.name()+" · "+move.name()+" deals "+damage+(critical?" critical":"")+" damage"+(matchup(a,d,move)>1?" · super effective!":matchup(a,d,move)<1?" · resisted.":"."));
                    if(d.creature.passive==5)d.creature.energy=Math.min(10,d.creature.energy+1);if(d.creature.passive==11&&!move.special())c.hp=Math.max(0,c.hp-Math.max(1,d.creature.maxHp()*8/100));
                    if(c.passive==0&&move.type()==0)c.energy=Math.min(10,c.energy+2);if(c.passive==2&&move.type()==2)heal(a,.05);if(c.passive==4&&move.type()==4&&d.creature.passive!=8)d.status[4]=3;
                }else note(c.name()+" uses "+move.name()+".");
                if(move.power()==0||move.amount()>=100||random.chance(move.amount()))effect(a,d,move,damage);
                if(move.effect().equals("cooldown"))a.cooldown=1;
                if(move.power()>0){a.arrival=false;d.arrival=false;}
            }
            default->throw new IllegalArgumentException("Battle action");
        }
        after(a);
    }
    private void heal(Fighter f,double fraction){double multiplier=f.creature.passive==13?1.35:1;f.creature.hp=Math.min(f.creature.maxHp(),f.creature.hp+Math.max(1,(int)(f.creature.maxHp()*fraction*multiplier)));}
    private void effect(Fighter a,Fighter d,BlockymonCatalog.Move m,int damage){
        switch(m.effect()){
            case "burn"->d.status[0]=4;case "freeze"->d.status[1]=2;case "poison"->d.status[2]=4;case "stun"->d.status[3]=2;case "weak"->{if(d.creature.passive!=8)d.status[4]=3;}
            case "regen"->a.status[5]=3;case "attack"->{raise(a,0,1);raise(a,2,1);}case "defense"->{raise(a,1,1);raise(a,3,1);}case "slow"->raise(d,4,-1);case "break"->{raise(d,1,-1);raise(d,3,-1);}case "surge"->{raise(a,2,1);raise(a,4,1);a.creature.energy=Math.min(10,a.creature.energy+1);}case "evade"->raise(a,5,1);case "guard"->a.guard=true;
            case "charge"->{a.creature.energy=Math.min(10,a.creature.energy+4);heal(a,.03);}case "heal"->heal(a,.3);case "drain"->{if(damage>0)a.creature.hp=Math.min(a.creature.maxHp(),a.creature.hp+damage*4/10);}case "cleanse"->{Arrays.fill(a.status,0);a.creature.energy=Math.min(10,a.creature.energy+1);}default->{}
        }
    }
    private static void raise(Fighter f,int index,int amount){f.stages[index]=Math.clamp(f.stages[index]+amount,-3,3);}
    private void after(Fighter f){
        var c=f.creature;if(c.hp==0)return;
        if(f.status[0]>0)c.hp=Math.max(0,c.hp-Math.max(1,c.maxHp()*5/100));if(f.status[2]>0)c.hp=Math.max(0,c.hp-Math.max(1,c.maxHp()*7/100));
        if(c.hp>0){if(f.status[5]>0){heal(f,.08);if(c.passive==17)c.energy=Math.min(10,c.energy+1);}if(c.passive==7)heal(f,.03);if(c.held==4)heal(f,.03);}
        for(int i=0;i<6;i++)if(f.status[i]>0)f.status[i]--;
    }
    public void validate(){
        if(id==null||!id.matches("[0-9a-f-]{36}")||!Set.of("wild","trainer","champion","daily","tournament","duel").contains(kind)||opponent==null||opponent.length()>80||!Set.of("","win","loss","tie","caught","fled").contains(result)||region<0||region>7||turn<0||turn>80||itemsUsed<0||itemsUsed>3||allies==null||enemies==null||allies.isEmpty()||allies.size()>6||enemies.isEmpty()||enemies.size()>6||active<0||active>=allies.size()||enemyActive<0||enemyActive>=enemies.size()||log==null||log.size()>12||random==null||random.state==0||coins<0||coins>100000||xp<0||xp>100000)throw new IllegalArgumentException("Invalid saved battle");
        for(Fighter f:allies)f.validate();for(Fighter f:enemies)f.validate();for(String line:log)if(line==null||line.length()>220)throw new IllegalArgumentException("Battle log");
    }
}
