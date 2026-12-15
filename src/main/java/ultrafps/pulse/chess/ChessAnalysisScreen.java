package ultrafps.pulse.chess;
import java.util.*;import java.util.concurrent.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;import net.minecraft.client.gui.screens.Screen;import net.minecraft.client.input.*;
import net.minecraft.client.renderer.RenderPipelines;import net.minecraft.network.chat.Component;import net.minecraft.resources.Identifier;
import ultrafps.pulse.ascension.GroveCanvas;
/** Post-game review and custom board editor. It never changes a live match. */
public final class ChessAnalysisScreen extends Screen {
    private final Screen parent;private final GroveCanvas c=new GroveCanvas();private final List<Hit> hits=new ArrayList<>();
    private record Hit(float x,float y,float w,float h,Runnable action){}
    private final ArrayList<ChessPosition> history=new ArrayList<>();private final ArrayList<String> labels=new ArrayList<>();
    private ChessPosition position=new ChessPosition();private int ply,selected=-1;private boolean editing,white=true;private char brush='P';private char[] editor;
    private String status="Choose Analyze for a best move and evaluation.",analyzed="";private StockfishEngine.Result result;private CompletableFuture<StockfishEngine.Result> search;
    private float scale,x,y,mx,my;private GuiGraphicsExtractor graphics;private long generation;
    private static final int BG=0xff151b22,PANEL=0xff26313d,TEXT=0xfff0eee5,MUTED=0xffabb9c9,ACCENT=0xff8dccb2;
    public ChessAnalysisScreen(Screen parent,ChessMatch game){super(Component.literal(game==null?"Custom Positions":"Game Review"));this.parent=parent;
        if(game!=null&&!game.finished())throw new IllegalArgumentException("Review is available after the game ends");
        if(game!=null){ChessPosition p=game.plyOffset==0?new ChessPosition():new ChessPosition(game.snapshotFen==null?ChessPosition.START:game.snapshotFen);history.add(p.copy());labels.add("Starting position");
            if(game.plyOffset==0)for(int i=0;i<game.moves.size();i++){String move=game.moves.get(i);var legal=p.find(move);if(legal==null)break;String san=p.san(legal);p.play(move);history.add(p.copy());labels.add((i/2+1)+(i%2==0?". ":"… ")+san);}
            ply=history.size()-1;position=history.get(ply).copy();status=game.result+" • step through moves, then Analyze";
        }else beginEdit();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractBackground(GuiGraphicsExtractor g,int a,int b,float f){}
    @Override public void onClose(){generation++;minecraft.gui.setScreen(parent);}
    public boolean isEditing(){return editing;}public ChessPosition position(){return position;}
    public void importFen(String fen){ChessPosition next=new ChessPosition(fen.trim());validate(next);position=next;history.clear();labels.clear();selected=-1;editing=false;invalidate();status="Custom position loaded. Analyze when ready.";}
    private void validate(ChessPosition p){for(int i=0;i<8;i++)if(Character.toLowerCase(p.at(i))=='p'||Character.toLowerCase(p.at(56+i))=='p')throw new IllegalArgumentException("Pawns cannot be on the first or eighth rank");if(p.inCheck(!p.white))throw new IllegalArgumentException("The side that just moved cannot leave its king in check");}
    private void invalidate(){generation++;result=null;analyzed="";}
    public void analyze(){if(editing){status="Apply your board before analyzing.";return;}if(search!=null&&!search.isDone())return;long token=++generation;String fen=position.fen();status="Stockfish is analyzing…";search=ChessComputer.analyze(position.copy());search.whenComplete((value,error)->minecraft.execute(()->{if(token!=generation||!fen.equals(position.fen()))return;if(error!=null){status="Engine unavailable: "+ChessComputer.message(error);return;}result=value;analyzed=fen;status="Analysis ready • depth "+value.depth();}));}
    public void step(int amount){if(history.isEmpty())return;ply=Math.clamp(ply+amount,0,history.size()-1);position=history.get(ply).copy();selected=-1;editing=false;invalidate();status=labels.get(ply);}
    public void beginEdit(){editor=new char[64];for(int i=0;i<64;i++)editor[i]=position.at(i);white=position.white;editing=true;invalidate();}
    public void applyEditor(){StringBuilder fen=new StringBuilder();for(int r=7;r>=0;r--){int spaces=0;for(int f=0;f<8;f++){char p=editor[r*8+f];if(p=='.')spaces++;else{if(spaces>0){fen.append(spaces);spaces=0;}fen.append(p);}}if(spaces>0)fen.append(spaces);if(r>0)fen.append('/');}importFen(fen+(white?" w ":" b ")+"- - 0 1");}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float partial){
        graphics=g;scale=Math.max(.1f,Math.min((width-12)/1120f,(height-12)/760f));x=(width/scale-1120)/2;y=(height/scale-760)/2;mx=mouseX/scale;my=mouseY/scale;hits.clear();
        c.begin(g,width,height,scale);c.fill(x,y,1120,760,BG);c.fill(x,y,1120,3,ACCENT);c.text(getTitle().getString(),x+28,y+22,1.65f,ACCENT,true);button("Back",x+977,y+17,112,34,this::onClose);
        c.text(editing?"Place pieces; right-click removes one":"Analysis belongs here, after the game.",x+28,y+69,1.03f,MUTED,false);
        for(int s=0;s<64;s++){float a=x+30+s%8*72,b=y+105+(7-s/8)*72;c.fill(a,b,72,72,(s%8+s/8)%2==0?0xff77976c:0xffe6e9d4);if(s==selected)c.fill(a,b,72,72,0x88efd177);char piece=editing?editor[s]:position.at(s);piece(piece,a+4,b+2,64);if(s%8==0)c.text(""+(s/8+1),a+3,b+3,.75f,0xff405b4c,true);if(s/8==0)c.text(""+(char)('a'+s%8),a+59,b+57,.75f,0xff405b4c,true);}
        if(!editing&&result!=null&&analyzed.equals(position.fen())&&!result.best().isEmpty()){var best=position.find(result.best());if(best!=null)arrow(best.from(),best.to());}
        float a=x+641,b=y+107;c.text(editing?"Build a position":history.isEmpty()?"Custom analysis":"Review game",a,b,1.5f,TEXT,true);
        if(editing){c.text("Choose a piece, then click a square.",a,b+43,1,MUTED,false);int i=0;for(char p:"KQRBNPkqrbnp.".toCharArray()){float px=a+i%6*71,py=b+83+i/6*76;char selectedPiece=p;button(p=='.'?"Erase":"",px,py,61,66,()->brush=selectedPiece);if(p!='.')piece(p,px+3,py+3,57);if(brush==p)c.outline(px,py,61,66,2,ACCENT);i++;}
            button(white?"To move: White":"To move: Black",a,b+330,426,35,()->white=!white);button("Clear board",a,b+383,203,35,()->Arrays.fill(editor,'.'));button("Start position",a+220,b+383,206,35,()->{position=new ChessPosition();beginEdit();});
            button("Apply board",a,b+445,426,42,()->{try{applyEditor();}catch(Exception e){status=e.getMessage();}});c.wrap("Edited boards begin without castling rights or en passant. Paste FEN to specify these exactly.",a,b+515,426,1,MUTED,false,4);
        }else{
            if(!history.isEmpty()){c.text(labels.get(ply),a,b+45,1.15f,ACCENT,true);button("|<",a,b+83,90,35,()->step(-10000));button("Previous",a+102,b+83,105,35,()->step(-1));button("Next",a+219,b+83,105,35,()->step(1));button(">|",a+336,b+83,90,35,()->step(10000));}
            button(search!=null&&!search.isDone()?"Analyzing…":"Analyze position",a,b+145,426,44,this::analyze);
            if(result!=null&&analyzed.equals(position.fen())){String best=result.best().isEmpty()?"No legal moves":position.san(position.find(result.best()));c.text("BEST MOVE  "+best,a,b+218,1.4f,ACCENT,true);String eval=result.mate()?"Mate "+result.score():String.format(Locale.ROOT,"%+.2f",result.score()/100.0);c.text("Evaluation: "+eval+"  •  White's perspective",a,b+263,1.07f,TEXT,true);c.wrap("Line: "+line(),a,b+310,426,1.06f,TEXT,false,5);}
            else c.wrap("Use Analyze to see the best move, evaluation and a short suggested line. You can play legal variations on this copy of the board.",a,b+226,426,1.1f,MUTED,false,6);
            button("Edit position",a,b+448,203,35,this::beginEdit);button("Copy FEN",a+220,b+448,206,35,()->{minecraft.keyboardHandler.setClipboard(position.fen());status="FEN copied";});
        }
        button("Paste FEN",x+641,y+687,203,36,()->{try{importFen(minecraft.keyboardHandler.getClipboard());}catch(Exception e){status="Invalid FEN: "+e.getMessage();}});button("New position",x+861,y+687,206,36,()->{position=new ChessPosition();beginEdit();});
        c.wrap(status,x+28,y+700,575,.98f,MUTED,false,3);c.end();
    }
    private String line(){ChessPosition p=position.copy();StringJoiner out=new StringJoiner(" ");for(String uci:result.line()){var move=p.find(uci);if(move==null)break;out.add(p.san(move));p.play(uci);if(out.length()>95)break;}return out.toString();}
    private void piece(char p,float a,float b,float size){if(p=='.')return;String kind=switch(Character.toLowerCase(p)){case 'k'->"king";case 'q'->"queen";case 'r'->"rook";case 'b'->"bishop";case 'n'->"knight";default->"pawn";};c.sprite(Identifier.fromNamespaceAndPath("pulse","textures/gui/sprites/chess/"+(Character.isUpperCase(p)?"white_":"black_")+kind+".png"),a,b,size);}
    private void arrow(int from,int to){float ax=x+66+from%8*72,ay=y+141+(7-from/8)*72,bx=x+66+to%8*72,by=y+141+(7-to/8)*72;float dx=bx-ax,dy=by-ay,len=(float)Math.hypot(dx,dy);if(len==0)return;float nx=-dy/len*6,ny=dx/len*6,tx=bx-dx/len*23,ty=by-dy/len*23;c.polygon(new float[]{ax+nx,ax-nx,tx-nx,tx+nx},new float[]{ay+ny,ay-ny,ty-ny,ty+ny},0xcce6aa49);c.polygon(new float[]{bx,tx+nx*2.5f,tx-nx*2.5f},new float[]{by,ty+ny*2.5f,ty-ny*2.5f},0xdde6aa49);}
    private void clickSquare(int square){if(editing){editor[square]=brush;return;}if(selected>=0){String move=ChessPosition.square(selected)+ChessPosition.square(square);if(Character.toLowerCase(position.at(selected))=='p'&&(square/8==0||square/8==7))move+="q";if(position.play(move)){selected=-1;invalidate();status="Variation played on a review copy.";return;}}selected=position.at(square)!='.'&&Character.isUpperCase(position.at(square))==position.white?square:-1;}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){mx=(float)e.x()/scale;my=(float)e.y()/scale;int file=(int)((mx-x-30)/72),rank=7-(int)((my-y-105)/72);if(mx>=x+30&&mx<x+606&&my>=y+105&&my<y+681){int s=rank*8+file;if(editing&&e.button()==3)editor[s]='.';else if(e.button()==1)clickSquare(s);return true;}if(e.button()==1)for(int i=hits.size()-1;i>=0;i--){var h=hits.get(i);if(mx>=h.x&&mx<h.x+h.w&&my>=h.y&&my<h.y+h.h){h.action.run();return true;}}return true;}
    @Override public boolean keyPressed(KeyEvent e){if(e.key()==263){step(-1);return true;}if(e.key()==262){step(1);return true;}return super.keyPressed(e);}
    private void button(String label,float a,float b,float w,float h,Runnable action){boolean hot=mx>=a&&mx<a+w&&my>=b&&my<b+h;c.fill(a,b,w,h,hot?0xff455849:PANEL);c.outline(a,b,w,h,1,0xff586b62);c.center(label,a+w/2,b+(h-12)/2,1,TEXT,true);hits.add(new Hit(a,b,w,h,action));}
}
