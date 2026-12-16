package ultrafps.pulse.phone.apps.autopets;

import java.util.*;

/** Independent, deterministic combat copies; summons and reactions have explicit finite budgets. */
public final class PetBattle {
    public static final int MAX_FRAMES=240,MAX_STRIKES=300,MAX_SUMMONS=64;
    public static final class View {
        public String id,food;public int uid,attack,health,maxHealth,level,armor;
        public View(){}
        View(Unit u){id=u.id;food=u.food;uid=u.uid;attack=u.attack;health=Math.max(0,u.health);maxHealth=u.maxHealth;level=u.level;armor=u.armor+u.level*(u.id.equals("shell_hog")?1:0)+(u.food.equals("shell")?2:0);}
    }
    public static final class Frame {
        public String text,kind;public int actor,side;public ArrayList<View> left=new ArrayList<>(),right=new ArrayList<>();
        public Frame(){}
    }
    public static final class Result {
        public String outcome;public int strikes,summons;public ArrayList<Frame> frames=new ArrayList<>();
        public Result(){}
        public void validate(){
            if(outcome==null||!Set.of("win","loss","draw").contains(outcome)||strikes<0||strikes>MAX_STRIKES||summons<0||summons>MAX_SUMMONS||frames==null||frames.isEmpty()||frames.size()>MAX_FRAMES)throw new IllegalArgumentException("Invalid battle result");
            for(Frame f:frames){if(f==null||f.text==null||f.text.length()>160||f.kind==null||!Set.of("start","buff","hit","faint","summon","strike","end").contains(f.kind)||f.side< -1||f.side>1||f.left==null||f.right==null||f.left.size()>5||f.right.size()>5)throw new IllegalArgumentException("Invalid battle frame");
                HashSet<Integer> ids=new HashSet<>();for(View v:both(f.left,f.right))if(v==null||v.uid<1||!ids.add(v.uid)||!PetCatalog.PETS.containsKey(v.id)&&!"wax_drone".equals(v.id)||v.food==null||!v.food.isEmpty()&&!PetCatalog.FOODS.containsKey(v.food)||v.attack<1||v.attack>300||v.health<0||v.health>v.maxHealth||v.maxHealth<1||v.maxHealth>300||v.level<1||v.level>3||v.armor<0||v.armor>100)throw new IllegalArgumentException("Invalid creature frame");
            }
        }
    }
    private static <T>List<T> both(List<T>a,List<T>b){ArrayList<T> out=new ArrayList<>(a);out.addAll(b);return out;}
    private static final class Unit {
        String id,food;int uid,side,attack,health,maxHealth,level,armor,before,hurt,friendFaints,summoned;boolean revived;
        Unit(Pet p,int uid,int side){id=p.id;food=p.food;this.uid=uid;this.side=side;attack=p.attack;health=maxHealth=p.health;level=p.level();}
    }
    private final ArrayList<Unit>[] lines;
    private final PetRandom random;
    private final Result result=new Result();
    private int nextId=1,operations;
    @SuppressWarnings("unchecked") private PetBattle(List<Pet> a,List<Pet>b,long seed){
        random=new PetRandom(seed);lines=new ArrayList[]{new ArrayList<>(),new ArrayList<>()};
        for(int side=0;side<2;side++)for(Pet p:side==0?a:b)if(p!=null){p.validate();lines[side].add(new Unit(p,nextId++,side));}
    }
    /** Suitable for future accepted friend matches: caller supplies validated team snapshots and a shared seed. */
    public static Result resolve(List<Pet>a,List<Pet>b,long seed){
        if(a==null||b==null||a.size()>5||b.size()>5)throw new IllegalArgumentException("A battle needs at most five pets per side");return new PetBattle(a,b,seed).run();
    }
    private Unit front(int side){return lines[side].isEmpty()?null:lines[side].getFirst();}
    private List<Unit> alive(int side,Unit except){return lines[side].stream().filter(u->u.health>0&&u!=except).toList();}
    private Unit behind(Unit u){int at=lines[u.side].indexOf(u);return at>=0&&at+1<lines[u.side].size()?lines[u.side].get(at+1):null;}
    private void emit(String text,String kind,Unit actor){
        Frame f=new Frame();f.text=text;f.kind=kind;f.actor=actor==null?0:actor.uid;f.side=actor==null?-1:actor.side;
        for(Unit u:lines[0])f.left.add(new View(u));for(Unit u:lines[1])f.right.add(new View(u));
        if(result.frames.size()<MAX_FRAMES)result.frames.add(f);else if(kind.equals("end"))result.frames.set(MAX_FRAMES-1,f);
    }
    private String name(Unit u){return PetCatalog.species(u.id).name();}
    private void buff(Unit target,int a,int h,Unit source){if(target==null||target.health<=0)return;int health=Math.min(h,300-target.maxHealth);target.attack=Math.clamp(target.attack+a,1,300);target.maxHealth+=health;target.health=Math.min(target.maxHealth,target.health+health);emit(name(source)+" → "+name(target)+" +"+a+" / +"+health,"buff",source);}
    private void randomBuff(Unit source,int count,int attack,int health){
        ArrayList<Unit> pool=new ArrayList<>(alive(source.side,source));for(int n=0;n<count&&!pool.isEmpty();n++)buff(pool.remove(random.bound(pool.size())),attack,health,source);
    }
    private void damage(Unit target,Unit source,int damage,boolean react){
        if(target==null||target.health<=0||damage<=0||++operations>4000)return;
        int armor=target.armor+(target.id.equals("shell_hog")?target.level:0)+(target.food.equals("shell")?2:0);
        if(target.food.equals("melon")){armor+=12;target.food="";}
        int hit=Math.max(1,damage-armor);
        if(hit>=target.health&&target.food.equals("pepper")){hit=target.health-1;target.food="";}
        target.health-=hit;emit(name(target)+" takes "+hit+(armor>0?" ("+armor+" armor)":""),"hit",target);
        if(target.health>0&&react&&target.hurt<3){
            if(target.id.equals("sprout_slime")){target.hurt++;buff(target,2*target.level,0,target);}
            else if(target.id.equals("iron_crab")&&source!=null&&source.health>0){target.hurt++;damage(source,target,2*target.level,false);}
        }
    }
    private void aoe(Unit source,int damage){for(Unit target:new ArrayList<>(alive(1-source.side,null)))damage(target,source,damage,true);}
    private void start(Unit u){
        if(u.health<=0)return;int l=u.level;var enemy=lines[1-u.side];
        switch(u.id){
            case "redstone_finch"->{if(!enemy.isEmpty())damage(enemy.getLast(),u,2*l,true);}
            case "quartz_owl"->buff(behind(u),2*l,2*l,u);
            case "crystal_stag"->{var friends=alive(u.side,u);if(!friends.isEmpty())buff(friends.getLast(),(int)Math.ceil(u.attack*.2*l),(int)Math.ceil(u.health*.2*l),u);}
            case "prism_golem"->{for(Unit p:new ArrayList<>(alive(u.side,null)))buff(p,l,l,u);}
            case "ender_lynx"->{if(enemy.size()>1){Collections.swap(enemy,0,enemy.size()-1);emit("Ender Lynx swaps the enemy front and back","buff",u);}buff(front(u.side),4*l,0,u);}
            default->{}
        }
    }
    private void before(Unit u){
        if(u==null||u.health<=0||u.before>=3)return;int l=u.level;var enemy=lines[1-u.side];
        switch(u.id){
            case "ember_cub"->{u.before++;if(!enemy.isEmpty())damage(enemy.getLast(),u,2*l,true);}
            case "frost_fox"->{u.before++;Unit first=front(1-u.side);if(first!=null){first.attack=Math.max(1,first.attack-l);emit("Frost Fox chills "+name(first)+" −"+l+" attack","buff",u);}}
            case "storm_serpent"->{u.before++;aoe(u,2*l);}
            default->{}
        }
    }
    private void after(Unit u){
        if(u==null||u.health<=0)return;var enemy=lines[1-u.side];
        if(u.id.equals("rune_wolf")&&u.summoned<3){u.summoned++;if(enemy.size()>1)damage(enemy.get(1),u,4*u.level,true);}
        if(u.food.equals("chili")&&enemy.size()>1)damage(enemy.get(1),u,5,true);
    }
    private void spawn(Unit source,int position,String id,int attack,int health,boolean revived){
        if(lines[source.side].size()>=5||result.summons>=MAX_SUMMONS)return;result.summons++;
        Pet p=new Pet(id,1);p.attack=Math.clamp(attack,1,99);p.health=Math.clamp(health,1,99);
        Unit unit=new Unit(p,nextId++,source.side);unit.level=source.level;unit.revived=revived;lines[source.side].add(Math.clamp(position,0,lines[source.side].size()),unit);emit(name(source)+" summons "+name(unit),"summon",source);
        for(Unit friend:new ArrayList<>(alive(source.side,unit)))if(friend.id.equals("drift_ray")&&friend.summoned<5){friend.summoned++;buff(unit,2*friend.level,0,friend);}
    }
    private void settle(){
        for(int n=0;n<150&&operations<=4000;n++){
            Unit dead=null;for(int side=0;side<2&&dead==null;side++)for(Unit u:lines[side])if(u.health<=0){dead=u;break;}
            if(dead==null)return;int at=lines[dead.side].indexOf(dead),l=dead.level;lines[dead.side].remove(dead);emit(name(dead)+" faints","faint",dead);
            for(Unit friend:new ArrayList<>(alive(dead.side,null)))if(friend.friendFaints<5){
                if(friend.id.equals("blaze_kite")){friend.friendFaints++;var targets=alive(1-dead.side,null);if(!targets.isEmpty())damage(targets.get(random.bound(targets.size())),friend,3*friend.level,true);}
                else if(friend.id.equals("amethyst_hydra")){friend.friendFaints++;buff(friend,3*friend.level,3*friend.level,friend);}
            }
            switch(dead.id){
                case "pebble_pup"->randomBuff(dead,1,2*l,l);
                case "wax_bee"->spawn(dead,at,"wax_drone",2*l,2*l,false);
                case "spore_toad"->aoe(dead,3*l);
                case "chorus_bat"->randomBuff(dead,2,3*l,3*l);
                case "anchor_turtle"->{Unit first=front(dead.side);if(first!=null){first.armor=Math.min(50,first.armor+2*l);emit("Anchor Turtle grants "+2*l+" armor","buff",dead);}}
                case "honey_drake"->{spawn(dead,at,"wax_drone",4*l,4*l,false);spawn(dead,at+1,"wax_drone",4*l,4*l,false);}
                case "sun_phoenix"->{if(!dead.revived)spawn(dead,at,dead.id,4*l,4*l,true);}
                default->{}
            }
            if(dead.food.equals("honey"))spawn(dead,at,"wax_drone",1,1,false);
            else if(dead.food.equals("mushroom"))spawn(dead,at,dead.id,3,3,true);
        }
    }
    private Result run(){
        emit("Your front pet is on the left. Battle boosts are temporary.","start",null);
        ArrayList<Unit> starts=new ArrayList<>();int first=random.bound(2);for(int side:new int[]{first,1-first})starts.addAll(lines[side]);
        starts.sort(Comparator.<Unit>comparingInt(u->-u.attack)); // Stable tie order uses the shared seed.
        for(Unit u:starts){start(u);settle();}
        while(!lines[0].isEmpty()&&!lines[1].isEmpty()&&result.strikes<MAX_STRIKES&&operations<4000){
            Unit a=front(0),b=front(1);before(a);before(b);settle();
            if(front(0)!=a||front(1)!=b)continue;
            result.strikes++;emit("Strike "+result.strikes+": "+name(a)+" vs "+name(b),"strike",a);
            int left=a.attack,right=b.attack;damage(b,a,left,true);damage(a,b,right,true);after(a);after(b);settle();
        }
        result.outcome=lines[0].isEmpty()?lines[1].isEmpty()?"draw":"loss":lines[1].isEmpty()?"win":"draw";
        emit(result.outcome.equals("win")?"Your team wins!":result.outcome.equals("loss")?"The other team wins.":"A draw — neither team loses hearts.","end",null);result.validate();return result;
    }
}
