package ultrafps.pulse.phone.apps.doom;

import java.time.LocalDate;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Permanent discoveries and records survive defeat, retirement, updates and new runs. */
public final class DungeonState {
    public static final class Record {
        public String id,dailyKey,result;public int hero,ascension,floors,rooms,score,emReward;public boolean won,rewarded;public long at;
    }
    public int version=1,runs,wins,bestClear,unlockedAscension;
    public HashSet<String> achievements=new HashSet<>(),cardsSeen=new HashSet<>(),relicsSeen=new HashSet<>();
    public ArrayList<Record> history=new ArrayList<>();
    public DungeonRun run;
    public boolean heroUnlocked(int hero){return hero>=0&&hero<4&&(hero<3||wins>0);}
    public boolean start(int hero,int ascension,LocalDate daily,long seed){
        if(!heroUnlocked(hero)||ascension<0||ascension>unlockedAscension||run!=null&&!run.finished())return false;
        if(daily!=null){hero=0;ascension=0;seed=dailySeed(daily);}
        run=new DungeonRun(UUID.randomUUID().toString(),seed,hero,ascension,daily!=null?3:bestClear,daily==null?"":daily.toString());runs=Math.min(100000,runs+1);sync(0);return true;
    }
    public static long dailySeed(LocalDate date){long value=0xcbf29ce484222325L;for(byte b:("dungeon-of-doom:"+date).getBytes(StandardCharsets.UTF_8)){value^=b&255;value*=0x100000001b3L;}return value;}
    public void retire(long now){if(run!=null&&!run.finished()){run.finish(false,"Retired the expedition");sync(now);}}
    public void sync(long now){
        if(run==null)return;achievements.addAll(run.markers);cardsSeen.addAll(run.seenCards);relicsSeen.addAll(run.seenRelics);bestClear=Math.max(bestClear,run.bossesCleared);
        if(!run.finished()||history.stream().anyMatch(r->r.id.equals(run.id)))return;
        Record record=new Record();record.id=run.id;record.hero=run.hero;record.ascension=run.ascension;record.dailyKey=run.dailyKey;record.floors=run.bossesCleared;record.rooms=run.rooms;record.won=run.phase.equals("won");record.score=run.score();record.at=Math.max(0,now);record.result=run.result;history.add(0,record);while(history.size()>40)history.removeLast();
        if(record.won){wins=Math.min(100000,wins+1);unlockedAscension=Math.max(unlockedAscension,Math.min(20,run.ascension+1));}
    }
    public void validate(){
        if(version!=1||runs<0||runs>100000||wins<0||wins>runs||bestClear<0||bestClear>3||unlockedAscension<0||unlockedAscension>20||achievements==null||achievements.size()>30||cardsSeen==null||relicsSeen==null||history==null||history.size()>40||!DungeonCatalog.CARDS.keySet().containsAll(cardsSeen)||!DungeonCatalog.RELICS.keySet().containsAll(relicsSeen))throw new IllegalArgumentException("Invalid dungeon progress");
        if(!DungeonCatalog.FEATS.containsAll(achievements))throw new IllegalArgumentException("Invalid dungeon achievement");
        HashSet<String> ids=new HashSet<>();for(Record r:history)if(r==null||!ultrafps.pulse.phone.apps.FriendBoardSession.uuid(r.id)||!ids.add(r.id)||r.hero<0||r.hero>3||r.ascension<0||r.ascension>20||r.floors<0||r.floors>3||r.rooms<0||r.rooms>24||r.score<0||r.score>10000000||r.at<0||r.result==null||r.result.length()>120||r.dailyKey==null||r.emReward<0||r.emReward>150)throw new IllegalArgumentException("Invalid dungeon record");
        if(run!=null)run.validate();
    }
}
