package ultrafps.pulse.phone.apps;

import java.util.*;

/** Replayable, bounded friend matches. No received board is trusted without replaying its actions. */
public final class FriendBoardSession {
    public static final class Move {
        public String id,player,kind;public int cell;
        public Move(){}
        public Move(String id,String player,String kind,int cell){this.id=id;this.player=player;this.kind=kind;this.cell=cell;}
    }
    public String id,game,host,guest;
    public long seed;
    /** Missing in old saves means legacy flag replay; new mine matches use fixed safe openings. */
    public int minesRules;
    public ArrayList<Move> moves=new ArrayList<>();
    private transient int cached=-1;
    private transient ConnectFourState connect;
    private transient MinesweeperState mines;
    private transient boolean ended;
    public FriendBoardSession(){}
    public FriendBoardSession(String id,String game,String host,String guest,long seed){this.id=id;this.game=game;this.host=host;this.guest=guest;this.seed=seed;minesRules=game.equals("mines")?1:0;validate();}
    public static boolean number(String value){return value!=null&&value.matches("[0-9]{10}");}
    public static boolean uuid(String value){return value!=null&&value.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    public boolean contains(String player){return Objects.equals(host,player)||Objects.equals(guest,player);}
    public String other(String self){return host.equals(self)?guest:host;}
    private boolean play(Move move){
        if(ended||!contains(move.player))return false;
        if(move.kind.equals("end")){ended=true;return true;}
        if(game.equals("connect4"))return move.kind.equals("drop")&&connect.drop(move.player.equals(host)?1:2,move.cell);
        return switch(move.kind){case "reveal"->mines.reveal(move.cell);case "flag"->mines.flag(move.cell);case "chord"->mines.chord(move.cell);default->false;};
    }
    private void replay(){
        if(cached==moves.size())return;
        connect=game.equals("connect4")?new ConnectFourState():null;mines=game.equals("mines")?new MinesweeperState(9,9,10,seed):null;ended=false;
        if(mines!=null)mines.legacyFirstReveal(minesRules==0);
        Set<String> ids=new HashSet<>();
        for(Move move:moves)if(move==null||!uuid(move.id)||!ids.add(move.id)||move.kind==null||!play(move))throw new IllegalArgumentException("Invalid friend game history");
        cached=moves.size();
    }
    public ConnectFourState connect(){replay();return connect;}
    public MinesweeperState mines(){replay();return mines;}
    public boolean ended(){replay();return ended;}
    public boolean finished(){replay();return ended||(connect!=null?connect.winner!=0:mines.finished);}
    public boolean apply(String request,String player,String kind,int cell){
        if(!uuid(request)||!contains(player)||kind==null||kind.length()>12)return false;
        for(Move move:moves)if(move.id.equals(request))return move.player.equals(player)&&move.kind.equals(kind)&&move.cell==cell;
        if(moves.size()>=1024&&!kind.equals("end")||moves.size()>=1025)return false;
        replay();Move move=new Move(request,player,kind,cell);if(!play(move))return false;moves.add(move);cached=moves.size();return true;
    }
    public boolean extendsHistory(FriendBoardSession prior){
        if(!Objects.equals(id,prior.id)||!Objects.equals(game,prior.game)||!Objects.equals(host,prior.host)||!Objects.equals(guest,prior.guest)||seed!=prior.seed||minesRules!=prior.minesRules||moves.size()<prior.moves.size())return false;
        for(int i=0;i<prior.moves.size();i++){Move a=moves.get(i),b=prior.moves.get(i);if(!a.id.equals(b.id)||!a.player.equals(b.player)||!a.kind.equals(b.kind)||a.cell!=b.cell)return false;}
        return true;
    }
    public void validate(){
        if(minesRules<0||minesRules>1)throw new IllegalArgumentException("Unsupported cooperative mine rules");
        if(!uuid(id)||!("connect4".equals(game)||"mines".equals(game))||!number(host)||!number(guest)||host.equals(guest)||moves==null||moves.size()>1025)throw new IllegalArgumentException("Invalid friend game");
        cached=-1;replay();
    }
}
