package ultrafps.pulse.ascension;

import io.github.ad417.BreakInfinity.BigDouble;
import java.util.*;
import static ultrafps.pulse.ascension.Numbers.*;
import static ultrafps.pulse.ascension.GroveDefs.*;

/** Snapshot-based production: no formula calls itself through another currency. */
public final class GroveEngine {
 public final AscensionState owner;public final GroveState s;
 public record Step(String name,String formula,BigDouble value){}
 public record Preview(String current,String next,BigDouble before,BigDouble after,BigDouble price,boolean affordable){}
 public GroveEngine(AscensionState owner){this.owner=owner;if(owner.grove==null)owner.grove=new GroveState();s=owner.grove;}
 public int lv(String id){return s.levels[get(id).index()];}
 public boolean has(String id){return lv(id)>0;}
 public int count(int board){int count=0;for(Node n:NODES)if(n.board()==board)count+=s.levels[n.index()];return count;}
 public int different(int board){int count=0;for(Node n:NODES)if(n.board()==board&&s.levels[n.index()]>0)count++;return count;}
 public int victories(){return Arrays.stream(s.trialWins).sum();}
 public boolean boardOpen(int board){return s.boards[board]||switch(board){case 1->has("study");case 2->has("permit");case 3->has("ascenddoor");default->true;};}
 public boolean available(Node n){if(!boardOpen(n.board()))return false;for(Gate gate:n.gates())if(lv(gate.id())<gate.level())return false;if(n.id().equals("worldtree")&&s.lifetime[0].lt("1e40"))return false;return true;}
 public boolean visible(Node n){if(s.levels[n.index()]>0||n.gates().isEmpty())return true;for(Gate gate:n.gates())if(lv(gate.id())>0||available(get(gate.id())))return true;return false;}
 public int cap(Node n){int cap=n.cap();if(cap>1&&!n.id().equals("elastic"))cap+=2*lv("elastic");if(n.id().equals("shoots"))cap+=5*lv("beds")+2*lv("hands");if(n.id().equals("crew"))cap+=2*lv("methods");if((n.id().equals("fertile")||n.id().equals("soil"))&&has("rooftop"))cap+=5;if((n.id().equals("firstnotes")||n.id().equals("measure"))&&has("advanced"))cap+=10;if(s.activeTrial==2&&n.board()==0)cap=1;return Math.min(200,cap);}
 public BigDouble cost(Node n){BigDouble cost=n.baseCost().times(n(n.growth()).pow(s.levels[n.index()]));if(n.board()==0){double strength=has("projects")?1.2:1;double discount=1+.2*lv("measure")*strength;if(s.activeTrial==1)discount=1;cost=cost.div(discount);if(has("selfsufficient"))cost=cost.times(1-Math.min(.4,.005*mastery()));}if(n.board()==1)cost=cost.div(v("papermemory")).div(v("irreplaceable"));return clean(cost);}
 public int mastery(){if(!has("mastery"))return 0;double base=has("masterykeep")?1.5:1.65;return (int)Math.clamp(Math.floor(log(s.xp.div(25))/Math.log10(base)),0,200);}
 public BigDouble nextXP(){double base=has("masterykeep")?1.5:1.65;return clean(n(25).times(n(base).pow(mastery()+1).minus(1)));}
 public int milestones(){return (int)Math.min(50,log(s.lifetime[0])/6);}
 public BigDouble flight(){return n(1+.005*owner.bestFlight);}
 public double projectStrength(){return has("projects")?1.2:1;}

