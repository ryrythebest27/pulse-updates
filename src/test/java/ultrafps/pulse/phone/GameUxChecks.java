package ultrafps.pulse.phone;

import java.util.*;import java.time.LocalDate;import java.net.*;import java.nio.file.*;import com.google.gson.*;
import ultrafps.pulse.phone.apps.*;import ultrafps.pulse.phone.apps.autopets.*;

/** Regressions for pre-start flags, accepted guesses, legacy arenas and visual-only feedback. */
public final class GameUxChecks {
 private static int checks;private static final Gson JSON=new Gson();
 private static void check(boolean okay,String text){if(!okay)throw new AssertionError(text);checks++;}
 public static void main(String[] args)throws Exception{
  for(int seed=0;seed<500;seed++){
   int first=seed%81;MinesweeperState s=new MinesweeperState(9,9,10,seed);for(int n=0;n<81;n++)if((n+seed)%4==0)s.flag(n);s.flagged[first]=true;s.validate();s=JSON.fromJson(JSON.toJson(s),MinesweeperState.class);s.validate();
   check(s.reveal(first)&&s.started&&s.revealed[first],"A preflagged first reveal opens after save/reload");
   for(int n=0;n<81;n++)if(Math.abs(n%9-first%9)<=1&&Math.abs(n/9-first/9)<=1)check(!s.flagged[n]&&!s.mines[n]&&s.revealed[n],"Guaranteed-safe opening cannot stay trapped under starter flags");
   for(int n=0;n<81&&!s.finished;n++)if(!s.revealed[n]){s.flagged[n]=true;int before=s.revealCount;check(!s.reveal(n)&&s.flagged[n]&&s.revealCount==before,"Started boards keep normal flag protection");break;}
   s.validate();
   FriendBoardSession peer=new FriendBoardSession(UUID.randomUUID().toString(),"mines","1111111111","2222222222",seed);
   check(peer.apply(UUID.randomUUID().toString(),peer.host,"flag",first),"Contact can flag before generation");check(peer.apply(UUID.randomUUID().toString(),peer.guest,"reveal",first),"Other contact can establish a safe first reveal");peer.validate();String expected=JSON.toJson(peer.mines());var restored=JSON.fromJson(JSON.toJson(peer),FriendBoardSession.class);restored.validate();check(expected.equals(JSON.toJson(restored.mines())),"Cooperative replay and portable reload derive the same flag-cleared opening");
  }
  FriendBoardSession historical=new FriendBoardSession(UUID.randomUUID().toString(),"mines","1111111111","2222222222",71);historical.minesRules=0;historical.validate();
  check(historical.apply(UUID.randomUUID().toString(),historical.host,"flag",40),"Legacy history starter flag");
  check(historical.apply(UUID.randomUUID().toString(),historical.guest,"reveal",41),"Legacy history opens a neighboring tile");
  check(historical.mines().flagged[40]&&!historical.mines().revealed[40],"Historical starter flag retains its original board state");
  check(historical.apply(UUID.randomUUID().toString(),historical.host,"flag",40)&&historical.apply(UUID.randomUUID().toString(),historical.guest,"reveal",40),"Historical unflag/reveal sequence remains legal");
  JsonObject savedHistory=JSON.toJsonTree(historical).getAsJsonObject();savedHistory.remove("minesRules");var loadedHistory=JSON.fromJson(savedHistory,FriendBoardSession.class);loadedHistory.validate();check(JSON.toJson(historical.mines()).equals(JSON.toJson(loadedHistory.mines())),"Pre-update history without version field replays identically");
  check(WordDictionary.words().containsAll(List.of("waqfs","vozhd","glent","brick","jumpy")),"Published valid obscure Wordle guesses are accepted");
  WordPuzzleState puzzle=new WordPuzzleState();puzzle.day(LocalDate.of(2026,12,15));check(puzzle.guess("waqfs","stone",WordDictionary.words())&&puzzle.guess("vozhd","stone",WordDictionary.words()),"New accepted guesses commit through the actual puzzle model");puzzle.validate();
  try(var old=new URLClassLoader(new URL[]{Path.of("dist/pulse-5.32.0+26.3.jar").toUri().toURL()},ClassLoader.getPlatformClassLoader())){var method=old.loadClass("ultrafps.pulse.phone.apps.WordDictionary").getMethod("answer",LocalDate.class);for(int d=0;d<3660;d++){LocalDate day=LocalDate.of(2020,1,1).plusDays(d);check(WordDictionary.answer(day).equals(method.invoke(null,day)),"Existing daily answers and streak progress are stable");}}
  AutoPetsRun modern=new AutoPetsRun(UUID.randomUUID().toString(),55,"");check(modern.rulesVersion==1,"New arena opts into researched shop rules");for(int round=1;round<=12;round++){modern.round=round;check(modern.regularSlots()==(round>=9?5:round>=5?4:3),"Shop slot unlocks match turns 5/9");}
  modern.round=1;modern.team[0]=new Pet("pebble_pup",modern.nextUid++);modern.team[1]=new Pet("pebble_pup",modern.nextUid++);modern.team[0].attack=10;modern.team[1].attack=20;modern.team[1].xp=3;check(modern.combine(1,0)&&modern.team[0].attack==21&&modern.team[0].xp==4,"Higher-level merge keeps best stats plus one and all copy XP");modern.fight();modern.battle.outcome="draw";modern.lives=10;modern.trophies=0;modern.continueRun();check(modern.gold==10,"Unused gold does not create automatic interest in new arenas");modern.validate();
  JsonObject oldSave=JSON.toJsonTree(modern).getAsJsonObject();oldSave.remove("rulesVersion");AutoPetsRun legacy=JSON.fromJson(oldSave,AutoPetsRun.class);legacy.round=4;check(legacy.rulesVersion==0&&legacy.regularSlots()==4,"Pre-update saves retain their original shop slots");legacy.gold=9;legacy.fight();legacy.battle.outcome="draw";legacy.lives=10;legacy.trophies=0;legacy.continueRun();check(legacy.gold==13,"Legacy saved economy is not silently reset or nerfed");legacy.validate();
  long[] time={1000};GameFeedback f=new GameFeedback(()->time[0]);String model=JSON.toJson(modern);f.impact("enemy","−8",140,200,java.awt.Color.RED);time[0]+=40;check(f.active()&&Math.abs(f.recoil("enemy"))>0,"Hit has bounded visible recoil");GameFeedback.reducedMotion=true;check(f.recoil("enemy")==0&&f.flash("enemy")>0,"Reduced motion keeps a readable static hit indication");GameFeedback.reducedMotion=false;time[0]+=2000;check(!f.active()&&f.recoil("enemy")==0,"Feedback expires without a timer or gameplay delay");check(model.equals(JSON.toJson(modern)),"Presentation does not alter the saved model or battle replay");
  System.out.println("ALL "+checks+" GAME UX CHECKS PASSED");
 }
}
