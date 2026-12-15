package ultrafps.pulse.chess;
import java.nio.file.*;import java.util.*;
import ultrafps.pulse.ascension.ElytraFlight;
public final class Feature528Checks {
 static int checks;static void check(boolean pass,String name){if(!pass)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
 public static void main(String[] args)throws Exception{
  try(var engine=new StockfishEngine(Path.of(args[0]))){
   var start=new ChessPosition();for(int elo:new int[]{100,800,1600,2400,3200}){var result=engine.search(start,elo,100);check(start.find(result.best())!=null,"Stockfish returns a legal move at strength "+elo);check(start.find(StockfishEngine.choose(start,result,elo,new Random(1)))!=null,"Weakened bot policy remains legal at "+elo);}
   var mate=new ChessPosition("7k/5Q2/6K1/8/8/8/8/8 w - - 0 1");var result=engine.search(mate,0,400);check(result.mate()&&result.score()==1,"Analysis identifies a forced mate in one");check(mate.after(mate.find(result.best())).outcome().equals("White wins by checkmate"),"The suggested move actually delivers mate");
   var weak=engine.search(start,100,100);var strong=engine.search(start,3200,100);Set<String> weakMoves=new HashSet<>();for(int i=0;i<50;i++)weakMoves.add(StockfishEngine.choose(start,weak,100,new Random(i)));check(weakMoves.size()>8,"Beginner levels vary with deliberate legal mistakes");for(int i=0;i<20;i++)check(StockfishEngine.choose(start,strong,3200,new Random(i)).equals(strong.best()),"Highest level uses the engine move");
  }
  ElytraFlight a=new ElytraFlight(new Random(42)),b=new ElytraFlight(new Random(42));a.flap();b.flap();for(int i=0;i<30;i++)a.update(1/60.0);for(int i=0;i<60;i++)b.update(1/120.0);check(Math.abs(a.y-b.y)<.0001,"Flight integration is independent of frame rate");check(a.speed>155,"Flight accelerates naturally with survival time");a.score=200;check(a.targetSpeed()==410,"Late-game speed has a safe finite cap");check(a.gapSize()>=108,"Late-game gaps retain a usable minimum");
  b.y=165;b.velocity=150;b.boost=0;b.flap();check(b.velocity==45,"A firework adds momentum instead of snapping to a fixed jump speed");b.update(.02);check(b.boost>0&&b.velocity<45,"Short firework thrust continues between input frames");double prior=b.y;b.update(Double.NaN);check(b.y==prior,"Invalid frame time cannot corrupt flight state");
  ElytraFlight pilot=new ElytraFlight(new Random(19));pilot.start();double last=-1;for(int i=0;i<120*600&&pilot.playing&&pilot.score<220;i++){double goal=165;for(var p:pilot.pipes)if(p.x+45>=96){goal=p.gap;break;}double wanted=Math.clamp((goal-pilot.y)*3,-180,180);if(pilot.velocity>wanted+64&&pilot.age-last>.19){pilot.flap();last=pilot.age;}pilot.update(1/120.0);}System.out.println("FLIGHT PILOT score="+pilot.score+" speed="+pilot.speed);check(pilot.score>=25,"A feedback controller can survive the accelerating course");
  System.out.println("ALL "+checks+" FEATURE 5.28 CHECKS PASSED");
 }
}