 public BigDouble value(Node node){int level=s.levels[node.index()];String id=node.id();boolean on=level>0;return clean(switch(id){
  case "shoots"->n(level);case "room"->n(on?2:1);case "roots"->n(on?1+.08*count(0):1);case "crew"->n(1.2).pow(level);
  case "fertile"->n(1+.15*level*mastery());case "longgame"->n(1+.03*level*log(s.lifetime[0]));case "savings"->n(on?1+.1*log(s.amount[0]):1);
  case "weather"->n(1+Math.min(1,.001*level*s.runSeconds));case "dividend"->s.amount[1].sqrt().times(.2*level).plus(1);
  case "reinvest"->n(on?2:1);case "capsule"->n(1+.1*level);case "engine"->n(on?10:0);case "steady"->n(1+.25*level);
  case "soil"->n(1+.2*level*Math.floor(mastery()/5.0));case "hands"->n(2*level);case "pipeline"->n(.01*level);case "lookahead"->n(on&&mastery()>=10?1.25:1);
  case "brightideas"->n(on?1+.05*count(1):1);case "selfsufficient"->n(on?1-Math.min(.4,.005*mastery()):1);case "diversity"->n(on?1+.1*different(1):1);
  case "oldforest"->n(on?1.025:1);case "overclock"->n(1+.25*level);case "gilded"->s.amount[2].sqrt().times(on?.1:0).plus(1);
  case "evergreen"->n(on?1+.1*victories():1);case "wideroots"->s.amount[3].sqrt().times(on?.1:0).plus(1);case "rooftop"->n(on?5:0);
  case "archives"->n(on?1+.1*Math.sqrt(log(s.lifetime[0])):1);case "orchard"->n(on?1.04:1);case "overflow"->n(on?20:0);
  case "firstnotes"->n(1+.5*level);case "beds"->n(5*level);case "methods"->n(2*level);case "measure"->n(1+.2*level*projectStrength());
  case "experiment"->n(on?2:1);case "observation"->n(on?1+.15*log(steadyRate()):1);case "grant"->n(on?1+.2*victories()*projectStrength():1);
  case "nightshift"->n(Math.min(1,.75+.05*level));case "fastclock"->n(Math.max(12,30-2*level));case "secondlook"->n(on?1+.05*mastery()*projectStrength():1);
  case "twosteps"->n(on?2:1);case "wisdom"->n(1.5).pow(level);case "headstart"->n(50*level*level);case "review"->n(on?1+.04*different(1)*projectStrength():1);
  case "controlled"->n(on?5:3);case "practical"->n(on?1:0);case "breakthrough"->n(on?1.05:1);
  case "spark"->n(1+level);case "return"->n(2).pow(level);case "papermemory"->n(on?2:1);case "faststart"->n(on?5:1);
  case "scholarship"->n(on?1:0);case "years"->s.everResets[1].times(on?.1:0).plus(1);case "secondwind"->n(on?1+.25*victories():1);
  case "multipurpose"->n(on?.05:0);case "clockmemory"->n(on?1:0);case "oldroots"->n(1+level);case "ledger"->n(1+.5*level);
  case "sleeper"->n(on?24:8);case "projects"->n(on?1.2:1);case "masterykeep"->n(on?1.5:1.65);case "momentum"->n(on?1+.01*different(0):1);
  case "heirlooms"->n(2).pow(on?Math.floor(victories()/5.0):0);case "goldpipeline"->n(on?.002:0);case "gentle"->n(on?2:1);
  case "newgame"->n(5).pow(level);case "openlab"->n(on?5:0);case "irreplaceable"->n(on?3:1);case "ascendingmastery"->n(1+.1*s.highestMastery*level);
  case "fieldmanual"->n(on?100:0);case "stabilize"->n(on?20:0);case "deepresearch"->on?s.bestReset[0]:Z;case "reservoir"->n(on?10:1);
  case "inheritance"->n(1+.2*level);case "astral"->n(on?1.08:1);case "elastic"->n(2*level);case "fastfactory"->n(on?.25:1);
  case "timelibrary"->n(on?48:8);case "prometheus"->n(on?1+.5*s.trialWins[3]:1);
  default->n(on?1:0);
 });}
 private BigDouble v(String id){return value(get(id));}

