package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import fr.zeffut.mcphone.client.ui.*;
import ultrafps.pulse.phone.apps.autopets.*;

/** A readable, mouse-only arena shop with saved decisions and deterministic battle playback. */
public final class AutoPetsApp extends GameApp {
    private static final Color LEAF=new Color(0x659b78),GOLD=new Color(0xd6a34d),FROST=new Color(0x71accc);
    private String pane="main",detail="",message="Build a team, then watch its abilities work together.";
    private int selected=-1,offer=-1,food=-1,frame,speed=1,detailLevel=1;
    private boolean move,combine,confirm,playing=true,endConfirm;
    private PetBattle.Frame lastView;
    private long frameAt;
    public AutoPetsApp(){super("pulse_autopets","Block Auto Pets");}
    private AutoPetsState state(){return PhoneGameStore.get().autoPets;}
    @Override public void onOpen(){pane=state().duels.incoming==null?"main":"duels";reset();frame=0;frameAt=System.currentTimeMillis();playing=true;lastView=null;feedback.clear();}
    private void reset(){selected=offer=food=-1;move=combine=confirm=endConfirm=false;}
    @Override public boolean back(){if(!pane.equals("main")){pane="main";scroll.reset();return true;}if(offer>=0||food>=0||move||combine){reset();return true;}return super.back();}
    @Override public boolean animating(){var r=state().run;var match=state().duels.match;return feedback.active()||playing&&(pane.equals("main")&&r!=null&&r.phase.equals("battle")&&frame<r.battle.frames.size()-1||pane.equals("duelbattle")&&match!=null&&frame<match.result.frames.size()-1);}
    private boolean act(Function<AutoPetsState,Boolean> change){
        boolean okay=Boolean.TRUE.equals(PhoneGameStore.transaction(root->{if(!change.apply(root.autoPets))return false;root.autoPets.sync(System.currentTimeMillis());rewards(root);return true;}));
        if(!okay)message=PhoneGameStore.blocked?PhoneGameStore.status:"Choose an empty slot or matching pet. Check your gold.";
        return okay;
    }
    private static void rewards(PhoneGameState root){
        for(var record:root.autoPets.history){if(record.rewarded)continue;record.rewarded=true;if(!record.won)continue;String bucket="autopets:"+EMRewards.today();long earned=root.wallet.dailyEarned.getOrDefault(bucket,0L),amount=Math.max(0,Math.min(100,200-earned));
            if(amount>0&&root.wallet.reward("autopets:"+record.id,amount,"Block Auto Pets arena")){root.wallet.dailyEarned.put(bucket,earned+amount);record.emReward=(int)amount;}
        }
    }
    private void open(String which){pane=which;scroll.reset();}
    private static void wrap(Graphics2D g,String value,double x,double y,int width,int size,int lines,Color color){var parts=Ui.wrap(g,value,Ui.font(400,size),width);for(int i=0;i<Math.min(lines,parts.size());i++)Ui.text(g,Ui.ellipsize(g,parts.get(i),Ui.font(400,size),width),x,y+i*(size+4),Ui.font(400,size),color);}
    private void button(Graphics2D g,Ctx c,String label,double x,double y,double w,double h,Color color,Runnable action){pill(g,c,label,x,y,w,h,color,Color.WHITE,action);}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Block Auto Pets",null,null);Ui.text(g,"•••",253,62,Ui.font(700,15),Ui.ACCENT,Ui.Align.CENTER);c.button(230,41,45,31,()->open("menu"));
        switch(pane){case "book"->book(g,c);case "history"->history(g,c);case "rules"->rules(g,c);case "detail"->detail(g,c);case "menu"->menu(g,c);case "duels"->duels(g,c);case "duelbattle"->duelBattle(g,c);case "feats"->feats(g,c);default->{var r=state().run;if(r==null)welcome(g,c);else if(r.finished())result(g,c);else if(r.phase.equals("battle"))battle(g,c);else shop(g,c);}}
        feedback.impacts(g);
    }
    private void welcome(Graphics2D g,Ctx c){
        var s=state();PetArt.stage(g,12,100,256,166,s.theme,c.time);PetArt.pet(g,"wax_bee",65,232,62,c.time,false);PetArt.pet(g,"prism_golem",142,240,82,c.time,false);PetArt.pet(g,"frost_fox",218,234,66,c.time,true);
        AppPaint.center(g,"SMALL PETS. BIG COMBOS.",140,292,16,Ui.text());wrap(g,"Buy creatures, combine copies, feed your team and arrange its abilities. The battle plays itself. Ten trophies wins the arena.",24,318,232,12,5,Ui.text2());
        button(g,c,"New arena",20,407,240,42,LEAF,()->{if(act(v->v.start(null,new java.security.SecureRandom().nextLong())))reset();});
        pill(g,c,"Daily team · "+EMRewards.today(),20,461,240,35,Ui.card2(),Ui.text(),()->{if(act(v->v.start(EMRewards.today(),0)))reset();});
        AppPaint.center(g,s.runs+" teams · "+s.wins+" arena clears · best "+s.bestTrophies+" trophies",140,527,10,Ui.text2());pill(g,c,"How to play",20,549,240,32,Ui.card2(),Ui.text(),()->open("rules"));
    }
    private void teamSlot(int slot){
        if(offer>=0){int chosen=offer;if(act(v->v.run.buy(chosen,slot))){message="Pet bought. Copies combine and keep the stronger stats.";reset();}return;}
        if(food>=0){int chosen=food;if(act(v->v.run.feed(chosen,slot))){message="Food applied. Equipment replaces the previous food.";reset();}return;}
        if(move&&selected>=0){int source=selected;if(act(v->v.run.swap(source,slot))){reset();message="Team positions swapped.";}return;}
        if(combine&&selected>=0){int source=selected;if(act(v->v.run.combine(source,slot))){reset();message="Copies combined. Levels strengthen abilities.";}return;}
        selected=selected==slot?-1:slot;
    }
    private void shop(Graphics2D g,Ctx c){
        var r=state().run;Ui.text(g,"ROUND "+r.round+"  ·  TIER "+r.tier(),17,99,Ui.font(700,11),Ui.text2());Ui.text(g,r.gold+" gold",263,100,Ui.font(700,17),GOLD,Ui.Align.RIGHT);
        AppPaint.text(g,"♥ "+r.lives+" / 10",17,124,12,AppPaint.PINK);Ui.text(g,"★ "+r.trophies+" / 10",263,124,Ui.font(700,12),GOLD,Ui.Align.RIGHT);
        String prompt=offer>=0?"BUY · tap an empty slot or matching pet · 3g":food>=0?"FEED · tap a team pet · 3g":move?"MOVE · tap its new position":combine?"MERGE · tap a matching team pet":"FRONT  →  BACK · front pets fight first";
        AppPaint.center(g,prompt,140,151,8,Ui.text2());
        for(int i=0;i<5;i++){int slot=i;double x=12+i*52;Pet p=r.team[i];Ui.fill(g,selected==i?Ui.alpha(LEAF,.25):Ui.card(),x,164,48,92,10);
            if(p!=null){PetArt.pet(g,p.id,x+23,211,39,GameFeedback.reducedMotion?0:c.time,false);AppPaint.center(g,p.attack+" / "+p.health,x+24,231,11,Ui.text());AppPaint.center(g,"Lv"+p.level()+" · "+(p.level()==3?"MAX":(p.xp-(p.level()==2?3:1))+"/"+(p.level()==2?3:2)+" XP"),x+24,246,8,Ui.text2());c.button(x,164,48,92,()->teamSlot(slot));}
            else{AppPaint.center(g,"+",x+24,204,23,Ui.text2());AppPaint.center(g,"Slot "+(i+1),x+24,236,8,Ui.text2());c.button(x,164,48,92,()->teamSlot(slot));}
        }
        Pet chosen=selected>=0?r.team[selected]:null;
        if(chosen!=null){int source=selected;button(g,c,"Sell +"+chosen.level()*(chosen.id.equals("copper_wren")?2:1)+"g",12,265,76,28,new Color(0xa98467),()->{if(act(v->v.run.sell(source)))reset();});button(g,c,move?"Pick slot":"Move",94,265,76,28,LEAF,()->{move=!move;combine=false;});button(g,c,combine?"Pick copy":"Combine",176,265,92,28,LEAF,()->{combine=!combine;move=false;});}
        else{AppPaint.center(g,offer>=0||food>=0?"Selection armed · tap here to cancel":"Buy a pet below, then tap its team position",140,283,9,Ui.text2());c.button(12,263,256,31,()->reset());}
        AppPaint.text(g,"CREATURES · 3 GOLD",14,313,9,Ui.text2());
        for(int i=0;i<6;i++){int which=i;double x=12+i%3*88,y=322+i/3*65;var o=r.offers[i];Ui.fill(g,offer==i?Ui.alpha(LEAF,.23):Ui.card(),x,y,80,59,10);
            if(o!=null){PetArt.pet(g,o.id,x+19,y+38,28,c.time,false);var d=PetCatalog.species(o.id);Ui.text(g,d.attack()+" / "+d.health(),x+44,y+23,Ui.font(700,10),Ui.text());Ui.text(g,"T"+d.tier(),x+44,y+38,Ui.font(400,8),Ui.text2());Ui.text(g,Ui.ellipsize(g,d.name(),Ui.font(600,8),71),x+5,y+52,Ui.font(600,8),Ui.text());c.button(x,y,80,59,()->{offer=which;food=selected=-1;move=combine=false;message=d.name()+": "+PetCatalog.effect(d.id(),1);});
                freeze(g,c,x+61,y+2,o.frozen,()->act(v->v.run.freeze(false,which)));c.longPress(x,y,80,59,()->{detail=o.id;open("detail");});}
            else AppPaint.center(g,i==5?"Level-up find":i>=r.regularSlots()?"Round "+(i==3?(r.rulesVersion==0?4:5):(r.rulesVersion==0?8:9)):"Bought",x+40,y+34,8,Ui.text2());
        }
        for(int i=0;i<2;i++){int which=i;double x=12+i*132,y=461;var o=r.foods[i];Ui.fill(g,food==i?Ui.alpha(GOLD,.20):Ui.card(),x,y,124,45,10);if(o!=null){String name=PetCatalog.FOODS.get(o.id).name();Ui.text(g,Ui.ellipsize(g,name,Ui.font(600,10),100),x+8,y+17,Ui.font(600,10),Ui.text());Ui.text(g,"Food · 3 gold",x+8,y+34,Ui.font(400,9),Ui.text2());c.button(x,y,124,45,()->{food=which;offer=selected=-1;move=combine=false;message=PetCatalog.FOODS.get(o.id).rule();});freeze(g,c,x+105,y+22,o.frozen,()->act(v->v.run.freeze(true,which)));}else AppPaint.center(g,"Food bought",x+62,y+27,9,Ui.text2());}
        pill(g,c,"Roll · 1g",12,521,92,36,Ui.card2(),Ui.text(),()->{if(act(v->v.run.reroll(true)))reset();});button(g,c,endConfirm?"Confirm battle →":"Battle →",114,521,154,36,LEAF,()->{if(r.gold>0&&!endConfirm){endConfirm=true;message=r.rulesVersion==0?"Gold bonus from this legacy run is kept. Tap again to battle.":r.gold+" unspent gold resets next shop. Tap Battle again to finish.";return;}if(act(v->v.run.fight())){reset();lastView=null;frame=0;frameAt=System.currentTimeMillis();playing=true;}});
        String hint=chosen!=null?PetCatalog.species(chosen.id).name()+" · "+PetCatalog.effect(chosen.id,chosen.level()):message;wrap(g,hint,15,574,249,9,2,Ui.text2());
        if(chosen!=null){c.button(12,563,256,30,()->{detail=chosen.id;detailLevel=chosen.level();open("detail");});}else if(offer>=0){int current=offer;c.button(12,563,256,30,()->{var value=state().run.offers[current];if(value!=null){detail=value.id;open("detail");}});}else if(food>=0){int current=food;c.button(12,563,256,30,()->{var value=state().run.foods[current];if(value!=null){detail="food:"+value.id;open("detail");}});}
    }
    private void freeze(Graphics2D g,Ctx c,double x,double y,boolean frozen,Runnable action){Ui.fill(g,frozen?FROST:Ui.card2(),x,y,17,18,4);AppPaint.center(g,frozen?"❄":"F",x+8.5,y+13,9,frozen?Color.WHITE:Ui.text2());c.button(x,y,17,18,action);}
    private void battle(Graphics2D g,Ctx c){
        var r=state().run;int last=r.battle.frames.size()-1;long now=System.currentTimeMillis();if(playing&&now-frameAt>=520/speed&&frame<last){frame=Math.min(last,frame+(int)((now-frameAt)/(520/speed)));frameAt=now;}frame=Math.clamp(frame,0,last);var view=r.battle.frames.get(frame);react(view);
        AppPaint.center(g,"ROUND "+r.round+" · BATTLE",140,102,12,Ui.text2());PetArt.stage(g,10,122,260,291,state().theme,c.time);
        AppPaint.center(g,"RIVAL TEAM · front to back →",140,145,9,new Color(0x435b61));drawLine(g,view.right,view,193,c.time,true);drawLine(g,view.left,view,365,c.time,false);AppPaint.center(g,"YOUR TEAM · front to back →",140,401,9,new Color(0x435b61));
        Ui.fill(g,Ui.card(),17,228,246,63,12);wrap(g,view.text,29,248,225,12,3,Ui.text());
        AppPaint.center(g,(frame+1)+" / "+(last+1)+" events · "+r.battle.strikes+" strikes",140,442,10,Ui.text2());
        pill(g,c,"◀",12,464,37,31,Ui.card2(),Ui.text(),()->{playing=false;frame=Math.max(0,frame-1);});pill(g,c,playing?"Pause":"Play",56,464,69,31,Ui.card2(),Ui.text(),()->{playing=!playing;frameAt=System.currentTimeMillis();});pill(g,c,speed+"×",132,464,53,31,Ui.card2(),Ui.text(),()->speed=speed==4?1:speed*2);pill(g,c,"Skip",192,464,76,31,Ui.card2(),Ui.text(),()->{frame=last;playing=false;});
        String outcome=r.battle.outcome.equals("win")?"Victory · "+r.trophies+" / 10 trophies":r.battle.outcome.equals("loss")?"Defeat · "+r.lives+" hearts left":"Draw · hearts kept";
        AppPaint.center(g,frame==last?outcome:"Abilities resolve automatically in order",140,526,13,frame==last?LEAF:Ui.text2());
        if(frame==last)button(g,c,r.trophies>=10||r.lives==0||r.round==30?"Arena result":"Next shop",20,546,240,37,LEAF,()->{if(act(v->v.run.continueRun()))reset();});
    }
    private void react(PetBattle.Frame view){if(lastView!=null&&lastView!=view){var before=new HashMap<Integer,Integer>();for(var p:lastView.left)before.put(p.uid,p.health);for(var p:lastView.right)before.put(p.uid,p.health);for(int side=0;side<2;side++){var row=side==0?view.left:view.right;for(int i=0;i<row.size();i++){var p=row.get(i);int damage=before.getOrDefault(p.uid,p.health)-p.health;if(damage>0)feedback.impact("pet"+p.uid,"−"+damage,31+i*54,side==0?345:173,GOLD);}}}lastView=view;}
    private void drawLine(Graphics2D g,List<PetBattle.View> line,PetBattle.Frame event,double y,double time,boolean flip){for(int i=0;i<line.size();i++){var p=line.get(i);double x=31+i*54;boolean active=p.uid==event.actor;Ui.circle(g,active?Ui.alpha(GOLD,.4):new Color(255,255,255,34),x,y-15,23);PetArt.pet(g,p.id,x+feedback.recoil("pet"+p.uid),y+3,38,GameFeedback.reducedMotion?0:time,flip);AppPaint.center(g,p.attack+" / "+p.health,x,y+21,10,new Color(0x354850));if(p.armor>0)AppPaint.center(g,"Armor "+p.armor,x,y+32,7,new Color(0x435b61));}}
    private void result(Graphics2D g,Ctx c){var s=state();var r=s.run;PetArt.stage(g,12,104,256,139,s.theme,c.time);for(int i=0;i<5;i++)if(r.team[i]!=null)PetArt.pet(g,r.team[i].id,35+i*52,225,44,c.time,false);AppPaint.center(g,r.phase.equals("won")?"ARENA CLEARED":"A NEW TEAM AWAITS",140,280,18,Ui.text());AppPaint.center(g,r.trophies+" trophies · round "+r.round+" · "+r.lives+" hearts",140,310,13,Ui.text2());wrap(g,r.result,24,339,230,12,3,Ui.text2());var record=s.history.stream().filter(v->v.id.equals(r.id)).findFirst().orElse(null);if(record!=null&&record.emReward>0)AppPaint.center(g,"+"+record.emReward+" Pulse EM",140,394,15,LEAF);button(g,c,"New arena",20,432,240,40,LEAF,()->{if(act(v->v.start(null,new java.security.SecureRandom().nextLong())))reset();});pill(g,c,"Daily seeded arena",20,484,240,35,Ui.card2(),Ui.text(),()->{if(act(v->v.start(EMRewards.today(),0)))reset();});pill(g,c,"Collection & records",20,536,240,35,Ui.card2(),Ui.text(),()->open("book"));}
    private void duels(Graphics2D g,Ctx c){
        var s=state().duels;AppPaint.center(g,"CONTACT DUELS · CASUAL",140,103,13,Ui.text());
        Shape clip=g.getClip();g.clip(new Rectangle2D.Double(0,117,280,417));double y=137-scroll.offset();
        wrap(g,"Use your current arena team. Lineups freeze on challenge and acceptance. No entry cost, EM reward or rating.",20,y,240,11,4,Ui.text2());y+=75;
        if(s.incoming!=null){var i=s.incoming;Ui.text(g,"A contact challenges your team",20,y,Ui.font(700,13),LEAF);y+=24;for(int n=0;n<i.team.size();n++){var p=i.team.get(n);PetArt.pet(g,p.id,34+n*53,y+40,39,c.time,false);AppPaint.center(g,p.attack+" / "+p.health,34+n*53,y+59,9,Ui.text());}y+=78;
            button(g,c,"Accept",18,y,116,32,LEAF,()->AutoPetsFriends.respond(true));pill(g,c,"Decline",145,y,116,32,Ui.card2(),Ui.text(),()->AutoPetsFriends.respond(false));y+=53;
        }
        if(s.outgoing!=null){AppPaint.text(g,"Invitation sent",20,y,13,LEAF);y+=20;wrap(g,"Waiting for your contact to accept your frozen team.",20,y,240,11,3,Ui.text2());y+=52;}
        if(s.outgoing!=null||s.incoming!=null||s.match!=null&&s.match.awaitingAck){pill(g,c,"Cancel pending invitation",18,y,244,31,Ui.card2(),Ui.text(),AutoPetsFriends::cancel);y+=48;}
        if(s.match!=null){var match=s.match;AppPaint.text(g,match.awaitingAck?"Awaiting acknowledgment":match.failed?"Unconfirmed duel":"Confirmed duel · "+match.outcome(s.self),20,y,13,match.failed?AppPaint.PINK:LEAF);y+=24;wrap(g,match.failed?"The contact did not confirm this result. You can still review the local replay.":"Both sides compute this battle from the same frozen teams and seed.",20,y,240,10,3,Ui.text2());y+=52;button(g,c,"Review last duel",18,y,244,34,LEAF,()->{frame=0;frameAt=System.currentTimeMillis();playing=true;open("duelbattle");});y+=56;}
        if(s.match!=null){pill(g,c,"Clear local duel",18,y,244,29,Ui.card2(),Ui.text2(),AutoPetsFriends::clearLocal);y+=47;}
        AppPaint.text(g,"Online mutual contacts",20,y,12,Ui.text());y+=26;
        if(!PhonePeers.available()){wrap(g,"Connect the phone to see your contacts. Phone calls and duels use the phone friend service.",20,y,240,11,4,Ui.text2());y+=75;}
        else{
            int count=0;for(var person:fr.zeffut.mcphone.client.net.Online.get().friends)if(person.online()){
                count++;double row=y;Ui.fill(g,Ui.card(),16,row,248,42,10);Ui.text(g,Ui.ellipsize(g,person.name(),Ui.font(600,12),171),27,row+26,Ui.font(600,12),Ui.text());Ui.text(g,"Duel →",250,row+26,Ui.font(600,11),LEAF,Ui.Align.RIGHT);c.button(16,row,248,42,()->AutoPetsFriends.challenge(person.number()));y+=51;
            }
            if(count==0){wrap(g,"No mutual contacts are online. Add a friend in Contacts, then return here.",20,y,240,11,4,Ui.text2());y+=75;}
        }
        if(!AutoPetsFriends.status.isEmpty()){wrap(g,AutoPetsFriends.status,20,y,240,10,4,Ui.text2());y+=75;}
        scroll.setMax(y+scroll.offset()-118,415);g.setClip(clip);returnButton(g,c);
    }
    private void duelBattle(Graphics2D g,Ctx c){
        var saved=state().duels;var match=saved.match;if(match==null){pane="duels";return;}int last=match.result.frames.size()-1;long now=System.currentTimeMillis();if(playing&&now-frameAt>=520/speed&&frame<last){frame=Math.min(last,frame+(int)((now-frameAt)/(520/speed)));frameAt=now;}frame=Math.clamp(frame,0,last);var view=match.result.frames.get(frame);boolean host=match.host(saved.self);
        AppPaint.center(g,"CASUAL TEAM DUEL",140,104,14,Ui.text());PetArt.stage(g,10,123,260,291,state().theme,c.time);drawLine(g,host?view.right:view.left,view,193,c.time,true);drawLine(g,host?view.left:view.right,view,365,c.time,false);Ui.fill(g,Ui.card(),17,228,246,63,12);wrap(g,view.text,29,248,225,12,3,Ui.text());AppPaint.center(g,"CONTACT",140,145,10,new Color(0x435b61));AppPaint.center(g,"YOUR FROZEN TEAM",140,401,10,new Color(0x435b61));
        AppPaint.center(g,(frame+1)+" / "+(last+1)+" events",140,442,10,Ui.text2());pill(g,c,"◀",12,464,37,31,Ui.card2(),Ui.text(),()->{playing=false;frame=Math.max(0,frame-1);});pill(g,c,playing?"Pause":"Play",56,464,69,31,Ui.card2(),Ui.text(),()->{playing=!playing;frameAt=System.currentTimeMillis();});pill(g,c,speed+"×",132,464,53,31,Ui.card2(),Ui.text(),()->speed=speed==4?1:speed*2);pill(g,c,"Skip",192,464,76,31,Ui.card2(),Ui.text(),()->{frame=last;playing=false;});
        AppPaint.center(g,match.failed?"Unconfirmed · review only":match.awaitingAck?"Waiting for contact acknowledgment":frame==last?match.outcome(saved.self).toUpperCase(Locale.ROOT):"Both lineups are frozen",140,529,12,match.failed?AppPaint.PINK:LEAF);pill(g,c,"Back to contact duels",20,550,240,33,Ui.card2(),Ui.text(),()->open("duels"));
    }
    private void feats(Graphics2D g,Ctx c){
        String[] ids={"first_win","arena_clear","max_level","summoner","comeback","all_five","collector","daily_clear","perfect"},names={"First trophy","Arena champion","Level master","Wax army","Comeback","Full team","Creature keeper","Daily champion","Perfect run"},rules={"Win one battle","Collect ten trophies","Create a level 3 pet","Summon five creatures in a battle","Win a battle at three hearts or fewer","Own five pets at once","Discover twenty species","Clear a daily arena","Clear an arena without losing hearts"};
        AppPaint.center(g,state().achievements.size()+" / 9 achievements",140,104,14,Ui.text());scroll.setMax(9*66,410);Shape clip=g.getClip();g.clip(new Rectangle2D.Double(0,117,280,416));for(int i=0;i<ids.length;i++){double y=129+i*66-scroll.offset();if(y<60||y>535)continue;boolean done=state().achievements.contains(ids[i]);Ui.fill(g,done?Ui.alpha(LEAF,.15):Ui.card(),14,y,252,58,10);Ui.text(g,(done?"✓ ":"○ ")+names[i],25,y+23,Ui.font(600,13),done?LEAF:Ui.text());wrap(g,rules[i],26,y+42,230,9,2,Ui.text2());}g.setClip(clip);returnButton(g,c);
    }
    private void returnButton(Graphics2D g,Ctx c){pill(g,c,"Back to team",20,548,240,34,Ui.card2(),Ui.text(),()->{pane="main";scroll.reset();});}
    private void menu(Graphics2D g,Ctx c){var s=state();AppPaint.center(g,"YOUR ARENA",140,104,17,Ui.text());String[] labels={"Contact duel · casual","Creature collection","Records & achievements","How to play"},panes={"duels","book","history","rules"};for(int i=0;i<labels.length;i++){String destination=panes[i];pill(g,c,labels[i],20,121+i*41,240,33,Ui.card2(),Ui.text(),()->open(destination));}AppPaint.text(g,"Arena backgrounds",20,307,12,Ui.text());for(int i=0;i<4;i++){int which=i;boolean unlocked=s.themeUnlocked(i);String requirement=i==1?"3 teams":i==2?"1 clear":"3 clears";pill(g,c,AutoPetsState.THEMES[i]+(unlocked?(s.theme==i?" ✓":""):" · "+requirement),20,322+i*38,240,30,unlocked&&s.theme==i?LEAF:Ui.card2(),unlocked&&s.theme==i?Color.WHITE:Ui.text2(),()->{if(state().themeUnlocked(which))act(v->{v.theme=which;return true;});});}
        if(s.run!=null&&!s.run.finished())pill(g,c,confirm?"Confirm retire team":"Retire this team",20,495,240,31,new Color(0xf2dede),new Color(0xa25858),()->{if(!confirm){confirm=true;return;}if(act(v->{v.run.retire();return true;})){confirm=false;pane="main";}});returnButton(g,c);}
    private void detail(Graphics2D g,Ctx c){
        if(detail.startsWith("food:")){var d=PetCatalog.FOODS.get(detail.substring(5));if(d==null){pane="main";return;}AppPaint.center(g,d.name(),140,155,22,Ui.text());AppPaint.center(g,"Tier "+d.tier()+" · 3 gold",140,190,12,GOLD);wrap(g,d.rule(),24,245,232,15,12,Ui.text());returnButton(g,c);return;}
        if(!PetCatalog.PETS.containsKey(detail)){pane="main";return;}var d=PetCatalog.species(detail);PetArt.stage(g,12,100,256,130,state().theme,c.time);PetArt.pet(g,detail,140,216,100,c.time,false);AppPaint.center(g,d.name(),140,267,22,Ui.text());AppPaint.center(g,"Tier "+d.tier()+" · base "+d.attack()+" attack / "+d.health()+" health",140,291,11,Ui.text2());AppPaint.center(g,d.trigger(),140,320,13,LEAF);
        for(int l=1;l<=3;l++){int level=l;pill(g,c,"Level "+l,18+(l-1)*85,335,76,30,detailLevel==l?LEAF:Ui.card2(),detailLevel==l?Color.WHITE:Ui.text(),()->detailLevel=level);}
        wrap(g,PetCatalog.effect(detail,detailLevel),22,393,236,13,8,Ui.text());returnButton(g,c);
    }
    private void book(Graphics2D g,Ctx c){AppPaint.center(g,state().seen.size()+" / 30 creatures discovered",140,103,14,Ui.text());double top=126;scroll.setMax(30*62,410);Shape clip=g.getClip();g.clip(new Rectangle2D.Double(0,117,280,416));for(var d:PetCatalog.PETS.values()){double y=top-scroll.offset();top+=62;if(y<65||y>535)continue;Ui.fill(g,Ui.card(),14,y,252,55,10);PetArt.pet(g,d.id(),40,y+45,38,c.time,false);Ui.text(g,d.name(),71,y+20,Ui.font(600,12),Ui.text());Ui.text(g,"Tier "+d.tier()+" · "+d.trigger(),71,y+38,Ui.font(400,9),state().seen.contains(d.id())?LEAF:Ui.text2());c.button(14,y,252,55,()->{detail=d.id();open("detail");});}g.setClip(clip);returnButton(g,c);}
    private void history(Graphics2D g,Ctx c){var s=state();AppPaint.center(g,"Best score "+s.bestScore+" · "+s.wins+" clears",140,104,13,Ui.text());scroll.setMax(Math.max(1,s.history.size())*65,375);Shape clip=g.getClip();g.clip(new Rectangle2D.Double(0,118,280,378));if(s.history.isEmpty())wrap(g,"Your completed arenas appear here. Discoveries and achievements remain when a team loses.",24,175,230,13,4,Ui.text2());for(int i=0;i<s.history.size();i++){var r=s.history.get(i);double y=129+i*65-scroll.offset();if(y<60||y>535)continue;Ui.fill(g,Ui.card(),14,y,252,57,10);Ui.text(g,(r.won?"Arena cleared":"Team retired")+" · "+r.trophies+" trophies",26,y+22,Ui.font(600,12),r.won?LEAF:Ui.text());Ui.text(g,"Round "+r.round+" · score "+r.score+(r.dailyKey.isEmpty()?"":" · Daily"),26,y+43,Ui.font(400,10),Ui.text2());}g.setClip(clip);pill(g,c,"Achievements →",20,507,240,28,Ui.card2(),Ui.text(),()->open("feats"));returnButton(g,c);}
    private void rules(Graphics2D g,Ctx c){String[] lines={"Build a team of up to five. The leftmost pet fights first. Abilities can support a friend behind it, summon replacements or grow after allies faint.","Each new shop gives 10 gold. Buy a pet or food for 3, reroll for 1, or freeze an offer free. Frozen items survive rerolls and rounds. Unspent gold resets: spend it before Battle. Old saved runs keep their original interest bonus.","Buying onto the same species combines copies. Swap positions with Move, or combine two owned copies. A new pet starts at 0/2 XP; two extra copies reach level 2, then three more reach level 3. Combining keeps the higher stats and adds +1/+1 in new runs. Permanent stats cap at 99.","Level-ups reveal an offer one tier higher. Tiers unlock on rounds 3, 5, 7, 9 and 11. Normal shop slots expand on rounds 5 and 9; level-up finds introduce the next tier early. Selling gives gold equal to level, plus Copper Wren's ability.","Food buffs are permanent. Equipment occupies one slot; new equipment replaces the old. Select a creature's ability text or hold a shop portrait for exact level effects.","Battles use copies. Battle-only buffs and damage disappear afterwards; End shop boosts stay. Start abilities resolve by highest attack, with seeded ties. Front pets strike simultaneously after Before attack effects. Armor always allows at least 1 damage.","Ten trophies wins. Losing costs 1 heart in rounds 1–3, 2 in rounds 4–7 and 3 afterwards. Draws keep hearts. Runs end at round 30. A safety draw occurs at 300 strikes or the reaction budget; there are at most 64 summons and 240 replay frames.","Daily arenas share a UTC date seed and have personal bests. All purchases, battle results and random state save. Records are local; no online opponents or global rankings are simulated.","An arena clear earns up to 100 local Pulse EM, capped at 200 per UTC day. No betting or entry fee. Backgrounds unlock through playing and clearing arenas."};scroll.setMax(1550,414);Shape clip=g.getClip();g.clip(new Rectangle2D.Double(0,118,280,417));double y=141-scroll.offset();for(int i=0;i<lines.length;i++){Ui.text(g,"0"+(i+1),18,y,Ui.font(700,10),LEAF);var parts=Ui.wrap(g,lines[i],Ui.font(400,11),216);for(String line:parts){Ui.text(g,line,46,y,Ui.font(400,11),Ui.text2());y+=15;}y+=20;}g.setClip(clip);returnButton(g,c);}
}


