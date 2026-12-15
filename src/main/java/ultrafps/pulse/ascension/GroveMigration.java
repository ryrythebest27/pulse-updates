package ultrafps.pulse.ascension;

import java.nio.file.*;
import static ultrafps.pulse.ascension.Numbers.*;

/** Converts an old material save once, while preserving its full original profile. */
public final class GroveMigration {
 public static void prepareBackup(Path path)throws java.io.IOException {
  Path archive=path.resolveSibling(path.getFileName()+".before-grove.json");
  if(Files.isRegularFile(path)&&!Files.exists(archive))Files.copy(path,archive);
 }
 public static boolean initialize(AscensionState owner){
  if(owner.grove!=null){owner.grove.sanitize();return false;}
  GroveState state=new GroveState();owner.grove=state;state.autoBuy=true;state.autoResearch=true;
  boolean played=owner.totalSeconds>60||owner.highestMaterial>0||owner.lifetime[0].gt(0);
  if(!played)return true;
  double resets=0;for(var count:owner.everResets)resets+=Math.min(1000,count.toDouble());
  state.legacyBoost=1+Math.min(2,.12*owner.highestMaterial+.03*Math.sqrt(resets));
  double earned=0;for(var total:owner.lifetime)earned=Math.max(earned,log(total));
  state.amount[0]=n(Math.min(5000,10*earned+100*owner.highestMaterial));state.lifetime[0]=state.amount[0];state.run[0]=state.amount[0];
  set(state,"seed");state.playSeconds=owner.totalSeconds;
  if(owner.highestMaterial>=3){set(state,"branching");set(state,"mastery");state.xp=n(100);}
  if(owner.highestMaterial>=5||owner.everResets[0].gte(1)){
   set(state,"study");set(state,"branching");state.boards[1]=true;state.amount[1]=n(Math.min(40,2*Math.max(0,owner.highestMaterial-4)+2*Math.sqrt(resets)));state.lifetime[1]=state.amount[1];state.run[1]=state.amount[1];
  }
  if(owner.everResets[1].gte(1)){
   set(state,"permit");state.boards[2]=true;state.amount[2]=n(Math.min(20,2*owner.everResets[1].toDouble()));state.lifetime[2]=state.amount[2];state.run[2]=state.amount[2];
  }
  if(owner.everResets[2].gte(1)){
   set(state,"ascenddoor");state.boards[3]=true;state.amount[3]=n(Math.min(3,owner.everResets[2].toDouble()));state.lifetime[3]=state.amount[3];
  }
  owner.questTier=-1;state.notice="Old progress archived. Legacy seeds give ×"+GroveEngine.fmt(n(state.legacyBoost))+" income in the rebuilt Grove.";
  new GroveEngine(owner).updateChapter();return true;
 }
 private static void set(GroveState s,String id){s.levels[GroveDefs.get(id).index()]=1;}
 private GroveMigration(){}
}
