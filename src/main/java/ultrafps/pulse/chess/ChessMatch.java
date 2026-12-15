package ultrafps.pulse.chess;
import java.util.*;

/** Shared match state; all mutations are authorized and timed by the server. */
public final class ChessMatch {
    public int version=1;
    public int botElo;public boolean humanWhite=true;
    public String id,whiteId,blackId,whiteName,blackName,result="",drawOffer="",takebackOffer="",snapshotFen;
    public int plyOffset;
    public boolean rated,paused;public int minutes=5,increment,whiteElo=1200,blackElo=1200,whiteDelta,blackDelta;
    public double whiteMillis,blackMillis,score=-1;public long createdAt=System.currentTimeMillis();
    public ArrayList<String> moves=new ArrayList<>(),notation=new ArrayList<>();
    public ArrayList<double[]> clockHistory=new ArrayList<>();
    private transient ChessPosition position;private transient double clockAt;
    public ChessMatch(){}
    public ChessMatch(String whiteId,String blackId,String whiteName,String blackName,int minutes,int increment,boolean rated,double now){
        id=UUID.randomUUID().toString();this.whiteId=whiteId;this.blackId=blackId;this.whiteName=whiteName;this.blackName=blackName;
        this.minutes=minutes;this.increment=increment;this.rated=rated;whiteMillis=blackMillis=minutes*60000.0;position=new ChessPosition();clockAt=now;
    }
    public ChessPosition position(){if(position==null){position=snapshotFen==null?new ChessPosition():new ChessPosition(snapshotFen);if(snapshotFen==null)for(String move:moves)if(!position.play(move))throw new IllegalStateException("Invalid saved chess game");}return position;}
    public boolean contains(String player){return player.equals(whiteId)||player.equals(blackId);}
    public String other(String player){return player.equals(whiteId)?blackId:whiteId;}
    public boolean turn(String player){return player.equals(position().white?whiteId:blackId);}
    public boolean finished(){return score>=0;}
    public void resume(double now){paused=false;clockAt=now;}
    public void pause(double now){advance(now);paused=true;clockAt=now;}
    public void advance(double now){
        double elapsed=Math.max(0,now-clockAt);clockAt=now;if(paused||finished())return;
        if(position().white)whiteMillis=Math.max(0,whiteMillis-elapsed);else blackMillis=Math.max(0,blackMillis-elapsed);
        if(whiteMillis<=0||blackMillis<=0){boolean flagWhite=whiteMillis<=0;if(position().canMate(!flagWhite))finish(flagWhite?0:1,(flagWhite?"Black":"White")+" wins on time");else finish(.5,"Draw: time expired against insufficient material");}
    }
    public boolean move(String player,String uci,double now){
        advance(now);if(finished()||paused||!turn(player))return false;var move=position().find(uci);if(move==null)return false;
        clockHistory.add(new double[]{whiteMillis,blackMillis});notation.add(position().san(move));boolean wasWhite=position().white;
        position().play(uci);moves.add(uci);if(wasWhite)whiteMillis+=increment*1000.0;else blackMillis+=increment*1000.0;
        takebackOffer="";if(!drawOffer.equals(player))drawOffer="";
        String outcome=position().outcome();if(!outcome.isEmpty())finish(outcome.startsWith("White")?1:outcome.startsWith("Black")?0:.5,outcome);return true;
    }
    public void finish(double score,String reason){if(finished())return;this.score=score;result=reason;drawOffer=takebackOffer="";}
    public boolean takeback(String requester,double now){
        if(rated||finished()||moves.isEmpty())return false;
        int remove=turn(requester)&&moves.size()>=2?2:1,keep=moves.size()-remove;
        double[] clocks=clockHistory.get(keep);whiteMillis=clocks[0];blackMillis=clocks[1];
        while(moves.size()>keep){moves.removeLast();notation.removeLast();clockHistory.removeLast();}
        position=null;position();drawOffer=takebackOffer="";clockAt=now;return true;
    }
    public String pgn(){String result=score<0?"*":score==1?"1-0":score==0?"0-1":"1/2-1/2";StringBuilder out=new StringBuilder();
        out.append("[Event \"Pulse ").append(rated?"Rated":"Unrated").append("\"]\n[White \"").append(whiteName).append("\"]\n[Black \"").append(blackName).append("\"]\n[Result \"").append(result).append("\"]\n[TimeControl \"").append(minutes*60).append('+').append(increment).append("\"]\n\n");
        for(int i=0;i<notation.size();i++){if(i%2==0)out.append(i/2+1).append(". ");out.append(notation.get(i)).append(' ');}return out.append(result).toString();
    }
    public static int[] elo(int white,int black,double score){double expected=1/(1+Math.pow(10,(black-white)/400.0));int delta=(int)Math.round(32*(score-expected));return new int[]{Math.max(100,white+delta),Math.max(100,black-delta)};}
}
