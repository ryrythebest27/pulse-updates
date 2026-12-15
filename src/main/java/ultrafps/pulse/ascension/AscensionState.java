package ultrafps.pulse.ascension;
import io.github.ad417.BreakInfinity.BigDouble;
import java.util.*;
public final class AscensionState {
 public GroveState grove;
 public int questTier=-1;public double questElapsed,questDuration;public BigDouble questGoal=Numbers.Z,questEarned=Numbers.Z;public int[] questWins=new int[10];public String questOutcome="Choose a production challenge";
 public int schema=1,bestFlight,cosmetic,highestMaterial;public long savedAt=System.currentTimeMillis();
 public double activeSeconds,totalSeconds;public boolean scientific,autoBuy=true;public int theme;public double opacity=.94,scale=1;
 public BigDouble[] amount=new BigDouble[10],lifetime=new BigDouble[10],run=new BigDouble[10],resets=new BigDouble[6],everResets=new BigDouble[6],points=new BigDouble[6];
 public BigDouble[] charge={Numbers.Z,Numbers.Z,Numbers.Z,Numbers.Z,Numbers.Z,Numbers.Z};
 public boolean[] unlocked=new boolean[10],resetAuto=new boolean[6];public int[][] levels=new int[10][20],resetLevels=new int[6][15];
 public ArrayList<String> history=new ArrayList<>();
 public AscensionState(){Arrays.fill(amount,Numbers.Z);Arrays.fill(lifetime,Numbers.Z);Arrays.fill(run,Numbers.Z);Arrays.fill(resets,Numbers.Z);Arrays.fill(everResets,Numbers.Z);Arrays.fill(points,Numbers.Z);unlocked[0]=true;}
 public int count(int tier){return Arrays.stream(levels[Math.clamp(tier,0,9)]).sum();}
 public int resetLevel(int u){int n=0;for(int[] a:resetLevels)n+=a[u];return n;}
 public int milestoneCount(){int n=0;for(int r=0;r<10;r++)n+=milestones(r);return n;}
 public int milestones(int r){return (int)Math.min(12,Numbers.log(lifetime[r])/2);}
 public AscensionState copy(){return new com.google.gson.Gson().fromJson(new com.google.gson.Gson().toJson(this),AscensionState.class);}
 public void sanitize(){AscensionState defaults=new AscensionState();questTier=Math.clamp(questTier,-1,9);questGoal=Numbers.clean(questGoal);questEarned=Numbers.clean(questEarned);if(questWins==null||questWins.length!=10)questWins=new int[10];for(int q=0;q<10;q++)questWins[q]=Math.clamp(questWins[q],0,10000);if(!Double.isFinite(questElapsed)||!Double.isFinite(questDuration)||questDuration<0||questDuration>3600)questTier=-1;if(charge==null||charge.length!=6)charge=defaults.charge;if(amount==null||amount.length!=10)amount=defaults.amount;if(lifetime==null||lifetime.length!=10)lifetime=defaults.lifetime;if(run==null||run.length!=10)run=defaults.run;if(resets==null||resets.length!=6)resets=defaults.resets;if(everResets==null||everResets.length!=6)everResets=defaults.everResets;if(points==null||points.length!=6)points=defaults.points;if(unlocked==null||unlocked.length!=10)unlocked=defaults.unlocked;if(resetAuto==null||resetAuto.length!=6)resetAuto=defaults.resetAuto;
 if(levels==null||levels.length!=10)levels=defaults.levels;if(resetLevels==null||resetLevels.length!=6)resetLevels=defaults.resetLevels;
 for(BigDouble[] a:new BigDouble[][]{amount,lifetime,run,resets,everResets,points,charge})for(int i=0;i<a.length;i++)a[i]=Numbers.clean(a[i]);
 for(int r=0;r<10;r++){if(levels[r]==null||levels[r].length!=20)levels[r]=new int[20];for(int u=0;u<20;u++)levels[r][u]=Math.clamp(levels[r][u],0,u==15?1:20);}
 for(int r=0;r<6;r++){if(resetLevels[r]==null||resetLevels[r].length!=15)resetLevels[r]=new int[15];for(int u=0;u<15;u++)resetLevels[r][u]=Math.clamp(resetLevels[r][u],0,u==1||u==9?1:u==13?6:20);}
 bestFlight=Math.clamp(bestFlight,0,1000000);highestMaterial=Math.clamp(highestMaterial,0,9);theme=Math.clamp(theme,0,4);opacity=Double.isFinite(opacity)?Math.clamp(opacity,.35,1):.94;scale=Double.isFinite(scale)?Math.clamp(scale,.6,1.5):1;activeSeconds=Double.isFinite(activeSeconds)?Math.max(0,activeSeconds):0;totalSeconds=Double.isFinite(totalSeconds)?Math.max(0,totalSeconds):0;unlocked[0]=true;if(history==null)history=new ArrayList<>();while(history.size()>200)history.removeFirst();if(grove!=null)grove.sanitize();}
}

