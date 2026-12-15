package ultrafps.pulse.phone.apps;

import java.util.*;

/** Four-by-four sliding tiles, merging each tile once per move. */
public final class Tile2048State {
    public int[] board=new int[16],undo;
    public long score,bestScore,undoScore;
    public int bestTile=2,moves;
    public String run=UUID.randomUUID().toString();
    public Tile2048State(){newGame(new Random());}
    public void newGame(Random random){Arrays.fill(board,0);score=0;moves=0;undo=null;run=UUID.randomUUID().toString();spawn(random);spawn(random);}
    private void spawn(Random random){int[] empty=new int[16];int n=0;for(int i=0;i<16;i++)if(board[i]==0)empty[n++]=i;if(n>0){int value=random.nextInt(10)==0?4:2;board[empty[random.nextInt(n)]]=value;bestTile=Math.max(bestTile,value);}}
    /** 0 left, 1 up, 2 right, 3 down. */
    public boolean move(int direction,Random random){
        if(direction<0||direction>3)return false;
        int[] prior=board.clone();long oldScore=score;
        for(int lane=0;lane<4;lane++) {
            int[] compact=new int[4];int size=0;
            for(int at=0;at<4;at++){int value=board[index(direction,lane,at)];if(value!=0)compact[size++]=value;}
            int[] merged=new int[4];int out=0;
            for(int at=0;at<size;at++){
                int value=compact[at];
                if(at+1<size&&compact[at+1]==value&&value<(1<<30)){value*=2;score+=value;at++;}
                merged[out++]=value;bestTile=Math.max(bestTile,value);
            }
            for(int at=0;at<4;at++)board[index(direction,lane,at)]=merged[at];
        }
        if(Arrays.equals(prior,board)){score=oldScore;return false;}
        undo=prior;undoScore=oldScore;moves++;bestScore=Math.max(bestScore,score);spawn(random);return true;
    }
    private static int index(int direction,int lane,int at){return switch(direction){case 0->lane*4+at;case 1->at*4+lane;case 2->lane*4+3-at;case 3->(3-at)*4+lane;default->throw new IllegalArgumentException();};}
    public boolean undo(){if(undo==null)return false;board=undo;undo=null;score=undoScore;moves=Math.max(0,moves-1);return true;}
    public boolean canMove(){for(int i=0;i<16;i++)if(board[i]==0||i%4<3&&board[i]==board[i+1]&&board[i]<(1<<30)||i<12&&board[i]==board[i+4]&&board[i]<(1<<30))return true;return false;}
    public void validate(){if(board==null||board.length!=16||undo!=null&&undo.length!=16||score<0||bestScore<score||moves<0||run==null||!run.matches("[0-9a-f-]{36}"))throw new IllegalArgumentException("Invalid 2048 save");for(int[] values:new int[][]{board,undo})if(values!=null)for(int v:values)if(v<0||v>1<<30||v!=0&&(v&(v-1))!=0)throw new IllegalArgumentException("Invalid 2048 tile");}
}
