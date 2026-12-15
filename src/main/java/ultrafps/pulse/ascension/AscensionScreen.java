package ultrafps.pulse.ascension;

import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import static ultrafps.pulse.ascension.Numbers.*;
import static ultrafps.pulse.ascension.GroveDefs.*;

/** Expanding boards inspired by the reference's raised plates, branching paths and distinct systems. */
public final class AscensionScreen extends Screen {
 private final Screen parent;
 private final GroveCanvas c=new GroveCanvas();
 private final ElytraFlight flight=new ElytraFlight();
 private final ArrayList<Hit> hits=new ArrayList<>();
 private record Hit(float x,float y,float w,float h,Runnable action){}
 private float ui,x,y,mx,my,mapX,mapY,mapW,mapH,cameraX,cameraY,zoom=.92f;
 private int page,selected=-1,quantity=1,confirm=-1,viewPage=-1;
 private boolean dragging,guide,details,math,flightSaved,loadDialog;
 private double scroll;private long frame,previewAt;
 private GroveEngine.Preview preview;private int previewNode=-1;
 private AscensionState pendingImport;private String status="";
 private GroveEngine e(){return EmeraldAscension.grove;}
 private GroveState s(){return e().s;}
 private String f(io.github.ad417.BreakInfinity.BigDouble value){return format(value,EmeraldAscension.state.scientific).replaceAll("\\.00(?=$|[A-Za-z])","");}
 private boolean light(){return EmeraldAscension.instance.theme.v==0;}
 private int ink(){return light()?0xff243b36:0xffe9f1f2;}
 private int muted(){return light()?0xff60766d:0xff9eafb7;}
 private int panel(){return light()?0xfffbfbf1:0xff182731;}
 private int accent(){return new int[]{COLORS[0],COLORS[0],0xffef7d7d,0xff62cfe4,0xffb7a2ed}[EmeraldAscension.instance.theme.v];}
 public AscensionScreen(Screen parent){super(Component.literal("Emerald Ascension"));this.parent=parent;}
 public static AscensionScreen flight(Screen parent){AscensionScreen screen=new AscensionScreen(parent);screen.page=4;return screen;}
 @Override public boolean isPauseScreen(){return false;}
 @Override public void onClose(){if(confirm>=0){confirm=-1;return;}if(guide){guide=false;return;}if(loadDialog){loadDialog=false;return;}EmeraldAscension.save();minecraft.gui.setScreen(parent);}
 @Override public void extractBackground(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float partial){}
 @Override public void extractRenderState(GuiGraphicsExtractor graphics,int mouseX,int mouseY,float partial){
  if(EmeraldAscension.grove==null)return;
  double dt=frame==0?0:Math.min(.1,(System.nanoTime()-frame)/1e9);frame=System.nanoTime();
  if(page==4){flight.update(dt);if(flight.score>EmeraldAscension.state.bestFlight)EmeraldAscension.state.bestFlight=flight.score;if(flight.dead&&!flightSaved){EmeraldAscension.save();flightSaved=true;}if(flight.playing)flightSaved=false;}
  ui=(float)Math.min((width-12)/1200f,(height-12)/750f)*(float)Math.min(1,EmeraldAscension.instance.size.v);ui=Math.max(.15f,ui);
  x=(width/ui-1200)/2;y=(height/ui-750)/2;mx=mouseX/ui;my=mouseY/ui;mapX=x+182;mapY=y+194;mapW=1000;mapH=536;
  hits.clear();c.begin(graphics,width,height,ui);
  int alpha=(int)(Math.clamp(EmeraldAscension.instance.opacity.v,35,100)*2.55);
  c.fill(x,y,1200,750,alpha<<24|(light()?0xe8efdf:0x0c171e));c.outline(x,y,1200,750,1,light()?0xffbccdbc:0xff34454e);
  sidebar();header();
  if(page<4)board();else if(page==4)flightPage();else if(page==5)trials();else if(page==6)statistics();else if(page==7)leaderboards();else if(page==8)settings();else if(page==9)masteryPage();else enginePage();
  String message=status.isEmpty()?s().notice:status;c.text(shorten(message,150),x+185,y+734,.7f,muted(),false);
  if(guide)guideDialog();else if(confirm>=0)resetDialog();else if(loadDialog)loadDialog();
  c.end();
 }

