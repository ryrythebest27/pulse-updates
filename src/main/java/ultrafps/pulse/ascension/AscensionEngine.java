package ultrafps.pulse.ascension;
import java.util.*;
import io.github.ad417.BreakInfinity.BigDouble;
import static ultrafps.pulse.ascension.Numbers.*;
import static ultrafps.pulse.ascension.AscensionDefs.*;
public final class AscensionEngine {
 public final AscensionState s;public AscensionEngine(AscensionState state){s=state;}
 public record Step(String label,String formula,BigDouble value){}
 public int lv(int r,int u){return s.levels[r][u];}
 public boolean available(int r,int u){int p=required(u);return s.unlocked[r]&&(p<0||lv(r,p)>=1);}
 public double strength(int r){return 1+.015*lv(r,10)+.05*s.resetLevel(12);}
 public BigDouble effect(int r,int u,int level){double l=level*strength(r);int previous=Math.max(0,r-1);return clean(switch(u){
 case 0->n(1+.25*l);case 1->n(1+.20*l);case 2->r==7?n(1+.12*l*log(rate(6))):n(1+.15*l*s.count(previous));
 case 3->n(1+.12*l*s.milestones(previous));case 4->s.amount[previous].div(Math.max(1,GATES[r])*100).plus(1).pow(.5).times(.02*l).plus(1);
 case 5->n(1+.20*l*Math.floor(s.count(previous)/10.0));case 6->n(1+.004*l*s.resets[0].toDouble());case 7->n(1+.2*l*s.count(7));
 case 8->n(1+.06*l*s.milestoneCount());case 9->n(Math.max(2,4-.05*level));case 10->n(1+.015*level);
 case 11->n(1+.0025*level);case 12->BigDouble.pow10(2*level);case 13->n(Math.min(.95,.7+.01*level));case 14->n(1+.1*level);
 case 15->n(level>0?1:0);case 16->n(100).pow(level);case 17->n(1+.005*level);case 18->n(1+Math.min(.08,.0002*l*log(s.lifetime[r])));default->n(1+.1*l*s.milestones(r));});}
 public String formula(int r,int u){String prev=RES[Math.max(0,r-1)];return switch(u){
 case 0->"1 + .25*L*strength";case 1->"1 + .20*L*strength";case 2->r==7?"1 + .12L*strength*log10(1+Redstone production/s)":"1 + .15L*strength*"+prev+" upgrade levels";
 case 3->"1 + .12*L*strength*"+prev+" milestones";case 4->"1 + .02L*strength*sqrt(1+"+prev+"/(100*discovery cost))";
 case 5->"1 + .20*L*strength*floor("+prev+" levels/10)";case 6->"1 + .004L*strength*Rebirths";case 7->"1 + .2L*strength*Diamond levels";
 case 8->"1 + .06L*strength*resource milestones";case 9->"Cost growth = max(2,4-.05L)";case 10->"Strength of ordinary effects = 1+.015L";case 11->"Resource multiplier exponent = 1+.0025L";
 case 12->"Softcap threshold x10^(2L)";case 13->"Softcap power = min(.95,.70+.01L)";case 14->"Conversion yield x(1+.10L)";case 15->"L>=1: automatic purchases for this resource";
 case 16->"After reset: retain min(old stock,100^L)";case 17->"Reset strength x(1+.005L)";case 18->"Final exponent = 1+min(.08,.0002L*strength*log10(lifetime+1))";default->r==0?"Dirt -> Stone exchange x(1+.1L*strength*milestones)":"Earlier-resource gains x(1+.1L*strength*milestones)";};}
 public BigDouble ratesBase(int r){return n(Math.pow(.8,r));}
 public BigDouble layer(int i,int r){double power=1+s.resetLevel(2)*.2;if(i==1)power=1+s.resetLevel(3)*.2;for(int j=0;j<10;j++)power*=1+.005*lv(j,17);
 double coefficient=i==0?(r==8?.5:0):i==1?(r==7||r==8?.3:0):i==2?(r>=4&&r<=8?.6:0):Math.pow(2,i-2);
 BigDouble result=s.resets[i].times(coefficient*power).plus(1);return clean(result.times(1+.5*s.resetLevels[i][0]));}
 public List<Step> breakdown(int r){ArrayList<Step> list=new ArrayList<>();if(!s.unlocked[r])return list;BigDouble value=ratesBase(r);list.add(new Step("Base generation","0.8^tier per second",value));
 BigDouble milestones=n(1+.05*s.milestones(r));value=value.times(milestones);list.add(new Step("Permanent material milestones","1 + .05*milestones",milestones));
 BigDouble upgrades=O;for(int u=0;u<=8;u++){BigDouble e=effect(r,u,lv(r,u));upgrades=clean(upgrades.times(e));list.add(new Step(NAMES[r][u],formula(r,u),e));}
 double resourceExponent=effect(r,11,lv(r,11)).toDouble();upgrades=clean(upgrades.pow(resourceExponent));list.add(new Step("Resource exponent","resource multipliers ^ "+resourceExponent,n(resourceExponent)));value=clean(value.times(upgrades));
 BigDouble cross=O;for(int higher=r+1;higher<10;higher++)if(s.unlocked[higher])cross=cross.times(1+.03*log(s.amount[higher])).times(effect(higher,19,lv(higher,19)));list.add(new Step("Higher material support","product[(1+.03 log10(balance+1))*network]",cross));value=clean(value.times(cross));
 int highest=-1;for(int i=0;i<6;i++)if(s.everResets[i].gte(1))highest=i;BigDouble heritage=n(highest<0?1:Math.pow(1.5,highest+1));value=clean(value.times(heritage));list.add(new Step("Permanent recovery milestone","1.5^(highest reset reached+1)",heritage));
 for(int i=0;i<6;i++){BigDouble m=layer(i,r);value=clean(value.times(m));list.add(new Step(LAYERS[i],"(1 + layer coefficient*current resets*strength)*(1+.5 Momentum)",m));}
 BigDouble iron=r!=4&&s.unlocked[4]?n(1+.02*s.count(4)):O;value=clean(value.times(iron));list.add(new Step("Iron infrastructure","1 + .02*Iron upgrade levels (other materials)",iron));BigDouble quests=n(1+.25*Math.sqrt(s.questWins[r]));value=clean(value.times(quests));list.add(new Step("Quest medals","1 + .25*sqrt(material quest wins)",quests));BigDouble flight=n(1+.005*s.bestFlight);value=clean(value.times(flight));list.add(new Step("Elytra record","1 + .005*best pipes",flight));
 double exponent=effect(r,18,lv(r,18)).toDouble()+.002*s.resetLevel(4);value=clean(value.pow(exponent));list.add(new Step("Final exponent","all prior production ^ "+exponent,n(exponent)));
 double threshold=12+2*lv(r,12)+3*s.resetLevel(14),power=Math.min(.98,effect(r,13,lv(r,13)).toDouble()+.01*s.resetLevel(11));BigDouble before=value;value=clean(soft(value,threshold,power));list.add(new Step("Softcap","if gain>10^"+threshold+": 10^threshold*(gain/10^threshold)^"+power,value.div(before.plus(1e-300))));list.add(new Step("Final / second","Result of the ordered calculation",value));return list;}
 public BigDouble rate(int r){var b=breakdown(r);return b.isEmpty()?Z:b.getLast().value;}
 public BigDouble[] rates(){BigDouble[] a=new BigDouble[10];for(int r=0;r<10;r++)a[r]=rate(r);return a;}
 public BigDouble cost(int r,int u){double scale=effect(r,9,lv(r,9)).toDouble();return clean(n(12).times(BigDouble.pow10(u*.38)).times(n(scale).pow(lv(r,u)+.9*lv(r,u)*lv(r,u))).div(1+.2*s.resetLevel(5)));}
 public int maxLevel(int r,int u){return u==15?1:20;}public int maxResetLevel(int u){return u==1||u==9?1:u==13?6:20;}
 public boolean buy(int r,int u,int quantity){if(!available(r,u))return false;boolean bought=false;int cap=quantity<0?20:Math.min(100,quantity);for(int i=0;i<cap&&lv(r,u)<maxLevel(r,u);i++){BigDouble c=cost(r,u);if(s.amount[r].lt(c))break;s.amount[r]=clean(s.amount[r].minus(c));s.levels[r][u]++;bought=true;}return bought;}
 public BigDouble discoveryCost(int r){return n(GATES[r]).div(1+.3*s.resetLevel(6));}
 public boolean unlock(int r){if(r<=0||r>9||s.unlocked[r]||!s.unlocked[r-1]||s.amount[r-1].lt(discoveryCost(r))||r==1&&!AscensionGuide.foundationComplete(s))return false;s.amount[r-1]=clean(s.amount[r-1].minus(discoveryCost(r)));s.unlocked[r]=true;s.highestMaterial=Math.max(s.highestMaterial,r);return true;}
 public void advance(double seconds,boolean active){if(!Double.isFinite(seconds)||seconds<=0)return;seconds=Math.min(seconds,86400);BigDouble[] rates=rates();for(int r=0;r<10;r++){BigDouble gain=clean(rates[r].times(seconds));s.amount[r]=clean(s.amount[r].plus(gain));s.run[r]=clean(s.run[r].plus(gain));s.lifetime[r]=clean(s.lifetime[r].plus(gain));}for(int i=1;i<6;i++)if(s.everResets[i-1].gte(1))s.charge[i]=clean(s.charge[i].plus(rates[0].times(seconds)));if(s.questTier>=0){int q=s.questTier;double span=Math.min(seconds,Math.max(0,s.questDuration-s.questElapsed));s.questEarned=clean(s.questEarned.plus(rates[q].times(span)));s.questElapsed+=seconds;if(s.questEarned.gte(s.questGoal)){s.questWins[q]++;s.questOutcome=RES[q]+" quest complete! Permanent multiplier x"+format(n(1+.25*Math.sqrt(s.questWins[q])),false);s.questTier=-1;}else if(s.questElapsed>=s.questDuration){s.questOutcome="Challenge ended. Upgrade your production and try again.";s.questTier=-1;}}s.totalSeconds+=seconds;if(active)s.activeSeconds+=seconds;
 if(s.autoBuy){for(int r=1;r<10;r++)if(s.everResets[0].gte(1)||s.resetLevel(9)>0)unlock(r);for(int r=0;r<10;r++)if(lv(r,15)>0||s.resetLevel(9)>0||s.milestones(r)>=4)for(int u=0;u<20;u++)buy(r,u,1);}
 for(int i=5;i>=0;i--)if(s.resetAuto[i]&&s.resetLevel(13)>i&&ready(i))reset(i);
 }
 public BigDouble resetRequirement(int i){return i==0?n(REBIRTH_GOAL).times(n(1.35).pow(Math.min(10000,s.resets[0].toDouble()))):n(RESET_NEEDS[i]).times(n(1.15).pow(Math.min(10000,s.resets[i].toDouble()))).ceil();}
 public BigDouble chargeRequirement(int i){return n(RESET_CHARGE[i]).times(n(1.5).pow(Math.min(10000,s.resets[i].toDouble())));}
 public boolean ready(int i){return i==0?s.unlocked[9]&&s.run[9].gte(resetRequirement(0)):s.resets[i-1].gte(resetRequirement(i))&&s.charge[i].gte(chargeRequirement(i));}
 public BigDouble resetGain(int i){if(!ready(i))return Z;BigDouble progress=i==0?s.run[9]:s.resets[i-1];return clean(n(1+Math.floor(Math.sqrt(log(progress.div(resetRequirement(i)))))).times(1+.05*s.resetLevels[i][2]).floor());}
 public String resetLoss(int i){return "All ten resources, resource upgrades and discoveries"+(i==0?"":"; "+String.join(", ",Arrays.copyOf(LAYERS,i))+" currencies, counts and trees")+". Keep lifetime stats, flight record, settings, history, permanent milestones, and this/higher layer's trees.";}
 public boolean startQuest(int tier,int seconds){if(s.questTier>=0||!s.unlocked[tier]||seconds<60||seconds>3600)return false;s.questTier=tier;s.questDuration=seconds;s.questElapsed=0;s.questEarned=Z;s.questGoal=clean(rate(tier).times(seconds).times(1.15+.03*s.questWins[tier]));s.questOutcome="Improve production to beat the challenge";return true;}
 public boolean reset(int i){BigDouble gain=resetGain(i);if(gain.lt(1))return false;s.questTier=-1;BigDouble[] old=s.amount.clone();int[][] previous=new int[10][];for(int r=0;r<10;r++)previous[r]=s.levels[r].clone();
 for(int c=0;c<=i;c++)s.charge[c]=Z;
 for(int lower=0;lower<i;lower++){s.resets[lower]=s.resetLevels[i][14]>0&&s.resets[lower].gte(1)?O:Z;s.points[lower]=Z;Arrays.fill(s.resetLevels[lower],0);}
 int keep=Math.min(20,2*s.resetLevel(8));boolean discoveries=s.resetLevel(1)>0;
 for(int r=0;r<10;r++){s.amount[r]=Z;s.run[r]=Z;for(int u=0;u<20;u++)s.levels[r][u]=Math.min(previous[r][u],keep);s.unlocked[r]=r==0||discoveries&&s.unlocked[r]||s.milestones(r)>=12;if(s.unlocked[r]&&previous[r][16]>0)s.amount[r]=old[r].lt(n(100).pow(previous[r][16]))?old[r]:n(100).pow(previous[r][16]);}
 s.resets[i]=clean(s.resets[i].plus(1));s.everResets[i]=clean(s.everResets[i].plus(1));s.points[i]=clean(s.points[i].plus(gain));s.history.add(0,LAYERS[i]+" +"+format(gain,true)+" at "+String.format(java.util.Locale.ROOT,"%.2f",s.totalSeconds/3600)+"h");while(s.history.size()>200)s.history.removeLast();return true;}
 public boolean resetUpgradeAvailable(int i,int u){return s.everResets[i].gte(1)&&(u%5==0||s.resetLevels[i][u-1]>0);}
 public BigDouble resetCost(int i,int u){return n(1+u%5).times(n(1.8).pow(s.resetLevels[i][u])).times(1+u/5);}
 public boolean buyReset(int i,int u,int count){boolean bought=false;if(!resetUpgradeAvailable(i,u))return false;for(int n=0;n<(count<0?20:Math.min(count,100))&&s.resetLevels[i][u]<maxResetLevel(u);n++){BigDouble c=resetCost(i,u);if(s.points[i].lt(c))break;s.points[i]=clean(s.points[i].minus(c));s.resetLevels[i][u]++;bought=true;}return bought;}
 public BigDouble conversionYield(int from,BigDouble amount){return clean(amount.div(1000).times(effect(from,14,lv(from,14))).times(from==0?effect(0,19,lv(0,19)):O).times(1+.25*s.resetLevel(10)));}
 public int conversionTarget(int from){return from==9?8:from+1;}
 public boolean convert(int from){if(from<0||from>9)return false;int to=conversionTarget(from);if(!s.unlocked[to]||lv(from,14)<1)return false;BigDouble spent=s.amount[from].times(.1),gain=conversionYield(from,spent);if(gain.lte(0))return false;s.amount[from]=clean(s.amount[from].minus(spent));s.amount[to]=clean(s.amount[to].plus(gain));s.lifetime[to]=clean(s.lifetime[to].plus(gain));s.run[to]=clean(s.run[to].plus(gain));return true;}
 public double offline(double elapsed){double efficiency=Math.min(1,.75+.02*s.resetLevel(7)),seconds=Math.min(Math.max(0,elapsed),28800+Math.min(57600,3600*s.resetLevel(7)));for(double remaining=seconds;remaining>0;remaining-=60)advance(Math.min(60,remaining)*efficiency,false);return seconds*efficiency;}
 public void referencePurchases(){for(int r=1;r<10;r++)unlock(r);for(int pass=0;pass<2;pass++)for(int r=0;r<10;r++)for(int u:new int[]{0,1,2,3,5,6,7,8,4,9,10,11,12,13,14,15,16,17,18,19})buy(r,u,1);for(int i=0;i<6;i++)for(int u=0;u<15;u++)buyReset(i,u,1);}
}






