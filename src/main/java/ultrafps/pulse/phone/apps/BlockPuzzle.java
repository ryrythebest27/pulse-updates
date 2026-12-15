package ultrafps.pulse.phone.apps;
import java.util.*;
/** Original 8x8 block puzzle: a tray of three shapes, simultaneous line clears and streaks. */
public final class BlockPuzzle {
    public static final int[][][] SHAPES={{{0,0}},{{0,0},{1,0}},{{0,0},{0,1}},{{0,0},{1,0},{2,0}},{{0,0},{0,1},{0,2}},{{0,0},{1,0},{0,1},{1,1}},{{0,0},{1,0},{2,0},{3,0}},{{0,0},{0,1},{0,2},{0,3}},{{0,0},{1,0},{2,0},{0,1}},{{0,0},{1,0},{1,1},{1,2}},{{0,0},{0,1},{1,1},{2,1}},{{0,0},{0,1},{0,2},{1,2}},{{0,0},{1,0},{2,0},{1,1}},{{1,0},{0,1},{1,1},{2,1}},{{0,0},{0,1},{1,1},{0,2}},{{1,0},{0,1},{1,1},{1,2}},{{0,0},{1,0},{1,1},{2,1}},{{1,0},{2,0},{0,1},{1,1}},{{0,0},{1,0},{2,0},{3,0},{4,0}},{{0,0},{0,1},{0,2},{0,3},{0,4}},{{0,0},{1,0},{2,0},{0,1},{1,1},{2,1}},{{0,0},{1,0},{0,1},{1,1},{0,2},{1,2}},{{0,0},{1,0},{2,0},{0,1},{1,1},{2,1},{0,2},{1,2},{2,2}}};
    public byte[] board=new byte[64];public int[] tray={-1,-1,-1};public long seed=new Random().nextLong(),score,best;public int lines,combo,moves,misses;public boolean over;public String run=UUID.randomUUID().toString();
    public BlockPuzzle(){deal();}
    private int random(int bound){seed+=0x9e3779b97f4a7c15L;long z=seed;z=(z^(z>>>30))*0xbf58476d1ce4e5b9L;z=(z^(z>>>27))*0x94d049bb133111ebL;return (int)Long.remainderUnsigned(z^(z>>>31),bound);}
    public static int width(int shape){return Arrays.stream(SHAPES[shape]).mapToInt(p->p[0]+1).max().orElse(1);}
    public static int height(int shape){return Arrays.stream(SHAPES[shape]).mapToInt(p->p[1]+1).max().orElse(1);}
    public boolean fits(int shape,int x,int y){if(shape<0||shape>=SHAPES.length)return false;for(int[] p:SHAPES[shape]){int xx=x+p[0],yy=y+p[1];if(xx<0||xx>7||yy<0||yy>7||board[yy*8+xx]!=0)return false;}return true;}
    public boolean any(int shape){for(int y=0;y<8;y++)for(int x=0;x<8;x++)if(fits(shape,x,y))return true;return false;}
    private boolean playable(){for(int shape:tray)if(shape>=0&&any(shape))return true;return false;}
    private void deal(){for(int attempt=0;attempt<12;attempt++){for(int i=0;i<3;i++)tray[i]=random(SHAPES.length);if(playable())return;}over=true;}
    public record Placement(int cells,int cleared,long gained,long mask){}
    public Placement place(int slot,int x,int y){
        if(over||slot<0||slot>2||!fits(tray[slot],x,y))return null;int shape=tray[slot],count=SHAPES[shape].length;for(int[] p:SHAPES[shape])board[(y+p[1])*8+x+p[0]]=(byte)(1+shape%6);tray[slot]=-1;moves++;
        long clear=0;int full=0;for(int row=0;row<8;row++){boolean yes=true;for(int col=0;col<8;col++)yes&=board[row*8+col]!=0;if(yes){full++;for(int col=0;col<8;col++)clear|=1L<<(row*8+col);}}
        for(int col=0;col<8;col++){boolean yes=true;for(int row=0;row<8;row++)yes&=board[row*8+col]!=0;if(yes){full++;for(int row=0;row<8;row++)clear|=1L<<(row*8+col);}}
        if(full>0){combo++;misses=0;}else if(++misses>=3){combo=0;misses=0;}
        long gain=count*10L+full*100L*Math.max(1,combo)+Math.max(0,full-1)*150L;score=Math.min(9_000_000_000_000L,score+gain);best=Math.max(best,score);lines+=full;for(int i=0;i<64;i++)if((clear&(1L<<i))!=0)board[i]=0;
        if(Arrays.stream(tray).allMatch(v->v<0))deal();over|=!playable();return new Placement(count,full,gain,clear);
    }
    public void restart(){long record=best;board=new byte[64];tray=new int[3];score=0;lines=combo=moves=misses=0;over=false;run=UUID.randomUUID().toString();best=record;deal();}
    public void validate(){if(board==null||board.length!=64||tray==null||tray.length!=3||score<0||best<score||lines<0||moves<0||run==null||run.length()>60)throw new IllegalArgumentException("Invalid puzzle save");for(byte b:board)if(b<0||b>6)throw new IllegalArgumentException("Invalid puzzle board");for(int i:tray)if(i< -1||i>=SHAPES.length)throw new IllegalArgumentException("Invalid puzzle tray");}
}