 public List<Step> breakdown(){
  ArrayList<Step> out=new ArrayList<>();
  BigDouble base=n(1+lv("shoots"));
  out.add(new Step("Base income","1 + Green shoots levels",base));
  BigDouble upgrades=O;
  for(String id:new String[]{"room","roots","crew","fertile","longgame","savings","weather","dividend","soil","diversity","evergreen","gilded","wideroots"}){
   if(s.activeTrial==0&&id.equals("crew")||s.activeTrial==1&&id.equals("dividend"))continue;
   BigDouble factor=v(id);upgrades=clean(upgrades.times(factor));if(has(id))out.add(new Step(get(id).name(),get(id).formula(),factor));
  }
  double power=v("oldforest").toDouble();upgrades=clean(upgrades.pow(power));if(has("oldforest"))out.add(new Step("Old forest power","Combined Grove bonus ^ 1.025",n(power)));
  BigDouble result=clean(base.times(upgrades));
  BigDouble mastery=n(1+.1*mastery());result=clean(result.times(mastery));out.add(new Step("Mastery","1 + 0.1 × Mastery level",mastery));
  BigDouble research=s.activeTrial==1?O:s.resets[0].times(2).plus(1).times(v("firstnotes"));result=clean(result.times(research));out.add(new Step("Rebirth multiplier","(1 + 2 × rebirths) × A lasting bargain; applied after normal upgrades",research));
  BigDouble prestige=s.resets[1].times(49).plus(1).times(v("return")).times(v("spark")).times(v("faststart"));prestige=clean(prestige.pow(v("astral").toDouble()));result=clean(result.times(prestige));out.add(new Step("Prestige multiplier","(1 + 49 × Prestiges) × permanent Prestige upgrades; applied after Rebirth",prestige));
  BigDouble ascension=s.resets[2].times(999).plus(1).times(v("newgame")).times(v("inheritance"));result=clean(result.times(ascension));out.add(new Step("Ascension multiplier","(1 + 999 × Ascensions) × permanent Ascension upgrades; applied after Prestige",ascension));
  BigDouble trials=n(1+.25*victories()),landmarks=n(1+.05*milestones());result=clean(result.times(trials).times(landmarks).times(s.legacyBoost).times(flight()));
  out.add(new Step("Trial medals","1 + 0.25 × trial victories",trials));out.add(new Step("Lifetime milestones","1 + 0.05 × milestones",landmarks));if(s.legacyBoost>1)out.add(new Step("Legacy seeds","Bonus carried over from the old game",n(s.legacyBoost)));out.add(new Step("Elytra Flight","1 + 0.005 × best pipes",flight()));
  double finalPower=v("orchard").toDouble();result=clean(result.pow(finalPower));if(has("orchard"))out.add(new Step("Impossible orchard","Prior income ^ 1.04",n(finalPower)));
  double limit=80+v("overflow").toDouble()+v("stabilize").toDouble(),retained=.85+(has("overflow")?.05:0);
  BigDouble before=result;result=clean(soft(result,limit,retained));out.add(new Step("Production slowdown","Above 1e"+limit+", extra gain is raised to "+retained,result.div(before.plus(1e-300))));out.add(new Step("Steady Emeralds / second","Result",result));return out;
 }
 public BigDouble steadyRate(){return breakdown().getLast().value();}
 public double period(){return Math.max(8,v("fastclock").toDouble()-(has("clockmemory")?4:0));}
 public double burstSeconds(){return has("engine")?10*v("overclock").toDouble():0;}
 public BigDouble rate(){return clean(steadyRate().times(1+burstSeconds()/period()));}
 public List<Step> productionBreakdown(){ArrayList<Step> steps=new ArrayList<>(breakdown());if(has("engine"))steps.add(new Step("Living engine average","1 + burst income-seconds / cycle seconds",n(1+burstSeconds()/period())));steps.add(new Step("Average Emeralds / second","Steady income × average burst bonus",rate()));return steps;}
 public BigDouble xpRate(){if(!has("mastery"))return Z;BigDouble rate=v("steady").times(v("experiment")).times(v("brightideas")).times(v("archives")).times(v("heirlooms")).times(v("wisdom")).times(v("oldroots")).times(v("ascendingmastery"));if(has("observation"))rate=rate.times(v("observation"));return clean(rate.times(flight()));}

 public BigDouble requirement(int layer){return clean(n(switch(layer){case 0->RESEARCH_NEED;case 1->PRESTIGE_NEED;default->ASCENSION_NEED;}).div(layer==1?v("gentle"):O));}
 public BigDouble resetGain(int layer){if(!boardOpen(layer+1))return Z;BigDouble progress=layer==0?s.amount[0]:s.run[layer];if(progress.lt(requirement(layer)))return Z;BigDouble gain=progress.div(requirement(layer)).sqrt();
  if(layer==0){gain=gain.times(v("reinvest")).times(v("grant")).times(v("secondlook")).times(v("review")).times(v("years")).times(v("capsule")).times(v("lookahead")).times(v("ledger")).times(flight());gain=clean(gain.pow(v("breakthrough").toDouble())).plus(v("scholarship")).plus(v("openlab"));}
  else if(layer==1)gain=gain.times(v("secondwind")).times(v("momentum")).times(flight());
  else gain=gain.times(v("prometheus")).times(flight());return clean(gain.floor());
 }
 public BigDouble researchPerSecond(){if(!has("pipeline"))return Z;BigDouble payout=resetGain(0);if(has("deepresearch"))payout=payout.max(s.bestReset[0]);return clean(payout.times(.01/60));}
 public BigDouble prestigePerSecond(){if(!has("goldpipeline"))return Z;BigDouble payout=resetGain(1);if(has("reservoir"))payout=payout.max(s.bestReset[1]);return clean(payout.times(.002/60).times(v("reservoir")));}

