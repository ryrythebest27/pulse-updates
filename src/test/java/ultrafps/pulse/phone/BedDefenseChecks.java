package ultrafps.pulse.phone;

import ultrafps.pulse.phone.apps.beddefense.*;
import com.google.gson.Gson;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Gameplay checks and deterministic simulations; no Minecraft instance or devices. */
public final class BedDefenseChecks {
    private static int checks;
    private static final Gson JSON=new Gson();
    private static void check(boolean ok,String what){checks++;if(!ok)throw new AssertionError(what);}
    private static Object call(Object object,String method,Class<?>[] args,Object...values)throws Exception{var m=object.getClass().getDeclaredMethod(method,args);m.setAccessible(true);return m.invoke(object,values);}
    private static void step(BedRun run,double dt)throws Exception{call(run,"step",new Class<?>[]{double.class},dt);}
    private static void ticks(BedRun run,int n)throws Exception{for(int i=0;i<n&&!run.ended;i++)step(run,.05);}
    private static BedRun rich(){BedRun r=new BedRun(1,1,new boolean[7],31,2000,0,0);Arrays.fill(r.money,1e9);return r;}
    private static BedRun.Enemy enemy(BedRun r,int type,double x,double z,double hp){BedRun.Enemy e=new BedRun.Enemy();e.id=r.nextId++;e.type=type;e.x=x;e.z=z;e.hp=e.max=hp;e.visible=true;e.ability=100;r.enemies.add(e);return e;}
    private static void solo(BedRun r){r.wave=1;r.active=true;r.queue=new int[0];r.spawnAt=0;}
    private static void rejects(Runnable r,String what){boolean bad=false;try{r.run();}catch(IllegalArgumentException e){bad=true;}check(bad,what);}
    public static void main(String[] args)throws Exception{
        catalogAndEconomy();towers();traps();enemiesAndPaths();progressAndSaves();importBoundaries();challengesAndTeam();render(Path.of(args[0]));stress();simulations();System.out.println("BED DEFENSE CHECKS="+checks+" PASS");
    }
    private static void catalogAndEconomy()throws Exception{
        check(BedCatalog.BLOCKS.length==6&&BedCatalog.TOWERS.length==12&&BedCatalog.TRAPS.length==9&&BedCatalog.ENEMIES.length==24,"All content exists");
        check(Arrays.stream(BedCatalog.ENEMIES).filter(BedCatalog.Enemy::player).count()==8,"Eight player roles");
        BedRun r=new BedRun(0,1,new boolean[7],9,0,0,0);ticks(r,120);check(r.money[0]==124&&r.money[1]==13,"Exact base generator intervals");
        check(!r.placeBlock(r.map().bed,0)&&!r.placeTower(r.map().spawns[0],0),"Bed and spawns cannot be built on");
        double before=r.money[0];int tile=BedMap.at(5,8);check(r.placeBlock(tile,0)&&r.money[0]==before-4,"Wool costs four iron");
        check(r.placeBlock(tile,2)&&r.placeBlock(tile,2)&&!r.placeBlock(tile,2),"Exactly three physical layers");
        check(!r.upgradeGenerator(2),"Diamond forge begins locked");r.wave=6;Arrays.fill(r.money,1e8);check(r.upgradeGenerator(2)&&r.generators[2]==1,"Diamond forge unlocks at wave six");
        check(r.generatorCost(0)[0]==35,"Generator first upgrade base cost");r.upgradeGenerator(0);check(r.generatorCost(0)[0]==60,"Generator costs scale by 1.7");
        check(r.genCap==4,"Early forge cap is a permanent XP unlock");
        BedRun deep=rich();for(int level=1;level<10;level++)check(deep.upgradeGenerator(0),"Forge level "+level);check(!deep.upgradeGenerator(0),"Forge caps at ten");
        deep.generatorProgress[0]=0;double iron=deep.money[0];ticks(deep,120);check(deep.money[0]-iron==13,"Level ten produces at 3.25 times speed");
        check(Math.abs(BedCatalog.hpScale(100)-Math.pow(1.075,99))<1e-8,"HP formula exact");check(Math.abs(BedCatalog.damageScale(100)-Math.pow(1.045,99))<1e-8,"Damage formula exact");check(BedCatalog.budget(100)==10+300+Math.pow(100,1.35),"Wave budget exact");
    }
    private static void towers()throws Exception{
        for(int type=0;type<12;type++)for(int branch=1;branch<=2;branch++){
            BedRun r=rich();int tile=BedMap.at(7,7);check(r.placeTower(tile,type),"Purchase tower "+type);var tower=r.towers[tile];double base=r.towerDamage(tower),cool=r.towerCooldown(tower),range=r.towerRange(tower);double[] money=r.money.clone();
            check(r.upgradeTower(tile)&&r.upgradeTower(tile),"Upgrade tower to three "+type);check(Math.abs(r.towerDamage(tower)-base*1.45*1.45)<1e-7,"Damage scaling "+type);check(Math.abs(r.towerCooldown(tower)-cool*.93*.93)<1e-7,"Cooldown scaling "+type);check(Math.abs(r.towerRange(tower)-range-1)<1e-7,"Range scaling "+type);
            check(r.specialize(tile,branch)&&!r.specialize(tile,3-branch),"Specialization locks "+type+"/"+branch);check(r.upgradeTower(tile)&&r.upgradeTower(tile)&&!r.upgradeTower(tile),"Five level cap "+type);
            solo(r);BedRun.Enemy e=enemy(r,17,8,6,10000);
            if(type==11){r.placeBlock(BedMap.at(6,7),5);var block=r.blocks[BedMap.at(6,7)].layers.getFirst();block.hp-=200;double old=block.hp;ticks(r,30);check(block.hp>old,"Repair station repairs physical block");}
            else if(type==8){int archer=BedMap.at(6,7);r.placeTower(archer,0);ticks(r,80);check(e.hp<10000,"Beacon supports a shooting tower");}
            else{ticks(r,type==7?260:80);check(e.hp<10000||type==7&&!r.golems.isEmpty(),"Tower actually attacks or intercepts "+type+"/"+branch);}
            r.validate();
            BedRun sale=rich();sale.placeTower(tile,type);sale.upgradeTower(tile);var sold=sale.towers[tile];double[] invested=sold.invested.clone(),pre=sale.money.clone();check(sale.sell(tile),"Tower sale");for(int i=0;i<4;i++)check(Math.abs(sale.money[i]-pre[i]-Math.floor(invested[i]*.65))<1e-5,"Refund exactly65 percent");
        }
        BedRun guardian=rich();guardian.placeTower(BedMap.at(7,7),10);check(Math.abs(guardian.towerDamage(guardian.towers[BedMap.at(7,7)])/guardian.towerCooldown(guardian.towers[BedMap.at(7,7)])-100)<1e-7,"Guardian starts at100DPS");
        BedRun beacon=rich();beacon.placeTower(BedMap.at(7,7),0);var archer=beacon.towers[BedMap.at(7,7)];beacon.placeTower(BedMap.at(6,7),8);beacon.placeTower(BedMap.at(7,6),8);double[] aura=(double[])call(beacon,"aura",new Class<?>[]{BedRun.Tower.class},archer);check(aura[0]==1.2,"Beacon effects do not stack");
        BedRun targeting=rich();targeting.placeTower(BedMap.at(7,7),0);var t=targeting.towers[BedMap.at(7,7)];solo(targeting);var a=enemy(targeting,0,7,6,500);var b=enemy(targeting,8,7,5,900);var c=enemy(targeting,12,6,6,100);var boss=enemy(targeting,11,5,6,5000);call(targeting,"rebuildBuckets",new Class<?>[0]);
        for(int mode=0;mode<8;mode++){t.targetMode=mode;var chosen=(BedRun.Enemy)call(targeting,"choose",new Class<?>[]{BedRun.Tower.class,Set.class},t,Set.of());check(chosen!=null,"Targeting mode returns eligible target "+mode);if(mode==2||mode==7)check(chosen==boss,"Strongest/boss preference");if(mode==3||mode==6)check(chosen==c,"Weakest/player preference");if(mode==5)check(chosen==b,"Flying preference");}
    }
    private static void traps()throws Exception{
        for(int type=0;type<9;type++){
            BedRun r=rich();int tile=BedMap.at(7,7);check(r.placeTrap(tile,type),"Trap purchase "+type);solo(r);var e=enemy(r,0,7,7,5000);e.visible=false;call(r,"rebuildBuckets",new Class<?>[0]);call(r,"tickTraps",new Class<?>[]{double.class},.05);check(r.traps[tile].uses==BedCatalog.TRAPS[type].uses()-1,"Trap consumes one charge "+type);
            switch(type){case 0,1->check(e.slow<1,"Slow applied");case 2,3->check(Math.hypot(e.x-7,e.z-7)>.1,"Push applied");case 4->check(e.burn>0&&e.burnPower>0,"Burn applied");case 5->check(e.freeze>0,"Freeze applied");case 6->check(e.hp<5000,"Mine damage applied");case 7->check(e.visible&&e.marked>0,"Alarm reveals and marks");case 8->check(e.weak>0,"Weakness applied");}
            int charges=r.traps[tile].uses;call(r,"tickTraps",new Class<?>[]{double.class},.05);check(r.traps[tile].uses==charges,"Trap cooldown prevents retrigger "+type);double[] cost=r.reloadCost(tile),before=r.money.clone();check(r.reloadTrap(tile)&&r.traps[tile].uses==BedCatalog.TRAPS[type].uses(),"Rearming restores charges "+type);for(int i=0;i<4;i++)check(r.money[i]==before[i]-cost[i],"Rearming costs resources "+type);check(!r.reloadTrap(tile),"Full trap cannot be rearmed again");r.validate();
        }
    }
    private static void enemiesAndPaths()throws Exception{
        for(int map=0;map<7;map++){BedRun r=new BedRun(map,1,new boolean[7],91,2000,0,0);for(int spawn:r.map().spawns){int[] path=(int[])call(r,"path",new Class<?>[]{int.class,int.class,int.class},spawn,r.map().bed,0);check(path.length>1&&path[0]==spawn&&path[path.length-1]==r.map().bed,"Every map has a ground route "+map);int calls=r.pathCalls();call(r,"path",new Class<?>[]{int.class,int.class,int.class},spawn,r.map().bed,0);check(r.pathCalls()==calls,"Identical paths shared");}}
        BedRun r=rich();int block=BedMap.at(7,8);r.placeBlock(block,5);var old=r.blocks[block].layers.getFirst();double hp=old.hp;call(r,"damageStructure",new Class<?>[]{int.class,double.class,boolean.class,boolean.class},block,100,false,false);check(old.hp==hp-35,"Obsidian resists ordinary damage");int glass=BedMap.at(7,7);r.placeBlock(glass,3);call(r,"damageStructure",new Class<?>[]{int.class,double.class,boolean.class,boolean.class},glass,10000,false,true);check(r.blocks[glass].layers.getFirst().hp==100,"Glass explosion immunity");int wood=BedMap.at(6,7);r.placeBlock(wood,1);call(r,"damageStructure",new Class<?>[]{int.class,double.class,boolean.class,boolean.class},wood,20,true,false);check(r.blocks[wood].layers.getFirst().hp==120,"Wood fire weakness");
        BedRun shield=rich();shield.placeBlock(BedMap.at(7,8),3);var creeper=enemy(shield,4,6,8,100);call(shield,"explodeStructures",new Class<?>[]{BedRun.Enemy.class,double.class,double.class,boolean.class},creeper,2.5,300.,false);check(shield.bedHp==500,"Blast-proof layer protects the bed behind it");check(shield.blocks[BedMap.at(7,8)].layers.getFirst().hp==100,"Shield remains intact");
        for(int type=0;type<24;type++){BedRun game=rich();solo(game);game.placeTower(BedMap.at(7,7),8);game.placeBlock(BedMap.at(7,8),0);var e=enemy(game,type,6,8,10000);e.ability=0;ticks(game,500);check(e.age>0||game.enemies.isEmpty(),"Invader simulates "+type);game.validate();}
        BedRun flyer=rich();solo(flyer);var air=enemy(flyer,8,6,8,5000);flyer.placeBlock(BedMap.at(7,8),5);ticks(flyer,25);check(air.x>6.5,"Flying enemies cross ground obstacles");
        BedRun heal=rich();solo(heal);var injured=enemy(heal,0,6,6,1000);injured.hp=100;var witch=enemy(heal,7,6,7,1000);witch.ability=0;ticks(heal,1);check(injured.hp>100,"Witch heals nearby allies");
        BedRun disable=rich();solo(disable);disable.placeTower(BedMap.at(7,7),0);var warden=enemy(disable,11,6,6,5000);warden.ability=0;ticks(disable,1);check(disable.towers[BedMap.at(7,7)].disabled>0,"Warden disables nearby towers");
        BedRun unguarded=new BedRun(0,1,new boolean[7],32,0,0,0);unguarded.startWave();ticks(unguarded,6000);check(unguarded.ended&&!unguarded.victory&&unguarded.bedHp==0,"Undefended bed can be destroyed");
    }
    private static void progressAndSaves()throws Exception{
        BedDefenseState state=new BedDefenseState();check(state.start(0,1,new boolean[7],31),"Fresh campaign starts");state.run.xpEarned=90;state.run.team[0]=3;state.sync();state.sync();check(state.xp==90&&state.permanentTeam[0]==3,"XP and permanent upgrades awarded once");check(state.retire()&&state.history.size()==1,"Retirement records once");state.sync();check(state.history.size()==1,"Result is idempotent");check(state.start(1,1,new boolean[7],32)&&state.run.team[0]==3,"Diamond team upgrades survive runs");
        BedRun original=rich();solo(original);original.placeTower(BedMap.at(7,7),0);enemy(original,0,6,7,1000);ticks(original,50);String data=JSON.toJson(original);BedRun restored=JSON.fromJson(data,BedRun.class);restored.validate();ticks(original,500);ticks(restored,500);original.validate();restored.validate();check(JSON.toJson(original).equals(JSON.toJson(restored)),"Exact combat and random state resume");
        BedRun bad=rich();bad.money[0]=Double.NaN;rejects(bad::validate,"NaN rejected");bad.money[0]=-1;rejects(bad::validate,"Negative money rejected");
        for(int wave=1;wave<=100;wave++){BedRun plan=rich();plan.wave=wave-1;check(Arrays.equals(plan.preview(),plan.preview()),"Preview does not consume random state");plan.startWave();check(Arrays.equals(plan.queue,JSON.fromJson(JSON.toJson(plan),BedRun.class).queue),"Wave plan survives save "+wave);if(wave%10==0)check(Arrays.stream(plan.queue).anyMatch(i->BedCatalog.ENEMIES[i].boss()),"Boss every tenth wave");}
    }
    private static void challengesAndTeam()throws Exception{
        BedRun normal=rich(),fast=rich();solo(normal);solo(fast);fast.challenges[0]=true;var a=enemy(normal,0,4,8,1000);var b=enemy(fast,0,4,8,1000);ticks(normal,10);ticks(fast,10);check(b.x>a.x,"Double-speed challenge affects movement");
        BedRun half=rich(),full=rich();half.challenges[1]=true;double h=half.money[0],f=full.money[0];ticks(half,120);ticks(full,120);check(half.money[0]-h==2&&full.money[0]-f==4,"Half-production challenge");
        for(int mode:new int[]{2,3}){BedRun r=rich();r.challenges[mode]=true;r.wave=49;r.startWave();check(Arrays.stream(r.queue).allMatch(t->mode==2?BedCatalog.ENEMIES[t].fly():BedCatalog.ENEMIES[t].player()),"Restricted enemy roster "+mode);}
        BedRun small=rich();small.challenges[4]=true;check(!small.buildable(BedMap.at(3,3))&&small.buildable(BedMap.at(7,7)),"Limited build-space challenge");
        BedRun drops=rich();solo(drops);drops.challenges[5]=true;var target=enemy(drops,0,7,7,1);double[] bank=drops.money.clone();call(drops,"hit",new Class<?>[]{BedRun.Enemy.class,double.class,int.class,int.class,boolean.class},target,100.,-1,0,false);check(Arrays.equals(bank,drops.money),"No-drop challenge forbids kill income");
        BedRun one=rich();one.challenges[6]=true;check(one.placeTower(BedMap.at(7,7),0)&&!one.placeTower(BedMap.at(6,7),1)&&one.placeTower(BedMap.at(5,7),0),"One-type challenge enforced");
        BedRun team=rich();int tile=BedMap.at(7,7);team.placeBlock(tile,0);double oldHP=team.blocks[tile].layers.getFirst().hp;check(team.upgradeTeam(1)&&team.blocks[tile].layers.getFirst().hp==oldHP*1.15,"Protection upgrades existing blocks");double max=team.maxBed();check(team.upgradeTeam(7)&&team.maxBed()==max+200&&team.bedHp==max+200,"Reinforced bed adds and heals maxHP");team.bedHp-=100;team.upgradeTeam(4);ticks(team,20);check(Math.abs(team.bedHp-(max+102))<1e-6,"Bed regeneration works between waves");
        for(int i=0;i<8;i++){while(team.team[i]<BedCatalog.TEAM_MAX[i])check(team.upgradeTeam(i),"Team purchase "+i);check(!team.upgradeTeam(i),"Team cap "+i);}team.validate();
        BedRun endless=rich();endless.difficulty=4;endless.wave=100;endless.active=true;endless.queue=new int[0];step(endless,.05);check(!endless.ended&&endless.startWave()&&endless.wave==101,"Endless continues beyond wave100");
    }
    private static void importBoundaries()throws Exception{
        BedDefenseState state=new BedDefenseState();state.runs=Integer.MAX_VALUE;state.wins=Integer.MAX_VALUE;state.validate();state=JSON.fromJson(JSON.toJson(state),BedDefenseState.class);check(state.start(0,0,new boolean[7],5)&&state.runs==Integer.MAX_VALUE,"Imported maximum run count saturates when starting");state.run.wave=100;state.run.ended=state.run.victory=true;state.sync();state.validate();check(state.wins==Integer.MAX_VALUE&&state.history.size()==1,"Maximum win count records victory without wrapping");state.sync();check(state.history.size()==1,"Saturated victory accounting remains idempotent");
        BedRun ids=new BedRun(0,4,new boolean[7],7,0,0,0);ids.nextId=Integer.MAX_VALUE;ids.validate();check(ids.startWave(),"Maximum ID counter does not block a valid wave");ids.advance(.5);ids.validate();check(ids.nextId>1&&ids.nextId<100&&ids.enemies.size()>0,"Real spawn compacts an exhausted imported ID counter");
        BedRun live=rich();int tile=BedMap.at(7,7);live.placeTower(tile,10);var beam=live.towers[tile];var first=enemy(live,0,6,7,1000);var second=enemy(live,0,5,6,1000);first.id=Integer.MAX_VALUE-2;second.id=Integer.MAX_VALUE-1;live.nextId=Integer.MAX_VALUE;beam.target=second.id;beam.focus=1.5;call(live,"shoot",new Class<?>[]{BedRun.Tower.class,BedRun.Enemy.class,double.class},beam,second,1.);var following=live.projectiles.getFirst();call(live,"shoot",new Class<?>[]{BedRun.Tower.class,BedRun.Enemy.class,double.class},beam,second,1.);var stale=live.projectiles.getLast();stale.target=Integer.MAX_VALUE-7;live.validate();call(live,"spawn",new Class<?>[]{int.class},0);live.validate();check(first.id==1&&second.id==2&&live.enemies.getLast().id==3&&live.nextId==4,"Live invaders retain unique compact handles");check(beam.target==second.id&&beam.focus==1.5&&following.target==second.id,"Rebasing preserves beam focus and in-flight target identity");check(stale.target==-1,"Orphaned projectile cannot attach to a different rebased enemy");BedRun restored=JSON.fromJson(JSON.toJson(live),BedRun.class);restored.validate();check(restored.projectiles.getFirst().target==restored.enemies.get(1).id,"Rebased references survive save/import");live.nextId=Integer.MAX_VALUE;call(live,"spawn",new Class<?>[]{int.class},0);live.validate();check(live.enemies.size()==4&&live.nextId==5&&following.target==second.id,"Repeated rebasing preserves references and future allocation");live.pathVersion=Integer.MAX_VALUE;first.routeVersion=0;second.routeVersion=Integer.MAX_VALUE;live.invalidate();check(live.pathVersion==0&&first.routeVersion==-1&&second.routeVersion==-1,"Path version exhaustion invalidates every old route");
        BedRun ceiling=new BedRun(0,4,new boolean[7],7,0,0,0);ceiling.wave=BedRun.MAX_WAVE;ceiling.validate();long random=ceiling.random;check(ceiling.preview().length==0&&ceiling.random==random,"Maximum completed wave has no invalid future preview");check(!ceiling.startWave()&&ceiling.ended&&ceiling.victory&&ceiling.wave==BedRun.MAX_WAVE,"Starting beyond the representable wave limit safely completes the run");ceiling.validate();check(!ceiling.startWave(),"Completed wave-limit run cannot start again");BedRun finalWave=new BedRun(0,4,new boolean[7],9,0,0,0);finalWave.wave=BedRun.MAX_WAVE-1;check(finalWave.startWave()&&finalWave.wave==BedRun.MAX_WAVE,"Last representable endless wave remains playable");finalWave.queue=new int[0];finalWave.xpEarned=Integer.MAX_VALUE;finalWave.accountedXp=Integer.MAX_VALUE;finalWave.validate();step(finalWave,.05);finalWave.validate();check(finalWave.ended&&finalWave.victory&&finalWave.xpEarned==Integer.MAX_VALUE,"Clearing the final wave saturates earned XP and finishes safely");
        BedRun stats=rich();solo(stats);stats.placeTower(tile,4);stats.upgradeTower(tile);stats.upgradeTower(tile);stats.specialize(tile,1);var frost=stats.towers[tile];frost.shots=frost.kills=Integer.MAX_VALUE;stats.kills=stats.breaches=Integer.MAX_VALUE;var target=enemy(stats,0,7,6,10000);call(stats,"rebuildBuckets",new Class<?>[0]);call(stats,"tickTowers",new Class<?>[]{double.class},.05);check(frost.shots==Integer.MAX_VALUE&&frost.shotPhase==2,"Shot statistic saturates while preserving the attack cycle");stats.projectiles.clear();frost.cool=0;call(stats,"tickTowers",new Class<?>[]{double.class},.05);call(stats,"tickProjectiles",new Class<?>[]{double.class},1.);check(frost.shotPhase==0&&target.freeze>0,"Every-third-shot freeze continues beyond saturated shot count");call(stats,"hit",new Class<?>[]{BedRun.Enemy.class,double.class,int.class,int.class,boolean.class},target,1e9,tile,4,true);call(stats,"damageStructure",new Class<?>[]{int.class,double.class,boolean.class,boolean.class},stats.map().bed,2.,false,false);stats.validate();check(stats.kills==Integer.MAX_VALUE&&frost.kills==Integer.MAX_VALUE&&stats.breaches==Integer.MAX_VALUE,"Imported combat statistics cannot wrap negative");var legacy=JSON.toJsonTree(stats).getAsJsonObject();legacy.getAsJsonArray("towers").get(tile).getAsJsonObject().remove("shotPhase");BedRun old=JSON.fromJson(legacy,BedRun.class);old.validate();check(old.towers[tile].shotPhase==-1,"Legacy saves acquire a compatible attack-cycle default");
    }
    private static void render(Path out)throws Exception{
        Files.createDirectories(out);BedRun scene=rich();for(int i=0;i<12;i++){int tile=BedMap.at(4+i%4*2,4+i/4*3);if(scene.map().fixed(tile))continue;scene.placeBlock(tile,i%6);scene.placeTower(tile,i);scene.upgradeTower(tile);scene.upgradeTower(tile);scene.specialize(tile,i%2+1);}solo(scene);for(int i=0;i<24;i++)enemy(scene,i,3+i%7*1.4,3+i/7*2.5,1000);BedArt art=new BedArt();BufferedImage image=new BufferedImage(1120,780,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);for(int view=0;view<4;view++)art.render(g,scene,view%2*560,view/2*390,560,390,.72+view*Math.PI/2,1,0,0,-1,-1,0,0,1.5);g.dispose();ImageIO.write(image,"png",out.resolve("beddefense-3d-gallery.png").toFile());check(Files.size(out.resolve("beddefense-3d-gallery.png"))>10000,"Original voxel render gallery");
    }
    private static void openingAI(BedRun r){
        int[] positions={BedMap.at(6,8),BedMap.at(7,7),BedMap.at(9,7),BedMap.at(10,8),BedMap.at(8,6),BedMap.at(8,10),BedMap.at(5,7),BedMap.at(11,7)};
        for(int tile:positions)if(r.buildable(tile)&&r.towers[tile]==null&&r.canPay(r.towerCost(0))){r.placeTower(tile,0);return;}
        for(BedRun.Tower t:r.towers)if(t!=null&&t.level<3&&r.canPay(r.upgradeCost(t))){r.upgradeTower(t.tile);return;}
        if(r.generators[0]<3&&r.canPay(r.generatorCost(0)))r.upgradeGenerator(0);
    }
    private static void stress()throws Exception{
        BedRun r=rich();solo(r);for(int tile=0;tile<289&&r.countTowers()<100;tile++)if(r.buildable(tile))r.placeTower(tile,tile%12);for(int i=0;i<400;i++){int at=r.map().spawns[i%r.map().spawns.length];enemy(r,i%24,BedMap.x(at),BedMap.z(at),1e8);}check(r.enemies.size()==400,"Hundreds of enemies supported");long began=System.nanoTime();ticks(r,100);r.validate();long elapsed=(System.nanoTime()-began)/1_000_000;check(r.enemies.size()<=400&&r.projectiles.size()<=1600&&r.effects.size()<=100,"Combat entity/effect caps remain bounded");check(r.pathCalls()<1000,"Paths are not recalculated per enemy per frame");System.out.println("BED_STRESS enemies400 towers100 100stepsMs="+elapsed+" cachedPathCalls="+r.pathCalls());
    }
    private static void simulations()throws Exception{
        for(int map=0;map<7;map++){
            BedRun r=new BedRun(map,1,new boolean[7],300+map,0,0,0);double seconds=0;int bought=0;
            while(!r.ended&&r.wave<16&&seconds<3600){if(((int)(seconds*20))%20==0)openingAI(r);if(!r.active)r.startWave();step(r,.05);seconds+=.05;if(((int)(seconds*20))%200==0)r.validate();}
            r.validate();check(r.wave>0,"Economy strategy started waves "+map);System.out.println("BED_OPENING map="+map+" survived="+(r.ended?Math.max(0,r.wave-1):r.wave)+" kills="+r.kills+" seconds="+(int)seconds);
        }
        int victories=0;for(int map:new int[]{0,1,6}){
            BedRun r=new BedRun(map,0,new boolean[7],700+map,2000,0,0);Arrays.fill(r.money,1e9);for(int i=0;i<8;i++)r.team[i]=BedCatalog.TEAM_MAX[i];r.bedHp=r.maxBed();r.autoReload=true;int placed=0;
            Integer[] layout=new Integer[289];for(int i=0;i<289;i++)layout[i]=i;Arrays.sort(layout,Comparator.comparingDouble(i->BedMap.distance(i,r.map().bed)));for(int tile:layout)if(r.buildable(tile)&&!r.map().fixed(tile)&&r.countTowers()<100){for(int k=0;k<3;k++)r.placeBlock(tile,5);r.placeTrap(tile,7);int type=placed%15==0?8:placed%15==1?4:placed%15==2?11:placed%3==0?9:10;if(r.placeTower(tile,type)){for(int level=1;level<5;level++)r.upgradeTower(tile);r.specialize(tile,type==9?2:1);if(type==4)r.towers[tile].targetMode=7;placed++;}}
            double seconds=0;while(!r.ended&&seconds<18000){if(!r.active)r.startWave();step(r,.05);seconds+=.05;if(((int)(seconds*20))%1000==0)r.validate();}r.validate();check(r.wave>=10,"Late defense runs through bosses "+map);if(r.victory)victories++;System.out.println("BED_LATE map="+map+" survived="+(r.victory?r.wave:Math.max(0,r.wave-1))+" victory="+r.victory+" kills="+r.kills+" seconds="+(int)seconds);
        }
        check(victories>0,"At least one full100-wave campaign clears with the strategic loadout");
    }
}




