package ultrafps.pulse.phone.apps;

import java.util.*;

/** Seeded cooperative board. First reveal protects its surrounding nine cells. */
public final class MinesweeperState {
    public int width=9,height=9,mineCount=10;
    public long seed;
    public boolean[] mines=new boolean[81],revealed=new boolean[81],flagged=new boolean[81];
    public boolean started,finished,won;
    public int exploded=-1,revealCount;
    public long elapsedMillis;
    private transient boolean preserveStarterFlags;
    /** Only replayed historical contact sessions retain the original pre-generation flag rules. */
    public void legacyFirstReveal(boolean legacy){if(started)throw new IllegalStateException("Minefield already generated");preserveStarterFlags=legacy;}

    public MinesweeperState(){}
    public MinesweeperState(int width,int height,int count,long seed){
        if(width<5||width>30||height<5||height>30||count<1||count>width*height-9)throw new IllegalArgumentException("Invalid minefield");
        this.width=width;this.height=height;mineCount=count;this.seed=seed;
        mines=new boolean[width*height];revealed=new boolean[mines.length];flagged=new boolean[mines.length];
    }
    private void start(int safe){
        ArrayList<Integer> choices=new ArrayList<>();
        for(int i=0;i<mines.length;i++)if(Math.abs(i%width-safe%width)>1||Math.abs(i/width-safe/width)>1)choices.add(i);else if(!preserveStarterFlags)flagged[i]=false;
        Collections.shuffle(choices,new Random(seed));
        for(int i=0;i<mineCount;i++)mines[choices.get(i)]=true;
        started=true;
    }
    public int adjacent(int cell){int count=0;for(int n:neighbors(cell))if(mines[n])count++;return count;}
    private List<Integer> neighbors(int cell){
        ArrayList<Integer> out=new ArrayList<>();int x=cell%width,y=cell/width;
        for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++)if((dx!=0||dy!=0)&&x+dx>=0&&x+dx<width&&y+dy>=0&&y+dy<height)out.add((y+dy)*width+x+dx);
        return out;
    }
    public boolean flag(int cell){if(finished||cell<0||cell>=mines.length||revealed[cell])return false;flagged[cell]=!flagged[cell];return true;}
    public boolean reveal(int cell){
        if(finished||cell<0||cell>=mines.length||revealed[cell]||(started||preserveStarterFlags)&&flagged[cell])return false;
        if(!started)start(cell);
        if(mines[cell]){revealed[cell]=true;exploded=cell;finished=true;return true;}
        ArrayDeque<Integer> pending=new ArrayDeque<>();pending.add(cell);
        while(!pending.isEmpty()){
            int at=pending.removeFirst();if(revealed[at]||flagged[at]||mines[at])continue;
            revealed[at]=true;revealCount++;
            if(adjacent(at)==0)for(int n:neighbors(at))if(!revealed[n]&&!flagged[n]&&!mines[n])pending.add(n);
        }
        if(revealCount==mines.length-mineCount){finished=true;won=true;}
        return true;
    }
    public boolean chord(int cell){
        if(finished||cell<0||cell>=mines.length||!revealed[cell]||adjacent(cell)==0)return false;
        List<Integer> neighbors=neighbors(cell);long flags=neighbors.stream().filter(i->flagged[i]).count();
        if(flags!=adjacent(cell))return false;boolean changed=false;
        for(int n:neighbors)if(!flagged[n]&&!revealed[n]){changed|=reveal(n);if(finished)break;}
        return changed;
    }
    public int flags(){int count=0;for(boolean f:flagged)if(f)count++;return count;}
    public void validate(){
        int size=width*height;
        if(width<5||width>30||height<5||height>30||mineCount<1||mineCount>size-9||mines==null||revealed==null||flagged==null||mines.length!=size||revealed.length!=size||flagged.length!=size||elapsedMillis<0)throw new IllegalArgumentException("Invalid saved minefield");
        int count=0,safe=0;for(int i=0;i<size;i++){if(mines[i])count++;if(revealed[i]&&!mines[i])safe++;if(revealed[i]&&flagged[i])throw new IllegalArgumentException("Revealed minefield flag");}
        if(started&&count!=mineCount||!started&&count!=0||safe!=revealCount||won&&(!finished||safe!=size-mineCount)||exploded>=size||exploded< -1||exploded>=0&&(!finished||!mines[exploded]))throw new IllegalArgumentException("Minefield state mismatch");
    }
}