 public boolean buy(Node n,int quantity){if(!available(n))return false;int batch=quantity<0?200:Math.min(100,Math.max(1,quantity));boolean bought=false;for(int i=0;i<batch&&s.levels[n.index()]<cap(n);i++){BigDouble price=cost(n);if(s.amount[n.board()].lt(price))break;s.amount[n.board()]=clean(s.amount[n.board()].minus(price));s.levels[n.index()]++;bought=true;}
  if(bought){for(int b=1;b<4;b++)if(boardOpen(b))s.boards[b]=true;s.notice=n.name()+" purchased";updateChapter();}return bought;
 }
 public boolean canAuto(int board){return board==0?(has("clockwork")||has("quiethelper")||has("factory")):board==1&&(has("autopilot")||has("factory"));}
 public boolean canAutoReset(int layer){return switch(layer){case 0->has("assistant");case 1->has("portal");default->has("worldtree");};}
 private void buySome(int board,int limit){for(int pass=0;pass<limit;pass++){Node best=null;double bestScore=Double.POSITIVE_INFINITY;for(Node n:board(board)){if(!available(n)||s.levels[n.index()]>=cap(n))continue;BigDouble price=cost(n);if(s.amount[board].lt(price))continue;double score=price.eq(0)?-10000:price.log10();if(n.kind().equals("UNLOCK")&&s.levels[n.index()]==0)score-=3;if(board==0&&s.smartBuying&&has("budget")){Preview p=preview(n);BigDouble extra=p.after.minus(p.before);if(extra.gt(0))score=price.div(extra).log10();else if(!n.kind().equals("UNLOCK"))score+=1;}if(score<bestScore){best=n;bestScore=score;}}if(best==null)break;buy(best,1);}}
 public void referencePurchases(){for(int b=0;b<4;b++)buySome(b,b==0?3:2);}
 public void advance(double seconds,boolean active){if(!Double.isFinite(seconds)||seconds<=0)return;seconds=Math.min(3600,seconds);
  BigDouble steady=steadyRate(),research=researchPerSecond(),prestige=prestigePerSecond(),xp=xpRate(),potentialResearch=resetGain(0);double period=period();
  BigDouble earned=steady.times(seconds);if(has("engine")){s.cycleClock+=seconds;int bursts=(int)(s.cycleClock/period);if(bursts>0){s.cycleClock-=bursts*period;earned=clean(earned.plus(steady.times(burstSeconds()*bursts)));if(has("multipurpose"))credit(1,potentialResearch.times(.05*bursts));}}
  credit(0,earned);credit(1,research.times(seconds));credit(2,prestige.times(seconds));s.xp=clean(s.xp.plus(xp.times(seconds)));s.highestMastery=Math.max(s.highestMastery,mastery());s.runSeconds+=seconds;s.playSeconds+=seconds;if(active)owner.activeSeconds+=seconds;owner.totalSeconds+=seconds;
  if(s.activeTrial>=0){int trial=s.activeTrial;double window=trial==3?Math.min(seconds,Math.max(0,180-s.trialSeconds)):seconds;s.trialEarned=clean(s.trialEarned.plus(earned.times(window/seconds)));s.trialSeconds+=seconds;if(s.trialEarned.gte(s.trialGoal))finishTrial(trial);else if(trial==3&&s.trialSeconds>=180){s.activeTrial=-1;s.trialResult="Sunrise passed. Improve your Grove and try again.";}}
  s.automationClock+=seconds;double interval=has("fastfactory")?.25:1;if(s.automationClock>=interval){s.automationClock%=interval;int batch=has("twosteps")?2:1;if(s.autoBuy&&canAuto(0))buySome(0,batch);if(s.autoResearch&&canAuto(1))buySome(1,batch);}
  if(s.activeTrial<0)for(int layer=2;layer>=0;layer--)if(s.autoReset[layer]&&canAutoReset(layer)&&resetGain(layer).gte(s.autoTargets[layer])){reset(layer);break;}
  updateChapter();
 }
 private void credit(int currency,BigDouble amount){amount=clean(amount);s.amount[currency]=clean(s.amount[currency].plus(amount));s.lifetime[currency]=clean(s.lifetime[currency].plus(amount));s.run[currency]=clean(s.run[currency].plus(amount));}
 public double offline(double elapsed){double efficiency=has("sleeper")?1:Math.min(1,.75+.05*lv("nightshift"));double hours=has("timelibrary")?48:has("sleeper")?24:8+lv("nightshift");double seconds=Math.min(Math.max(0,Double.isFinite(elapsed)?elapsed:0),hours*3600)*efficiency;for(double remaining=seconds;remaining>0;remaining-=30)advance(Math.min(30,remaining),false);s.offlineSeconds+=seconds;return seconds;}

