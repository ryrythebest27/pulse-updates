package ultrafps.pulse.phone.apps.autopets;

import java.time.LocalDate;
import java.util.*;

public final class AutoPetsState {
    public static final Set<String> FEATS=Set.of("first_win","arena_clear","max_level","summoner","comeback","all_five","collector","daily_clear","perfect");
    public static final String[] THEMES={"Meadow","Copper Canyon","Crystal Night","Sunrise"};
    public static final class Record {public String id,dailyKey,result;public int trophies,round,score,emReward;public boolean won,rewarded;public long at;}
    public int version=1,runs,wins,bestTrophies,bestScore,theme;
    public HashSet<String> seen=new HashSet<>(),achievements=new HashSet<>();
    public TreeMap<String,Integer> dailyBest=new TreeMap<>();
    public ArrayList<Record> history=new ArrayList<>();
    public AutoPetsRun run;
    public PetDuelState duels=new PetDuelState();
    public static boolean uuid(String text){try{return text!=null&&UUID.fromString(text).toString().equals(text);}catch(IllegalArgumentException e){return false;}}
    public static boolean date(String text){try{return LocalDate.parse(text).toString().equals(text);}catch(Exception e){return false;}}
    public static long dailySeed(LocalDate day){long n=0xcbf29ce484222325L;for(char c:("block-auto-pets:"+day).toCharArray()){n^=c;n*=0x100000001b3L;}return n;}
    public boolean themeUnlocked(int index){return index>=0&&index<THEMES.length&&(index==0||index==1&&runs>=3||index==2&&wins>=1||index==3&&wins>=3);}
    public boolean start(LocalDate day,long seed){if(run!=null&&!run.finished())return false;run=new AutoPetsRun(UUID.randomUUID().toString(),day==null?seed:dailySeed(day),day==null?"":day.toString());runs=Math.min(1000000,runs+1);sync(0);return true;}
    public void sync(long now){
        if(run==null)return;seen.addAll(run.seen);achievements.addAll(run.markers);if(seen.size()>=20)achievements.add("collector");bestTrophies=Math.max(bestTrophies,run.trophies);
        if(!run.finished()||history.stream().anyMatch(r->r.id.equals(run.id)))return;
        Record r=new Record();r.id=run.id;r.dailyKey=run.dailyKey;r.result=run.result;r.trophies=run.trophies;r.round=run.round;r.won=run.phase.equals("won");r.score=run.trophies*1000+run.lives*100+Math.max(0,31-run.round)*10;r.at=Math.max(0,now);history.addFirst(r);while(history.size()>40)history.removeLast();bestScore=Math.max(bestScore,r.score);
        if(r.won)wins=Math.min(1000000,wins+1);if(!r.dailyKey.isEmpty()){dailyBest.merge(r.dailyKey,r.score,Math::max);while(dailyBest.size()>366)dailyBest.pollFirstEntry();}
    }
    public void validate(){
        if(version!=1||runs<0||runs>1000000||wins<0||wins>runs||bestTrophies<0||bestTrophies>10||bestScore<0||bestScore>20000||theme<0||theme>=THEMES.length||seen==null||!PetCatalog.PETS.keySet().containsAll(seen)||achievements==null||!FEATS.containsAll(achievements)||dailyBest==null||dailyBest.size()>366||history==null||history.size()>40)throw new IllegalArgumentException("Invalid Auto Pets profile");
        for(var e:dailyBest.entrySet())if(!date(e.getKey())||e.getValue()==null||e.getValue()<0||e.getValue()>20000)throw new IllegalArgumentException("Invalid daily arena record");
        HashSet<String> ids=new HashSet<>();for(Record r:history)if(r==null||!uuid(r.id)||!ids.add(r.id)||r.dailyKey==null||!r.dailyKey.isEmpty()&&!date(r.dailyKey)||r.result==null||r.result.length()>140||r.trophies<0||r.trophies>10||r.round<1||r.round>30||r.score<0||r.score>20000||r.at<0||r.emReward<0||r.emReward>100)throw new IllegalArgumentException("Invalid arena history");
        if(duels==null)throw new IllegalArgumentException("Missing contact duel state");duels.validate();if(run!=null)run.validate();
    }
}