 private void sidebar(){
  c.fill(x,y,166,750,light()?0xffd6e4cc:0xff111f28);
  c.text("EMERALD",x+17,y+24,1.7f,light()?0xff23634c:COLORS[0],true);
  c.text("ASCENSION",x+18,y+50,1.13f,ink(),true);
  c.text("A grove that keeps growing.",x+18,y+76,.72f,muted(),false);
  c.text("UPGRADE BOARDS",x+18,y+119,.75f,muted(),true);
  for(int b=0;b<4;b++){int board=b;float yy=y+150+b*57;boolean open=e().boardOpen(b),active=page==b;int color=COLORS[b];
   if(active)c.fill(x+8,yy-4,150,49,light()?0xfff3f7e9:0xff273943);c.fill(x+10,yy+4,4,30,color);
   c.text(new String[]{"The Grove","Trading Hall","Prestige","Ascension"}[b],x+24,yy+2,.99f,open?ink():muted(),true);
   c.text(open?e().different(b)+" / "+GroveDefs.board(b).size()+" upgrades":"Discover this board",x+24,yy+22,.71f,muted(),false);
   hit(x+8,yy-4,150,49,()->{select(board);if(!open){Node gate=get(board==1?"study":board==2?"permit":"ascenddoor");selected=gate.index();status="Follow "+gate.name()+" to open this board.";}});
  }
  nav("Elytra Flight",4,y+403);nav("Trials",5,y+439);nav("Statistics",6,y+475);nav("Leaderboards",7,y+511);nav("Settings & saves",8,y+547);
  c.fill(x+15,y+598,136,1,light()?0xffb8cbb6:0xff35464e);
  c.text("Mastery "+e().mastery(),x+18,y+614,1,ink(),true);
  c.text(e().has("mastery")?f(s().xp)+" / "+f(e().nextXP())+" XP":"Open Growing up",x+18,y+636,.7f,muted(),false);
  progress(x+18,y+655,130,5,e().nextXP().gt(0)?s().xp.div(e().nextXP()).toDouble():0,COLORS[0]);hit(x+14,y+607,140,58,()->select(9));
  c.text("Living engine",x+18,y+682,.84f,ink(),true);
  c.text(e().has("engine")?String.format(Locale.ROOT,"Next burst in %.0fs",e().period()-s().cycleClock):"Waiting to be built",x+18,y+701,.69f,muted(),false);
  progress(x+18,y+719,130,4,e().has("engine")?s().cycleClock/e().period():0,COLORS[2]);hit(x+14,y+675,140,51,()->select(10));
  c.text("pulse.",x+18,y+736,.75f,muted(),true);
 }
 private void nav(String title,int id,float yy){if(page==id)c.fill(x+10,yy-5,146,29,light()?0xfff3f7e9:0xff273943);c.text(title,x+22,yy,.92f,page==id?ink():muted(),page==id);hit(x+10,yy-5,146,29,()->select(id));}
 private void header(){
  String title=page<4?BOARDS[page]:new String[]{"Elytra Flight","Field trials","Your industry","Server leaderboards","Settings & saves","Mastery","The living engine"}[page-4];
  c.text(title,x+186,y+20,1.63f,ink(),true);
  button("Guide",x+715,y+18,90,30,()->guide=true);
  button("Force Save",x+815,y+18,135,30,this::forceSave);
  button("Close",x+1069,y+18,112,30,this::onClose);
  long age=Math.max(0,(System.currentTimeMillis()-EmeraldAscension.state.savedAt)/1000);
  c.text(age<2?"Saved just now":"Autosaved "+age+"s ago",x+955,y+27,.69f,muted(),false);
  for(int b=0;b<4;b++){float a=x+184+b*250;int board=b;c.fill(a,y+64,241,61,panel());c.fill(a,y+64,3,61,COLORS[b]);
   c.text(CURRENCIES[b],a+12,y+72,.73f,muted(),false);
   c.text(e().boardOpen(b)?f(s().amount[b]):"Locked",a+12,y+91,1.36f,e().boardOpen(b)?ink():muted(),true);
   if(b==0)c.text("+"+f(e().rate())+" /s",a+126,y+98,.74f,COLORS[0],true);
   else if(e().boardOpen(b))button(new String[]{"","Rebirth","Prestige","Ascend"}[b],a+136,y+87,94,26,()->confirm=board-1);
  }
 }