 public boolean reset(int layer){BigDouble gain=resetGain(layer);if(gain.lt(1))return false;double clock=s.cycleClock;
  for(int currency=0;currency<=layer;currency++){s.amount[currency]=Z;s.run[currency]=Z;}
  for(Node n:NODES)if(n.board()<=layer)s.levels[n.index()]=0;
  for(int lower=0;lower<layer;lower++)s.resets[lower]=Z;s.resets[layer]=clean(s.resets[layer].plus(1));s.everResets[layer]=clean(s.everResets[layer].plus(1));s.bestReset[layer]=s.bestReset[layer].max(gain);credit(layer+1,gain);
  s.amount[0]=clean(v("headstart").min(requirement(0).times(.25)));s.xp=Z;s.cycleClock=0;s.runSeconds=0;s.activeTrial=-1;
  s.notice=CURRENCIES[layer+1]+" +"+fmt(gain)+". Your lasting upgrades make rebuilding faster.";s.history.addFirst(s.notice+" / "+String.format(Locale.ROOT,"%.2fh",s.playSeconds/3600));while(s.history.size()>60)s.history.removeLast();updateChapter();return true;
 }
 public String resetLoss(int layer){return switch(layer){case 0->"All Emeralds, Grove upgrades and Mastery XP. Rebirth, Prestige and Ascension upgrades stay. Unlocked areas, lifetime records, trial medals and flight record stay.";case 1->"All Emeralds, Rebirth Seals, Grove/Rebirth upgrades, lower reset counts and Mastery XP. Prestige and Ascension upgrades stay. Unlocked areas and lifetime records stay.";default->"All Emeralds, Seals, Prestige, their upgrades, lower reset counts and Mastery XP. Only Ascension upgrades, unlocked areas and lifetime records stay.";};}
 public GroveEngine resetPreview(int layer){AscensionState copy=owner.copy();copy.grove=sCopy();GroveEngine result=new GroveEngine(copy);if(result.resetGain(layer).lt(1)){if(layer==0)result.s.amount[0]=result.requirement(0);else result.s.run[layer]=result.requirement(layer);}result.reset(layer);return result;}
 private GroveState sCopy(){return AscensionStore.JSON.fromJson(AscensionStore.JSON.toJson(s),GroveState.class);}

 public int trialCap(int trial){return trial==3?5:has("controlled")?5:3;}
 public BigDouble trialGoal(int trial){return BigDouble.pow10((trial==0?6:trial==1?8:trial==2?5:20)+(trial==3?5:3)*s.trialWins[trial]);}
 public boolean startTrial(int trial){if(trial<0||trial>3||s.activeTrial>=0||!has("trials")||trial==3&&!has("prometheus")||s.trialWins[trial]>=trialCap(trial))return false;for(Node node:NODES)if(node.board()==0&&!node.permanent())s.levels[node.index()]=0;s.amount[0]=Z;s.run[0]=Z;s.xp=Z;s.runSeconds=0;s.cycleClock=0;s.activeTrial=trial;s.trialSeconds=0;s.trialEarned=Z;s.trialGoal=trialGoal(trial);s.trialResult="Trial started. Rebuild under its special rule.";return true;}
 private void finishTrial(int trial){s.trialWins[trial]++;s.activeTrial=-1;if(has("practical"))credit(1,n(1+Math.floor(log(s.trialGoal)/6)));if(has("fieldmanual"))s.xp=clean(s.xp.plus(100*s.trialWins[trial]*s.trialWins[trial]));s.trialResult="Trial complete! Permanent Emerald bonus is now ×"+fmt(n(1+.25*victories()));s.notice=s.trialResult;}
 public static final String[] TRIAL_NAMES={"No crew required","Independent study","A small team","Race the sunrise"};
 public static final String[] TRIAL_RULES={"Grove crew's multiplier is disabled.","Research production bonuses and discounts are disabled.","Ordinary Grove upgrades can only reach level 1.","Reach the goal within 180 seconds."};

