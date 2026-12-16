package ultrafps.pulse.phone.apps;

import java.awt.*;
import java.awt.geom.*;
import java.time.*;
import java.util.*;
import java.util.List;
import java.util.function.Function;
import fr.zeffut.mcphone.client.ui.*;
import ultrafps.pulse.phone.apps.blockymon.*;

/** Compact mouse-driven monster adventure, using the same full-resolution native phone canvas. */
public final class BlockymonApp extends GameApp {
    private String pane="map",selected="",bookSpecies="",breedFirst="",breedSecond="",returnPane="team";
    private int moveSlot;
    private long changed;
    private String detailMove="";
    private static final Color TEAL=new Color(0x4da894),GOLD=new Color(0xd6a759);
    public BlockymonApp(){super("pulse_blockymon","Blockymon");}
    private BlockymonState state(){return PhoneGameStore.get().blockymon;}
    private boolean act(Function<BlockymonState,Boolean> mutation){boolean ok=Boolean.TRUE.equals(PhoneGameStore.transaction(root->mutation.apply(root.blockymon)));if(ok)changed=System.currentTimeMillis();return ok;}
    private void page(String next){pane=next;scroll.reset();}
    @Override public void onOpen(){pane=state().contacts.incoming!=null||state().contacts.duel!=null?"friends":"map";scroll.reset();}
    @Override public boolean animating(){return System.currentTimeMillis()-changed<600;}
    @Override public boolean back(){if(!pane.equals("map")){page(returnPane.equals(pane)?"map":returnPane);returnPane="map";return true;}return super.back();}
    private static void text(Graphics2D g,String s,double x,double y,int size,Color color){Ui.text(g,s,x,y,Ui.font(600,size),color);}
    private static void center(Graphics2D g,String s,double x,double y,int size,Color color){Ui.text(g,s,x,y,Ui.font(600,size),color,Ui.Align.CENTER);}
    private static void wrap(Graphics2D g,String s,double x,double y,double width,int size,Color color,int max){var lines=Ui.wrap(g,s,Ui.font(400,size),width);for(int i=0;i<Math.min(max,lines.size());i++)Ui.text(g,lines.get(i),x,y+i*(size+4),Ui.font(400,size),color);}
    private void button(Graphics2D g,Ctx c,String label,double x,double y,double w,double h,boolean enabled,Runnable run){pill(g,c,label,x,y,w,h,enabled?TEAL:Ui.card2(),enabled?Color.WHITE:Ui.text2(),enabled?run:()->{});}
    private record View(Shape clip,AffineTransform transform){}
    private View beginList(Graphics2D g,int top,int height){View v=new View(g.getClip(),g.getTransform());g.clipRect(10,top,260,height);g.translate(0,-scroll.offset());return v;}
    private void endList(Graphics2D g,View v,int content,int height){g.setTransform(v.transform);g.setClip(v.clip);scroll.setMax(content,height);}
    @Override public void render(Graphics2D g,Ctx c){
        AppPaint.bg(g);header(g,c,"Blockymon",null,null);var s=state();
        if(!s.started()){starters(g,c,s);return;}
        if(s.battle!=null&&pane.equals("map")){battle(g,c,s);return;}
        String[] labels={"Map","Team","Book","Camp"},panes={"map","team","book","camp"};for(int i=0;i<4;i++){String tab=panes[i];pill(g,c,labels[i],12+i*67,83,57,27,pane.equals(tab)?TEAL:Ui.card2(),pane.equals(tab)?Color.WHITE:Ui.text(),()->page(tab));}
        switch(pane){case "map"->map(g,c,s);case "team"->team(g,c,s);case "creature"->creature(g,c,s);case "moves"->learn(g,c,s);case "book"->book(g,c,s);case "species"->species(g,c,s);case "camp"->camp(g,c,s);case "held"->held(g,c,s);case "breed"->breed(g,c,s);case "records"->records(g,c,s);case "help"->help(g,c);case "move"->moveDetails(g,c);case "battleMoves"->battleMoves(g,c,s);case "friends"->BlockymonContactsPanel.render(g,c,scroll);default->page("map");}
        if(!pane.equals("help")){text(g,"Help",18,581,10,Ui.ACCENT);c.button(9,565,54,25,()->{returnPane=pane;page("help");});text(g,s.coins+" coins",207,581,10,GOLD);text(g,"Friends",98,581,10,Ui.ACCENT);c.button(86,565,77,25,()->{returnPane=pane;page("friends");});}
    }
    private void starters(Graphics2D g,Ctx c,BlockymonState s){
        center(g,"A small companion.",140,111,23,Ui.text());center(g,"A whole world together.",140,137,17,Ui.text2());
        for(int i=0;i<3;i++){int family=i;String id="f"+i+"s0";var d=BlockymonCatalog.species(id);double y=157+i*116;Ui.fill(g,Ui.card(),13,y,254,106,17);BlockymonArt.creature(g,id,false,65,y+83,74,c.time,true);text(g,d.name(),116,y+29,17,Ui.text());text(g,BlockymonCatalog.TYPES[d.type()],116,y+50,11,new Color(BlockymonCatalog.COLORS[d.type()]));button(g,c,"Choose",115,y+64,129,29,true,()->act(v->v.chooseStarter(family,new java.security.SecureRandom().nextLong())));}
        wrap(g,"Build a team of six. Battle, befriend, evolve, and choose your own pace. Your progress saves after every choice.",22,528,236,11,Ui.text2(),3);
    }
    private void map(Graphics2D g,Ctx c,BlockymonState s){
        center(g,BlockymonCatalog.REGIONS[s.region],140,135,18,Ui.text());center(g,s.trails[s.region]+" trail wins · "+s.ownedSpecies.size()+" / 60 species",140,154,10,Ui.text2());
        BlockymonArt.landscape(g,13,171,254,250,s.region,c.time);int[] xs={49,138,227,227,138,49,49,138},ys={210,210,210,279,279,279,350,350};
        g.setStroke(new BasicStroke(3,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));for(int i=0;i<7;i++){g.setColor(i<s.unlockedRegion?new Color(0xf5e8b2):new Color(0x65718188,true));g.draw(new Line2D.Double(xs[i],ys[i],xs[i+1],ys[i+1]));}
        for(int i=0;i<8;i++){int target=i;boolean open=i<=s.unlockedRegion;Ui.circle(g,i==s.region?TEAL:open?new Color(0xe9dbab):new Color(0x798994),xs[i],ys[i],18);center(g,Integer.toString(i+1),xs[i],ys[i]+5,15,i==s.region?Color.WHITE:new Color(0x3d4c52));center(g,BlockymonCatalog.REGIONS[i].split(" ")[0],xs[i],ys[i]+32,8,new Color(0x334b59));if(open)c.button(xs[i]-24,ys[i]-21,48,52,()->act(v->v.travel(target)));}
        button(g,c,"Explore · wild encounter",16,432,248,36,true,()->act(BlockymonState::explore));button(g,c,"Challenge a trainer",16,478,119,31,true,()->act(BlockymonState::trainer));button(g,c,"Champion",145,478,119,31,s.trails[s.region]>=6,()->act(BlockymonState::champion));
        wrap(g,s.trails[s.region]<6?"Win six encounters here to meet the champion. Heal for free at camp between battles.":"Defeat "+BlockymonCatalog.CHAMPIONS[s.region]+" to open the next region.",18,530,244,10,Ui.text2(),2);
    }
    private void team(Graphics2D g,Ctx c,BlockymonState s){
        center(g,"Team "+s.team.size()+" / 6 · reserve "+(s.creatures.size()-s.team.size()),140,133,13,Ui.text());
        ArrayList<BlockymonCreature> ordered=new ArrayList<>(s.party());for(var creature:s.creatures)if(!s.team.contains(creature.id))ordered.add(creature);
        View view=beginList(g,147,397);for(int i=0;i<ordered.size();i++){var creature=ordered.get(i);double y=151+i*77;Ui.fill(g,Ui.card(),13,y,254,69,13);BlockymonArt.creature(g,creature.species,creature.alternate,48,y+56,48,c.time,true);text(g,creature.name(),83,y+23,13,Ui.text());text(g,"Lv "+creature.level+" · "+BlockymonCatalog.types(creature.def()),83,y+42,9,Ui.text2());hp(g,83,y+51,132,creature.hp,creature.maxHp(),false);text(g,s.team.contains(creature.id)?"TEAM":"RESERVE",235,y+21,7,s.team.contains(creature.id)?TEAL:Ui.text2());c.button(13,y,254,69,()->{selected=creature.id;returnPane="team";page("creature");});}endList(g,view,ordered.size()*77+7,397);
    }
    private void creature(Graphics2D g,Ctx c,BlockymonState s){
        var a=s.creature(selected);if(a==null){page("team");return;}var d=a.def();center(g,a.name()+(a.alternate?" ✦":""),140,135,21,Ui.text());center(g,"Level "+a.level+" · "+BlockymonCatalog.types(d),140,156,11,new Color(BlockymonCatalog.COLORS[d.type()]));BlockymonArt.landscape(g,14,171,252,106,d.region(),c.time);BlockymonArt.creature(g,a.species,a.alternate,137,268,88,c.time,true);
        text(g,a.hp+" / "+a.maxHp()+" HP · XP "+a.xp+" / "+a.xpNeed(),18,298,10,Ui.text2());String[] stats={"ATK","DEF","SP.ATK","SP.DEF","SPEED"};for(int i=0;i<5;i++){center(g,stats[i],35+i*52,320,7,Ui.text2());center(g,Integer.toString(a.stat(i+1)),35+i*52,338,13,Ui.text());}
        if(s.team.contains(a.id)&&s.team.indexOf(a.id)>0)button(g,c,"Lead",214,282,48,23,true,()->act(v->{while(v.team.indexOf(a.id)>0)v.moveTeam(a.id,-1);return true;}));
        for(int i=0;i<4;i++){int slot=i;var m=BlockymonCatalog.move(a.moves.get(i));pill(g,c,m.name(),14+i%2*132,350+i/2*34,120,28,Ui.card(),Ui.text(),()->{moveSlot=slot;page("moves");});}
        text(g,BlockymonCatalog.PASSIVES[a.passive],18,435,12,TEAL);wrap(g,BlockymonCatalog.PASSIVE_HELP[a.passive],18,452,243,9,Ui.text2(),2);
        button(g,c,s.team.contains(a.id)?"To reserve":"Add to team",14,478,120,28,true,()->act(v->v.setTeam(a.id)));button(g,c,"Train · 40 coins",146,478,120,28,s.coins>=40&&a.level<100,()->act(v->v.train(a.id)));
        button(g,c,a.canEvolve()?"Evolve now":d.next().isEmpty()?"Final form":"Evolves at "+d.evolveLevel(),14,515,120,28,a.canEvolve(),()->act(v->v.evolve(a.id)));
        pill(g,c,BlockymonCatalog.HELD[a.held],146,515,120,28,Ui.card2(),Ui.text(),()->{returnPane="creature";page("held");});
        if(a.hp==0)button(g,c,"Glow Seed · "+s.bag.getOrDefault("revive",0),18,548,244,18,s.bag.getOrDefault("revive",0)>0,()->act(v->v.useOutside("revive",a.id)));
        else if(a.hp<a.maxHp())button(g,c,"Heartberry · "+s.bag.getOrDefault("berry",0),18,548,244,18,s.bag.getOrDefault("berry",0)>0,()->act(v->v.useOutside("berry",a.id)));
    }
    private void learn(Graphics2D g,Ctx c,BlockymonState s){
        var a=s.creature(selected);if(a==null){page("team");return;}center(g,"Equip move "+(moveSlot+1),140,134,18,Ui.text());center(g,"Tap an attack to inspect and equip",140,155,10,Ui.text2());View view=beginList(g,170,374);List<String> moves=a.learned();for(int i=0;i<moves.size();i++){String id=moves.get(i);var m=BlockymonCatalog.move(id);double y=174+i*75;Ui.fill(g,Ui.card(),13,y,254,67,12);text(g,m.name(),23,y+23,14,Ui.text());text(g,(m.type()<0?"Utility":BlockymonCatalog.TYPES[m.type()])+" · "+m.cost()+" energy · "+m.accuracy()+"% hit",23,y+43,10,Ui.text2());text(g,m.power()>0?m.power()+" power":"Support",23,y+59,9,TEAL);c.button(13,y,254,67,()->{detailMove=id;returnPane="moves";page("move");});}endList(g,view,moves.size()*75+7,374);
    }
    private void moveDetails(Graphics2D g,Ctx c){var m=BlockymonCatalog.move(detailMove);center(g,m.name(),140,147,23,Ui.text());center(g,m.cost()+" energy · "+m.accuracy()+"% accuracy",140,181,12,Ui.text2());center(g,m.power()+" power · "+(m.special()?"Special Attack":"Attack"),140,209,12,TEAL);wrap(g,BlockymonCatalog.effectHelp(m),21,253,238,13,Ui.text(),8);wrap(g,"Damage compares your attacking stat with the matching enemy defense. Same-type attacks gain 20%. Strong matchups double damage; resisted matchups halve it. Critical hits add 50%.",21,385,238,11,Ui.text2(),7);
        if(returnPane.equals("moves"))button(g,c,"Equip in slot "+(moveSlot+1),18,516,244,34,true,()->{if(act(v->v.equipMove(selected,moveSlot,detailMove)))page("creature");});else button(g,c,"Back to battle",18,516,244,34,true,()->page("map"));
    }
    private void battleMoves(Graphics2D g,Ctx c,BlockymonState s){if(s.battle==null){page("map");return;}center(g,"Your four moves",140,143,21,Ui.text());for(int i=0;i<4;i++){String move=s.battle.player().creature.moves.get(i);var m=BlockymonCatalog.move(move);pill(g,c,m.name(),18,187+i*71,244,51,Ui.card(),Ui.text(),()->{detailMove=move;returnPane="map";page("move");});}button(g,c,"Back to battle",18,518,244,33,true,()->page("map"));}
    private void camp(Graphics2D g,Ctx c,BlockymonState s){
        center(g,"Camp & supplies",140,135,20,Ui.text());text(g,"Records",208,113,9,Ui.ACCENT);c.button(194,101,76,22,()->{returnPane="camp";page("records");});button(g,c,"Rest your whole collection · FREE",16,151,248,35,true,()->act(BlockymonState::heal));
        for(int i=0;i<4;i++){var item=BlockymonCatalog.ITEMS.get(i);double y=199+i*62;Ui.fill(g,Ui.card(),14,y,252,55,12);text(g,item.name()+" · "+s.bag.getOrDefault(item.id(),0)+" held",24,y+19,12,Ui.text());text(g,item.cost()+" coins each",24,y+39,9,Ui.text2());button(g,c,"Buy 1",170,y+9,83,32,s.coins>=item.cost(),()->act(v->v.buy(item.id(),1)));}
        button(g,c,"Held items",14,454,121,31,true,()->{returnPane="camp";page("held");});button(g,c,"Nursery",146,454,120,31,true,()->{returnPane="camp";page("breed");});
        button(g,c,"Daily expedition",14,496,121,31,true,()->{if(act(v->v.daily(LocalDate.now(ZoneOffset.UTC))))page("map");});button(g,c,"Tournament",146,496,120,31,s.unlockedRegion>=2,()->{if(act(BlockymonState::tournament))page("map");});
        wrap(g,s.message,18,545,244,9,Ui.text2(),2);
    }
    private void held(Graphics2D g,Ctx c,BlockymonState s){center(g,"Held-item workshop",140,134,19,Ui.text());View view=beginList(g,151,394);for(int i=0;i<7;i++){int index=i;double y=157+i*90;Ui.fill(g,Ui.card(),13,y,254,81,13);text(g,BlockymonCatalog.HELD[i],23,y+21,14,Ui.text());wrap(g,BlockymonCatalog.HELD_HELP[i],23,y+40,230,10,Ui.text2(),2);boolean own=s.heldOwned.contains(i);String label=!own?"Unlock · "+(120+i*35):selected.isEmpty()?"Unlocked":"Equip on companion";button(g,c,label,105,y+54,147,22,own||s.coins>=120+i*35,()->{if(!own)act(v->v.buyHeld(index));else if(s.creature(selected)!=null){act(v->v.equipHeld(selected,index));page("creature");}});}endList(g,view,7*90+6,394);}
    private void breed(Graphics2D g,Ctx c,BlockymonState s){
        center(g,"A new generation",140,134,20,Ui.text());wrap(g,"Choose two level 20 companions of the same family. Their genes, a move, and sometimes alternate colors pass to the hatchling.",18,156,244,10,Ui.text2(),4);View view=beginList(g,216,253);int row=0;
        for(var a:s.creatures)if(a.level>=20&&a.def().family()<18){double y=221+row++*51;boolean checked=a.id.equals(breedFirst)||a.id.equals(breedSecond);Ui.fill(g,checked?Ui.alpha(TEAL,.18):Ui.card(),14,y,252,44,10);text(g,a.name()+" · Lv "+a.level,25,y+19,12,Ui.text());text(g,a.breedReady>s.steps?(a.breedReady-s.steps)+" explorations until ready":"Ready · family "+(a.def().family()+1),25,y+36,9,Ui.text2());c.button(14,y,252,44,()->{if(a.id.equals(breedFirst))breedFirst="";else if(a.id.equals(breedSecond))breedSecond="";else if(breedFirst.isEmpty())breedFirst=a.id;else breedSecond=a.id;});}endList(g,view,row*51+5,253);
        button(g,c,"Hatch · 200 coins",18,488,244,34,!breedFirst.isEmpty()&&!breedSecond.isEmpty()&&s.coins>=200,()->act(v->v.breed(breedFirst,breedSecond)));wrap(g,s.message,18,543,244,9,Ui.text2(),2);
    }
    private void book(Graphics2D g,Ctx c,BlockymonState s){center(g,s.ownedSpecies.size()+" / 60 befriended · "+s.seen.size()+" seen",140,133,13,Ui.text());View view=beginList(g,147,397);int row=0;for(var d:BlockymonCatalog.SPECIES.values()){double y=151+row++*65;boolean known=s.seen.contains(d.id());Ui.fill(g,Ui.card(),13,y,254,58,12);BlockymonArt.creature(g,d.id(),false,46,y+51,40,c.time,known);text(g,known?d.name():"Undiscovered",82,y+23,13,Ui.text());text(g,known?BlockymonCatalog.types(d):BlockymonCatalog.REGIONS[d.region()],82,y+42,9,Ui.text2());text(g,s.ownedSpecies.contains(d.id())?"✓":"",243,y+26,14,TEAL);c.button(13,y,254,58,()->{bookSpecies=d.id();returnPane="book";page("species");});}endList(g,view,row*65+5,397);}
    private void species(Graphics2D g,Ctx c,BlockymonState s){var d=BlockymonCatalog.species(bookSpecies);boolean known=s.seen.contains(d.id());center(g,known?d.name():"A mysterious companion",140,144,20,Ui.text());BlockymonArt.landscape(g,14,171,252,131,d.region(),c.time);BlockymonArt.creature(g,d.id(),false,138,291,105,c.time,known);center(g,BlockymonCatalog.REGIONS[d.region()],140,329,14,Ui.text());center(g,BlockymonCatalog.rarity(d.rarity()),140,353,11,TEAL);if(known){center(g,BlockymonCatalog.types(d),140,385,14,Ui.text());wrap(g,BlockymonCatalog.PASSIVE_HELP[d.passive()],21,420,238,12,Ui.text2(),4);wrap(g,d.next().isEmpty()?"This is its final form.":"Evolves at level "+d.evolveLevel()+" into "+BlockymonCatalog.species(d.next()).name()+". Evolution is chosen from the companion page.",21,493,238,11,Ui.text2(),4);}else wrap(g,"Explore this region to discover its species. Legendary companions start appearing after twelve regional trail wins.",21,394,238,13,Ui.text2(),5);}
    private void records(Graphics2D g,Ctx c,BlockymonState s){center(g,"Your adventure",140,136,21,Ui.text());center(g,s.wins+" wins · "+s.captures+" catches · "+s.evolutions+" evolutions",140,159,11,Ui.text2());View view=beginList(g,177,365);int row=0;String[] milestones={"first_catch:First friend","collector:Ten new friends","evolution:A new form","all_types:Every element","alternate:Different colors","breeder:A new generation","tournament:Tournament champion","daily:Shared stars","world_champion:Beyond the final gate"};for(String entry:milestones){String[] p=entry.split(":");double y=182+row++*34;text(g,(s.achievements.contains(p[0])?"✓  ":"○  ")+p[1],21,y,12,s.achievements.contains(p[0])?TEAL:Ui.text2());}for(var record:s.history){double y=187+row*34;text(g,record.opponent,21,y,11,Ui.text());text(g,record.result+" · "+record.turns+" turns",21,y+18,9,Ui.text2());row+=2;}endList(g,view,row*34+14,365);}
    private void help(Graphics2D g,Ctx c){center(g,"A little field guide",140,139,21,Ui.text());String[] lines={"Explore and weaken a wild creature below half HP. Use a Bondberry to ask it to join.","Team shows your six active companions and reserve. Tap a companion to change moves, train, evolve or equip held items.","Power is the move's strength. Attack compares with Defense; Special Attack compares with Special Defense. Type advantages matter more than a few levels.","Start with 6 energy. Recover 2 before acting; use Rest or Second Wind to recover more. Switch using the small team icons in battle.","Guard reduces the next hit until your next action. Support items are limited to three per battle. Camp healing is always free.","Win six local encounters to challenge that region's champion. Twelve wins let legendary creatures appear. Nursery unlocks natural inherited moves and genes.","The daily expedition gives everyone the same borrowed teams. Your own companions are safe. Tap Friends to challenge a mutual phone contact. Friendly battles normalize every companion to level 50 and keep your campaign safe."};View view=beginList(g,161,388);double y=167;for(String line:lines){wrap(g,line,20,y,240,12,Ui.text(),9);y+=Ui.wrap(g,line,Ui.font(400,12),240).size()*16+22;}endList(g,view,(int)y-161,388);}
    private void hp(Graphics2D g,double x,double y,double w,int hp,int max,boolean label){Ui.fill(g,Ui.card2(),x,y,w,6,3);Ui.fill(g,hp*3<max?AppPaint.PINK:TEAL,x,y,w*hp/(double)max,6,3);if(label)text(g,hp+" / "+max,x,y+20,9,Ui.text2());}
    private void battle(Graphics2D g,Ctx c,BlockymonState s){
        var b=s.battle;var a=b.player();var d=b.enemy();
        if(b.finished()){result(g,c,s,b);return;}
        center(g,b.opponent,140,97,12,Ui.text());text(g,"Turn "+(b.turn+1),17,119,9,Ui.text2());text(g,"Energy "+a.creature.energy+" + "+(a.creature.held==6?3:2),177,119,10,GOLD);
        BlockymonArt.landscape(g,12,133,256,183,b.region,c.time);BlockymonArt.creature(g,d.creature.species,d.creature.alternate,205,226,76,c.time,true);BlockymonArt.creature(g,a.creature.species,a.creature.alternate,75,301,82,c.time,true);
        text(g,d.creature.name()+" · "+d.creature.level,22,154,13,new Color(0x233c4b));hp(g,22,166,126,d.creature.hp,d.creature.maxHp(),true);text(g,BlockymonCatalog.types(d.creature.def()),22,204,9,new Color(0x385366));
        text(g,a.creature.name()+" · "+a.creature.level,128,257,12,new Color(0x233c4b));hp(g,128,269,126,a.creature.hp,a.creature.maxHp(),true);text(g,Ui.ellipsize(g,a.conditions(),Ui.font(600,8),245),18,332,8,Ui.text2());
        for(int i=0;i<b.allies.size();i++){int index=i;var f=b.allies.get(i);double x=29+i*43;Ui.circle(g,i==b.active?TEAL:Ui.card2(),x,353,17);BlockymonArt.creature(g,f.creature.species,f.creature.alternate,x,366,27,c.time,f.creature.hp>0);c.button(x-20,335,40,37,()->act(v->v.act("switch",index)));}
        if(b.needsSwitch()){center(g,"Choose a healthy teammate above.",140,413,13,Ui.text());return;}
        for(int i=0;i<4;i++){int slot=i;var m=BlockymonCatalog.move(a.creature.moves.get(i));double x=12+i%2*134,y=382+i/2*54;boolean legal=b.legal(new BlockymonBattle.Action("move",i),true);Ui.fill(g,legal?Ui.card():Ui.card2(),x,y,122,47,12);Ui.text(g,m.name(),x+9,y+17,Ui.fit(g,m.name(),600,11,8,104),legal?Ui.text():Ui.text2());int damage=BlockymonBattle.expectedDamage(a,d,m);text(g,m.cost()+" energy · "+(damage>0?"≈"+damage+" damage":"Support"),x+9,y+35,9,TEAL);if(legal)c.button(x,y,122,47,()->act(v->v.act("move",slot)));}
        button(g,c,"Rest +4",12,497,80,27,true,()->act(v->v.act("rest",0)));button(g,c,"Berry "+s.bag.getOrDefault("berry",0),100,497,80,27,!b.kind.equals("daily")&&b.itemsUsed<3&&s.bag.getOrDefault("berry",0)>0,()->act(v->v.act("berry",0)));button(g,c,b.kind.equals("wild")?"Bond "+s.bag.getOrDefault("bond",0):"Remedy",188,497,80,27,!b.kind.equals("daily")&&(b.kind.equals("wild")?s.bag.getOrDefault("bond",0)>0:s.bag.getOrDefault("remedy",0)>0),()->act(v->v.act(b.kind.equals("wild")?"bond":"remedy",0)));
        if(b.kind.equals("wild")){text(g,"Retreat",16,543,9,Ui.ACCENT);c.button(10,529,61,23,()->act(v->v.act("flee",0)));}text(g,"Move details",193,543,9,Ui.ACCENT);c.button(181,529,88,23,()->{returnPane="map";page("battleMoves");});
        int from=Math.max(0,b.log.size()-2);for(int i=from;i<b.log.size();i++)wrap(g,b.log.get(i),15,563+(i-from)*15,251,9,Ui.text2(),1);
    }
    private void result(Graphics2D g,Ctx c,BlockymonState s,BlockymonBattle b){boolean win=b.result.equals("win")||b.result.equals("caught");center(g,b.result.equals("caught")?"A new companion!":win?"Victory!":b.result.equals("fled")?"Back to the trail":"A chance to learn",140,132,25,Ui.text());BlockymonArt.landscape(g,14,160,252,136,b.region,c.time);BlockymonArt.creature(g,b.result.equals("caught")?b.enemy().creature.species:b.player().creature.species,b.result.equals("caught")?b.enemy().creature.alternate:b.player().creature.alternate,137,284,100,c.time,true);center(g,b.opponent,140,325,14,Ui.text());center(g,b.turn+" turns · "+b.coins+" coins · "+b.xp+" team XP",140,350,11,Ui.text2());wrap(g,s.message,23,388,234,12,Ui.text2(),4);if(b.kind.equals("tournament")&&b.result.equals("win")&&s.tournamentRound<3)button(g,c,"Next tournament round",18,467,244,35,true,()->act(BlockymonState::nextTournament));button(g,c,"Return to camp",18,516,244,35,true,()->{if(act(BlockymonState::clearResult))page("camp");});}
}