 private void select(int next){page=next;viewPage=-1;selected=-1;details=false;math=false;previewNode=-1;scroll=0;status="";}
 private void focus(Node node){page=node.board();selected=node.index();viewPage=page;zoom=.9f;cameraX=node.x();cameraY=node.y()+70;details=true;previewNode=-1;}
 private float wx(float world){return mapX+mapW*.41f+(world-cameraX)*zoom;}
 private float wy(float world){return mapY+mapH*.57f+(world-cameraY)*zoom;}
 private boolean inMap(){return mx>=mapX&&mx<mapX+mapW&&my>=mapY&&my<mapY+mapH;}
 private void board(){
  if(!e().boardOpen(page)){lockedBoard();return;}
  if(viewPage!=page){Node start=GroveDefs.board(page).getFirst();cameraX=start.x();cameraY=start.y()-40;zoom=.8f;viewPage=page;}
  nextGoal();
  c.clip(mapX,mapY,mapW,mapH);floor();
  for(Node node:GroveDefs.board(page))if(e().visible(node))for(Gate gate:node.gates()){Node before=get(gate.id());if(before.board()==page&&e().visible(before))connection(before,node,e().lv(gate.id())>=gate.level());}
  landmarks();
  for(Node node:GroveDefs.board(page))if(e().visible(node))plate(node);
  c.unclip();
  c.fill(mapX,mapY+mapH-28,mapW,28,light()?0xdde8efdf:0xdd14222b);
  c.text("Drag the ground to move  •  Scroll to zoom  •  Click a plate for details  •  Double-click to buy",mapX+12,mapY+mapH-20,.73f,muted(),false);
  button("Fit board",x+1068,y+155,113,27,this::fitBoard);
  if(selected>=0&&details)inspector(NODES.get(selected));
 }
 private void lockedBoard(){float a=x+240,b=y+205;c.text("A new part of the world",a,b,1.8f,COLORS[page],true);Node gate=get(page==1?"study":page==2?"permit":"ascenddoor");c.wrap("Open "+gate.name()+" to discover "+BOARDS[page]+". This board has its own mechanics and upgrades.",a,b+48,720,1,ink(),false,3);button("Show the route",a,b+119,245,36,()->focus(nextMissing(gate,1,new HashSet<>())));}
 private Node nextMissing(Node node,int required,Set<String> seen){if(!seen.add(node.id()))return node;if(!e().boardOpen(node.board()))return nextMissing(get(node.board()==1?"study":node.board()==2?"permit":"ascenddoor"),1,seen);for(Gate gate:node.gates())if(e().lv(gate.id())<gate.level())return nextMissing(get(gate.id()),gate.level(),seen);return node;}
 private void nextGoal(){
  String title,body;Runnable action;String caption;
  if(page==1){title="REBIRTH AT THE VILLAGER HALL";body="Trade at least "+f(e().requirement(0))+" Emeralds. More Emeralds means more Seals: "+f(e().resetGain(0))+" ready now.";caption="Visit villagers";action=()->confirm=0;}
  else if(page==2||page==3){int layer=page-1;title=page==2?"A STRONGER FOUNDATION":"THE NEXT ASCENSION";body="Reset everything below this layer for lasting upgrades and a large recovery multiplier.";caption="Preview reset";action=()->confirm=layer;}
  else {
   String desired=!e().has("seed")?"seed":e().lv("shoots")<2?"shoots":!e().has("room")?"room":!e().has("roots")?"roots":e().lv("crew")<2?"crew":!e().has("branching")?"branching":!e().has("mastery")?"mastery":!e().boardOpen(1)?"study":!e().has("trials")?"trials":!e().has("engine")?"engine":!e().boardOpen(2)?"permit":!e().boardOpen(3)?"ascenddoor":"worldtree";
   Node goal=nextMissing(get(desired),1,new HashSet<>());
   title="NEXT DISCOVERY  •  "+get(desired).name();body="Follow "+goal.name()+". "+talk(goal.description());caption="Show me";action=()->focus(goal);
   if(e().boardOpen(1)&&s().everResets[0].lt(1)){title="YOUR FIRST REBIRTH";body="Save "+f(e().requirement(0))+" Emeralds, then trade with the villagers for permanent Rebirth upgrades.";caption="See payout";action=()->confirm=0;}
  }
  c.text(title,x+187,y+139,.75f,page<4?COLORS[page]:accent(),true);c.wrap(body,x+187,y+158,735,.74f,muted(),false,2);button(caption,x+925,y+144,133,34,action);
 }
 private void floor(){
  int base=light()?new int[]{0xffdfead7,0xffeadfc6,0xffeee3ca,0xffe4ddf0}[page]:new int[]{0xff182a2c,0xff1c3039,0xff302c28,0xff28263b}[page];
  c.fill(mapX,mapY,mapW,mapH,base);float tile=96*zoom;float offsetX=(mapX+mapW*.41f-cameraX*zoom)%tile,offsetY=(mapY+mapH*.57f-cameraY*zoom)%tile;
  for(float py=mapY-tile;py<mapY+mapH+tile;py+=tile)for(float px=mapX-tile;px<mapX+mapW+tile;px+=tile){int i=(int)Math.floor((px-offsetX)/tile),j=(int)Math.floor((py-offsetY)/tile);float xx=offsetX+i*tile,yy=offsetY+j*tile;c.fill(xx,yy,tile-1,tile-1,((i+j)&1)==0?base:GroveCanvas.shade(base,light()?1.025:1.08));}
 }
 private void connection(Node from,Node to,boolean lit){float ax=wx(from.x()),ay=wy(from.y()-71),bx=wx(to.x()),by=wy(to.y()+71),middle=(ay+by)/2;int color=lit?COLORS[page]:light()?0xffb5bda9:0xff42515b;float width=lit?7:4;
  c.line(ax,ay,ax,middle,width,color);c.line(ax,middle,bx,middle,width,color);c.line(bx,middle,bx,by,width,color);
  float size=5*zoom;c.fill(bx-size,by+5*zoom,size*2,size,lit?GroveCanvas.shade(color,1.2):color);
 }
 private void plate(Node node){
  float px=wx(node.x())-132*zoom,py=wy(node.y())-65*zoom,w=264*zoom,h=130*zoom;
  if(px+w<mapX||px>mapX+mapW||py+h<mapY||py>mapY+mapH)return;
  boolean open=e().available(node),owned=s().levels[node.index()]>0,max=s().levels[node.index()]>=e().cap(node),afford=s().amount[node.board()].gte(e().cost(node)),over=hover(px,py,w,h);
  int edge=selected==node.index()?0xfff5d77a:owned?GroveCanvas.shade(COLORS[page],.8):open&&afford?COLORS[page]:light()?0xffa9b4a5:0xff50616b;
  c.fill(px+7*zoom,py+9*zoom,w,h,light()?0xffa6b39c:0xff08121a);c.fill(px,py+5*zoom,w,h,edge);
  int face=light()?(owned?0xfff3f1e5:open&&afford?0xffeffbe8:0xffe2e6d7):(owned?0xff33454d:open&&afford?0xff25463e:0xff26333b);
  c.fill(px,py,w,h-4*zoom,face);c.outline(px,py,w,h-4*zoom,Math.max(1,2*zoom),edge);
  if(zoom>=.56f){float size=Math.max(.68f,Math.min(1,zoom));
   c.text("#"+(node.index()+1),px+10*zoom,py+7*zoom,.62f,muted(),true);
   c.text(s().levels[node.index()]+" / "+e().cap(node),px+w-47*zoom,py+7*zoom,.62f,muted(),false);
   c.wrap(node.name(),px+10*zoom,py+25*zoom,w-20*zoom,size*.91f,ink(),true,1);
   c.wrap(talk(node.description()),px+10*zoom,py+46*zoom,w-20*zoom,size*.73f,muted(),false,2);
   if(zoom>=.72f)c.text(shorten(e().effectText(node),43),px+10*zoom,py+80*zoom,size*.73f,COLORS[page],true);
   String cost=max?"Maxed":!open?"Follow its required paths":f(e().cost(node))+" "+SHORT[page];
   c.text(cost,px+10*zoom,py+h-25*zoom,size*.8f,max?muted():open&&afford?light()?0xff217452:COLORS[0]:ink(),true);
  }else c.center(""+(node.index()+1),px+w/2,py+h/2-5,.8f,ink(),true);
  if(over)c.outline(px-2,py-2,w+4,h+3,2,0xfff1d474);
  hitClipped(px,py,w,h,()->{selected=node.index();details=true;math=false;previewNode=-1;});
 }
 private void fitBoard(){List<Node> nodes=GroveDefs.board(page).stream().filter(e()::visible).toList();if(nodes.isEmpty())return;float minX=nodes.getFirst().x(),maxX=minX,minY=nodes.getFirst().y(),maxY=minY;for(Node n:nodes){minX=Math.min(minX,n.x());maxX=Math.max(maxX,n.x());minY=Math.min(minY,n.y());maxY=Math.max(maxY,n.y());}zoom=Math.max(.16f,Math.min(1,Math.min((mapW-100)/(maxX-minX+350),(mapH-70)/(maxY-minY+210))));cameraX=(minX+maxX)/2-100/zoom;cameraY=(minY+maxY)/2;details=false;}

