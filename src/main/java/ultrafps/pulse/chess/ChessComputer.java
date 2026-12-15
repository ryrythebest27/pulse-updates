package ultrafps.pulse.chess;
import java.nio.file.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import net.fabricmc.loader.api.FabricLoader;
/** Local bots and analysis are separate from authoritative online games and Elo. */
public final class ChessComputer {
    private static final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Pulse chess computer");t.setDaemon(true);return t;});
    private static StockfishEngine engine;private static String enginePath="";private static CompletableFuture<?> pending;private static String botFen="";private static long retryAt;private static final Random random=new Random();
    private ChessComputer(){}
    private static StockfishEngine engine()throws Exception{
        String custom=ChessClient.instance.enginePath.v.trim();Path path;
        if(!custom.isEmpty())path=Path.of(custom);
        else if(System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("win")&&(System.getProperty("os.arch").equals("amd64")||System.getProperty("os.arch").equals("x86_64"))){
            path=FabricLoader.getInstance().getConfigDir().resolve("pulse-chess/engine/stockfish-18-x86-64.exe");
            if(!ultrafps.pulse.security.VerifiedFiles.matches(path,ultrafps.pulse.security.VerifiedFiles.STOCKFISH_SHA256)){
                Files.createDirectories(path.getParent());try(InputStream input=ChessComputer.class.getResourceAsStream("/assets/pulse/engine/stockfish-windows-x86-64.exe")){if(input==null)throw new IOException("Bundled chess engine is missing");Path temp=path.resolveSibling(path.getFileName()+".tmp");Files.copy(input,temp,StandardCopyOption.REPLACE_EXISTING);ultrafps.pulse.security.VerifiedFiles.require(temp,ultrafps.pulse.security.VerifiedFiles.STOCKFISH_SHA256);Files.move(temp,path,StandardCopyOption.REPLACE_EXISTING);}
            }
        }else throw new IOException("Set the path to a compatible Stockfish executable in Chess settings");
        if(!Files.isRegularFile(path))throw new IOException("Chess engine path does not exist");
        if(custom.isEmpty())ultrafps.pulse.security.VerifiedFiles.require(path,ultrafps.pulse.security.VerifiedFiles.STOCKFISH_SHA256);
        if(engine==null||!enginePath.equals(path.toAbsolutePath().toString())){if(engine!=null)engine.close();engine=new StockfishEngine(path);enginePath=path.toAbsolutePath().toString();}return engine;
    }
    public static boolean bot(){return ChessClient.local&&ChessClient.game!=null&&ChessClient.game.botElo>0;}
    public static void start(int elo,boolean humanWhite,int minutes,int increment){
        if(ChessClient.game!=null&&!ChessClient.local&&!ChessClient.game.finished()){ChessClient.status="Finish your online game before starting a bot";return;}
        FriendChess.detach();ChessClient.local=true;ChessMatch game=new ChessMatch("local-white","local-black",humanWhite?"You":"Bot ~"+elo,humanWhite?"Bot ~"+elo:"You",minutes,increment,false,System.nanoTime()/1e6);game.botElo=Math.clamp(elo,100,3200);game.humanWhite=humanWhite;game.whiteElo=humanWhite?0:elo;game.blackElo=humanWhite?elo:0;ChessClient.game=game;ChessClient.receivedAt=System.nanoTime();ChessClient.status="Local bot ~"+elo+" • unrated • approximate strength";ChessClient.saveLocal();botFen="";
    }
    public static void update(Minecraft mc){
        if(System.currentTimeMillis()<retryAt||!bot()||ChessClient.game.finished()||!(mc.gui.screen() instanceof ChessScreen)||pending!=null&&!pending.isDone())return;
        ChessMatch game=ChessClient.game;if(game.position().white==game.humanWhite)return;String fen=game.position().fen();if(fen.equals(botFen))return;botFen=fen;ChessPosition snapshot=game.position().copy();ChessClient.status="Bot is thinking…";
        pending=CompletableFuture.supplyAsync(()->{try{var result=engine().search(snapshot,game.botElo,game.botElo>=2600?1000:250);return StockfishEngine.choose(snapshot,result,game.botElo,random);}catch(Exception e){throw new CompletionException(e);}},worker).whenComplete((move,error)->mc.execute(()->{
            if(ChessClient.game!=game||!game.position().fen().equals(fen))return;
            if(error!=null){ChessClient.status="Bot unavailable: "+message(error);botFen="";retryAt=System.currentTimeMillis()+5000;return;}
            botFen="";if(game.move(game.position().white?game.whiteId:game.blackId,move,System.nanoTime()/1e6)){ChessClient.receivedAt=System.nanoTime();ChessClient.status=game.finished()?game.result:"Your move • Bot ~"+game.botElo;ChessClient.saveLocal();}
        }));
    }
    public static CompletableFuture<StockfishEngine.Result> analyze(ChessPosition position){return CompletableFuture.supplyAsync(()->{try{return engine().search(position,0,1000);}catch(Exception e){throw new CompletionException(e);}},worker);}
    public static String message(Throwable error){while(error.getCause()!=null)error=error.getCause();return error.getMessage()==null?error.getClass().getSimpleName():error.getMessage();}
    public static void close(){worker.shutdownNow();if(engine!=null)engine.close();}
}
