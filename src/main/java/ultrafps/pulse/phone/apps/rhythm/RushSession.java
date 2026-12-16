package ultrafps.pulse.phone.apps.rhythm;
import java.util.*;
/** Audio-time scoring. No frame-rate dependence and no score for keyboard repeat or ghost taps. */
public final class RushSession {
 public static final int WINDOW=180;
 public static final class Tap {public int lane,ms;public Tap(){}Tap(int lane,int ms){this.lane=lane;this.ms=ms;}}
 public String id,song,source="",phase="paused",duelId="";public int difficulty,durationMs,position,score,combo,maxCombo,perfect,great,good,miss,ghosts,offset;public long seed;
 public ArrayList<RushChart.Note> notes=new ArrayList<>();public byte[] grades;public short[] errors;public ArrayList<Tap> taps=new ArrayList<>();
 private transient boolean[] held=new boolean[4];private transient int[] lastTap={-1000,-1000,-1000,-1000};
 public RushSession(){}
 public RushSession(String song,int difficulty,long seed,int offset){this.id=UUID.randomUUID().toString();this.song=song;this.difficulty=difficulty;this.seed=seed;this.offset=offset;notes=RushChart.original(song,difficulty,seed);durationMs=(int)Math.ceil(RushSongs.get(song).duration()*1000);init();}
 public static RushSession practice(String title,int bpm,int seconds,int difficulty,long seed,int offset){RushSession s=new RushSession();s.id=UUID.randomUUID().toString();s.song="practice:"+title;s.difficulty=difficulty;s.seed=seed;s.offset=offset;s.durationMs=seconds*1000;s.notes=RushChart.practice(bpm,seconds,difficulty,seed);s.init();return s;}
 private void init(){grades=new byte[notes.size()];errors=new short[notes.size()];Arrays.fill(errors,Short.MAX_VALUE);}
 public void play(){if(!phase.equals("complete")){phase="playing";Arrays.fill(held(),false);lastTap=new int[]{-1000,-1000,-1000,-1000};for(Tap t:taps)lastTap[t.lane]=Math.max(lastTap[t.lane],t.ms+offset);}}
 public void pause(){if(phase.equals("playing"))phase="paused";Arrays.fill(held(),false);}
 private boolean[] held(){if(held==null)held=new boolean[4];return held;}
 public void release(int lane){if(lane>=0&&lane<4)held()[lane]=false;}
 public boolean press(int lane,int audioMs){
  if(lane<0||lane>=4||!phase.equals("playing")||held()[lane]||audioMs<0||audioMs<position)return false;held()[lane]=true;if(lastTap==null)lastTap=new int[]{-1000,-1000,-1000,-1000};int time=audioMs+offset;
  if(time<0||time<lastTap[lane]+65||taps.size()>=4000)return false;advance(audioMs);if(phase.equals("complete"))return false;lastTap[lane]=time;taps.add(new Tap(lane,audioMs));int best=-1,distance=WINDOW+1;
  for(int i=0;i<notes.size();i++)if(grades[i]==0&&notes.get(i).lane()==lane){int delta=Math.abs(notes.get(i).ms()-time);if(delta<distance){best=i;distance=delta;}if(notes.get(i).ms()>time+WINDOW)break;}
  if(best<0){ghosts++;combo=0;score=Math.max(0,score-100);return false;}
  int grade=distance<=45?1:distance<=90?2:3;grades[best]=(byte)grade;errors[best]=(short)(time-notes.get(best).ms());combo++;maxCombo=Math.max(maxCombo,combo);int base=grade==1?1000:grade==2?700:400;score+=base+base*Math.min(combo,100)/200;if(grade==1)perfect++;else if(grade==2)great++;else good++;return true;
 }
 public void advance(int audioMs){if(!phase.equals("playing"))return;position=Math.clamp(Math.max(position,audioMs),0,durationMs);int at=position+offset;for(int i=0;i<notes.size();i++)if(grades[i]==0&&notes.get(i).ms()<at-WINDOW){grades[i]=4;miss++;combo=0;}if(position>=durationMs){for(int i=0;i<notes.size();i++)if(grades[i]==0){grades[i]=4;miss++;}combo=0;phase="complete";}}
 public double accuracy(){return (perfect+great*.7+good*.4)*100/Math.max(1,judged()+ghosts);}
 public int judged(){return perfect+great+good+miss;}
 public String rank(){double a=accuracy();return a>=99.5?"SS":a>=95?"S":a>=90?"A":a>=80?"B":a>=65?"C":"D";}
 public static boolean uuid(String id){try{return id!=null&&UUID.fromString(id).toString().equals(id);}catch(IllegalArgumentException invalid){return false;}}
 public RushSession copy(){RushSession s=new RushSession();s.id=id;s.song=song;s.source=source;s.phase=phase;s.duelId=duelId;s.difficulty=difficulty;s.durationMs=durationMs;s.position=position;s.score=score;s.combo=combo;s.maxCombo=maxCombo;s.perfect=perfect;s.great=great;s.good=good;s.miss=miss;s.ghosts=ghosts;s.offset=offset;s.seed=seed;s.notes=new ArrayList<>(notes);s.grades=grades.clone();s.errors=errors.clone();for(Tap t:taps)s.taps.add(new Tap(t.lane,t.ms));s.lastTap=lastTap==null?null:lastTap.clone();return s;}
 public static RushSession replay(String song,int difficulty,long seed,int offset,List<Tap> taps){RushSession s=new RushSession(song,difficulty,seed,offset);s.play();int previous=-1;for(Tap t:taps){if(t==null||t.lane<0||t.lane>3||t.ms<previous||t.ms<0||t.ms>s.durationMs+250)throw new IllegalArgumentException("Invalid rhythm replay");previous=t.ms;s.release(t.lane);s.press(t.lane,t.ms);}s.advance(s.durationMs);return s;}
 public void validate(){
  if(!uuid(id)||song==null||song.length()>180||source==null||source.length()>256||!song.startsWith("practice:")&&!RushSongs.ALL.containsKey(song)||phase==null||!Set.of("paused","playing","complete").contains(phase)||duelId==null||!duelId.isEmpty()&&!uuid(duelId)||difficulty<0||difficulty>2||durationMs<1000||durationMs>600000||position<0||position>durationMs||score<0||score>5000000||combo<0||combo>3000||maxCombo<combo||maxCombo>3000||offset< -250||offset>250||notes==null||notes.isEmpty()||notes.size()>3000||grades==null||grades.length!=notes.size()||errors==null||errors.length!=notes.size()||taps==null||taps.size()>4000)throw new IllegalArgumentException("Invalid rhythm save");
  int[] count=new int[5];int previous=-1;for(int i=0;i<notes.size();i++){var n=notes.get(i);if(n==null||n.lane()<0||n.lane()>3||n.ms()<previous||n.ms()>durationMs||grades[i]<0||grades[i]>4||grades[i]>0&&grades[i]<4&&Math.abs((int)errors[i])>WINDOW)throw new IllegalArgumentException("Invalid saved note");previous=n.ms();count[grades[i]]++;}if(count[1]!=perfect||count[2]!=great||count[3]!=good||count[4]!=miss||ghosts<0||ghosts>4000)throw new IllegalArgumentException("Rhythm totals mismatch");
  previous=-1;for(Tap t:taps)if(t==null||t.lane<0||t.lane>3||t.ms<0||t.ms<previous||t.ms>durationMs+250)throw new IllegalArgumentException("Invalid tap record");else previous=t.ms;if(phase.equals("complete")&&(count[0]!=0||position!=durationMs))throw new IllegalArgumentException("Incomplete rhythm result");
 }
}