 private void landmarks(){
  if(page==0){if(e().boardOpen(1))hall(wx(-1120),wy(190),zoom);if(e().has("mastery"))school(wx(970),wy(410),zoom);}
  else if(page==1)hall(wx(480),wy(1030),zoom);
  else if(page==2||page==3){float px=wx(480),py=wy(1070);c.block(px,py,78*zoom,38*zoom,14*zoom,COLORS[page]);c.block(px,py-14*zoom,34*zoom,20*zoom,115*zoom,GroveCanvas.shade(COLORS[page],.75));c.block(px,py-130*zoom,49*zoom,25*zoom,15*zoom,COLORS[page]);}
 }
 private void hall(float px,float py,float scale){
  c.block(px,py,130*scale,58*scale,12*scale,0xffac9771);c.block(px,py-12*scale,110*scale,44*scale,76*scale,0xffdfd1a8);c.block(px,py-94*scale,132*scale,65*scale,15*scale,0xff806044);
  c.fill(px-97*scale,py-72*scale,194*scale,43*scale,0xff72533c);
  for(int i=0;i<3;i++)villager(px+(i-1)*62*scale,py-10*scale,scale,new int[]{0xff9a6f38,0xffa34a45,0xff626d76}[i],i);
  if(scale>.55f){c.center("VILLAGER TRADING HALL",px,py-135*scale,Math.max(.7f,scale*.85f),ink(),true);c.center("Emeralds → Rebirth Seals",px,py+69*scale,Math.max(.65f,scale*.7f),muted(),false);}
  hitClipped(px-130*scale,py-154*scale,260*scale,238*scale,()->confirm=0);
 }
 private void villager(float px,float py,float scale,int robe,int profession){
  c.block(px,py,15*scale,9*scale,35*scale,robe);c.block(px,py-35*scale,17*scale,11*scale,30*scale,0xffbfa383);
  c.fill(px-13*scale,py-57*scale,24*scale,4*scale,0xff544b3a);c.fill(px-11*scale,py-52*scale,5*scale,3*scale,0xff659f72);c.fill(px+5*scale,py-52*scale,5*scale,3*scale,0xff659f72);c.block(px,py-43*scale,5*scale,6*scale,13*scale,0xffad8d6e);
  c.fill(px-18*scale,py-23*scale,36*scale,7*scale,GroveCanvas.shade(robe,.76));
  if(profession==0)c.block(px,py-66*scale,22*scale,14*scale,4*scale,0xffd2b16a);if(profession==1)c.fill(px-17*scale,py-69*scale,34*scale,7*scale,0xffe4d6b8);
 }
 private void school(float px,float py,float scale){c.block(px,py,80*scale,45*scale,11*scale,0xffb0c78f);c.block(px,py-10*scale,55*scale,29*scale,85*scale,0xffe6dfc2);c.block(px,py-98*scale,75*scale,42*scale,12*scale,0xff9aae6b);c.fill(px-36*scale,py-77*scale,72*scale,39*scale,0xff6b8d6b);if(scale>.55)c.center("MASTERY "+e().mastery(),px,py+54*scale,.8f,ink(),true);hitClipped(px-85*scale,py-112*scale,170*scale,180*scale,()->select(9));}

 private void inspector(Node node){
  float a=x+865,b=y+202,w=306,h=516;
  c.layer();c.fill(a+6,b+7,w,h,light()?0x778b9f87:0x99060b10);c.fill(a,b,w,h,panel());c.fill(a,b,w,5,COLORS[node.board()]);
  c.text(node.kind()+"  •  "+CURRENCIES[node.board()],a+17,b+17,.69f,muted(),true);
  c.wrap(node.name(),a+17,b+41,w-46,1.3f,ink(),true,2);button("×",a+w-34,b+11,24,22,()->details=false);
  c.wrap(talk(node.description()),a+17,b+82,w-34,.89f,ink(),false,4);
  if(previewNode!=node.index()||System.currentTimeMillis()-previewAt>350){preview=e().preview(node);previewAt=System.currentTimeMillis();previewNode=node.index();}
  c.text("WHAT CHANGES",a+17,b+149,.7f,muted(),true);
  c.wrap(preview.current()+" → "+preview.next(),a+17,b+168,w-34,.91f,COLORS[node.board()],true,3);
  c.text("Emerald production",a+17,b+211,.74f,muted(),false);
  c.wrap(f(preview.before())+"/s → "+f(preview.after())+"/s",a+17,b+230,w-34,1.12f,ink(),true,2);
  if(preview.before().gt(0)){var ratio=preview.after().div(preview.before());String pct=ratio.gte(1)?"+"+f(ratio.minus(1).times(100)):"-"+f(n(1).minus(ratio).times(100));c.text(pct+"% income"+(preview.affordable()?" after purchase":" at these stocks"),a+17,b+267,.79f,ratio.gte(1)?light()?0xff267b56:COLORS[0]:0xffc38354,true);}
  c.text("FORMULA",a+17,b+295,.7f,muted(),true);c.wrap(talk(node.formula()),a+17,b+314,w-34,.83f,ink(),false,3);
  c.text("Level "+s().levels[node.index()]+" / "+e().cap(node),a+17,b+365,.78f,muted(),false);
  c.text("Next level: "+f(e().cost(node))+" "+SHORT[node.board()],a+17,b+386,.98f,COLORS[node.board()],true);
  for(int i=0;i<4;i++){int q=new int[]{1,10,100,-1}[i];button(q<0?"MAX":"Buy "+q,a+17+i*68,b+415,64,26,()->quantity=q);if(quantity==q)c.fill(a+19+i*68,b+440,60,2,COLORS[node.board()]);}
  boolean open=e().available(node),max=s().levels[node.index()]>=e().cap(node);
  button(max?"Fully upgraded":!open?"Show required path":s().amount[node.board()].gte(e().cost(node))?"Purchase upgrade":"Save up "+SHORT[node.board()],a+17,b+452,w-34,35,()->{if(max)return;if(!open){Node missing=nextMissing(node,1,new HashSet<>());if(missing.index()!=node.index())focus(missing);else status="This project needs 1e40 lifetime Emeralds.";}else purchase(node);});
  c.text("Space buys • Right-click closes details",a+17,b+494,.68f,muted(),false);
 }
 private void purchase(Node node){if(e().buy(node,quantity)){previewAt=0;status=node.name()+" improved";EmeraldAscension.save();}else status="Need "+f(e().cost(node))+" "+CURRENCIES[node.board()]+" for the next level.";}

