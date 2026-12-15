package ultrafps.pulse.ascension;

import io.github.ad417.BreakInfinity.BigDouble;
import java.util.*;

/** Every node is authored once: price, prerequisites, position and player-facing math. */
public final class GroveDefs {
 public static final String[] BOARDS={"Emerald Grove","Villager Trading Hall","Prestige Terrace","Ascension Spire"};
 public static final String[] CURRENCIES={"Emeralds","Rebirth Seals","Prestige","Ascension"};
 public static final String[] SHORT={"E","R","P","A"};
 public static final int[] COLORS={0xff43c799,0xff45c9e8,0xffefbc63,0xffa796ef};
 public static final double RESEARCH_NEED=50000,PRESTIGE_NEED=10000,ASCENSION_NEED=100000;
 public record Gate(String id,int level){}
 public record Node(int index,int board,String id,String name,String description,String formula,BigDouble baseCost,double growth,int cap,float x,float y,String kind,boolean permanent,List<Gate> gates){}
 public static final ArrayList<Node> NODES=new ArrayList<>();
 private static final HashMap<String,Node> IDS=new HashMap<>();
 private static final Set<String> PERMANENT=Set.of("seed","branching","study","mastery","horizon","trials","leftwing","bench","permit","ascenddoor");
 private static void node(int b,String id,String name,String description,String formula,String price,double growth,int cap,int x,int y,String kind,String... gates){
  var requirements=new ArrayList<Gate>();for(String g:gates){String[] parts=g.split("@");requirements.add(new Gate(parts[0],parts.length==1?1:Integer.parseInt(parts[1])));}
  Node n=new Node(NODES.size(),b,id,name,description,formula,Numbers.parse(price),growth,cap,x,y,kind,PERMANENT.contains(id),List.copyOf(requirements));
  if(IDS.put(id,n)!=null)throw new IllegalStateException("Duplicate upgrade "+id);NODES.add(n);
 }
 public static Node get(String id){Node node=IDS.get(id);if(node==null)throw new IllegalArgumentException("Unknown upgrade "+id);return node;}
 public static List<Node> board(int board){return NODES.stream().filter(n->n.board==board).toList();}
 static {
  node(0,"seed","The first seed","Open the first paths. Emeralds already grow by themselves.","Base income = 1 Emerald / second","0",1,1,0,1100,"UNLOCK");
  node(0,"shoots","Green shoots","Add 1 Emerald per second for each level.","Base income + 1 × level","15",1.65,12,0,850,"GROWTH","seed");
  node(0,"room","Room to grow","Double Emerald production.","Emerald income × 2","80",1,1,-360,610,"GROWTH","shoots@2");
  node(0,"roots","Deep roots","Your other Grove purchases make this bonus stronger.","1 + 0.08 × Grove upgrade levels","250",1,1,360,610,"SYNERGY","shoots@3");
  node(0,"crew","Grove crew","Each level multiplies income by 1.2.","1.2 ^ level","400",2.5,10,-360,355,"GROWTH","room");
  node(0,"branching","Branching out","Discover the paths to the Trading Hall and Mastery.","Unlocks two new systems","1200",1,1,0,120,"UNLOCK","crew@2","roots");
  node(0,"study","The trading hall","Meet the villagers. Rebirth your Grove for Seals based on your Emerald balance.","Seals = floor(sqrt(Emerald balance / requirement) × boosts)","6000",1,1,-720,-130,"UNLOCK","branching");
  node(0,"mastery","Growing up","Gain Mastery XP automatically. Each Mastery level adds 10% income.","Mastery bonus = 1 + 0.1 × Mastery level","3500",1,1,540,120,"UNLOCK","branching");
  node(0,"fertile","Fertile ground","Mastery makes this production upgrade stronger.","1 + 0.15 × upgrade level × Mastery level","8000",3,5,900,-120,"SYNERGY","mastery");
  node(0,"longgame","The long game","Lifetime Emeralds boost income. Spending them does not remove it.","1 + 0.03 × level × log10(lifetime Emeralds + 1)","15000",4,3,-720,-390,"SPECIAL","study");
  node(0,"savings","Savings account","Keeping Emeralds in your balance gives an extra bonus.","1 + 0.1 × log10(Emerald balance + 1)","30000",1,1,-360,-390,"SPECIAL","crew@4");
  node(0,"weather","Fair weather","The longer the run, the stronger the bonus, up to double income.","1 + min(1, 0.001 × level × run seconds)","50000",4,5,900,-390,"GROWTH","fertile");
  node(0,"dividend","Research dividend","Unspent Research helps your Grove grow.","1 + 0.2 × level × sqrt(Research balance)","100000",6,3,-720,-650,"SYNERGY","longgame","firstnotes");
  node(0,"reinvest","Reinvest the findings","Double the Research earned from each conversion.","Research gain × 2","1000000",1,1,-1080,-900,"SYNERGY","dividend");
  node(0,"capsule","Time capsule","Improve the Seal payout by 10% per level before rebirthing.","Rebirth payout × (1 + 0.1 × level)","250000",5,3,-1080,-390,"MEMORY","study","leftwing");
  node(0,"engine","The living engine","Every 30 seconds, earn a burst worth 10 seconds of production.","Burst = income per second × burst seconds","2000000",1,1,0,-390,"MECHANIC","crew@5","mastery");
  node(0,"steady","Steady practice","Gain 25% more Mastery XP per level.","XP gain × (1 + 0.25 × level)","100000",3,8,540,-390,"MASTERY","mastery");
  node(0,"soil","Rich soil","Every five Mastery levels gives this upgrade another bonus.","1 + 0.2 × level × floor(Mastery / 5)","20000000",4,5,1260,-650,"SYNERGY","weather","steady@2");
  node(0,"hands","Extra hands","Raise the Green shoots level cap by two per level.","Green shoots cap + 2 × level","4000000",5,4,1260,-120,"CAP","fertile","leftwing");
  node(0,"pipeline","Research pipeline","Passively earn 1% of the current Research payout each minute.","Passive Research / minute = current payout × 0.01","1e9",1,1,-1080,-1160,"AUTOMATION","reinvest","network");
  node(0,"lookahead","Look ahead","At Mastery 10 or higher, rebirth for 25% more Seals.","Rebirth payout × 1.25 at Mastery level 10+","1e7",1,1,-1440,-650,"MEMORY","capsule");
  node(0,"brightideas","Bright ideas","Research upgrade levels improve your Mastery XP gain.","XP gain × (1 + 0.05 × Research upgrade levels)","5e7",1,1,540,-650,"SYNERGY","steady@3","observation");
  node(0,"clockwork","Clockwork grove","Unlock automatic Grove purchases.","Buy affordable Grove upgrades automatically","1e10",1,1,0,-650,"AUTOMATION","engine","bench");
  node(0,"budget","A smarter budget","Choose whether automation buys cheap upgrades or best income value.","Unlocks best-value purchasing","2e11",1,1,0,-910,"AUTOMATION","clockwork");
  node(0,"selfsufficient","Self sufficient","Mastery reduces Grove prices, up to 40% off.","Price × (1 - min(0.4, 0.005 × Mastery level))","1e12",1,1,-360,-910,"ECONOMY","savings","brightideas");
  node(0,"diversity","Different ideas","Each different Research upgrade you own improves income.","1 + 0.1 × different Research upgrades","5e12",1,1,-720,-1160,"SYNERGY","dividend","review");
  node(0,"oldforest","Old forest","Amplify your combined Grove bonus. Large industries benefit most.","Combined Grove bonus ^ 1.025","1e15",1,1,900,-1160,"SPECIAL","soil","diversity");
  node(0,"overclock","Overclocked engine","Add 25% to engine bursts per level.","Burst seconds × (1 + 0.25 × level)","1e13",7,5,360,-1160,"MECHANIC","engine","fastclock");
  node(0,"gilded","Golden foundations","Unspent Prestige boosts Emerald income.","1 + 0.1 × sqrt(Prestige balance)","1e17",1,1,-1080,-1420,"SYNERGY","diversity","permit");
  node(0,"evergreen","Evergreen contracts","Each completed trial adds another 10% income.","1 + 0.1 × trial victories","1e18",1,1,1260,-1420,"TRIAL","oldforest","trials");
  node(0,"wideroots","Roots beyond the sky","Unspent Ascension helps the Grove below it.","1 + 0.1 × sqrt(Ascension balance)","1e22",1,1,540,-1680,"SYNERGY","evergreen","ascenddoor");
  node(0,"rooftop","The sky is the limit","Add five levels to Fertile ground and Rich soil.","Two Mastery upgrade caps + 5","1e14",1,1,1620,-390,"CAP","hands@2","soil");
  node(0,"horizon","A new horizon","Open the final Grove routes.","Unlocks the upper canopy","1e23",1,1,0,-1680,"UNLOCK","gilded","oldforest");
  node(0,"archives","Forest archives","Lifetime Emeralds improve Mastery XP gain.","XP gain × (1 + 0.1 × sqrt(log10(lifetime Emeralds + 1)))","1e26",1,1,-360,-1940,"MASTERY","horizon");
  node(0,"orchard","An impossible orchard","Raise final Emerald production to a small power.","Final Emerald income ^ 1.04","1e30",1,1,360,-2200,"SPECIAL","archives","wideroots");
  node(0,"overflow","Beyond the canopy","Move the production slowdown further away and weaken it.","Slowdown starts 20 decades later; retained power + 0.05","1e34",1,1,900,-2200,"LIMIT","orchard","rooftop");

  node(1,"firstnotes","A lasting bargain","Each level adds 50% to the Rebirth multiplier. Survives ordinary rebirths.","Rebirth multiplier × (1 + 0.5 × level)","1",1.8,10,0,1000,"GROWTH");
  node(1,"beds","Bigger beds","Add five levels to Green shoots per level.","Green shoots cap + 5 × level","2",2.3,6,-360,740,"CAP","firstnotes");
  node(1,"methods","Field methods","Add two levels to the Grove crew cap per level.","Grove crew cap + 2 × level","3",2.5,4,360,740,"CAP","firstnotes");
  node(1,"measure","Measure twice","Reduce all Grove upgrade prices.","Grove prices / (1 + 0.2 × level)","4",2.2,10,-720,480,"ECONOMY","beds");
  node(1,"experiment","A longer experiment","Double automatic Mastery XP.","Mastery XP gain × 2","6",1,1,0,480,"MASTERY","firstnotes@2");
  node(1,"observation","Passive observation","Faster Emerald production now gives extra Mastery XP.","XP gain × (1 + 0.15 × log10(Emerald income + 1))","8",1,1,720,480,"MASTERY","methods");
  node(1,"trials","The field station","Open trials: rebuild with a restriction for medals that survive resets.","Trials available while owned; medals are permanent","15",1,1,-1080,220,"UNLOCK","measure","experiment");
  node(1,"grant","Proven results","Trial victories improve Research payouts.","Research gain × (1 + 0.2 × trial victories)","25",1,1,-1080,-40,"TRIAL","trials");
  node(1,"leftwing","The west wing","Open Grove payout and level-cap routes.","Unlocks three Grove routes","10",1,1,-360,220,"UNLOCK","beds@2");
  node(1,"bench","The automation bench","Open Clockwork grove and its automation route.","Unlocks Grove automation purchases","20",1,1,360,220,"UNLOCK","methods@2","experiment");
  node(1,"nightshift","Night shift","Improve offline efficiency and the hours stored while away.","Efficiency + 5% per level; storage + 1 hour per level","12",2.8,5,1080,220,"OFFLINE","observation");
  node(1,"fastclock","A faster clock","Reduce the living engine's cycle by two seconds per level.","Cycle = max(12, 30 - 2 × level) seconds","35",3,8,360,-40,"MECHANIC","bench");
  node(1,"secondlook","A second look","Mastery levels improve Research payouts.","Research gain × (1 + 0.05 × Mastery level)","60",1,1,720,-300,"SYNERGY","observation","fastclock");
  node(1,"twosteps","Two steps at once","Automatic purchases can buy two levels per pass.","Autobuy batch: 1 → 2","80",1,1,0,-300,"AUTOMATION","bench","leftwing");
  node(1,"wisdom","Store the lesson","Gain Mastery XP 1.5 times as fast per level, making rebuilding faster.","Mastery XP gain × 1.5^level","100",4,2,-720,-300,"MEMORY","leftwing","experiment");
  node(1,"headstart","A head start","Start each Research run with an Emerald reserve.","Starting Emeralds = 50 × level²","150",4,5,-360,-560,"MEMORY","wisdom");
  node(1,"assistant","Lab assistant","Unlock automatic Research conversion at your chosen payout.","Unlocks Research reset automation","250",1,1,360,-560,"AUTOMATION","twosteps","secondlook");
  node(1,"review","Peer review","Each different Research upgrade improves your next conversion.","Research gain × (1 + 0.04 × different Research upgrades)","300",1,1,-1080,-560,"SYNERGY","grant","wisdom");
  node(1,"controlled","Harder fieldwork","Open two additional tiers of each ordinary trial.","Trial tier cap: 3 → 5","500",1,1,-1440,-300,"TRIAL","grant");
  node(1,"practical","Useful discoveries","Completed trials also award Research directly.","Research reward = 1 + floor(log10(trial goal) / 6)","1000",1,1,-1440,-820,"TRIAL","controlled","review");
  node(1,"permit","The prestige permit","Open the Prestige Terrace permanently.","Prestige = floor(sqrt(run Research / requirement) × boosts)","400",1,1,0,-820,"UNLOCK","assistant","review");
  node(1,"network","A connected lab","Open the passive Research pipeline in the Grove.","Unlocks passive Research generation","1500",1,1,720,-820,"UNLOCK","assistant","nightshift@2");
  node(1,"advanced","Graduate studies","Add ten levels to First notes and Measure twice.","Two Research upgrade caps + 10","1e5",1,1,-360,-1080,"CAP","permit","measure@4");
  node(1,"breakthrough","The breakthrough","Amplify the final Research payout.","Research payout ^ 1.05","1e8",1,1,360,-1340,"SPECIAL","advanced","network");

  node(2,"spark","A fresh spark","Add 100% per level to the Prestige multiplier, after Rebirth bonuses.","Prestige multiplier × (1 + level)","1",2.5,5,0,1000,"GROWTH");
  node(2,"return","Back to work","Double Emerald production for each level.","Emerald income × 2^level","1",3,5,-360,740,"GROWTH","spark");
  node(2,"papermemory","Paper memory","Rebirth upgrades cost half as much after you Prestige.","Rebirth upgrade prices / 2","2",1,1,360,740,"MEMORY","spark");
  node(2,"faststart","Skip the warm-up","Multiply the Prestige production bonus by five for faster rebuilding.","Prestige production multiplier × 5","3",1,1,-720,480,"MEMORY","return");
  node(2,"quiethelper","A quiet helper","Grove automation stays available even without Clockwork grove.","Permanent Grove autobuyer while owned","4",1,1,0,480,"AUTOMATION","spark@2");
  node(2,"scholarship","Scholarship","Each Research conversion awards one extra Research.","Research payout + 1","5",1,1,720,480,"ECONOMY","papermemory");
  node(2,"years","Through the years","Lifetime Prestige resets strengthen Research payouts.","Research gain × (1 + 0.1 × lifetime Prestiges)","8",1,1,-1080,220,"SYNERGY","faststart");
  node(2,"secondwind","Second wind","Trial victories boost Prestige payouts.","Prestige gain × (1 + 0.25 × trial victories)","10",1,1,-360,220,"TRIAL","return@2");
  node(2,"multipurpose","Two jobs, one engine","Engine bursts also grant 5% of the current Research payout.","Research per burst = current payout × 0.05","15",1,1,360,220,"MECHANIC","quiethelper","scholarship");
  node(2,"clockmemory","Keep the clock running","Reduce the living engine cycle by another four seconds.","Engine cycle - 4 seconds, minimum 8 seconds","20",1,1,1080,220,"MEMORY","scholarship");
  node(2,"oldroots","Old roots","Gain 100% more Mastery XP per level after a reset.","Mastery XP gain × (1 + level)","25",3,4,0,-40,"MEMORY","papermemory","faststart");
  node(2,"ledger","A larger ledger","Rebirth Seal payouts increase by 50% per level.","Rebirth payout × (1 + 0.5 × level)","35",4,2,-720,-300,"MEMORY","years");
  node(2,"sleeper","The overnight train","Offline progress becomes 100% efficient for up to 24 hours.","Offline reserve = 24h at full efficiency","50",1,1,720,-300,"OFFLINE","clockmemory","oldroots");
  node(2,"autopilot","Research autopilot","Automatically buy affordable Research upgrades.","Unlocks the Research autobuyer","75",1,1,-360,-560,"AUTOMATION","ledger","quiethelper");
  node(2,"portal","The reset office","Unlock automatic Prestige at a payout you choose.","Unlocks Prestige reset automation","100",1,1,360,-560,"AUTOMATION","multipurpose","sleeper");
  node(2,"projects","Better instruments","Make Research price discounts and payouts 20% stronger.","Research project strength × 1.2","150",1,1,-1080,-560,"SYNERGY","ledger","autopilot");
  node(2,"masterykeep","Learn faster","Reduce Mastery XP requirement growth.","XP requirement growth: 1.65 → 1.5","200",1,1,1080,-560,"MASTERY","sleeper");
  node(2,"momentum","Branch momentum","Each different Grove upgrade improves Prestige payouts.","Prestige gain × (1 + 0.01 × different Grove upgrades)","300",1,1,-720,-820,"SYNERGY","projects","secondwind");
  node(2,"ascenddoor","The spire above","Open Ascension: a greater reset with its own mechanics.","Ascension = floor(sqrt(run Prestige / requirement) × boosts)","500",1,1,0,-1080,"UNLOCK","portal","momentum");
  node(2,"heirlooms","Earned heirlooms","Every five trial wins doubles Mastery XP gain.","XP gain × 2^floor(trial wins / 5)","1000",1,1,720,-820,"TRIAL","masterykeep","secondwind");
  node(2,"goldpipeline","A trickle of gold","Passively gain 0.2% of the current Prestige payout per minute.","Passive Prestige / minute = current payout × 0.002","2500",1,1,-360,-1340,"AUTOMATION","ascenddoor","autopilot");
  node(2,"gentle","A gentler climb","Halve the amount of earned Seals required to Prestige.","Prestige requirement / 2","5000",1,1,360,-1340,"ECONOMY","ascenddoor","heirlooms");

  node(3,"newgame","A new spring","Multiply Emerald production by five per level.","Emerald income × 5^level","1",4,5,0,1000,"GROWTH");
  node(3,"openlab","An open library","Every rebirth awards five extra Seals after its usual payout.","Final Rebirth Seal payout + 5","1",1,1,-360,740,"MEMORY","newgame");
  node(3,"irreplaceable","Irreplaceable notes","Divide Rebirth upgrade prices by three after Ascension.","Rebirth upgrade prices / 3","2",1,1,360,740,"MEMORY","newgame");
  node(3,"factory","The grove runs itself","Permanently enable both Grove and Research autobuyers.","Both production autobuyers stay unlocked","3",1,1,-720,480,"AUTOMATION","openlab");
  node(3,"ascendingmastery","A lasting lesson","Your best Mastery level makes learning again much faster.","Mastery XP gain × (1 + 0.1 × best Mastery × level)","5",3,5,0,480,"MASTERY","newgame@2");
  node(3,"fieldmanual","The complete field manual","Trial victories grant Mastery XP as well as their usual rewards.","Trial XP reward = 100 × completed tier²","8",1,1,720,480,"TRIAL","irreplaceable");
  node(3,"stabilize","Stable growth","Move the production slowdown twenty decades further away.","Slowdown threshold × 1e20","12",1,1,-1080,220,"LIMIT","factory");
  node(3,"deepresearch","A permanent research grant","The Research pipeline uses at least your best-ever payout.","Passive Research uses max(current payout, best payout)","20",1,1,-360,220,"MECHANIC","factory","ascendingmastery");
  node(3,"reservoir","The golden reservoir","The Prestige pipeline uses your best payout and runs ten times faster.","Passive Prestige × 10; uses best payout","30",1,1,360,220,"MECHANIC","irreplaceable","fieldmanual");
  node(3,"inheritance","Seeds from home","Add 20% per level to the Ascension multiplier, after Prestige bonuses.","Ascension multiplier × (1 + 0.2 × level)","40",4,5,1080,220,"GROWTH","fieldmanual");
  node(3,"astral","Astral lenses","Amplify the whole Prestige production multiplier.","Prestige production multiplier ^ 1.08","60",1,1,-720,-40,"SPECIAL","stabilize","deepresearch");
  node(3,"elastic","Room for everything","Add two levels per level to every other repeatable upgrade cap.","Other repeatable upgrade caps + 2 × level","80",3,4,0,-40,"CAP","deepresearch","reservoir");
  node(3,"fastfactory","An impatient factory","Automation runs four times as often.","Autobuy interval: 1s → 0.25s","120",1,1,720,-40,"AUTOMATION","reservoir","inheritance");
  node(3,"timelibrary","The time library","Store up to 48 hours of offline progress.","Offline reserve = 48 hours","200",1,1,-360,-300,"OFFLINE","astral","elastic");
  node(3,"prometheus","Race the sunrise","Unlock a timed endgame trial. Each win improves Ascension payouts.","Ascension gain × (1 + 0.5 × Sunrise wins)","350",1,1,360,-300,"TRIAL","elastic","fastfactory");
  node(3,"worldtree","The World Tree","Complete the great Grove project and open automatic Ascension.","Requires 1e40 lifetime Emeralds; Ascension auto-unlocked","5e10",1,1,0,-600,"FINALE","timelibrary","prometheus");
  for(Node n:NODES)for(Gate g:n.gates)if(!IDS.containsKey(g.id))throw new IllegalStateException("Missing prerequisite "+g.id);
 }
 private GroveDefs(){}
}
