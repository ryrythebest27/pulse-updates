package ultrafps.pulse.phone;
import ultrafps.pulse.phone.apps.rhythm.*;import com.google.gson.Gson;import java.util.*;import java.nio.file.*;import javax.sound.sampled.*;import java.io.*;
public final class RhythmChecks {
 private static final Gson JSON=new Gson();private static int checks;private static void yes(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}private static void reject(Runnable f,String why){boolean failed=false;try{f.run();}catch(IllegalArgumentException e){failed=true;}yes(failed,why);}
 public static void main(String[] args)throws Exception{
  yes(RushSongs.ALL.size()==4,"Four complete original compositions");
  for(var song:RushSongs.ALL.values())for(int difficulty=0;difficulty<3;difficulty++){
   RushSession s=new RushSession(song.id(),difficulty,77,0);s.play();int previous=-1;for(var n:s.notes){yes(n.ms()>=previous,"Ordered chart");previous=n.ms();s.release(n.lane());yes(s.press(n.lane(),n.ms()),"Perfect chart hit");}
   s.advance(s.durationMs);s.validate();yes(s.perfect==s.notes.size()&&s.miss==0&&s.ghosts==0&&s.accuracy()==100&&s.rank().equals("SS"),"Every chart can be perfectly completed");
   var replay=RushSession.replay(song.id(),difficulty,77,0,s.taps);yes(replay.score==s.score&&replay.maxCombo==s.maxCombo,"Timing replay reproduces score exactly");
   var raw=JSON.fromJson(JSON.toJson(s),RushSession.class);raw.validate();yes(raw.score==s.score&&Arrays.equals(raw.grades,s.grades),"Completed chart saves exactly");
   var profile=new RhythmState();profile.session=raw;profile.finish(raw,1);profile.finish(raw,2);profile.validate();yes(profile.history.size()==1&&profile.best.size()==1,"Result and best score idempotent");
  }
  for(int offset:new int[]{-200,-50,100,250}){RushSession s=new RushSession("lantern",1,1,offset);s.play();for(var n:s.notes){s.release(n.lane());s.press(n.lane(),n.ms()-offset);}s.advance(s.durationMs);var r=RushSession.replay(s.song,s.difficulty,s.seed,offset,s.taps);yes(r.score==s.score&&r.perfect==s.perfect,"Calibrated hit replay exact");}
  RushSession held=new RushSession("lantern",0,1,0);held.play();var n=held.notes.getFirst();yes(held.press(n.lane(),n.ms()),"First press accepted");int score=held.score;yes(!held.press(n.lane(),n.ms()+1)&&held.score==score,"Held key cannot score again");held.release(n.lane());yes(!held.press(n.lane(),n.ms()+10)&&held.score==score,"Rapid duplicate press ignored");
  held.pause();int position=held.position;held.advance(held.durationMs);yes(held.position==position&&held.phase.equals("paused"),"Pause prevents clock and misses advancing");held=JSON.fromJson(JSON.toJson(held),RushSession.class);held.play();held.release(n.lane());yes(!held.press(n.lane(),n.ms()+20)&&held.score==score,"Saved pause preserves anti-mash timing");
  RushSession miss=new RushSession("copper",2,1,0);miss.play();miss.advance(miss.durationMs);yes(miss.miss==miss.notes.size()&&miss.accuracy()==0&&miss.rank().equals("D"),"Unplayed notes become misses");
  RushSession ghost=new RushSession("lantern",0,5,0);ghost.play();for(int t=0;t<500;t+=70){ghost.release(0);ghost.press(0,t);}yes(ghost.ghosts>0&&ghost.score==0&&ghost.combo==0,"Ghost taps cannot mint score");
  RushSession good=new RushSession("amethyst",0,1,0);good.play();var first=good.notes.getFirst();good.press(first.lane(),first.ms()+130);yes(good.good==1&&good.perfect==0,"Good window measured in audio milliseconds");
  RushSession great=new RushSession("sunrise",0,1,0);great.play();var f=great.notes.getFirst();great.press(f.lane(),f.ms()+70);yes(great.great==1,"Great window exact");
  RushSession boundary=new RushSession("lantern",0,1,0);boundary.play();var a=boundary.notes.getFirst();yes(boundary.press(a.lane(),a.ms()+180),"Last good boundary inclusive");
  var practice=RushSession.practice("User supplied",220,300,2,1,0);practice.validate();yes(practice.notes.size()>1800&&practice.notes.size()<3000,"Long fast practice grids bounded and playable");
  RushDuelState.Invite invite=new RushDuelState.Invite();invite.id=UUID.randomUUID().toString();invite.host="1111111111";invite.guest="2222222222";invite.song="copper";invite.difficulty=1;invite.seed=4;invite.expires=1;invite.validate();RushSession duel=new RushSession(invite.song,1,4,0);duel.play();for(var note:duel.notes){duel.release(note.lane());duel.press(note.lane(),note.ms());}duel.advance(duel.durationMs);var performance=RushDuelState.Performance.from(duel);yes(performance.verify(invite).score==duel.score,"Contact score independently verified");performance.score++;reject(()->performance.verify(invite),"Forged score rejected");
  Random random=new Random(531);for(int trial=0;trial<120;trial++){RushSession s=new RushSession("sunrise",trial%3,trial,trial%2==0?70:0);s.play();for(var note:s.notes){s.release(note.lane());s.press(note.lane(),Math.max(s.position,note.ms()-s.offset+random.nextInt(101)-50));}s.advance(s.durationMs);var r=RushSession.replay(s.song,s.difficulty,s.seed,s.offset,s.taps);yes(r.score==s.score&&r.maxCombo==s.maxCombo&&r.miss==s.miss,"Jittered replay exact "+trial);s.validate();}
  for(var song:RushSongs.ALL.values()){
   byte[] pcm=RushSynth.render(song.id(),8);yes(pcm.length==8*RushSynth.RATE*4,"Exact stereo audio length");long energy=0,changes=0;int peak=0,previous=0;for(int i=0;i<pcm.length;i+=4){int v=(short)((pcm[i]&255)|(pcm[i+1]<<8));energy+=(long)v*v;peak=Math.max(peak,Math.abs(v));if(Math.abs(v-previous)>4)changes++;previous=v;}yes(peak>4000&&peak<32768&&Math.sqrt(energy/(8.0*RushSynth.RATE))>500&&changes>10000,"Layered non-silent, non-clipping music "+song.id());
   if(args.length>0){Path file=Path.of(args[0]).resolve(song.id()+"-preview.wav");Files.createDirectories(file.getParent());AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(pcm),new AudioFormat(RushSynth.RATE,16,2,true,false),pcm.length/4),AudioFileFormat.Type.WAVE,file.toFile());}
  }
  System.out.println("REDSTONE RUSH CHECKS="+checks+" PASS; no audio devices or microphone opened");
 }
}