 private void resetDialog(){
  hits.clear();c.layer();c.fill(x,y,1200,750,0xbc071318);float a=x+239,b=y+114,w=740;int layer=confirm;int color=COLORS[layer+1];
  c.fill(a,b,w,525,panel());c.fill(a,b,w,5,color);
  c.text(layer==0?"Villager Trading Hall":layer==1?"Prestige your village":"Ascend the Grove",a+24,b+23,1.6f,ink(),true);
  if(layer==0){for(int i=0;i<3;i++)villager(a+535+i*68,b+135,.75f,new int[]{0xff9a6f38,0xffa34a45,0xff626d76}[i],i);c.text("Farmer",a+511,b+146,.66f,muted(),false);c.text("Librarian",a+577,b+146,.66f,muted(),false);c.text("Toolsmith",a+643,b+146,.66f,muted(),false);}
  c.text("YOU RECEIVE",a+24,b+72,.74f,muted(),true);c.text("+"+f(e().resetGain(layer))+" "+CURRENCIES[layer+1],a+24,b+96,1.9f,color,true);
  c.text(layer==0?"Emeralds on hand: "+f(s().amount[0]):"Earned this cycle: "+f(s().run[layer])+" "+SHORT[layer],a+24,b+145,.95f,ink(),false);
  c.text("Minimum: "+f(e().requirement(layer))+" "+SHORT[layer],a+24,b+169,.95f,ink(),true);
  c.wrap(layer==0?"Save more Emeralds for more Seals. 4× the Emeralds gives 2× the base payout. Rebirth upgrades stay through your next rebirth.":"This clears the layers below it. Its own upgrades and higher upgrades stay. The new multiplier makes rebuilding much faster.",a+24,b+204,w-48,.95f,ink(),false,3);
  c.text("RESET PREVIEW",a+24,b+260,.75f,muted(),true);c.wrap(e().resetLoss(layer),a+24,b+282,w-48,.84f,ink(),false,4);
  GroveEngine after=e().resetPreview(layer);c.text("Income after reset: "+f(after.rate())+" Emeralds/s",a+24,b+352,1.1f,color,true);
  c.wrap(layer==0?"Normal upgrades → Rebirth × → Prestige × → Ascension ×":"Rebuilds are faster because each reset layer multiplies the previous one.",a+24,b+385,w-48,.86f,muted(),false,2);
  if(!e().boardOpen(layer+1))c.text("Open this system's board first.",a+24,b+430,.92f,0xffc58555,true);
  button("Cancel",a+350,b+468,158,34,()->confirm=-1);
  button(layer==0?"Rebirth with villagers":"Confirm reset",a+523,b+468,193,34,()->{if(e().reset(layer)){confirm=-1;selected=-1;details=false;viewPage=-1;EmeraldAscension.save();}else status="Meet the minimum and unlock this reset before confirming.";});
 }

