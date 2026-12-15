package ultrafps.pulse.chess;

import java.util.*;

/** Shared legal-move engine. The Paper server owns the authoritative instance. a1=0, h8=63. */
public final class ChessPosition {
    public static final String START="rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    public record Move(int from,int to,char promotion){public String uci(){return square(from)+square(to)+(promotion==0?"":""+promotion);}}
    private char[] board=new char[64];public boolean white=true;private int rights=15,ep=-1,half,full=1;
    private final HashMap<String,Integer> repetitions=new HashMap<>();
    public ChessPosition(){this(START);}
    public ChessPosition(String fen){
        Arrays.fill(board,'.');String[] fields=fen.split(" ");String[] ranks=fields[0].split("/");if(ranks.length!=8||fields.length<4)throw new IllegalArgumentException("Invalid position");
        for(int r=0;r<8;r++){int f=0;for(char c:ranks[7-r].toCharArray()){if(c>='1'&&c<='8')f+=c-'0';else{if(f>=8||"KQRBNPkqrbnp".indexOf(c)<0)throw new IllegalArgumentException("Invalid piece");board[r*8+f++]=c;}}if(f!=8)throw new IllegalArgumentException("Invalid rank");}
        white=fields[1].equals("w");rights=0;for(int i=0;i<4;i++)if(fields[2].indexOf("KQkq".charAt(i))>=0)rights|=1<<i;
        ep=fields[3].equals("-")?-1:parseSquare(fields[3]);half=fields.length>4?Integer.parseInt(fields[4]):0;full=fields.length>5?Integer.parseInt(fields[5]):1;
        if(count('K')!=1||count('k')!=1)throw new IllegalArgumentException("Both kings are required");repetitions.put(key(),1);
    }
    private ChessPosition(ChessPosition source){board=source.board.clone();white=source.white;rights=source.rights;ep=source.ep;half=source.half;full=source.full;repetitions.putAll(source.repetitions);}
    public ChessPosition copy(){return new ChessPosition(this);}
    public char at(int square){return square>=0&&square<64?board[square]:'.';}
    private int count(char piece){int n=0;for(char p:board)if(p==piece)n++;return n;}
    public static boolean isWhite(char p){return Character.isUpperCase(p);}
    public static String square(int s){return ""+(char)('a'+s%8)+(char)('1'+s/8);}
    public static int parseSquare(String value){if(value.length()!=2||value.charAt(0)<'a'||value.charAt(0)>'h'||value.charAt(1)<'1'||value.charAt(1)>'8')throw new IllegalArgumentException("Invalid square");return value.charAt(0)-'a'+8*(value.charAt(1)-'1');}
    public int king(boolean side){for(int i=0;i<64;i++)if(board[i]==(side?'K':'k'))return i;return -1;}
    public boolean inCheck(boolean side){int k=king(side);return k<0||attacked(k,!side);}
    public boolean attacked(int to,boolean byWhite){
        int x=to%8,y=to/8;
        for(int dx:new int[]{-1,1}){int px=x+dx,py=y+(byWhite?-1:1);if(inside(px,py)&&board[py*8+px]==(byWhite?'P':'p'))return true;}
        for(int[] d:KNIGHTS){int px=x+d[0],py=y+d[1];if(inside(px,py)&&board[py*8+px]==(byWhite?'N':'n'))return true;}
        for(int i=0;i<DIRECTIONS.length;i++){int[] d=DIRECTIONS[i];for(int step=1;step<8;step++){int px=x+d[0]*step,py=y+d[1]*step;if(!inside(px,py))break;char p=board[py*8+px];if(p=='.')continue;if(isWhite(p)==byWhite){char kind=Character.toLowerCase(p);if(kind=='q'||kind==(i<4?'r':'b')||step==1&&kind=='k')return true;}break;}}
        return false;
    }
    private static final int[][] KNIGHTS={{1,2},{2,1},{2,-1},{1,-2},{-1,-2},{-2,-1},{-2,1},{-1,2}};
    private static final int[][] DIRECTIONS={{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}};
    private static boolean inside(int x,int y){return x>=0&&x<8&&y>=0&&y<8;}
    private void add(List<Move> moves,int from,int to){char p=board[to];if(p=='.'||isWhite(p)!=white&&Character.toLowerCase(p)!='k')moves.add(new Move(from,to,(char)0));}
    private void pawn(List<Move> moves,int from,int to){if(to/8==0||to/8==7){for(char p:new char[]{'q','r','b','n'})moves.add(new Move(from,to,p));}else moves.add(new Move(from,to,(char)0));}
    public List<Move> legalMoves(){
        ArrayList<Move> raw=new ArrayList<>(),legal=new ArrayList<>();
        for(int from=0;from<64;from++){char p=board[from];if(p=='.'||isWhite(p)!=white)continue;char kind=Character.toLowerCase(p);int x=from%8,y=from/8;
            if(kind=='p'){int dy=white?1:-1,ny=y+dy;if(inside(x,ny)&&board[ny*8+x]=='.'){pawn(raw,from,ny*8+x);if(y==(white?1:6)&&board[(y+2*dy)*8+x]=='.')pawn(raw,from,(y+2*dy)*8+x);}
                for(int dx:new int[]{-1,1})if(inside(x+dx,ny)){int to=ny*8+x+dx;char other=board[to];if(other!='.'&&isWhite(other)!=white&&Character.toLowerCase(other)!='k'||to==ep&&board[to-dy*8]==(white?'p':'P'))pawn(raw,from,to);}
            }else if(kind=='n'){for(int[] d:KNIGHTS)if(inside(x+d[0],y+d[1]))add(raw,from,(y+d[1])*8+x+d[0]);}
            else if(kind=='k'){for(int[] d:DIRECTIONS)if(inside(x+d[0],y+d[1]))add(raw,from,(y+d[1])*8+x+d[0]);
                int home=white?4:60,shift=white?0:2;if(from==home&&!inCheck(white)){
                    if((rights&(1<<shift))!=0&&board[home+3]==(white?'R':'r')&&board[home+1]=='.'&&board[home+2]=='.'&&!attacked(home+1,!white)&&!attacked(home+2,!white))add(raw,home,home+2);
                    if((rights&(2<<shift))!=0&&board[home-4]==(white?'R':'r')&&board[home-1]=='.'&&board[home-2]=='.'&&board[home-3]=='.'&&!attacked(home-1,!white)&&!attacked(home-2,!white))add(raw,home,home-2);
                }
            }else for(int i=0;i<8;i++){if(kind=='r'&&i>=4||kind=='b'&&i<4)continue;int[] d=DIRECTIONS[i];for(int step=1;step<8;step++){int nx=x+d[0]*step,ny=y+d[1]*step;if(!inside(nx,ny))break;int to=ny*8+nx;add(raw,from,to);if(board[to]!='.')break;}}
        }
        for(Move move:raw){ChessPosition next=copy();next.apply(move);if(!next.inCheck(white))legal.add(move);}return legal;
    }
    private void apply(Move move){
        int from=move.from(),to=move.to();char p=board[from],captured=board[to];boolean pawn=Character.toLowerCase(p)=='p';int oldEp=ep;ep=-1;
        if(pawn&&to==oldEp&&captured=='.'){board[to+(white?-8:8)]='.';captured=white?'p':'P';}
        board[to]=p;board[from]='.';
        if(move.promotion()!=0)board[to]=white?Character.toUpperCase(move.promotion()):Character.toLowerCase(move.promotion());
        if(Character.toLowerCase(p)=='k'){rights&=white?12:3;if(Math.abs(to-from)==2){int rookFrom=to>from?from+3:from-4,rookTo=to>from?from+1:from-1;board[rookTo]=board[rookFrom];board[rookFrom]='.';}}
        if(from==0||to==0)rights&=~2;if(from==7||to==7)rights&=~1;if(from==56||to==56)rights&=~8;if(from==63||to==63)rights&=~4;
        if(pawn&&Math.abs(to-from)==16)ep=(to+from)/2;half=pawn||captured!='.'?0:half+1;if(!white)full++;white=!white;
    }
    public String san(Move move){
        char p=board[move.from()];boolean pawn=Character.toLowerCase(p)=='p',capture=board[move.to()]!='.'||pawn&&move.to()==ep;String name;
        if(Character.toLowerCase(p)=='k'&&Math.abs(move.to()-move.from())==2)name=move.to()>move.from()?"O-O":"O-O-O";
        else {String ambiguity="";if(!pawn){boolean sameFile=false,sameRank=false,ambiguous=false;for(Move other:legalMoves())if(other.from()!=move.from()&&other.to()==move.to()&&board[other.from()]==p){ambiguous=true;sameFile|=other.from()%8==move.from()%8;sameRank|=other.from()/8==move.from()/8;}if(ambiguous)ambiguity=!sameFile?""+(char)('a'+move.from()%8):!sameRank?""+(char)('1'+move.from()/8):square(move.from());}
            name=(pawn?capture?""+(char)('a'+move.from()%8):"":""+Character.toUpperCase(p)+ambiguity)+(capture?"x":"")+square(move.to())+(move.promotion()==0?"":"="+Character.toUpperCase(move.promotion()));}
        ChessPosition next=copy();next.apply(move);if(next.inCheck(next.white))name+=next.legalMoves().isEmpty()?"#":"+";return name;
    }
    public Move find(String uci){for(Move move:legalMoves())if(move.uci().equals(uci))return move;return null;}
    public boolean play(String uci){Move move=find(uci);if(move==null)return false;apply(move);repetitions.merge(key(),1,Integer::sum);return true;}
    public ChessPosition after(Move move){ChessPosition next=copy();next.apply(move);return next;}
    public String outcome(){if(legalMoves().isEmpty())return inCheck(white)?(white?"Black wins by checkmate":"White wins by checkmate"):"Draw by stalemate";if(half>=100)return "Draw by the fifty-move rule";if(repetitions.getOrDefault(key(),0)>=3)return "Draw by repetition";if(insufficient())return "Draw by insufficient material";return "";}
    public boolean insufficient(){int minor=0;boolean bishopsOnly=true;int bishopColor=-1;for(int i=0;i<64;i++){char p=Character.toLowerCase(board[i]);if(p=='.'||p=='k')continue;if(p!='b'&&p!='n')return false;minor++;if(p=='n')bishopsOnly=false;else {int color=(i%8+i/8)%2;if(bishopColor>=0&&bishopColor!=color)bishopsOnly=false;bishopColor=color;}}return minor<=1||bishopsOnly;}
    public boolean canMate(boolean side){int own=0,other=0;char single='.';for(char p:board)if(p!='.'&&Character.toLowerCase(p)!='k'){if(isWhite(p)==side){own++;single=Character.toLowerCase(p);}else other++;}return own>0&&!(other==0&&own==1&&(single=='b'||single=='n'));}
    private String key(){String[] parts=fen().split(" ");String target="-";if(ep>=0){int y=ep/8+(white?-1:1),x=ep%8;for(int dx:new int[]{-1,1})if(inside(x+dx,y)&&board[y*8+x+dx]==(white?'P':'p')){Move move=new Move(y*8+x+dx,ep,(char)0);ChessPosition test=copy();test.apply(move);if(!test.inCheck(white)){target=square(ep);break;}}}return parts[0]+" "+parts[1]+" "+parts[2]+" "+target;}
    public String fen(){StringBuilder out=new StringBuilder();for(int y=7;y>=0;y--){int empty=0;for(int x=0;x<8;x++){char p=board[y*8+x];if(p=='.'){empty++;continue;}if(empty>0){out.append(empty);empty=0;}out.append(p);}if(empty>0)out.append(empty);if(y>0)out.append('/');}String castles="";for(int i=0;i<4;i++)if((rights&(1<<i))!=0)castles+="KQkq".charAt(i);return out+" "+(white?"w":"b")+" "+(castles.isEmpty()?"-":castles)+" "+(ep<0?"-":square(ep))+" "+half+" "+full;}
}
