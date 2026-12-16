package ultrafps.pulse.phone.apps.beddefense;

import java.util.*;

/** Deterministic fixed-step simulation. It is independent of Minecraft and audio/UI code. */
public final class BedRun {
    public static final int MAX_WAVE=1_000_000;
    public static final class Block {public int type;public double hp,max;public Block(){}Block(int type,double max){this.type=type;hp=this.max=max;}}
    public static final class Stack {public ArrayList<Block> layers=new ArrayList<>();}
    public static final class Tower {public int tile,type,level=1,branch,targetMode,kills,shots,shotPhase=-1,target=-1;public double hp=180,cool,disabled,damageDealt,focus;public double[] invested=new double[4];}
    public static final class Trap {public int type,uses;public double cool;}
    public static final class Enemy {public int id,type,routeAt,goal=-1;public double x,z,hp,max,cool,ability,slow=1,slowFor,freeze,freezeImmune,burn,burnPower,weak,marked,shatter,retreat,retreatLock,age;public boolean visible;public int[] route=new int[0];public int routeVersion=-1;}
    public static final class Golem {public int station,branch;public double x,z,hp,max,damage,cool;}
    public static final class Projectile {public int target,type,source;public double x,z,y,tx,tz,damage,radius,speed;public boolean piercing;}
    public static final class Effect {public int color;public double x,z,y,life,max,size;public String text="";}
    public String id=UUID.randomUUID().toString();
    public int mapId,difficulty,wave,kills,breaches,xpEarned,accountedXp,nextId=1,pathVersion,allowedTower=-1,unlockedXp,genCap=4,bedStyle,towerStyle,graphics=1;
    public long random=1;
    public double bedHp=500,prep=15,spawnClock,totalSeconds,waveSeconds,accumulator;
    public boolean active,ended,victory,autoStart,paused,autoReload;
    public int speed=1,spawnAt;
    public boolean[] challenges=new boolean[7],bridges=new boolean[289];
    public double[] money={120,12,0,0},generatorProgress=new double[4];
    public int[] generators={1,1,0,0},team=new int[8],queue=new int[0];
    public Stack[] blocks=new Stack[289];public Tower[] towers=new Tower[289];public Trap[] traps=new Trap[289];
    public ArrayList<Enemy> enemies=new ArrayList<>();public ArrayList<Golem> golems=new ArrayList<>();public ArrayList<Projectile> projectiles=new ArrayList<>();public ArrayList<Effect> effects=new ArrayList<>();
    private transient BedMap map;
    private transient HashMap<String,int[]> paths;
    private transient ArrayList<Enemy>[] buckets;
    private transient ArrayDeque<Projectile> projectilePool;
    private transient int pathCalls;
    private transient double[] danger;
    public BedRun(){}
    public BedRun(int mapId,int difficulty,boolean[] challenges,long seed,int xp,int bedStyle,int towerStyle){
        this.mapId=mapId;this.difficulty=difficulty;this.challenges=challenges.clone();random=seed==0?1:seed;unlockedXp=xp;genCap=Math.min(10,4+xp/150);this.bedStyle=bedStyle;this.towerStyle=towerStyle;
        money[0]+=Math.min(250,xp/10);money[1]+=Math.min(40,xp/60);if(difficulty==0){money[0]+=60;money[1]+=6;}map();
    }
    public BedMap map(){if(map==null)map=new BedMap(mapId);return map;}
    public int pathCalls(){return pathCalls;}
    public double nextRandom(){long x=random;x^=x<<13;x^=x>>>7;x^=x<<17;random=x==0?1:x;return (random>>>11)*0x1.0p-53;}
    public double maxBed(){return 500*(1+.4*team[7]);}
    public double blockFactor(){return 1+.15*team[1];}
    public double buildFactor(){return mapId==5?1.1:1;}
    public boolean canPay(double[] price){for(int i=0;i<4;i++)if(price[i]>money[i]+1e-7)return false;return true;}
    private boolean pay(double[] price){if(!canPay(price))return false;for(int i=0;i<4;i++)money[i]=Math.max(0,money[i]-price[i]);return true;}
    private void credit(int kind,double amount){money[kind]=Math.min(BedCatalog.MAX_MONEY,money[kind]+Math.max(0,amount));}
    public double[] blockCost(int kind){return BedCatalog.scale(BedCatalog.BLOCKS[kind].cost(),buildFactor());}
    public double[] towerCost(int kind){return BedCatalog.scale(BedCatalog.TOWERS[kind].cost(),buildFactor());}
    public double[] trapCost(int kind){return BedCatalog.scale(BedCatalog.TRAPS[kind].cost(),buildFactor());}
    public double[] upgradeCost(Tower tower){return BedCatalog.scale(BedCatalog.TOWERS[tower.type].cost(),.8*Math.pow(1.85,tower.level-1)*buildFactor());}
    public double[] generatorCost(int resource){return BedCatalog.scale(BedCatalog.GENERATOR_COST[resource],Math.pow(1.7,Math.max(0,generators[resource]-1)));}
    public double[] teamCost(int upgrade){return BedCatalog.cost(0,0,Math.ceil((2+upgrade*.5)*Math.pow(1.65,team[upgrade])),0);}
    public boolean generatorUnlocked(int resource){return resource<2||resource==2&&(wave>=6||unlockedXp>=80)||resource==3&&(wave>=15||unlockedXp>=250);}
    public boolean upgradeGenerator(int resource){if(resource<0||resource>3||generators[resource]>=genCap||!generatorUnlocked(resource)||!pay(generatorCost(resource)))return false;generators[resource]++;return true;}
    public boolean upgradeTeam(int which){
        if(which<0||which>=8||team[which]>=BedCatalog.TEAM_MAX[which]||!pay(teamCost(which)))return false;
        double before=blockFactor();team[which]++;
        if(which==1){double factor=blockFactor()/before;for(Stack stack:blocks)if(stack!=null)for(Block b:stack.layers){b.hp*=factor;b.max*=factor;}}
        if(which==7)bedHp+=200;invalidate();return true;
    }
    public boolean buildable(int tile){
        if(tile<0||tile>=289||map().fixed(tile)||map().terrain[tile]==0&&!bridges[tile]||map().terrain[tile]==3)return false;
        if(challenges[4]&&BedMap.distance(tile,map().bed)>4)return false;
        for(Enemy e:enemies)if(e.hp>0&&Math.hypot(e.x-BedMap.x(tile),e.z-BedMap.z(tile))<.65)return false;
        return true;
    }
    public boolean placeBlock(int tile,int kind){
        if(kind<0||kind>=6||!buildable(tile)||towers[tile]!=null)return false;
        Stack stack=blocks[tile];if(stack!=null&&stack.layers.size()>=3)return false;if(!pay(blockCost(kind)))return false;
        if(stack==null)blocks[tile]=stack=new Stack();stack.layers.add(new Block(kind,BedCatalog.BLOCKS[kind].hp()*blockFactor()));invalidate();return true;
    }
    public boolean placeTower(int tile,int kind){
        if(kind<0||kind>=12||!buildable(tile)||towers[tile]!=null||BedCatalog.TOWERS[kind].unlock()>unlockedXp||countTowers()>=BedCatalog.MAX_TOWERS||challenges[6]&&allowedTower>=0&&kind!=allowedTower||!pay(towerCost(kind)))return false;
        Tower tower=new Tower();tower.tile=tile;tower.type=kind;tower.invested=towerCost(kind);towers[tile]=tower;if(allowedTower<0)allowedTower=kind;invalidate();return true;
    }
    public boolean placeTrap(int tile,int kind){if(kind<0||kind>=9||!buildable(tile)||traps[tile]!=null||unlockedXp<kind*20||!pay(trapCost(kind)))return false;Trap trap=new Trap();trap.type=kind;trap.uses=BedCatalog.TRAPS[kind].uses();traps[tile]=trap;return true;}
    public double[] reloadCost(int tile){if(tile<0||tile>=289||traps[tile]==null)return new double[4];Trap trap=traps[tile];return BedCatalog.scale(trapCost(trap.type),(BedCatalog.TRAPS[trap.type].uses()-trap.uses)/(double)BedCatalog.TRAPS[trap.type].uses());}
    public boolean reloadTrap(int tile){if(tile<0||tile>=289||traps[tile]==null)return false;Trap trap=traps[tile];if(trap.uses>=BedCatalog.TRAPS[trap.type].uses()||!pay(reloadCost(tile)))return false;trap.uses=BedCatalog.TRAPS[trap.type].uses();return true;}
    public int countTowers(){int n=0;for(Tower t:towers)if(t!=null)n++;return n;}
    public boolean upgradeTower(int tile){Tower t=tile>=0&&tile<289?towers[tile]:null;if(t==null||t.level>=5||!pay(upgradeCost(t)))return false;double[] price=upgradeCost(t);for(int i=0;i<4;i++)t.invested[i]+=price[i];t.level++;t.hp=Math.min(180*t.level,t.hp+180);invalidate();return true;}
    public boolean specialize(int tile,int branch){Tower t=tile>=0&&tile<289?towers[tile]:null;if(t==null||t.level<3||t.branch!=0||branch<1||branch>2||unlockedXp<40)return false;t.branch=branch;invalidate();return true;}
    public boolean sell(int tile){
        if(tile<0||tile>=289)return false;Tower t=towers[tile];if(t!=null){for(int i=0;i<4;i++)credit(i,Math.floor(t.invested[i]*.65));towers[tile]=null;golems.removeIf(g->g.station==tile);invalidate();return true;}
        Stack stack=blocks[tile];if(stack!=null&&!stack.layers.isEmpty()){Block b=stack.layers.removeLast();double[] price=blockCost(b.type);for(int i=0;i<4;i++)credit(i,Math.floor(price[i]*.65*Math.clamp(b.hp/b.max,0,1)));if(stack.layers.isEmpty())blocks[tile]=null;invalidate();return true;}
        if(traps[tile]!=null){Trap trap=traps[tile];double fraction=trap.uses/(double)BedCatalog.TRAPS[trap.type].uses();double[] c=trapCost(trap.type);for(int i=0;i<4;i++)credit(i,Math.floor(c[i]*.65*fraction));traps[tile]=null;return true;}return false;
    }
    public boolean repair(int tile){
        if(tile==map().bed){if(active||bedHp>=maxBed()||!pay(BedCatalog.cost(10,0,0,0)))return false;bedHp=Math.min(maxBed(),bedHp+50);return true;}
        Stack s=tile>=0&&tile<289?blocks[tile]:null;if(s!=null)for(Block b:s.layers)if(b.hp<b.max&&pay(BedCatalog.cost(4,0,0,0))){b.hp=Math.min(b.max,b.hp+80);return true;}
        Tower t=tile>=0&&tile<289?towers[tile]:null;if(t!=null&&t.hp<180*t.level&&pay(BedCatalog.cost(8,0,0,0))){t.hp=Math.min(180*t.level,t.hp+120);return true;}return false;
    }
    public void invalidate(){if(pathVersion<0||pathVersion==Integer.MAX_VALUE){pathVersion=0;for(Enemy e:enemies)e.routeVersion=-1;}else pathVersion++;if(paths!=null)paths.clear();danger=null;}
    public double towerRange(Tower t){var d=BedCatalog.TOWERS[t.type];double n=d.range()+.5*(t.level-1);if(t.branch==1&&(t.type==0||t.type==1))n+=t.type==0?4:3;if(t.branch==1&&(t.type==5||t.type==8||t.type==10||t.type==11))n+=2;if(t.branch==2&&t.type==2)n++;return n*(1+.05*team[5]);}
    public double towerDamage(Tower t){double damage=BedCatalog.TOWERS[t.type].damage()*(t.type==10?BedCatalog.TOWERS[t.type].cooldown():1)*Math.pow(1.45,t.level-1)*(1+.1*team[0]);if(t.branch==1&&t.type==0)damage*=2.2;if(t.branch==1&&t.type==1)damage*=3;if(t.branch==1&&t.type==2)damage*=1.4;if(t.branch==2&&t.type==3)damage*=2.6;if(t.branch==1&&t.type==5)damage*=2;if(t.branch==2&&t.type==5)damage*=.8;if(t.branch==2&&t.type==6)damage*=3;return damage;}
    public double towerCooldown(Tower t){double cool=BedCatalog.TOWERS[t.type].cooldown()*Math.pow(.93,t.level-1)/(1+.08*team[2]);if(t.branch==1&&t.type==0)cool*=1.3;if(t.branch==1&&t.type==1)cool*=1.4;if(t.branch==2&&(t.type==0||t.type==1))cool*=t.type==0?.75:.65;if(t.branch==2&&t.type==3)cool*=1.5;if(t.branch==2&&t.type==5)cool*=.7;return cool;}
    public void advance(double seconds){if(paused||ended||!Double.isFinite(seconds)||seconds<=0)return;accumulator+=Math.min(seconds,.5)*speed;int steps=0;while(!ended&&accumulator>=BedCatalog.STEP&&steps++<30){step(BedCatalog.STEP);accumulator-=BedCatalog.STEP;}accumulator=Math.min(accumulator,1);}
    public boolean startWave(){if(active||ended)return false;if(wave>=MAX_WAVE){ended=true;victory=true;projectiles.clear();burst(BedMap.x(map().bed),BedMap.z(map().bed),0x91dba7,2,"Endless limit reached");return false;}wave++;invalidate();queue=wavePlan(wave,true);spawnAt=0;spawnClock=0;active=true;waveSeconds=0;return true;}
    public int[] preview(){return active?Arrays.copyOfRange(queue,spawnAt,queue.length):ended||wave>=MAX_WAVE?new int[0]:wavePlan(wave+1,false);}
    private static int increment(int value){return value<Integer.MAX_VALUE?value+1:Integer.MAX_VALUE;}
    private int[] wavePlan(int number,boolean consume){
        long saved=random;ArrayList<Integer> plan=new ArrayList<>();double budget=BedCatalog.budget(number);int limit=number<=5?2:number<=10?5:number<=20?19:number<=30?21:24;
        if(number%10==0){int boss=number<20?10:number<60?11:23;if(challenges[2])boss=22;if(challenges[3])boss=19;plan.add(boss);budget=Math.max(0,budget-BedCatalog.ENEMIES[boss].budget());}
        if(number%5==0&&number%10!=0){int elite=challenges[2]?8:challenges[3]?17:number<15?12:19;plan.add(elite);budget=Math.max(0,budget-BedCatalog.ENEMIES[elite].budget());}
        int attempts=0;
        while(budget>=3&&plan.size()<1400&&attempts++<12000){int kind=(int)(nextRandom()*limit);var def=BedCatalog.ENEMIES[kind];if(def.boss()||challenges[2]&&!def.fly()||challenges[3]&&!def.player()||def.budget()>budget)continue;if(number<=5&&kind>1||number<8&&kind>=12)continue;plan.add(kind);budget-=def.budget();}
        if(plan.isEmpty())plan.add(challenges[2]?8:challenges[3]?12:0);
        if(!consume)random=saved;return plan.stream().mapToInt(Integer::intValue).toArray();
    }
    private void step(double dt){
        totalSeconds+=dt;
        for(int i=0;i<4;i++)if(generators[i]>0){generatorProgress[i]+=dt*(1+.25*(generators[i]-1))*(1+.12*team[3])*(challenges[1]?.5:1);int units=(int)((generatorProgress[i]+1e-9)/BedCatalog.GENERATOR_SECONDS[i]);if(units>0){generatorProgress[i]=Math.max(0,generatorProgress[i]-units*BedCatalog.GENERATOR_SECONDS[i]);credit(i,units);}}
        effects.removeIf(e->(e.life-=dt)<=0);
        if(!active){bedHp=Math.min(maxBed(),bedHp+dt*2*team[4]);prep=Math.max(0,prep-dt);if(autoStart&&prep==0)startWave();return;}
        waveSeconds+=dt;spawnClock=Math.max(-.1,spawnClock-dt);
        if(spawnAt<queue.length&&spawnClock<=0&&enemies.size()<BedCatalog.MAX_ENEMIES){spawn(queue[spawnAt++]);spawnClock=Math.max(.09,.48-wave*.002);}
        rebuildBuckets();tickGolems(dt);tickTraps(dt);tickTowers(dt);tickProjectiles(dt);
        for(Enemy e:new ArrayList<>(enemies))if(e.hp>0)tickEnemy(e,dt);
        enemies.removeIf(e->e.hp<=0);golems.removeIf(g->g.hp<=0||towers[g.station]==null);
        if(bedHp<=0){bedHp=0;ended=true;active=false;burst(BedMap.x(map().bed),BedMap.z(map().bed),0xe48b7e,3,"Bed destroyed");return;}
        if(spawnAt>=queue.length&&enemies.isEmpty()){
            active=false;prep=15;projectiles.clear();xpEarned=(int)Math.min(Integer.MAX_VALUE,(long)xpEarned+Math.max(1,wave*(difficulty+1)/2)+(wave%10==0?15:0));credit(0,12+wave*2);credit(1,2+wave/4.0);if(wave%5==0)credit(2,1+wave/10.0);if(wave%10==0)credit(3,1+wave/25.0);
            if(wave>=MAX_WAVE||wave>=100&&difficulty!=4){ended=true;victory=true;}burst(BedMap.x(map().bed),BedMap.z(map().bed),0x91dba7,2,"Wave "+wave+" clear");
        }
    }
    /** IDs are private simulation handles: compact them before exhaustion and preserve every live reference. */
    private void rebaseIds(){HashMap<Integer,Integer> ids=new HashMap<>();int fresh=1;for(Enemy enemy:enemies){ids.put(enemy.id,fresh);enemy.id=fresh++;}for(Tower tower:towers)if(tower!=null){int target=ids.getOrDefault(tower.target,-1);if(target<0)tower.focus=0;tower.target=target;}for(Projectile projectile:projectiles)projectile.target=ids.getOrDefault(projectile.target,-1);nextId=fresh;}
    private void spawn(int type){if(nextId==Integer.MAX_VALUE)rebaseIds();Enemy e=new Enemy();e.type=type;e.id=nextId++;int at=map().spawns[(int)(nextRandom()*map().spawns.length)];e.x=BedMap.x(at);e.z=BedMap.z(at);var def=BedCatalog.ENEMIES[type];e.hp=e.max=def.hp()*BedCatalog.hpScale(wave)*BedCatalog.DIFFICULTY[difficulty];e.ability=2+nextRandom()*4;e.visible=!def.mechanic().equals("invisible");enemies.add(e);}
    @SuppressWarnings("unchecked") private void rebuildBuckets(){if(buckets==null){buckets=new ArrayList[25];for(int i=0;i<25;i++)buckets[i]=new ArrayList<>();}for(var b:buckets)b.clear();for(Enemy e:enemies)if(e.hp>0)buckets[Math.clamp((int)e.x/4,0,4)+5*Math.clamp((int)e.z/4,0,4)].add(e);}
    private ArrayList<Enemy> nearby(double x,double z,double radius){ArrayList<Enemy> out=new ArrayList<>();if(buckets==null)return out;for(int bz=Math.max(0,(int)(z-radius)/4);bz<=Math.min(4,(int)(z+radius)/4);bz++)for(int bx=Math.max(0,(int)(x-radius)/4);bx<=Math.min(4,(int)(x+radius)/4);bx++)for(Enemy e:buckets[bz*5+bx])if(e.hp>0&&Math.hypot(e.x-x,e.z-z)<=radius)out.add(e);return out;}
    private Enemy choose(Tower t,Set<Integer> excluded){
        double x=BedMap.x(t.tile),z=BedMap.z(t.tile),range=towerRange(t);Enemy best=null;double score=Double.POSITIVE_INFINITY;
        for(Enemy e:nearby(x,z,range)){if(excluded.contains(e.id)||!e.visible)continue;var d=BedCatalog.ENEMIES[e.type];double n=switch(t.targetMode){case 1->-bedDistance(e);case 2->-e.hp;case 3->e.hp;case 4->Math.hypot(e.x-x,e.z-z);case 5->(d.fly()?0:100)+bedDistance(e);case 6->(d.player()?0:100)+bedDistance(e);case 7->(d.boss()?0:100)+bedDistance(e);default->bedDistance(e);};if(n<score){score=n;best=e;}}
        return best;
    }
    private double bedDistance(Enemy e){return Math.hypot(e.x-BedMap.x(map().bed),e.z-BedMap.z(map().bed));}
    private double[] aura(Tower tower){double damage=1,rate=1;for(Tower b:towers)if(b!=null&&b.type==8&&b.disabled<=0&&BedMap.distance(tower.tile,b.tile)<=towerRange(b)){damage=Math.max(damage,1+(b.branch==1?.45:.2)*(1+.1*(b.level-1)));if(b.branch==2)rate=Math.max(rate,1.25);}return new double[]{damage,rate};}
    private void tickTowers(double dt){
        for(Tower t:towers)if(t!=null){t.disabled=Math.max(0,t.disabled-dt);t.cool=Math.max(-.1,t.cool-dt);if(t.disabled>0||t.cool>0||t.hp<=0||t.type==8)continue;double[] aura=aura(t);double cool=towerCooldown(t)/aura[1];
            if(t.type==11){repairAura(t);t.cool=cool;continue;}
            if(t.type==7){long count=golems.stream().filter(g->g.station==t.tile&&g.hp>0).count();int max=t.branch==1?3:2;if(count<max&&golems.size()<200){Golem g=new Golem();g.station=t.tile;g.branch=t.branch;g.x=BedMap.x(t.tile);g.z=BedMap.z(t.tile);g.hp=g.max=350*Math.pow(1.45,t.level-1)*(1+.15*team[1])*(t.branch==1?2:1);g.damage=towerDamage(t)*aura[0]*(t.branch==2?2.4:t.branch==1?1.35:1);golems.add(g);}t.cool=cool;continue;}
            Enemy target=choose(t,Set.of());if(target==null){t.target=-1;t.focus=0;continue;}
            double damage=towerDamage(t)*aura[0];
            if(t.type==10){if(t.target==target.id)t.focus=Math.min(t.branch==1?5:2,t.focus+cool*.35);else t.focus=0;t.target=target.id;damage*=1+t.focus;}
            Set<Integer> hit=new HashSet<>();int count=t.type==6?(t.branch==1?8:4):t.branch==2&&(t.type==0||t.type==2)?3:t.branch==2&&(t.type==1||t.type==10)?2:1;
            for(int i=0;i<count&&target!=null;i++){
                double n=damage;if(t.branch==2&&(t.type==0||t.type==2||t.type==1||t.type==10))n*=t.type==0?.65:t.type==1?.8:t.type==2?.7:.75;
                if(t.branch==1&&t.type==0&&BedCatalog.ENEMIES[target.type].boss())n*=1.5;
                if(t.branch==2&&t.type==9&&(BedCatalog.ENEMIES[target.type].boss()||BedCatalog.ENEMIES[target.type].armor()>0))n*=3;
                shoot(t,target,n);hit.add(target.id);target=choose(t,hit);
            }if(t.shotPhase<0)t.shotPhase=t.shots%3;t.shotPhase=(t.shotPhase+1)%3;t.shots=increment(t.shots);t.cool=cool;
        }
    }
    private void repairAura(Tower t){int count=t.branch==2?3:1;double amount=towerDamage(t)*(t.branch==1?2:t.branch==2?.8:1);for(int k=0;k<count;k++){
        Block best=null;double fraction=1;for(int tile=0;tile<289;tile++)if(blocks[tile]!=null&&BedMap.distance(t.tile,tile)<=towerRange(t))for(Block b:blocks[tile].layers)if(b.hp/b.max<fraction){best=b;fraction=b.hp/b.max;}
        if(best==null||money[0]<1)break;money[0]--;best.hp=Math.min(best.max,best.hp+amount);
    }}
    private void shoot(Tower t,Enemy e,double damage){
        if(projectiles.size()>=BedCatalog.MAX_PROJECTILES)return;if(projectilePool==null)projectilePool=new ArrayDeque<>();Projectile p=projectilePool.pollFirst();if(p==null)p=new Projectile();
        p.target=e.id;p.type=t.type;p.source=t.tile;p.x=BedMap.x(t.tile);p.z=BedMap.z(t.tile);p.y=1.5+height(t.tile);p.tx=e.x;p.tz=e.z;p.damage=damage;p.radius=BedCatalog.TOWERS[t.type].radius();if(t.type==3&&t.branch==1)p.radius++;if(t.type==5&&t.branch==2||t.type==9&&t.branch==1)p.radius+=2;
        p.speed=t.type==6||t.type==10?40:t.type==5?8:12;p.piercing=t.branch==1&&(t.type==0||t.type==1||t.type==2||t.type==5||t.type==10);projectiles.add(p);
    }
    public int height(int tile){return blocks[tile]==null?0:blocks[tile].layers.size();}
    private Enemy byId(int id){for(Enemy e:enemies)if(e.id==id&&e.hp>0)return e;return null;}
    private void tickProjectiles(double dt){if(projectilePool==null)projectilePool=new ArrayDeque<>();for(Iterator<Projectile> it=projectiles.iterator();it.hasNext();){Projectile p=it.next();Enemy target=byId(p.target);if(target!=null){p.tx=target.x;p.tz=target.z;}double dx=p.tx-p.x,dz=p.tz-p.z,dist=Math.hypot(dx,dz);if(dist<=p.speed*dt+.1){
            Tower tower=towers[p.source];if(p.radius>0){for(Enemy e:nearby(p.tx,p.tz,p.radius))hit(e,p.damage*Math.max(.35,1-Math.hypot(e.x-p.tx,e.z-p.tz)/(p.radius*1.5)),p.source,p.type,p.piercing);burst(p.tx,p.tz,BedCatalog.TOWERS[p.type].color(),p.radius,"");}else if(target!=null)hit(target,p.damage,p.source,p.type,p.piercing);
            if(target!=null&&tower!=null&&p.type==4){slow(target,tower.branch==1?.4:.65,2);if(tower.branch==1&&(tower.shotPhase<0?tower.shots%3:tower.shotPhase)==0)freeze(target,1);if(tower.branch==2)target.shatter=4;}
            if(target!=null&&tower!=null&&p.type==6){if(tower.branch==1)slow(target,.7,1.5);if(tower.branch==2)freeze(target,.4);}
            if(tower!=null&&p.type==3&&tower.branch==1)for(Enemy e:nearby(p.tx,p.tz,p.radius))burn(e,p.damage*.12,4);
            if(tower!=null&&p.type==9&&tower.branch==1)for(Enemy e:nearby(p.tx,p.tz,p.radius))moveToward(e,p.tx,p.tz,.7);
            it.remove();if(projectilePool.size()<BedCatalog.MAX_PROJECTILES)projectilePool.add(p);
        }else{p.x+=dx/dist*p.speed*dt;p.z+=dz/dist*p.speed*dt;p.y=Math.max(.7,p.y-dt*1.3);}}}
    private void hit(Enemy e,double raw,int source,int type,boolean piercing){
        if(e.hp<=0)return;var def=BedCatalog.ENEMIES[e.type];double damage=raw;if(!piercing&&type!=6&&type!=10)damage*=1-def.armor();if(type==3&&(def.mechanic().contains("fire")||mapId==5))damage*=.5;if(e.shatter>0)damage*=1.3;if(e.marked>0)damage*=1.25;
        double dealt=Math.min(e.hp,Math.max(0,damage));e.hp-=dealt;Tower t=source>=0&&source<289?towers[source]:null;if(t!=null)t.damageDealt=Math.min(1e150,t.damageDealt+dealt);
        if(e.hp<=0){kills=increment(kills);if(t!=null)t.kills=increment(t.kills);if(!challenges[5]){double scale=1+.15*team[6];credit(0,(5+def.budget()*.8+wave*.3)*scale);if(def.budget()>=7)credit(1,(.5+def.budget()*.07)*scale);if(def.budget()>=20)credit(2,.08*scale);if(def.boss())credit(3,(1+wave*.025)*scale);}if(e.shatter>0){e.shatter=0;for(Enemy near:nearby(e.x,e.z,2))if(near!=e)hit(near,45*(1+.1*team[0]),source,4,true);}burst(e.x,e.z,def.color(),.4,"+"+BedCatalog.format(dealt));}
    }
    private void slow(Enemy e,double factor,double time){e.slow=Math.max(.15,Math.min(e.slow,factor));e.slowFor=Math.max(e.slowFor,time);}
    private void freeze(Enemy e,double time){if(e.freezeImmune<=0){e.freeze=Math.max(e.freeze,Math.min(2,time));e.freezeImmune=e.freeze+2;}}
    private void burn(Enemy e,double power,double time){if(BedCatalog.ENEMIES[e.type].mechanic().contains("fire"))return;e.burn=Math.max(e.burn,time);e.burnPower=Math.max(e.burnPower,power);}
    private void tickTraps(double dt){for(int tile=0;tile<289;tile++){Trap t=traps[tile];if(t==null)continue;if(t.uses==0&&autoReload&&unlockedXp>=350)reloadTrap(tile);t.cool=Math.max(-.1,t.cool-dt);if(t.uses<=0||t.cool>0)continue;var foes=nearby(BedMap.x(tile),BedMap.z(tile),t.type==7?4:1.2);if(foes.isEmpty())continue;if(t.type==5||t.type==6)foes=nearby(BedMap.x(tile),BedMap.z(tile),2.5);t.cool=BedCatalog.TRAPS[t.type].cooldown();t.uses--;for(Enemy e:foes)switch(t.type){case 0->slow(e,.3,3);case 1->{slow(e,.45,2);push(e,.6,true);}case 2->push(e,3,false);case 3->push(e,2,false);case 4->burn(e,20*(1+.1*team[0]),4);case 5->freeze(e,1.8);case 6->hit(e,180*(1+.1*team[0]),-1,5,false);case 7->{e.visible=true;e.marked=6;}case 8->e.weak=5;}burst(BedMap.x(tile),BedMap.z(tile),BedCatalog.TRAPS[t.type].color(),1.2,"");}}
    private void push(Enemy e,double amount,boolean sideways){double dx=e.x-BedMap.x(map().bed),dz=e.z-BedMap.z(map().bed),len=Math.hypot(dx,dz);if(len<.1)return;double x=e.x+(sideways?-dz:dx)/len*amount,z=e.z+(sideways?dx:dz)/len*amount;int cell=cell(x,z);if(cell>=0&&(map().terrain[cell]!=0||bridges[cell]||BedCatalog.ENEMIES[e.type].fly())){e.x=x;e.z=z;e.routeVersion=-1;}}
    private void tickGolems(double dt){for(Golem g:golems){g.cool-=dt;Tower station=towers[g.station];if(station==null||g.hp<=0)continue;Enemy target=null;double best=100;for(Enemy e:nearby(g.x,g.z,5))if(!BedCatalog.ENEMIES[e.type].fly()){double dist=Math.hypot(e.x-g.x,e.z-g.z);if(dist<best&&Math.hypot(e.x-BedMap.x(g.station),e.z-BedMap.z(g.station))<towerRange(station)+1){target=e;best=dist;}}if(target==null)continue;if(best>1){double dx=target.x-g.x,dz=target.z-g.z;g.x+=dx/best*dt*1.6;g.z+=dz/best*dt*1.6;}else if(g.cool<=0){if(g.branch==2)for(Enemy e:nearby(g.x,g.z,1.7))hit(e,g.damage,g.station,7,false);else hit(target,g.damage,g.station,7,false);g.cool=.9;}}}
    private void tickEnemy(Enemy e,double dt){
        var def=BedCatalog.ENEMIES[e.type];String ability=def.mechanic();e.age+=dt;e.cool=Math.max(-.1,e.cool-dt);e.ability=Math.max(-.1,e.ability-dt);e.slowFor=Math.max(0,e.slowFor-dt);if(e.slowFor<=0)e.slow=1;e.freeze=Math.max(0,e.freeze-dt);e.freezeImmune=Math.max(0,e.freezeImmune-dt);e.weak=Math.max(0,e.weak-dt);e.marked=Math.max(0,e.marked-dt);e.shatter=Math.max(0,e.shatter-dt);e.retreatLock=Math.max(0,e.retreatLock-dt);
        if(e.burn>0){e.burn-=dt;hit(e,e.burnPower*dt,-1,3,true);if(e.hp<=0)return;}if(e.freeze>0)return;
        if((ability.equals("healer")||ability.equals("support"))&&e.ability<=0){for(Enemy ally:nearby(e.x,e.z,3.5))ally.hp=Math.min(ally.max,ally.hp+ally.max*.035+8*BedCatalog.hpScale(wave));for(Tower t:towers)if(t!=null&&Math.hypot(BedMap.x(t.tile)-e.x,BedMap.z(t.tile)-e.z)<4)t.disabled=Math.max(t.disabled,ability.equals("healer")?1:0);e.ability=5;}
        if((ability.equals("disable")||ability.equals("ancient"))&&e.ability<=0){for(Tower t:towers)if(t!=null&&Math.hypot(BedMap.x(t.tile)-e.x,BedMap.z(t.tile)-e.z)<5)t.disabled=Math.max(t.disabled,ability.equals("ancient")?3:2);for(Golem g:golems)if(Math.hypot(g.x-e.x,g.z-e.z)<4)g.hp-=e.max*.01;e.ability=8;burst(e.x,e.z,0x83c6d2,5,"");}
        if(ability.equals("teleport")&&e.ability<=0&&bedDistance(e)>4){double dx=BedMap.x(map().bed)-e.x,dz=BedMap.z(map().bed)-e.z,len=Math.hypot(dx,dz);double x=e.x+dx/len*2,z=e.z+dz/len*2;int tile=cell(x,z);if(tile>=0&&BedMap.distance(tile,map().bed)>=3&&map().terrain[tile]!=0){e.x=x;e.z=z;e.routeVersion=-1;}e.ability=7;}
        if(def.player()&&e.hp<e.max*.18&&e.retreatLock<=0&&bedDistance(e)>2){e.retreat=2.5;e.retreatLock=15;e.routeVersion=-1;}
        if(e.retreat>0){e.retreat-=dt;int spawn=map().spawns[0];moveToward(e,BedMap.x(spawn),BedMap.z(spawn),dt*def.speed()*1.3);return;}
        for(Golem g:golems)if(g.hp>0&&!def.fly()&&Math.hypot(g.x-e.x,g.z-e.z)<1.1){if(e.cool<=0){g.hp-=def.damage()*BedCatalog.damageScale(wave)*(e.weak>0?.5:1);e.cool=def.cooldown();if(ability.equals("knockback")){g.x=Math.clamp(g.x+1,0,16);g.z=Math.clamp(g.z+1,0,16);}}return;}
        int supportTarget=-1;double supportDistance=ability.equals("ranged")?6:ability.equals("adaptive")?4:0;
        if(supportDistance>0)for(int tile=0;tile<289;tile++){Tower t=towers[tile];if(t!=null&&(t.type==8||t.type==11||ability.equals("ranged"))&&Math.hypot(BedMap.x(tile)-e.x,BedMap.z(tile)-e.z)<=supportDistance){supportTarget=tile;break;}}
        if(supportTarget>=0){if(e.cool<=0){damageStructure(supportTarget,def.damage()*BedCatalog.damageScale(wave)*(e.weak>0?.5:1),ability.equals("fire"),false);e.cool=def.cooldown();burst(e.x,e.z,def.color(),.2,"");}return;}
        if(bedDistance(e)<=.75){if(e.cool<=0){bedHp-=def.damage()*BedCatalog.damageScale(wave)*(e.weak>0?.5:1);e.cool=def.cooldown();breaches=increment(breaches);burst(e.x,e.z,0xe9827a,.8,"−"+BedCatalog.format(def.damage()*BedCatalog.damageScale(wave)));}return;}
        double speed=def.speed()*e.slow*(challenges[0]?2:1);
        if(def.fly()){moveToward(e,BedMap.x(map().bed),BedMap.z(map().bed),dt*speed);return;}
        int start=cell(e.x,e.z);if(start<0){e.hp=0;return;}
        if(e.routeVersion!=pathVersion||e.routeAt>=e.route.length||e.goal!=map().bed){e.goal=map().bed;e.route=path(start,e.goal,e.type);e.routeAt=e.route.length>1?1:0;e.routeVersion=pathVersion;}
        if(e.route.length==0){e.routeVersion=-1;return;}
        int next=e.route[Math.min(e.routeAt,e.route.length-1)];
        if(map().terrain[next]==0&&!bridges[next]&&(ability.equals("bridge")||ability.equals("adaptive"))){if(e.cool<=0){bridges[next]=true;e.cool=1.2;invalidate();burst(BedMap.x(next),BedMap.z(next),0xa88a67,.6,"");}return;}
        if((height(next)>0||towers[next]!=null)&&!ability.equals("climb")){
            if(e.cool<=0){double damage=def.damage()*BedCatalog.damageScale(wave)*(e.weak>0?.5:1);if(ability.equals("miner")||ability.equals("breaker")||ability.equals("adaptive"))damage*=ability.equals("miner")?3:2;
                if(ability.equals("explode")||ability.equals("tnt")||ability.equals("fireexplode")){explodeStructures(e,2.5,damage,ability.equals("fireexplode"));if(!def.player())e.hp=0;else e.cool=4;}
                else{damageStructure(next,damage,ability.equals("fire"),false);e.cool=def.cooldown();}
            }return;
        }
        if(map().terrain[start]==3&&!ability.contains("fire"))hit(e,dt*8*BedCatalog.damageScale(wave),-1,3,true);
        moveToward(e,BedMap.x(next),BedMap.z(next),dt*speed);if(Math.hypot(e.x-BedMap.x(next),e.z-BedMap.z(next))<.08)e.routeAt++;
    }
    private static int cell(double x,double z){int ix=(int)Math.round(x),iz=(int)Math.round(z);return ix<0||ix>16||iz<0||iz>16?-1:BedMap.at(ix,iz);}
    private void moveToward(Enemy e,double x,double z,double amount){double dx=x-e.x,dz=z-e.z,dist=Math.hypot(dx,dz);if(dist<=amount){e.x=x;e.z=z;}else if(dist>0){e.x+=dx/dist*amount;e.z+=dz/dist*amount;}}
    private void explodeStructures(Enemy e,double radius,double amount,boolean fire){
        boolean[] glass=new boolean[289],walls=new boolean[289];for(int tile=0;tile<289;tile++)if(blocks[tile]!=null){walls[tile]=true;for(Block b:blocks[tile].layers)if(BedCatalog.BLOCKS[b.type].blastProof())glass[tile]=true;}
        for(int tile=0;tile<289;tile++)if(Math.hypot(BedMap.x(tile)-e.x,BedMap.z(tile)-e.z)<=radius&&!blastBlocked(e.x,e.z,tile,tile==map().bed?walls:glass))damageStructure(tile,amount,fire,true);
        burst(e.x,e.z,0xe69a70,radius,"");
    }
    private static boolean blastBlocked(double x,double z,int target,boolean[] barriers){
        double dx=BedMap.x(target)-x,dz=BedMap.z(target)-z;int samples=Math.max(1,(int)Math.ceil(Math.hypot(dx,dz)*6)),origin=cell(x,z);
        for(int i=1;i<samples;i++){int at=cell(x+dx*i/samples,z+dz*i/samples);if(at>=0&&at!=origin&&at!=target&&barriers[at])return true;}return false;
    }
    private void damageStructure(int tile,double amount,boolean fire,boolean explosion){
        Stack stack=blocks[tile];if(stack!=null&&!stack.layers.isEmpty()){
            Block b=stack.layers.getFirst();var def=BedCatalog.BLOCKS[b.type];if(explosion&&def.blastProof())return;b.hp-=amount*(fire?def.fire():1)*(explosion?1:def.armor());if(b.hp<=0){stack.layers.removeFirst();if(stack.layers.isEmpty())blocks[tile]=null;invalidate();burst(BedMap.x(tile),BedMap.z(tile),def.color(),.8,"");}return;
        }
        Tower t=towers[tile];if(t!=null){t.hp-=amount;if(t.hp<=0){towers[tile]=null;invalidate();burst(BedMap.x(tile),BedMap.z(tile),0xad998d,1,"");}}
        if(tile==map().bed){bedHp-=amount*.5;breaches=increment(breaches);}
    }
    private void burst(double x,double z,int color,double size,String text){if(effects.size()>=100)return;Effect e=new Effect();e.x=x;e.z=z;e.y=1;e.color=color;e.life=e.max=text.isEmpty()?.35:.8;e.size=size;e.text=text;effects.add(e);}
    private record RouteNode(int tile,double score){}
    private int[] path(int start,int goal,int enemyType){
        if(paths==null)paths=new HashMap<>();String key=enemyType+":"+start+":"+goal+":"+pathVersion;int[] cached=paths.get(key);if(cached!=null)return cached;pathCalls++;
        var def=BedCatalog.ENEMIES[enemyType];String mechanic=def.mechanic();double[] costs=new double[289];Arrays.fill(costs,Double.POSITIVE_INFINITY);int[] came=new int[289];Arrays.fill(came,-1);boolean[] closed=new boolean[289];
        PriorityQueue<RouteNode> open=new PriorityQueue<>(Comparator.comparingDouble(RouteNode::score));costs[start]=0;open.add(new RouteNode(start,0));
        while(!open.isEmpty()){
            int tile=open.poll().tile();if(closed[tile])continue;closed[tile]=true;if(tile==goal)break;
            int x=BedMap.x(tile),z=BedMap.z(tile);
            for(int n:new int[]{x>0?tile-1:-1,x<16?tile+1:-1,z>0?tile-17:-1,z<16?tile+17:-1}){
                if(n<0||closed[n]||map().terrain[n]==0&&!bridges[n]&&!mechanic.equals("bridge")&&!mechanic.equals("adaptive"))continue;
                double travel=1/def.speed(),breaking=0,danger=0;
                if(!mechanic.equals("climb")){double hp=0;if(blocks[n]!=null)for(Block block:blocks[n].layers)hp+=block.hp/BedCatalog.BLOCKS[block.type].armor();if(towers[n]!=null)hp+=towers[n].hp;
                    double dps=def.damage()*BedCatalog.damageScale(Math.max(1,wave))/def.cooldown()*(mechanic.equals("miner")?3:mechanic.equals("breaker")||mechanic.equals("adaptive")?2:1);breaking=hp/Math.max(.1,dps);
                }
                if(map().terrain[n]==0&&!bridges[n])travel+=1.2;
                if(def.player()){if(this.danger==null){this.danger=new double[289];for(int cell=0;cell<289;cell++)for(Tower tower:towers)if(tower!=null&&tower.type!=8&&tower.type!=11&&BedMap.distance(tower.tile,cell)<towerRange(tower))this.danger[cell]+=towerDamage(tower)/Math.max(.05,towerCooldown(tower));}danger=Math.min(8,this.danger[n]/Math.max(1,def.hp()*BedCatalog.hpScale(Math.max(1,wave))))*2;}
                double next=costs[tile]+travel+breaking+danger;if(next<costs[n]){came[n]=tile;costs[n]=next;open.add(new RouteNode(n,next+BedMap.distance(n,goal)/def.speed()));}
            }
        }
        int[] result;if(start==goal)result=new int[]{start};else if(came[goal]<0)result=new int[0];else{ArrayList<Integer> reverse=new ArrayList<>();for(int at=goal;at>=0;at=came[at]){reverse.add(at);if(at==start)break;}Collections.reverse(reverse);result=reverse.stream().mapToInt(Integer::intValue).toArray();}
        if(paths.size()>3500)paths.clear();paths.put(key,result);return result;
    }
    public void validate(){
        if(id==null||!id.matches("[0-9a-f-]{36}")||mapId<0||mapId>6||difficulty<0||difficulty>4||wave<0||wave>MAX_WAVE||nextId<1||kills<0||xpEarned<0||accountedXp<0||accountedXp>xpEarned||unlockedXp<0||genCap<1||genCap>10||allowedTower< -1||allowedTower>11||speed<1||speed>3||graphics<0||graphics>2)throw new IllegalArgumentException("Invalid Bed Defense run");
        if(money==null||money.length!=4||generators==null||generators.length!=4||generatorProgress==null||generatorProgress.length!=4||team==null||team.length!=8||challenges==null||challenges.length!=7||bridges==null||bridges.length!=289||blocks==null||blocks.length!=289||towers==null||towers.length!=289||traps==null||traps.length!=289)throw new IllegalArgumentException("Invalid Bed Defense grid");
        for(double n:new double[]{bedHp,prep,spawnClock,totalSeconds,waveSeconds,accumulator})finite(n,-10,1e150);if(bedHp<0||bedHp>maxBed()+.001||prep<0||prep>15.01||accumulator<0||accumulator>2||ended&&active)throw new IllegalArgumentException("Invalid bed state");
        for(int i=0;i<4;i++){finite(money[i],0,BedCatalog.MAX_MONEY);finite(generatorProgress[i],0,1000);if(generators[i]<0||generators[i]>10)throw new IllegalArgumentException("Invalid generator");}
        for(int i=0;i<8;i++)if(team[i]<0||team[i]>BedCatalog.TEAM_MAX[i])throw new IllegalArgumentException("Invalid team upgrade");
        map=null;map();for(int tile=0;tile<289;tile++){
            if((blocks[tile]!=null||towers[tile]!=null||traps[tile]!=null)&&(map().fixed(tile)||map().terrain[tile]==0&&!bridges[tile]))throw new IllegalArgumentException("Structure outside buildable terrain");
            if(blocks[tile]!=null){if(map().fixed(tile)||blocks[tile].layers==null||blocks[tile].layers.isEmpty()||blocks[tile].layers.size()>3)throw new IllegalArgumentException("Invalid defense layers");for(Block b:blocks[tile].layers){if(b==null||b.type<0||b.type>5)throw new IllegalArgumentException("Invalid block");finite(b.max,1,1e8);finite(b.hp,.000001,b.max+.001);}}
            Tower t=towers[tile];if(t!=null){if(map().fixed(tile)||t.tile!=tile||t.type<0||t.type>11||t.level<1||t.level>5||t.branch<0||t.branch>2||t.branch>0&&t.level<3||t.targetMode<0||t.targetMode>7||t.kills<0||t.shots<0||t.shotPhase< -1||t.shotPhase>2||t.invested==null||t.invested.length!=4)throw new IllegalArgumentException("Invalid tower");for(double n:t.invested)finite(n,0,1e20);for(double n:new double[]{t.hp,t.cool,t.disabled,t.damageDealt,t.focus})finite(n,-1,1e150);}
            Trap t2=traps[tile];if(t2!=null&&(t2.type<0||t2.type>8||t2.uses<0||t2.type>=0&&t2.type<9&&t2.uses>BedCatalog.TRAPS[t2.type].uses()||!Double.isFinite(t2.cool)))throw new IllegalArgumentException("Invalid trap");
        }
        if(queue==null||queue.length>1400||spawnAt<0||spawnAt>queue.length||enemies==null||enemies.size()>400||golems==null||golems.size()>200||projectiles==null||projectiles.size()>1600||effects==null||effects.size()>100)throw new IllegalArgumentException("Bed Defense entity limit");
        for(int type:queue)if(type<0||type>=24)throw new IllegalArgumentException("Invalid spawn queue");Set<Integer> ids=new HashSet<>();
        for(Enemy e:enemies){if(e==null||e.id<1||e.id>=nextId||!ids.add(e.id)||e.type<0||e.type>=24||e.route==null||e.route.length>289||e.routeAt<0||e.routeAt>e.route.length+1)throw new IllegalArgumentException("Invalid invader");for(double n:new double[]{e.x,e.z})finite(n,-.1,16.1);finite(e.max,.00001,1e150);finite(e.hp,0,e.max+.001);for(double n:new double[]{e.cool,e.ability,e.slow,e.slowFor,e.freeze,e.freezeImmune,e.burn,e.burnPower,e.weak,e.marked,e.shatter,e.retreat,e.retreatLock,e.age})finite(n,-10,1e150);for(int tile:e.route)if(tile<0||tile>=289)throw new IllegalArgumentException("Invalid route");}
        for(Projectile p:projectiles){if(p==null||p.type<0||p.type>=12||p.source<0||p.source>=289)throw new IllegalArgumentException("Invalid projectile");for(double n:new double[]{p.x,p.z,p.tx,p.tz})finite(n,-.1,16.1);finite(p.y,0,10);for(double n:new double[]{p.damage,p.radius,p.speed})finite(n,0,1e150);}
        for(Golem g:golems){if(g==null||g.station<0||g.station>=289||g.branch<0||g.branch>2)throw new IllegalArgumentException("Invalid golem");for(double n:new double[]{g.x,g.z,g.hp,g.max,g.damage,g.cool})finite(n,-1e100,1e150);}
        for(Effect e:effects){if(e==null||e.text==null||e.text.length()>80)throw new IllegalArgumentException("Invalid effect");for(double n:new double[]{e.x,e.z})finite(n,-.1,16.1);finite(e.max,.00001,5);finite(e.life,0,e.max+.001);finite(e.y,0,10);finite(e.size,0,20);}
        paths=null;buckets=null;projectilePool=null;danger=null;
    }
    private static void finite(double n,double min,double max){if(!Double.isFinite(n)||n<min||n>max)throw new IllegalArgumentException("Non-finite Bed Defense value");}
}