 private void trials(){
  float a=x+205,b=y+160;c.text("Rebuild under a different rule. Each victory adds 25% Emerald income.",a,b,1.02f,ink(),false);
  c.text(s().trialResult,a,b+28,.85f,COLORS[0],true);
  for(int trial=0;trial<4;trial++){int id=trial;float xx=a+(trial%2)*480,yy=b+77+(trial/2)*211;c.fill(xx,yy,460,190,panel());c.fill(xx,yy,4,190,COLORS[trial]);
   c.text(GroveEngine.TRIAL_NAMES[trial],xx+17,yy+16,1.2f,ink(),true);c.wrap(GroveEngine.TRIAL_RULES[trial],xx+17,yy+47,425,.93f,muted(),false,2);
   c.text("Goal: "+f(e().trialGoal(trial))+" Emeralds earned",xx+17,yy+90,.89f,ink(),true);c.text("Victories "+s().trialWins[trial]+" / "+e().trialCap(trial),xx+17,yy+113,.8f,muted(),false);
   if(s().activeTrial==trial){progress(xx+17,yy+140,260,7,s().trialEarned.div(s().trialGoal.plus(1)).toDouble(),COLORS[trial]);button("Leave trial",xx+303,yy+145,138,28,()->{s().activeTrial=-1;s().trialResult="Trial ended. Your usual bonuses are restored.";});}
   else button(!e().has("trials")?"Open Field Station":trial==3&&!e().has("prometheus")?"Open Sunrise trial":"Start trial",xx+244,yy+145,197,28,()->{if(!e().startTrial(id))status="Open the trial and finish any current challenge first.";else{select(0);status="Trial started. The restriction is active.";}});
  }
 }
 private void masteryPage(){float a=x+220,b=y+170;school(a+710,b+240,1.7f);c.text("Learning is automatic",a,b,1.8f,ink(),true);c.wrap("Growing up opens Mastery. XP arrives by itself and every Mastery level adds 10% to normal Emerald production. All resets clear XP; later upgrades help you learn again much faster.",a,b+51,550,1,ink(),false,6);c.text("Mastery level "+e().mastery(),a,b+170,1.5f,COLORS[0],true);c.text(f(s().xp)+" / "+f(e().nextXP())+" XP",a,b+208,1.1f,ink(),false);c.text("+"+f(e().xpRate())+" XP / second",a,b+238,1,muted(),false);button("Find Mastery upgrades",a,b+293,264,36,()->focus(nextMissing(get("mastery"),1,new HashSet<>())));}
 private void enginePage(){float a=x+220,b=y+170;c.text("A burst of growth",a,b,1.8f,ink(),true);c.wrap("The living engine pays a burst of Emeralds each cycle. It runs automatically; upgrades change its interval and what each burst produces.",a,b+54,760,1.04f,ink(),false,4);c.text("Cycle: "+String.format(Locale.ROOT,"%.0f",e().period())+" seconds",a,b+154,1.2f,COLORS[2],true);c.text("Burst: "+f(e().steadyRate().times(e().burstSeconds()))+" Emeralds",a,b+191,1.2f,ink(),true);c.text("Steady income: "+f(e().steadyRate())+" / second",a,b+229,1,muted(),false);progress(a,b+275,720,15,e().has("engine")?s().cycleClock/e().period():0,COLORS[2]);button("Find the engine",a,b+324,245,35,()->focus(nextMissing(get("engine"),1,new HashSet<>())));}

 private void statistics(){float a=x+205,b=y+157;button(math?"Run history":"Production breakdown",x+937,y+145,244,32,()->{math=!math;scroll=0;});
  if(math){c.clip(a,b+42,968,509);int row=0;for(var step:e().productionBreakdown()){float yy=(float)(b+48+row++*51-scroll);c.fill(a,yy,965,45,panel());c.text(step.name(),a+12,yy+5,.94f,ink(),true);c.text(shorten(step.formula(),138),a+12,yy+25,.7f,muted(),false);c.text(f(step.value()),a+752,yy+6,.97f,COLORS[0],true);}c.unclip();}
  else {c.text("Lifetime Emeralds  "+f(s().lifetime[0]),a,b+7,1.25f,ink(),true);for(int i=0;i<3;i++)c.text(new String[]{"Rebirths","Prestiges","Ascensions"}[i]+"  "+f(s().everResets[i]),a+i*285,b+51,1.03f,COLORS[i+1],true);c.text("Lifetime milestones "+e().milestones()+"   •   Best Mastery "+s().highestMastery+"   •   Trial wins "+e().victories(),a,b+94,.94f,muted(),false);c.text("RESET HISTORY",a,b+143,.78f,muted(),true);c.clip(a,b+171,965,347);for(int i=0;i<s().history.size();i++)c.text(shorten(s().history.get(i),145),a,(float)(b+178+i*29-scroll),.85f,ink(),false);c.unclip();}
 }
 private void leaderboards(){float a=x+207,b=y+163;c.text(PulsePresence.connected?"Shared with this server":"Your local record is saved. Connect to Pulse Companion for shared boards.",a,b,1,ink(),false);c.text("GROVE PROGRESSION",a,b+55,1.13f,COLORS[0],true);c.text("ELYTRA FLIGHT",a+493,b+55,1.13f,0xff71bfe6,true);int row=0;for(String line:PulsePresence.industry)c.text(shorten(line,62),a,b+97+row++*33,.93f,ink(),false);row=0;for(String line:PulsePresence.flight)c.text(shorten(line,62),a+493,b+97+row++*33,.93f,ink(),false);if(!PulsePresence.connected){c.text("You: "+new String[]{"Seedling","Grove","Rebirth","Prestige","Ascension","World Tree"}[Math.min(5,s().chapter)],a,b+99,1,ink(),true);c.text("You: "+EmeraldAscension.state.bestFlight+" pipes",a+493,b+99,1,ink(),true);}c.wrap("The board compares progression layers first, then earnings. Scores are client-reported. The server plugin also confirms which players use Pulse, so their heartbeat logo can appear beside their names.",a,b+452,950,.87f,muted(),false,4);}

