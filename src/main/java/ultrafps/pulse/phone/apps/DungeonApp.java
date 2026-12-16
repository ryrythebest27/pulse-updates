package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import fr.zeffut.mcphone.client.ui.*;
import ultrafps.pulse.phone.apps.doom.*;

/** Mouse-only, resumable original dungeon deckbuilder inside the native phone canvas. */
public final class DungeonApp extends GameApp {
    private static final Color GOLD=new Color(0xd4ad62),INK=new Color(0x7e74af),MINT=new Color(0x66b996);
    private static final Map<String,String> FEATS=Map.ofEntries(
        Map.entry("first_battle","First steps — win a battle"),Map.entry("untouched","Untouched — win without losing HP"),Map.entry("combo","Living circuit — play five cards in one turn"),Map.entry("poisoner","Patient hunter — finish an enemy with Poison"),Map.entry("boss_1","Gatebreaker — defeat the Gate Golem"),Map.entry("boss_2","Crownfall — defeat the Cinder Regent"),Map.entry("boss_3","Beyond the End — defeat the Architect"),Map.entry("victory","Homeward — complete all three floors"),Map.entry("daily","Same stars — complete a daily run"),Map.entry("ascender","Higher ground — win on Ascension 5+"),Map.entry("collector","Cabinet of wonders — carry ten relics"));
    private String pane="main",previousPane="main",bookTab="Cards",deckMode="",phaseSeen="",detailId="";
    private int hero,ascension,selected=-1,target;
    private int detailUid=-1;
    private boolean detailUpgraded;
    private boolean showStart,confirmRetire;
    private long animation,projectileAt;
    private String playedIcon="attack";
    private record EnemyEcho(String id,int phase,double x,long at){}
    private final ArrayList<EnemyEcho> echoes=new ArrayList<>();
    public DungeonApp(){super("pulse_dungeon","Dungeon of Doom");}
    private DungeonState state(){return PhoneGameStore.get().dungeon;}
    @Override public void onOpen(){pane="main";showStart=state().run==null;selected=-1;phaseSeen="";feedback.clear();echoes.clear();}
    @Override public boolean back(){if(!pane.equals("main")){pane=previousPane.equals(pane)?"main":previousPane;previousPane="main";deckMode="";scroll.reset();return true;}if(confirmRetire){confirmRetire=false;return true;}return super.back();}
    @Override public boolean animating(){return feedback.active()||System.currentTimeMillis()-animation<800;}
    private boolean act(Function<DungeonState,Boolean> action){
        var old=state().run;int oldHP=old==null?0:old.hp;int[] oldEnemies=old!=null&&old.fight!=null?old.fight.foes.stream().mapToInt(e->e.hp).toArray():new int[0];
        var oldFoes=old!=null&&old.fight!=null?old.fight.foes.stream().map(e->new EnemyEcho(e.id,e.phase,enemyX(old.fight,old.fight.foes.indexOf(e)),0)).toList():List.<EnemyEcho>of();
        boolean saved=Boolean.TRUE.equals(PhoneGameStore.transaction(root->{if(!action.apply(root.dungeon))return false;root.dungeon.sync(System.currentTimeMillis());settleRewards(root);return true;}));
        if(!saved)return false;animation=System.currentTimeMillis();var r=state().run;
        if(r!=null){if(r.hp<oldHP)feedback.impact("hero","−"+(oldHP-r.hp),64,104,AppPaint.PINK);else if(r.hp>oldHP&&oldHP>0)feedback.impact("hero","+"+(r.hp-oldHP),64,104,MINT);
            for(int i=0;i<oldEnemies.length;i++){int hp=r.fight!=null&&i<r.fight.foes.size()?r.fight.foes.get(i).hp:0,loss=oldEnemies[i]-hp;
                if(loss>0){var foe=oldFoes.get(i);boolean combat=r.phase.equals("combat");feedback.impact("enemy"+i,"−"+loss,combat?foe.x:250,combat?204:148,GOLD);if(hp==0)echoes.add(new EnemyEcho(foe.id,foe.phase,foe.x,animation));}
            }while(echoes.size()>6)echoes.removeFirst();}
        return true;
    }
    private static void settleRewards(PhoneGameState root){
        for(var record:root.dungeon.history){if(record.rewarded)continue;record.rewarded=true;if(!record.won)continue;String bucket="doom:"+EMRewards.today();long earned=root.wallet.dailyEarned.getOrDefault(bucket,0L);long amount=Math.max(0,Math.min(150,300-earned));
            if(amount>0&&root.wallet.reward("doom:"+record.id,amount,"Dungeon victory")){root.wallet.dailyEarned.put(bucket,earned+amount);record.emReward=(int)amount;}
        }
    }
    private void open(String pane){previousPane=this.pane;this.pane=pane;scroll.reset();selected=-1;}
    private void deck(String mode){deckMode=mode;open("deck");}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Dungeon of Doom",null,null);var s=state();var r=s.run;
        if(!pane.equals("main")){switch(pane){case "deck"->deckPage(g,c,r);case "relics"->relicPage(g,c,r);case "book"->book(g,c,s);case "history"->history(g,c,s);case "rules"->rules(g,c);case "card"->cardPage(g,c,r);case "enemy"->enemyPage(g,c,r);case "menu"->menu(g,c,r);default->pane="main";}backPill(g,c);return;}
        if(r==null||showStart){start(g,c,s);return;}
        if(!phaseSeen.equals(r.phase)){phaseSeen=r.phase;selected=-1;scroll.reset();}
        if(r.finished()){result(g,c,s,r);return;}
        hud(g,c,r);
        switch(r.phase){case "map"->map(g,c,r);case "combat"->combat(g,c,r);case "reward","treasure"->reward(g,c,r);case "shop"->shop(g,c,r);case "rest"->rest(g,c,r);case "event"->event(g,c,r);default->{}}
        echoes.removeIf(e->System.currentTimeMillis()-e.at>600);for(var e:echoes){double age=(System.currentTimeMillis()-e.at)/600.0;boolean combat=r.phase.equals("combat");Graphics2D ghost=(Graphics2D)g.create();ghost.setComposite(AlphaComposite.SrcOver.derive((float)Math.max(0,(1-age)*.7)));DungeonArt.foe(ghost,e.id,(combat?e.x:250)+(GameFeedback.reducedMotion?0:Math.sin(age*17)*4),(combat?241:180)+(GameFeedback.reducedMotion?0:age*10),combat?72:26,GameFeedback.reducedMotion?0:c.time,e.phase);ghost.dispose();}
        feedback.impacts(g);
    }
    private void backPill(Graphics2D g,Ctx c){pill(g,c,"Back to run",18,548,244,33,Ui.card2(),Ui.text(),this::back);}
    private static void wrap(Graphics2D g,String text,double x,double y,int width,int size,Color color,int limit){var lines=Ui.wrap(g,text,Ui.font(400,size),width);for(int i=0;i<Math.min(limit,lines.size());i++){String line=lines.get(i);if(i==limit-1&&lines.size()>limit)line=Ui.ellipsize(g,line+"…",Ui.font(400,size),width);Ui.text(g,line,x,y+i*(size+4),Ui.font(400,size),color);}}
    private void start(Graphics2D g,Ctx c,DungeonState s){
        if(!s.heroUnlocked(hero))hero=0;ascension=Math.clamp(ascension,0,s.unlockedAscension);
        AppPaint.center(g,s.runs+" expeditions · "+s.wins+" victories",140,100,10,Ui.text2());
        DungeonArt.stage(g,12,119,256,116,0,c.time);DungeonArt.foe(g,"golem",214,225,73,c.time,0);
        Ui.text(g,"DUNGEON",27,155,Ui.font(700,23),new Color(0xf2dfae));Ui.text(g,"OF DOOM",27,180,Ui.font(700,23),new Color(0xf2dfae));
        Ui.text(g,"Three floors. One carefully built deck.",28,211,Ui.font(400,9),new Color(0xc6d5cb));
        for(int i=0;i<4;i++){int which=i;double x=12+i%2*133,y=248+i/2*64;boolean unlocked=s.heroUnlocked(i),chosen=hero==i;Ui.fill(g,chosen?Ui.alpha(INK,.22):Ui.card(),x,y,123,56,11);Ui.text(g,DungeonCatalog.HEROES[i].name(),x+10,y+23,Ui.font(700,13),unlocked?Ui.text():Ui.text2());Ui.text(g,unlocked?(i==0?"Guard":i==1?"Burn & poison":i==2?"Precision":"Skill combos"):"Win one run to unlock",x+10,y+43,Ui.font(400,9),Ui.text2());if(unlocked)c.button(x,y,123,56,()->hero=which);}
        AppPaint.text(g,"Ascension "+ascension,26,405,12,Ui.text());pill(g,c,"−",192,383,29,30,Ui.card2(),Ui.text(),()->ascension=Math.max(0,ascension-1));pill(g,c,"+",231,383,29,30,Ui.card2(),Ui.text(),()->ascension=Math.min(s.unlockedAscension,ascension+1));
        wrap(g,DungeonCatalog.HEROES[hero].description(),20,438,240,11,Ui.text2(),2);
        pill(g,c,"Begin · "+DungeonCatalog.HEROES[hero].name(),18,480,244,39,INK,Color.WHITE,()->{if(act(v->v.start(hero,ascension,null,new java.security.SecureRandom().nextLong())))showStart=false;});
        pill(g,c,"Daily seed · "+EMRewards.today(),18,531,244,32,Ui.card2(),Ui.text(),()->{if(act(v->v.start(0,0,EMRewards.today(),0)))showStart=false;});
        Ui.text(g,"Collection",20,584,Ui.font(600,10),Ui.ACCENT);c.button(12,568,94,20,()->open("book"));Ui.text(g,"Run history",260,584,Ui.font(600,10),Ui.ACCENT,Ui.Align.RIGHT);c.button(173,568,96,20,()->open("history"));
    }
    private void hud(Graphics2D g,Ctx c,DungeonRun r){
        Ui.fill(g,Ui.card2(),16,87,102,7,4);Ui.fill(g,AppPaint.PINK,16,87,102*r.hp/(double)r.maxHp,7,4);AppPaint.text(g,r.hp+" / "+r.maxHp+" HP",17,107,10,Ui.text2());Ui.text(g,r.gold+" emeralds",262,103,Ui.font(600,12),MINT,Ui.Align.RIGHT);
        pill(g,c,"Deck "+r.deck.size(),16,115,78,25,Ui.card2(),Ui.text2(),()->deck("browse"));pill(g,c,"Relics "+r.relics.size(),101,115,78,25,Ui.card2(),Ui.text2(),()->open("relics"));pill(g,c,"Run menu",186,115,78,25,Ui.card2(),Ui.text2(),()->open("menu"));
    }
    private static Color roomColor(String kind){return switch(kind){case "elite","boss"->AppPaint.PINK;case "rest"->new Color(0xe3a972);case "treasure"->GOLD;case "shop"->MINT;case "event"->new Color(0xa89ad0);default->new Color(0x91afc5);};}
    private void map(Graphics2D g,Ctx c,DungeonRun r){
        String[] names={"The Mossbound Halls","The Cinder Vault","The End Observatory"};AppPaint.center(g,names[r.floor],140,166,18,Ui.text());AppPaint.center(g,"Floor "+(r.floor+1)+" / 3 · choose a connected room",140,187,10,Ui.text2());
        DungeonArt.stage(g,12,201,256,356,r.floor,c.time);g.setStroke(new BasicStroke(2.2f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        for(int i=0;i<r.map.size();i++){var from=r.map.get(i);for(int j=0;j<r.map.size();j++){var to=r.map.get(j);if(to.row!=from.row+1||to.row!=7&&Math.abs(to.col-from.col)>1)continue;boolean done=r.trail.contains(i)&&r.trail.contains(j);g.setColor(done?new Color(0xd9bc7c):new Color(0x557d9294,true));g.draw(new Line2D.Double(52+from.col*88,219+from.row*43,52+to.col*88,219+to.row*43));}}
        String help="Tap a lit room to choose your route.";
        for(int i=0;i<r.map.size();i++){int index=i;var node=r.map.get(i);double x=52+node.col*88,y=219+node.row*43;boolean active=r.reachable(node),done=r.trail.contains(i);Color color=roomColor(node.kind);Ui.circle(g,active?Ui.alpha(color,.25):new Color(0x31414b),x,y,17);DungeonArt.emblem(g,node.kind.equals("battle")?"attack":node.kind,x,y,22,(active||done?color:new Color(0x6b7a83)).getRGB());
            String label=node.kind.substring(0,1).toUpperCase(Locale.ROOT)+node.kind.substring(1);Ui.text(g,label,x,y+27,Ui.font(600,8),active?Color.WHITE:new Color(0xa8b9b8),Ui.Align.CENTER);
            if(active)c.button(x-23,y-19,46,43,()->act(v->v.run.enter(index)));
            if(c.hover(x-23,y-19,46,43))help=Set.of("battle","elite","boss").contains(node.kind)?DungeonCatalog.ENEMIES.get(node.enemy).name():switch(node.kind){case "rest"->"Heal or upgrade a card.";case "shop"->"Buy cards and relics, or remove a card.";case "treasure"->"Choose a permanent relic for this run.";default->"A choice with known costs and rewards.";};
        }
        AppPaint.center(g,help,140,579,9,Ui.text2());
    }
    private static double enemyX(DungeonBattle b,int index){return b.foes.size()==1?140:79+index*122;}
    private void combat(Graphics2D g,Ctx c,DungeonRun r){
        var b=r.fight;if(target>=b.foes.size()||b.foes.get(target).hp<=0)for(int i=0;i<b.foes.size();i++)if(b.foes.get(i).hp>0){target=i;break;}
        DungeonArt.stage(g,12,147,256,138,r.floor,c.time);
        for(int i=0;i<b.foes.size();i++){var foe=b.foes.get(i);int which=i;double x=enemyX(b,i);var def=DungeonCatalog.ENEMIES.get(foe.id);int width=b.foes.size()==1?218:106;Color ink=foe.hp>0?Color.WHITE:new Color(0x829599);
            Ui.text(g,Ui.ellipsize(g,def.name()+(def.boss()?" · "+(foe.phase+1):""),Ui.font(600,10),width),x,161,Ui.font(600,10),ink,Ui.Align.CENTER);
            if(foe.hp>0){DungeonArt.foe(g,foe.id,x+feedback.recoil("enemy"+i),241,72,GameFeedback.reducedMotion?0:c.time,foe.phase);double hit=feedback.flash("enemy"+i);if(hit>0)Ui.stroke(g,Ui.alpha(AppPaint.PINK,hit),x-31,177,62,64,14,2);if(i==target){g.setColor(new Color(0xb3dec7));g.setStroke(new BasicStroke(1.4f));g.draw(new Ellipse2D.Double(x-30,235,65,12));}}
            Ui.fill(g,new Color(0x46545d),x-43,249,86,5,3);Ui.fill(g,AppPaint.PINK,x-43,249,86*foe.hp/(double)foe.maxHp,5,3);
            var next=b.forecast(foe);String intent=foe.hp==0?"Defeated":next.defeatedByEffects()?"Falls to effects":next.intent().hits()>0?next.hitDamage()+" dmg"+(next.intent().hits()>1?" × "+next.intent().hits():""):next.intent().block()>0?"Guard "+next.intent().block():next.intent().name();
            Ui.text(g,intent,x,269,Ui.font(600,10),GOLD,Ui.Align.CENTER);String status=foe.hp+" HP"+(foe.block>0?" · "+foe.block+" block":"")+(foe.poison>0?" · P"+foe.poison:"")+(foe.burn>0?" · B"+foe.burn:"");Ui.text(g,Ui.ellipsize(g,status,Ui.font(400,8),width),x,281,Ui.font(400,8),new Color(0xb9cdc5),Ui.Align.CENTER);
            if(foe.hp>0)c.button(x-49,166,98,117,()->target=which);c.button(x+width/2-10,147,19,19,()->{target=which;open("enemy");});Ui.text(g,"?",x+width/2-3,160,Ui.font(700,10),GOLD);
        }
        AppPaint.text(g,b.energy+" energy",18,306,15,INK);Ui.text(g,b.block+" block · turn "+b.turn,262,306,Ui.font(600,12),AppPaint.BLUE,Ui.Align.RIGHT);
        String effects=(b.strength>0?"Strength "+b.strength+"  ":"")+(b.weak>0?"Weak "+b.weak+"  ":"")+(b.poison>0?"Poison "+b.poison+"  ":"")+(b.burn>0?"Burn "+b.burn:"");Ui.text(g,Ui.ellipsize(g,effects,Ui.font(400,9),246),18,324,Ui.font(400,9),Ui.text2());
        AppPaint.text(g,"HAND · "+b.hand.size(),16,341,8,Ui.text2());Ui.text(g,"Draw "+b.draw.size()+" · Discard "+b.discard.size()+" · Exhaust "+b.exhaust.size(),264,341,Ui.font(400,8),Ui.text2(),Ui.Align.RIGHT);
        Shape clip=g.getClip();AffineTransform transform=g.getTransform();g.clipRect(12,346,256,121);g.translate(0,-scroll.offset());
        for(int i=0;i<b.hand.size();i++){int uid=b.hand.get(i);var slot=r.card(uid);var card=DungeonCatalog.CARDS.get(slot.id);double x=13+i%4*65,y=350+i/4*62;miniCard(g,card,slot.upgraded,x,y,58,57,selected==uid,b.cost(slot)>b.energy,b.cost(slot));c.button(x,y,58,57,()->{if(selected==uid)play();else selected=uid;});}
        g.setTransform(transform);g.setClip(clip);scroll.setMax(((b.hand.size()+3)/4)*62+5,121);
        var chosen=r.card(selected);if(chosen==null||!b.hand.contains(selected)){selected=-1;AppPaint.card(g,12,475,256,59);AppPaint.text(g,"Read a card, then play it.",24,498,13,Ui.text());AppPaint.text(g,"Choose a target above. End turn when ready.",24,520,9,Ui.text2());}
        else{var card=DungeonCatalog.CARDS.get(chosen.id);AppPaint.card(g,12,475,256,59);AppPaint.text(g,card.name()+(chosen.upgraded?" +":""),23,493,12,Ui.text());String now=DungeonCatalog.attack(card)?"Now: "+b.attackPreview(r,chosen,target)+" damage before armor. ":"";wrap(g,now+DungeonCatalog.description(card,chosen.upgraded),23,508,227,8,Ui.text2(),3);Ui.text(g,"?",254,493,Ui.font(700,12),INK);c.button(236,477,29,24,()->{detailId=chosen.id;detailUid=chosen.uid;detailUpgraded=chosen.upgraded;open("card");});}
        boolean ready=chosen!=null&&b.hand.contains(selected)&&b.cost(chosen)<=b.energy&&b.played<40;
        if(ready){var card=DungeonCatalog.CARDS.get(chosen.id);if(card.kind().equals("echo")&&b.lastAttackBase==0||card.kind().equals("blood")&&r.hp<=card.extra(chosen.upgraded))ready=false;}
        pill(g,c,"Play card",16,548,118,33,ready?INK:Ui.card2(),ready?Color.WHITE:Ui.text2(),ready?this::play:null);
        pill(g,c,"End turn",146,548,118,33,Ui.card2(),Ui.text(),()->{selected=-1;act(v->v.run.fight.endTurn(v.run));});
        long elapsed=System.currentTimeMillis()-projectileAt;if(!GameFeedback.reducedMotion&&elapsed<340&&elapsed>=0){Graphics2D ghost=(Graphics2D)g.create();double t=elapsed/340.0;ghost.setComposite(AlphaComposite.SrcOver.derive((float)((1-t)*.8)));DungeonArt.emblem(ghost,playedIcon,74+(enemyX(b,target)-74)*t,548-325*t,22*(1-t*.3),GOLD.getRGB());ghost.dispose();}
    }
    private void play(){var r=state().run;if(r==null||r.fight==null||r.card(selected)==null)return;var card=DungeonCatalog.CARDS.get(r.card(selected).id);playedIcon=DungeonCatalog.attack(card)?"attack":card.kind();int uid=selected;if(act(v->v.run.fight.play(v.run,uid,target))){selected=-1;projectileAt=System.currentTimeMillis();feedback.note(card.name(),GOLD);}}
    private static Color rarity(int value){return new Color(new int[]{0x869aa0,0x639d84,0x7c87c7,0xd1aa58}[Math.clamp(value,0,3)]);}
    private static void miniCard(Graphics2D g,DungeonCatalog.Card card,boolean plus,double x,double y,double w,double h,boolean selected,boolean dim,int cost){
        Ui.fill(g,selected?INK:Ui.card2(),x,y,w,h,7);Ui.fill(g,dim?Ui.card2():Ui.card(),x+1.5,y+1.5,w-3,h-3,6);Ui.circle(g,rarity(card.rarity()),x+10,y+11,7);Ui.text(g,Integer.toString(cost),x+10,y+14,Ui.font(700,9),Color.WHITE,Ui.Align.CENTER);Ui.circle(g,rarity(card.rarity()),x+w-9,y+10,2.5);
        var lines=Ui.wrap(g,card.name()+(plus?" +":""),Ui.font(600,8),w-8);for(int i=0;i<Math.min(2,lines.size());i++)Ui.text(g,Ui.ellipsize(g,lines.get(i),Ui.font(600,8),w-8),x+4,y+29+i*10,Ui.font(600,8),dim?Ui.text2():Ui.text());DungeonArt.emblem(g,DungeonCatalog.attack(card)?"attack":card.kind(),x+w/2,y+h-9,10,rarity(card.rarity()).getRGB());
    }
    private void reward(Graphics2D g,Ctx c,DungeonRun r){
        boolean relic=r.phase.equals("treasure")||r.rewardRelic;AppPaint.center(g,r.phase.equals("treasure")?"A forgotten cache":r.rewardRelic?"A relic for the road":"Victory",140,176,25,Ui.text());wrap(g,r.note.isEmpty()?"Choose one. It stays with you for this run.":r.note,20,205,240,11,Ui.text2(),2);
        for(int i=0;i<r.offers.size();i++){int index=i;String id=r.offers.get(i);double y=244+i*88;offer(g,c,id,relic,16,y,248,77,()->act(v->v.run.phase.equals("treasure")?v.run.claimTreasure(index):v.run.chooseReward(index)));}
        if(!r.phase.equals("treasure"))pill(g,c,"Skip reward",18,548,244,33,Ui.card2(),Ui.text2(),()->act(v->v.run.chooseReward(-1)));
        else if(r.offers.isEmpty())pill(g,c,"Continue",18,548,244,33,INK,Color.WHITE,()->act(v->v.run.leaveRoom()));
    }
    private static void offer(Graphics2D g,Ctx c,String id,boolean relic,double x,double y,double w,double h,Runnable action){
        Color color=relic?new Color(DungeonCatalog.RELICS.get(id).color()):rarity(DungeonCatalog.CARDS.get(id).rarity());Ui.fill(g,Ui.card(),x,y,w,h,12);Ui.fill(g,color,x,y,4,h,2);DungeonArt.emblem(g,relic?"treasure":DungeonCatalog.attack(DungeonCatalog.CARDS.get(id))?"attack":DungeonCatalog.CARDS.get(id).kind(),x+24,y+26,22,color.getRGB());
        String title=relic?DungeonCatalog.RELICS.get(id).name():DungeonCatalog.CARDS.get(id).name();Ui.text(g,Ui.ellipsize(g,title,Ui.font(700,13),w-67),x+45,y+25,Ui.font(700,13),Ui.text());
        wrap(g,relic?DungeonCatalog.RELICS.get(id).text():DungeonCatalog.description(DungeonCatalog.CARDS.get(id),false),x+13,y+45,(int)w-24,9,Ui.text2(),2);c.button(x,y,w,h,action);
    }
    private void shop(Graphics2D g,Ctx c,DungeonRun r){
        AppPaint.center(g,"The travelling trader",140,173,20,Ui.text());AppPaint.center(g,"Cards, relics, and a lighter deck",140,195,10,Ui.text2());
        for(int i=0;i<r.stock.size();i++){int index=i;String id=r.stock.get(i);if(id.isEmpty())continue;double y=215+i*69;var card=DungeonCatalog.CARDS.get(id);AppPaint.card(g,14,y,252,61);AppPaint.text(g,card.name(),24,y+22,12,Ui.text());wrap(g,DungeonCatalog.description(card,false),24,y+39,162,8,Ui.text2(),2);pill(g,c,Integer.toString(r.cardPrice(id)),207,y+15,49,30,r.gold>=r.cardPrice(id)?MINT:Ui.card2(),r.gold>=r.cardPrice(id)?Color.WHITE:Ui.text2(),()->act(v->v.run.buyCard(index)));}
        if(!r.shopRelic.isEmpty()){double y=427;var relic=DungeonCatalog.RELICS.get(r.shopRelic);AppPaint.card(g,14,y,252,62);AppPaint.text(g,relic.name(),24,y+22,12,Ui.text());wrap(g,relic.text(),24,y+39,164,8,Ui.text2(),2);pill(g,c,Integer.toString(r.relicPrice()),207,y+15,49,30,r.gold>=r.relicPrice()?GOLD:Ui.card2(),r.gold>=r.relicPrice()?Color.WHITE:Ui.text2(),()->act(v->v.run.buyRelic()));}
        pill(g,c,"Remove a card · "+r.removalPrice(),18,504,244,31,Ui.card2(),Ui.text2(),()->deck("remove"));pill(g,c,"Leave shop",18,548,244,33,INK,Color.WHITE,()->act(v->v.run.leaveRoom()));
    }
    private void rest(Graphics2D g,Ctx c,DungeonRun r){
        DungeonArt.stage(g,12,151,256,139,r.floor,c.time);DungeonArt.emblem(g,"rest",140,222,74,0xffd9a66c);AppPaint.center(g,"A quiet camp",140,324,24,Ui.text());wrap(g,"Choose one: recover, or improve a card. A better deck makes the next floor easier.",23,354,234,12,Ui.text2(),3);
        pill(g,c,"Rest · heal "+((int)Math.ceil(r.maxHp*.25)+(r.has("kettle")?8:0))+" HP",18,427,244,39,MINT,Color.WHITE,()->act(v->v.run.rest()));pill(g,c,"Upgrade a card",18,482,244,39,INK,Color.WHITE,()->deck("upgrade"));pill(g,c,"Leave camp",18,548,244,33,Ui.card2(),Ui.text2(),()->act(v->v.run.leaveRoom()));
    }
    private void event(Graphics2D g,Ctx c,DungeonRun r){
        String[] titles={"The forgotten library","The dry well","The last smith","The cracked portal"};String[] text={"A book glows with memories. Taking its knowledge costs a little of your life.","A stone basin holds a purse and a little clean water. Choose what you need.","The smith offers a sharper deck or a small, lasting edge in every battle.","A strong creature waits beyond the fracture. A quiet shrine stands beside it."};String[][] choices={{"Lose 12 HP · gain an upgraded card","Read quietly · heal 6 HP"},{"Lose 8 max HP · gain 45 emeralds","Drink · heal 12 HP"},{"Upgrade 2 unupgraded cards","Gain 1 Strength at battle start"},{"Face an elite · greater rewards","Use the shrine · +5 maximum HP"}};
        DungeonArt.stage(g,12,151,256,121,r.floor,c.time);DungeonArt.emblem(g,r.event==0?"event":r.event==1?"treasure":r.event==2?"attack":"boss",140,211,63,GOLD.getRGB());AppPaint.center(g,titles[r.event],140,311,21,Ui.text());wrap(g,text[r.event],23,344,234,12,Ui.text2(),4);
        for(int i=0;i<2;i++){int option=i;pill(g,c,choices[r.event][i],18,439+i*59,244,43,i==0?INK:Ui.card2(),i==0?Color.WHITE:Ui.text(),()->act(v->v.run.eventChoice(option)));}
    }
    private void deckPage(Graphics2D g,Ctx c,DungeonRun r){
        if(r==null){empty(g,"No expedition yet","Choose a class to see your first deck.",230);return;}AppPaint.center(g,deckMode.equals("upgrade")?"Choose a card to upgrade":deckMode.equals("remove")?"Choose a card to remove":"Your deck",140,111,18,Ui.text());
        Shape clip=g.getClip();AffineTransform transform=g.getTransform();g.clipRect(12,130,256,282);g.translate(0,-scroll.offset());int row=0;
        for(var slot:r.deck){double y=135+row++*46;var card=DungeonCatalog.CARDS.get(slot.id);boolean chosen=selected==slot.uid;Ui.fill(g,chosen?Ui.alpha(INK,.2):Ui.card(),16,y,248,40,9);Ui.circle(g,rarity(card.rarity()),31,y+20,8);Ui.text(g,Integer.toString(card.cost()),31,y+23,Ui.font(700,9),Color.WHITE,Ui.Align.CENTER);Ui.text(g,card.name()+(slot.upgraded?" +":""),48,y+25,Ui.font(600,12),Ui.text());int uid=slot.uid;c.button(16,y,248,40,()->selected=uid);}
        g.setTransform(transform);g.setClip(clip);scroll.setMax(row*46+5,282);var chosen=r.card(selected);
        if(chosen!=null){var card=DungeonCatalog.CARDS.get(chosen.id);wrap(g,DungeonCatalog.description(card,chosen.upgraded),20,436,240,11,Ui.text2(),3);
            if(deckMode.equals("upgrade"))pill(g,c,chosen.upgraded?"Already upgraded":"Upgrade · "+DungeonCatalog.description(card,true),18,491,244,38,chosen.upgraded?Ui.card2():INK,chosen.upgraded?Ui.text2():Color.WHITE,()->{int uid=selected;if(act(v->v.run.upgrade(uid))){pane="main";deckMode="";}});
            else if(deckMode.equals("remove"))pill(g,c,"Remove · "+r.removalPrice()+" emeralds",18,491,244,38,AppPaint.PINK,Color.WHITE,()->{int uid=selected;if(act(v->v.run.removeCard(uid))){pane="main";deckMode="";}});
            else pill(g,c,"Card details",18,491,244,38,Ui.card2(),Ui.text(),()->{detailId=chosen.id;detailUid=chosen.uid;detailUpgraded=chosen.upgraded;open("card");});
        }else AppPaint.center(g,"Select a card to read its effect.",140,450,12,Ui.text2());
    }
    private void relicPage(Graphics2D g,Ctx c,DungeonRun r){
        AppPaint.center(g,"Relics for this expedition",140,113,18,Ui.text());if(r==null)return;Shape clip=g.getClip();var transform=g.getTransform();g.clipRect(12,137,256,390);g.translate(0,-scroll.offset());int row=0;
        for(String id:r.relics){double y=142+row++*80;offer(g,c,id,true,16,y,248,71,null);}g.setTransform(transform);g.setClip(clip);scroll.setMax(row*80,390);
    }
    private void book(Graphics2D g,Ctx c,DungeonState s){
        String[] tabs={"Cards","Relics","Feats"};for(int i=0;i<3;i++){String tab=tabs[i];pill(g,c,tab,12+i*89,95,78,29,bookTab.equals(tab)?INK:Ui.card2(),bookTab.equals(tab)?Color.WHITE:Ui.text(),()->{bookTab=tab;scroll.reset();});}
        Shape clip=g.getClip();var transform=g.getTransform();g.clipRect(12,138,256,395);g.translate(0,-scroll.offset());int row=0;
        if(bookTab.equals("Cards"))for(var card:DungeonCatalog.CARDS.values()){double y=144+row++*64;AppPaint.card(g,16,y,248,57);Ui.text(g,card.name(),28,y+22,Ui.font(600,12),card.unlock()<=s.bestClear?Ui.text():Ui.text2());String status=card.unlock()>s.bestClear?"Clear "+card.unlock()+" floor bosses to unlock":s.cardsSeen.contains(card.id())?"Discovered · "+DungeonCatalog.rarity(card.rarity()):"Not discovered yet · "+DungeonCatalog.rarity(card.rarity());Ui.text(g,status,28,y+43,Ui.font(400,9),Ui.text2());c.button(16,y,248,57,()->{detailId=card.id();detailUid=-1;detailUpgraded=false;open("card");});}
        else if(bookTab.equals("Relics"))for(var relic:DungeonCatalog.RELICS.values()){double y=144+row++*80;offer(g,c,relic.id(),true,16,y,248,71,null);}
        else for(var feat:FEATS.entrySet()){double y=144+row++*75;boolean done=s.achievements.contains(feat.getKey());AppPaint.card(g,16,y,248,65);wrap(g,(done?"✓ ":"○ ")+feat.getValue(),28,y+25,225,11,done?MINT:Ui.text2(),3);}
        g.setTransform(transform);g.setClip(clip);scroll.setMax(row*(bookTab.equals("Cards")?64:bookTab.equals("Relics")?80:75)+6,395);
    }
    private void history(Graphics2D g,Ctx c,DungeonState s){
        AppPaint.center(g,"Your expeditions",140,111,21,Ui.text());AppPaint.center(g,s.wins+" wins · highest cleared floor "+s.bestClear+" / 3",140,134,10,Ui.text2());Shape clip=g.getClip();var transform=g.getTransform();g.clipRect(12,151,256,384);g.translate(0,-scroll.offset());int row=0;
        for(var record:s.history){double y=156+row++*91;AppPaint.card(g,16,y,248,81);AppPaint.text(g,DungeonCatalog.HEROES[record.hero].name()+" · "+(record.won?"Victory":"Bosses "+record.floors+" / 3"),28,y+23,13,record.won?MINT:Ui.text());AppPaint.text(g,"Score "+record.score+" · Ascension "+record.ascension,28,y+44,10,Ui.text2());Ui.text(g,Ui.ellipsize(g,record.dailyKey.isEmpty()?record.result:"Daily "+record.dailyKey,Ui.font(400,9),224),28,y+65,Ui.font(400,9),Ui.text2());}
        g.setTransform(transform);g.setClip(clip);scroll.setMax(row*91+5,384);if(row==0)empty(g,"Your first route is waiting","Finished expeditions will be recorded here.",265);
    }
    private void cardPage(Graphics2D g,Ctx c,DungeonRun r){
        var card=DungeonCatalog.CARDS.get(detailId);if(card==null)return;miniCard(g,card,detailUpgraded,106,103,68,83,true,false,card.cost());AppPaint.center(g,card.name()+(detailUpgraded?" +":""),140,226,22,Ui.text());AppPaint.center(g,DungeonCatalog.rarity(card.rarity())+" · "+card.cost()+" energy",140,251,11,rarity(card.rarity()));
        AppPaint.text(g,"EFFECT",20,295,10,Ui.text2());wrap(g,DungeonCatalog.description(card,detailUpgraded),20,321,240,13,Ui.text(),4);
        if(r!=null&&r.fight!=null&&r.phase.equals("combat")&&r.card(detailUid)!=null&&DungeonCatalog.attack(card))wrap(g,"Current attack: "+r.fight.attackPreview(r,r.card(detailUid),target)+" damage per hit before armor and block. Strength, Weak and Vulnerable are already included.",20,389,240,10,Ui.text2(),3);
        AppPaint.text(g,detailUpgraded?"FULLY UPGRADED":"AFTER A CAMP UPGRADE",20,450,10,Ui.text2());wrap(g,DungeonCatalog.description(card,true),20,475,240,11,INK,4);
    }
    private void enemyPage(Graphics2D g,Ctx c,DungeonRun r){
        if(r==null||r.fight==null||target>=r.fight.foes.size())return;var foe=r.fight.foes.get(target);var def=DungeonCatalog.ENEMIES.get(foe.id);DungeonArt.stage(g,12,97,256,139,r.floor,c.time);DungeonArt.foe(g,foe.id,140,225,95,c.time,foe.phase);AppPaint.center(g,def.name(),140,266,21,Ui.text());var next=r.fight.forecast(foe);
        String text=next.defeatedByEffects()?"Poison and Burn will defeat this enemy before it acts.":next.intent().name()+": "+next.hitDamage()+" damage × "+next.intent().hits()+", "+next.intent().block()+" block. "+(next.intent().effect().equals("none")?"":"Effect: "+next.intent().effect()+" "+next.intent().amount()+".");wrap(g,text,20,302,240,12,Ui.text(),5);
        wrap(g,"Armor "+foe.armor+" · Strength "+foe.strength+" · Weak "+foe.weak+" · Vulnerable "+foe.vulnerable+" · Poison "+foe.poison+" · Burn "+foe.burn+" · Thorns "+foe.thorns+" · Regeneration "+foe.regen,20,402,240,11,Ui.text2(),4);
        if(def.boss())wrap(g,"Boss phases begin at 2/3 and 1/3 HP. New phases strengthen attacks. The preview includes phases caused by pending Poison or Burn.",20,474,240,10,INK,4);
    }
    private void rules(Graphics2D g,Ctx c){
        AppPaint.center(g,"A small guide to a long road",140,112,18,Ui.text());String[] paragraphs={"Choose a lit room on the map. Each floor ends with a boss. Your route changes the resources and upgrades you find.","Every turn starts with 3 energy and 5 cards. Read the enemy's next move, select a target, then select a card and press Play.","Block absorbs attacks and normally disappears next turn. Weak reduces attack damage by 25%. Vulnerable increases damage received by 50%.","Poison bypasses armor and block, then loses 1 stack. Burn also bypasses defenses, but halves after each tick. Exhaust removes a card for this battle only.","Keep a focused deck. Shops can remove cards, and camps can improve one. Relics last for the run. Defeat keeps discoveries, achievements and unlocked content."};
        int y=151;for(String text:paragraphs){wrap(g,text,20,y,240,11,Ui.text2(),5);y+=78;}
    }
    private void menu(Graphics2D g,Ctx c,DungeonRun r){
        AppPaint.center(g,"Your expedition",140,119,24,Ui.text());AppPaint.center(g,"Progress saves after every choice.",140,150,11,Ui.text2());String[] labels={"Keep exploring","How to play","Collection","Run history"};String[] panes={"main","rules","book","history"};for(int i=0;i<labels.length;i++){String destination=panes[i];pill(g,c,labels[i],18,190+i*58,244,40,i==0?INK:Ui.card2(),i==0?Color.WHITE:Ui.text(),()->{pane=destination;scroll.reset();});}
        pill(g,c,confirmRetire?"Confirm retirement":"Retire this run",18,456,244,38,confirmRetire?AppPaint.PINK:Ui.card2(),confirmRetire?Color.WHITE:Ui.text2(),()->{if(!confirmRetire){confirmRetire=true;return;}act(s->{s.retire(System.currentTimeMillis());return true;});confirmRetire=false;pane="main";showStart=false;});wrap(g,"Retiring ends the expedition. Your collection, records and permanent unlocks stay.",20,518,240,10,Ui.text2(),2);
    }
    private void result(Graphics2D g,Ctx c,DungeonState s,DungeonRun r){
        boolean won=r.phase.equals("won");DungeonArt.stage(g,12,98,256,151,r.floor,c.time);DungeonArt.foe(g,won?"architect":DungeonCatalog.BOSSES[r.floor],140,238,108,c.time,won?2:0);AppPaint.center(g,won?"Homeward, hero":"The next run awaits",140,292,23,Ui.text());AppPaint.center(g,r.result,140,321,11,Ui.text2());
        AppPaint.card(g,16,348,248,119);AppPaint.text(g,"Score "+r.score(),29,377,19,Ui.text());AppPaint.text(g,"Bosses "+r.bossesCleared+" / 3 · "+r.rooms+" rooms · "+r.kills+" enemies",29,405,11,Ui.text2());var record=s.history.stream().filter(v->v.id.equals(r.id)).findFirst().orElse(null);AppPaint.text(g,record!=null&&record.emReward>0?"+"+record.emReward+" Pulse EM earned":won?"Permanent discoveries saved":"Your discoveries are safe",29,437,12,MINT);
        pill(g,c,"Plan another expedition",18,490,244,40,INK,Color.WHITE,()->{showStart=true;selected=-1;});pill(g,c,"View run history",18,546,244,33,Ui.card2(),Ui.text(),()->open("history"));
    }
}
