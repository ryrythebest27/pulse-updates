package ultrafps.pulse.ascension;

import io.github.ad417.BreakInfinity.BigDouble;
import java.util.*;
import static ultrafps.pulse.ascension.Numbers.*;

/** The rebuilt game's progression; legacy fields remain in the outer save for migration. */
public final class GroveState {
 public int version=1,chapter,activeTrial=-1,highestMastery;
 public int[] levels=new int[GroveDefs.NODES.size()],trialWins=new int[4];
 public LinkedHashMap<String,Integer> upgrades=new LinkedHashMap<>();
 public BigDouble[] amount={Z,Z,Z,Z},lifetime={Z,Z,Z,Z},run={Z,Z,Z,Z};
 public BigDouble[] resets={Z,Z,Z},everResets={Z,Z,Z},bestReset={Z,Z,Z};
 public BigDouble[] autoTargets={n(5),n(2),n(1)};
 public boolean[] boards={true,false,false,false},autoReset=new boolean[3];
 public boolean autoBuy,autoResearch,smartBuying;
 public BigDouble xp=Z,trialEarned=Z,trialGoal=Z;
 public double runSeconds,cycleClock,automationClock,trialSeconds,playSeconds,offlineSeconds;
 public double legacyBoost=1;
 public String notice="Your first Emerald is already growing.",trialResult="Choose a trial when the Field Station opens.";
 public ArrayList<String> history=new ArrayList<>();

 public void sanitize(){
  GroveState defaults=new GroveState();
  if(levels==null||levels.length!=GroveDefs.NODES.size())levels=levels==null?defaults.levels:Arrays.copyOf(levels,GroveDefs.NODES.size());
  for(int i=0;i<levels.length;i++)levels[i]=Math.clamp(levels[i],0,200);
  if(upgrades==null)upgrades=new LinkedHashMap<>();for(GroveDefs.Node node:GroveDefs.NODES){int level=levels[node.index()];if(level>0)upgrades.put(node.id(),level);else upgrades.remove(node.id());}
  amount=cleanArray(amount,4);lifetime=cleanArray(lifetime,4);run=cleanArray(run,4);resets=cleanArray(resets,3);everResets=cleanArray(everResets,3);bestReset=cleanArray(bestReset,3);
  if(autoTargets==null||autoTargets.length!=3)autoTargets=defaults.autoTargets;for(int i=0;i<3;i++)autoTargets[i]=clean(autoTargets[i]).max(O);
  if(boards==null||boards.length!=4)boards=defaults.boards;boards[0]=true;
  if(autoReset==null||autoReset.length!=3)autoReset=defaults.autoReset;
  if(trialWins==null||trialWins.length!=4)trialWins=new int[4];for(int i=0;i<4;i++)trialWins[i]=Math.clamp(trialWins[i],0,20);
  activeTrial=Math.clamp(activeTrial,-1,3);xp=clean(xp);trialEarned=clean(trialEarned);trialGoal=clean(trialGoal);
  runSeconds=finite(runSeconds);cycleClock=finite(cycleClock);automationClock=finite(automationClock);trialSeconds=finite(trialSeconds);playSeconds=finite(playSeconds);offlineSeconds=finite(offlineSeconds);
  legacyBoost=Double.isFinite(legacyBoost)?Math.clamp(legacyBoost,1,5):1;highestMastery=Math.clamp(highestMastery,0,200);chapter=Math.clamp(chapter,0,9);
  if(history==null)history=new ArrayList<>();while(history.size()>60)history.removeLast();
 }
 public void restoreLevels(){if(levels==null||levels.length!=GroveDefs.NODES.size())levels=levels==null?new int[GroveDefs.NODES.size()]:Arrays.copyOf(levels,GroveDefs.NODES.size());if(upgrades!=null&&!upgrades.isEmpty())for(GroveDefs.Node node:GroveDefs.NODES){Integer value=upgrades.get(node.id());levels[node.index()]=value==null?0:Math.clamp(value,0,200);}}
 private static double finite(double value){return Double.isFinite(value)?Math.max(0,value):0;}
 private static BigDouble[] cleanArray(BigDouble[] values,int size){if(values==null||values.length!=size)values=values==null?new BigDouble[size]:Arrays.copyOf(values,size);for(int i=0;i<size;i++)values[i]=clean(values[i]);return values;}
}