 private void settings(){float a=x+208,b=y+157;c.text("Make it yours",a,b,1.4f,ink(),true);
  button("Theme: "+new String[]{"Meadow","Emerald","Redstone","Diamond","Amethyst"}[EmeraldAscension.instance.theme.v],a,b+49,279,36,()->{EmeraldAscension.instance.theme.v=(EmeraldAscension.instance.theme.v+1)%5;ultrafps.pulse.Pulse.markDirty();});
  button("Opacity: "+(int)EmeraldAscension.instance.opacity.v+"%",a+294,b+49,279,36,()->{EmeraldAscension.instance.opacity.v=EmeraldAscension.instance.opacity.v>=100?40:Math.min(100,EmeraldAscension.instance.opacity.v+10);ultrafps.pulse.Pulse.markDirty();});
  button("Size: "+String.format(Locale.ROOT,"%.0f%%",EmeraldAscension.instance.size.v*100),a+588,b+49,345,36,()->{EmeraldAscension.instance.size.v=EmeraldAscension.instance.size.v>=1?.6:Math.min(1,EmeraldAscension.instance.size.v+.1);ultrafps.pulse.Pulse.markDirty();});
  c.text("Your save travels with you",a,b+126,1.35f,ink(),true);
  c.wrap("Autosave runs every 15 seconds, when leaving a server, and when Minecraft closes. Force Save writes the profile immediately and copies an EA1 save code. Keep that code somewhere safe; Load Code restores it after updates or on another computer.",a,b+166,920,1,muted(),false,5);
  button("Force Save + copy code",a,b+261,329,40,this::forceSave);button("Load Code from clipboard",a+348,b+261,329,40,this::prepareImport);button("Notation: "+(EmeraldAscension.state.scientific?"Scientific":"Short"),a+695,b+261,238,40,()->EmeraldAscension.state.scientific=!EmeraldAscension.state.scientific);
  c.text("Automation",a,b+337,1.35f,ink(),true);
  button("Grove autobuyer: "+(e().canAuto(0)?s().autoBuy?"ON":"OFF":"locked"),a,b+379,304,33,()->{if(e().canAuto(0))s().autoBuy=!s().autoBuy;else focus(nextMissing(get("clockwork"),1,new HashSet<>()));});
  button("Rebirth autobuyer: "+(e().canAuto(1)?s().autoResearch?"ON":"OFF":"locked"),a+320,b+379,304,33,()->{if(e().canAuto(1))s().autoResearch=!s().autoResearch;else focus(nextMissing(get("autopilot"),1,new HashSet<>()));});
  button("Buying: "+(s().smartBuying?"best value":"cheapest first"),a+640,b+379,293,33,()->{if(e().has("budget"))s().smartBuying=!s().smartBuying;else focus(nextMissing(get("budget"),1,new HashSet<>()));});
  for(int i=0;i<3;i++){int layer=i;float xx=a+i*317;button(new String[]{"Auto Rebirth","Auto Prestige","Auto Ascension"}[i]+": "+(e().canAutoReset(i)?s().autoReset[i]?"ON":"OFF":"locked"),xx,b+438,303,31,()->{if(e().canAutoReset(layer))s().autoReset[layer]=!s().autoReset[layer];else status="Open this layer's reset automation upgrade first.";});button("At payout: "+f(s().autoTargets[i]),xx,b+479,303,30,()->s().autoTargets[layer]=s().autoTargets[layer].gte(100000)?n(1):s().autoTargets[layer].times(2));}
 }
 private void forceSave(){try{EmeraldAscension.forceSave();status=EmeraldAscension.status;}catch(Exception error){status="Save code could not be copied: "+error.getMessage();}}
 private void prepareImport(){try{pendingImport=GroveSaveCode.decode(minecraft.keyboardHandler.getClipboard());GroveMigration.initialize(pendingImport);loadDialog=true;}catch(Exception error){status="Code not loaded: "+error.getMessage();}}
 private void loadDialog(){hits.clear();c.layer();c.fill(x,y,1200,750,0xbc071318);float a=x+275,b=y+164;c.fill(a,b,650,397,panel());c.text("Load this save code?",a+23,b+26,1.6f,ink(),true);c.text("Emeralds: "+f(pendingImport.grove.amount[0]),a+23,b+90,1.15f,COLORS[0],true);c.text("Rebirths: "+f(pendingImport.grove.everResets[0]),a+23,b+126,1.05f,ink(),false);c.text("Prestiges: "+f(pendingImport.grove.everResets[1]),a+23,b+158,1.05f,ink(),false);c.text("Ascensions: "+f(pendingImport.grove.everResets[2]),a+23,b+190,1.05f,ink(),false);c.wrap("Your current profile is backed up before the code replaces it. Cancel returns to your existing progress.",a+23,b+242,603,1,muted(),false,3);button("Cancel",a+267,b+339,155,35,()->loadDialog=false);button("Load this save",a+438,b+339,187,35,()->{try{EmeraldAscension.importSave(GroveSaveCode.encode(pendingImport));loadDialog=false;selected=-1;details=false;viewPage=-1;status="Save code loaded.";}catch(Exception error){status=error.getMessage();}});}
 private void guideDialog(){hits.clear();c.layer();c.fill(x,y,1200,750,0xbc071318);float a=x+245,b=y+98,w=745;c.fill(a,b,w,553,panel());c.fill(a,b,w,5,COLORS[0]);c.text("How the Grove grows",a+26,b+28,1.7f,ink(),true);String[] lines={"1. Emeralds grow automatically. You spend them on connected upgrade plates.","2. Open the Trading Hall. Save at least "+f(e().requirement(0))+" Emeralds to rebirth.","3. More Emeralds means more Seals. Spend Seals on lasting Rebirth upgrades.","4. Rebirth clears the Grove. Rebirth upgrades stay and make rebuilding faster.","5. Prestige clears Grove + Rebirth. Ascension clears all three lower layers.","6. Normal income × Rebirth × Prestige × Ascension. The layers multiply.","7. Force Save copies a portable code. Load Code restores that profile later."};for(int i=0;i<lines.length;i++)c.wrap(lines[i],a+27,b+87+i*53,w-54,.99f,i==5?COLORS[0]:ink(),i==5,2);c.text("Drag to explore • Scroll to zoom • Click for details • Double-click to buy",a+27,b+469,.83f,muted(),false);button("Back to the Grove",a+436,b+505,281,32,()->guide=false);}

