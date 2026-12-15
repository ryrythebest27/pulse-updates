package ultrafps.pulse.phone.apps;

import java.util.*;

/** Original four-in-a-row rules. Column moves are the complete replayable game record. */
public final class ConnectFourState {
    public int[] cells = new int[42];
    public ArrayList<Integer> moves = new ArrayList<>();
    public int turn = 1, winner;

    public boolean drop(int player, int column) {
        if (winner != 0 || player != turn || column < 0 || column > 6) return false;
        int row = 0;
        while (row < 6 && cells[row * 7 + column] != 0) row++;
        if (row == 6) return false;
        cells[row * 7 + column] = player;
        moves.add(column);
        for (int[] d : new int[][]{{1,0},{0,1},{1,1},{1,-1}}) {
            int count = 1 + line(column,row,d[0],d[1],player) + line(column,row,-d[0],-d[1],player);
            if (count >= 4) winner = player;
        }
        if (winner == 0 && moves.size() == 42) winner = 3;
        turn = 3 - turn;
        return true;
    }

    private int line(int x,int y,int dx,int dy,int player) {
        int count=0;
        for(x+=dx,y+=dy;x>=0&&x<7&&y>=0&&y<6&&cells[y*7+x]==player;x+=dx,y+=dy) count++;
        return count;
    }

    public ConnectFourState copy() {
        ConnectFourState out=new ConnectFourState();
        out.cells=cells.clone();out.moves=new ArrayList<>(moves);out.turn=turn;out.winner=winner;
        return out;
    }

    public void validate() {
        if(cells==null||cells.length!=42||moves==null||moves.size()>42)throw new IllegalArgumentException("Invalid Connect Four save");
        ConnectFourState replay=new ConnectFourState();
        for(Integer column:moves)if(column==null||!replay.drop(replay.turn,column))throw new IllegalArgumentException("Invalid Connect Four history");
        if(!Arrays.equals(cells,replay.cells)||turn!=replay.turn||winner!=replay.winner)throw new IllegalArgumentException("Connect Four history mismatch");
    }

    public int botMove(int depth) {
        if(winner!=0)return -1;
        int best=-1,score=Integer.MIN_VALUE,player=turn;
        for(int column:new int[]{3,2,4,1,5,0,6}) {
            ConnectFourState next=copy();if(!next.drop(turn,column))continue;
            int value=next.search(Math.clamp(depth,1,7)-1,player,Integer.MIN_VALUE+1,Integer.MAX_VALUE-1);
            if(value>score){score=value;best=column;}
        }
        return best;
    }

    private int search(int depth,int player,int alpha,int beta) {
        if(winner==player)return 100000+depth;
        if(winner==3-player)return -100000-depth;
        if(winner==3)return 0;
        if(depth==0)return evaluate(player);
        boolean maximum=turn==player;int best=maximum?Integer.MIN_VALUE+1:Integer.MAX_VALUE-1;
        for(int column:new int[]{3,2,4,1,5,0,6}) {
            ConnectFourState next=copy();if(!next.drop(turn,column))continue;
            int value=next.search(depth-1,player,alpha,beta);
            best=maximum?Math.max(best,value):Math.min(best,value);
            if(maximum)alpha=Math.max(alpha,best);else beta=Math.min(beta,best);
            if(beta<=alpha)break;
        }
        return best;
    }

    private int evaluate(int player) {
        int score=0;
        for(int y=0;y<6;y++)for(int x=0;x<7;x++)for(int[] d:new int[][]{{1,0},{0,1},{1,1},{1,-1}}) {
            int ex=x+3*d[0],ey=y+3*d[1];if(ex<0||ex>=7||ey<0||ey>=6)continue;
            int own=0,other=0;
            for(int i=0;i<4;i++){int c=cells[(y+i*d[1])*7+x+i*d[0]];if(c==player)own++;else if(c!=0)other++;}
            if(other==0)score+=new int[]{0,1,8,65,10000}[own];
            if(own==0)score-=new int[]{0,1,9,75,10000}[other];
        }
        return score;
    }
}
