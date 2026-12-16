package ultrafps.pulse.phone.apps.beddefense;

import java.util.*;

/** Meta progression is awarded once per cleared wave and survives lost/retired runs. */
public final class BedDefenseState {
    public static final class Record {public String id;public int map,difficulty,wave,kills,xp;public boolean won;public double seconds;}
    public int xp,runs,wins,bestWave,bedStyle,towerStyle;
    public int[] permanentTeam=new int[8];
    public double cameraYaw=.72,zoom=1,panX,panY;
    public BedRun run;
    public ArrayList<Record> history=new ArrayList<>();
    public boolean start(int map,int difficulty,boolean[] challenges,long seed){
        if(map<0||map>6||difficulty<0||difficulty>4||challenges==null||challenges.length!=7||xp<BedCatalog.MAP_XP[map]||run!=null&&!run.ended)return false;
        run=new BedRun(map,difficulty,challenges,seed,xp,bedStyle,towerStyle);run.team=permanentTeam.clone();run.bedHp=run.maxBed();if(runs<Integer.MAX_VALUE)runs++;return true;
    }
    public void sync(){
        if(run==null)return;for(int i=0;i<8;i++)permanentTeam[i]=Math.max(permanentTeam[i],run.team[i]);int added=run.xpEarned-run.accountedXp;if(added>0){xp=(int)Math.min(1_000_000_000L,(long)xp+added);run.accountedXp=run.xpEarned;run.unlockedXp=xp;run.genCap=Math.min(10,4+xp/150);}bestWave=Math.max(bestWave,run.active?run.wave-1:run.wave);
        if(!run.ended||history.stream().anyMatch(r->r.id.equals(run.id)))return;
        Record r=new Record();r.id=run.id;r.map=run.mapId;r.difficulty=run.difficulty;r.wave=run.victory?run.wave:Math.max(0,run.wave-1);r.kills=run.kills;r.xp=run.xpEarned;r.won=run.victory;r.seconds=run.totalSeconds;history.add(0,r);while(history.size()>40)history.removeLast();if(r.won&&wins<runs)wins++;
    }
    public boolean retire(){if(run==null||run.ended)return false;run.ended=true;run.active=false;sync();return true;}
    public int unlockedBedStyles(){return 1+(xp>=100?1:0)+(xp>=400?1:0)+(wins>0?1:0);}
    public int unlockedTowerStyles(){return 1+(xp>=200?1:0)+(xp>=600?1:0);}
    public void validate(){
        if(xp<0||xp>1_000_000_000||runs<0||wins<0||wins>runs||bestWave<0||bedStyle<0||bedStyle>=unlockedBedStyles()||towerStyle<0||towerStyle>=unlockedTowerStyles()||history==null||history.size()>40)throw new IllegalArgumentException("Invalid Bed Defense progress");
        if(permanentTeam==null||permanentTeam.length!=8)throw new IllegalArgumentException("Invalid permanent team upgrades");for(int i=0;i<8;i++)if(permanentTeam[i]<0||permanentTeam[i]>BedCatalog.TEAM_MAX[i])throw new IllegalArgumentException("Invalid permanent team upgrade level");
        if(run!=null)run.validate();Set<String> ids=new HashSet<>();for(Record r:history)if(r==null||r.id==null||!ids.add(r.id)||r.map<0||r.map>6||r.difficulty<0||r.difficulty>4||r.wave<0||r.kills<0||r.xp<0||!Double.isFinite(r.seconds)||r.seconds<0)throw new IllegalArgumentException("Invalid Bed Defense history");
        if(!Double.isFinite(cameraYaw)||!Double.isFinite(zoom)||zoom<.5||zoom>2.5||!Double.isFinite(panX)||!Double.isFinite(panY)||Math.abs(panX)>300||Math.abs(panY)>300)throw new IllegalArgumentException("Invalid Bed Defense camera");
    }
}