 private void flightPage(){float a=x+290,b=y+242,scale=1.14f;c.text("Best: "+EmeraldAscension.state.bestFlight+" pipes    •    All earnings ×"+f(e().flight()),x+208,y+154,1.1f,COLORS[0],true);c.text("Click or Space fires a short boost. Glide with momentum; speed builds as you survive. Each best pipe adds 0.5%.",x+208,y+189,.95f,muted(),false);
  c.clip(a,b,700*scale,330*scale);FlightRenderer.landscape(c,flight,a,b,scale);
  for(var p:flight.pipes){float px=a+(float)p.x*scale,mid=b+(float)p.gap*scale,gap=(float)flight.gapSize()*scale/2;c.fill(px,b,45*scale,mid-gap-b,0xff497f62);c.fill(px-4*scale,mid-gap-12*scale,53*scale,12*scale,0xff6da87c);c.fill(px,mid+gap,45*scale,b+330*scale-mid-gap,0xff497f62);c.fill(px-4*scale,mid+gap,53*scale,12*scale,0xff6da87c);}
  float px=a+110*scale,py=b+(float)flight.y*scale;int cosmetic=Math.min(EmeraldAscension.state.cosmetic,Math.min(4,EmeraldAscension.state.bestFlight/25));int wing=new int[]{0xff748aac,0xff54cda4,0xffe7807a,0xffddbe69,0xffa897d6}[cosmetic];
  FlightRenderer.player(c,flight,px,py,scale,wing);
  c.text("PIPES "+flight.score,a+18,b+17,1.4f,0xff294a4d,true);c.text(String.format(java.util.Locale.ROOT,"SPEED %.1fx",flight.speed/155),a+600,b+18,1.05f,0xff294a4d,true);
  if(!flight.playing){c.fill(a+190*scale,b+113*scale,320*scale,103*scale,0xeef5f6e8);c.center(flight.dead?"Flight ended • "+flight.score:"ELYTRA FLIGHT",a+350*scale,b+129*scale,1.25f,0xff315e46,true);c.center("Click or press Space to launch",a+350*scale,b+167*scale,1,0xff50695c,false);}
  c.unclip();hit(a,b,700*scale,330*scale,flight::flap);button("Wing style "+(cosmetic+1),x+292,y+656,239,35,()->EmeraldAscension.state.cosmetic=(EmeraldAscension.state.cosmetic+1)%(Math.min(4,EmeraldAscension.state.bestFlight/25)+1));c.text("200 pipes = double all earnings. New wing colors every 25 pipes, through 100.",x+550,y+668,.81f,muted(),false);
 }

 private void progress(float a,float b,float w,float h,double ratio,int color){c.fill(a,b,w,h,light()?0xffbfcfba:0xff34464d);c.fill(a,b,w*(float)Math.clamp(Double.isFinite(ratio)?ratio:0,0,1),h,color);}
 private void button(String title,float a,float b,float w,float h,Runnable action){boolean over=hover(a,b,w,h);c.fill(a,b+3,w,h,light()?0xffa8baa5:0xff071119);c.fill(a,b,w,h,over?(light()?0xffe2f2d6:0xff344c51):(light()?0xffeef2df:0xff263b45));c.outline(a,b,w,h,1,over?accent():light()?0xffc0cfb7:0xff40565d);float size=.88f;while(c.width(title,size,true)>w-14&&size>.63f)size-=.03f;c.center(title,a+w/2,b+(h-12*size)/2-1,size,ink(),true);hit(a,b,w,h,action);}
 private void hit(float a,float b,float w,float h,Runnable action){hits.add(new Hit(a,b,w,h,action));}
 private void hitClipped(float a,float b,float w,float h,Runnable action){float right=Math.min(mapX+mapW,a+w),bottom=Math.min(mapY+mapH,b+h);a=Math.max(mapX,a);b=Math.max(mapY,b);if(right>a&&bottom>b)hit(a,b,right-a,bottom-b,action);}
 private boolean hover(float a,float b,float w,float h){return mx>=a&&mx<a+w&&my>=b&&my<b+h;}
 private String shorten(String value,int limit){return value==null?"":value.length()>limit?value.substring(0,limit-1)+"…":value;}
 private String talk(String value){return value.replace("Research balance","Seal balance").replace("Research payout","Rebirth payout").replace("Research gain","Seal gain").replace("Research conversion","rebirth").replace("Research run","Grove run").replace("after Research","after rebirth").replace("First notes","A lasting bargain");}
 @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){mx=(float)event.x()/ui;my=(float)event.y()/ui;if(event.button()==3&&details){details=false;return true;}if(event.button()==1){if(twice&&page<4&&selected>=0&&inMap()){purchase(NODES.get(selected));return true;}for(int i=hits.size()-1;i>=0;i--){Hit hit=hits.get(i);if(hover(hit.x,hit.y,hit.w,hit.h)){hit.action.run();return true;}}if(page<4&&inMap()&&!guide&&confirm<0&&!loadDialog)dragging=true;}return true;}
 @Override public boolean mouseReleased(MouseButtonEvent event){dragging=false;return true;}
 @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){if(dragging){cameraX-=dx/ui/zoom;cameraY-=dy/ui/zoom;return true;}return false;}
 @Override public boolean mouseScrolled(double mouseX,double mouseY,double dx,double dy){float px=(float)mouseX/ui,py=(float)mouseY/ui;if(page<4&&px>=mapX&&px<mapX+mapW&&py>=mapY&&py<mapY+mapH&&!guide&&confirm<0){float old=zoom;zoom=(float)Math.clamp(zoom*Math.pow(1.12,dy),.16,1.35);cameraX+=(px-mapX-mapW*.41f)*(1/old-1/zoom);cameraY+=(py-mapY-mapH*.57f)*(1/old-1/zoom);}else scroll=Math.max(0,scroll-dy*48);return true;}
 @Override public boolean keyPressed(KeyEvent event){if(page==4&&(event.key()==44||event.key()==32)){flight.flap();return true;}if(page<4&&(event.key()==44||event.key()==32)&&selected>=0&&!guide&&confirm<0&&!loadDialog){purchase(NODES.get(selected));return true;}return super.keyPressed(event);}
}