 public Preview preview(Node node){int old=s.levels[node.index()];BigDouble wallet=s.amount[node.board()],price=cost(node),before=rate();boolean afford=wallet.gte(price);String current=effectText(node);BigDouble after;String next;
  try{if(old<cap(node)){s.levels[node.index()]++;if(afford)s.amount[node.board()]=clean(wallet.minus(price));}after=rate();next=effectText(node);}
  finally{s.levels[node.index()]=old;s.amount[node.board()]=wallet;}
  return new Preview(current,next,before,after,price,afford);
 }
 public String effectText(Node n){int level=s.levels[n.index()];BigDouble value=value(n);return switch(n.id()){
  case "seed"->level>0?"First paths opened":"Opens the first paths";case "shoots"->"+"+fmt(value)+" base Emeralds/s";case "firstnotes"->"Rebirth multiplier ×"+fmt(value);case "spark"->"Prestige multiplier ×"+fmt(value);case "inheritance"->"Ascension multiplier ×"+fmt(value);
  case "beds","hands"->"Green shoots cap: "+cap(get("shoots"));case "methods"->"Grove crew cap: "+cap(get("crew"));case "rooftop"->"Mastery upgrade cap: "+cap(get("fertile"));case "advanced"->"First notes cap: "+cap(get("firstnotes"));case "elastic"->"+"+fmt(value)+" repeatable levels";
  case "capsule","lookahead","ledger"->"Rebirth payout x"+fmt(value);case "wisdom","oldroots","ascendingmastery"->"Mastery XP x"+fmt(value);
  case "nightshift"->fmt(value.times(100))+"% offline efficiency";case "sleeper","timelibrary"->fmt(value)+" offline hours";
  case "fastclock"->fmt(value)+" seconds per burst";case "engine"->fmt(value)+" income-seconds per burst";case "pipeline","goldpipeline","multipurpose"->fmt(value.times(100))+"% payout";
  case "headstart"->fmt(value)+" starting Emeralds";case "controlled"->fmt(value)+" trial tiers";
  case "overflow","stabilize"->"Slowdown +"+fmt(value)+" decades";case "measure"->"Grove prices ÷"+fmt(value);case "selfsufficient"->"Grove prices ×"+fmt(value);case "masterykeep","gentle"->"Requirement growth ×"+fmt(value);case "fastfactory"->fmt(value)+"s automation interval";
  case "papermemory","irreplaceable"->"Rebirth prices / "+fmt(value);case "faststart"->"Prestige multiplier x"+fmt(value);case "openlab"->"+"+fmt(value)+" Seals / rebirth";
  case "deepresearch"->"Best payout: "+fmt(value);case "fieldmanual"->fmt(value)+" × tier² XP";case "scholarship"->"+"+fmt(value)+" Research / conversion";
  default->n.kind().equals("UNLOCK")||n.kind().equals("AUTOMATION")||n.id().equals("clockmemory")||n.id().equals("practical")||n.id().equals("worldtree")?(level>0?"Unlocked":"Locked"):"×"+fmt(value);
 };}
 public static String fmt(BigDouble value){return format(value,false).replaceAll("\\.00(?=$|[A-Za-z])","");}
 public void updateChapter(){int chapter=boardOpen(3)?4:boardOpen(2)?3:boardOpen(1)?2:has("branching")?1:0;if(has("worldtree"))chapter=5;s.chapter=Math.max(s.chapter,chapter);owner.highestMaterial=Math.max(owner.highestMaterial,Math.min(9,s.chapter));}
}
