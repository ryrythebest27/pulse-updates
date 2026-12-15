package ultrafps.pulse.chess;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
/** A separate, bounded UCI process. Search never runs on Minecraft's render thread. */
public final class StockfishEngine implements AutoCloseable {
    public record Result(String best,int score,boolean mate,List<String> line,int depth){}
    private final Path executable;private Process process;private BufferedWriter input;private final BlockingQueue<String> lines=new LinkedBlockingQueue<>(2048);
    private int minimum=1320,maximum=3190;public String name="Stockfish 18";
    public StockfishEngine(Path executable){this.executable=executable;}
    private void send(String text)throws IOException{input.write(text);input.newLine();input.flush();}
    private void open()throws Exception{
        if(process!=null&&process.isAlive())return;
        lines.clear();process=new ProcessBuilder(executable.toAbsolutePath().toString()).redirectErrorStream(true).start();
        input=new BufferedWriter(new OutputStreamWriter(process.getOutputStream(),StandardCharsets.UTF_8));Process started=process;
        Thread reader=new Thread(()->{try(var out=new BufferedReader(new InputStreamReader(started.getInputStream(),StandardCharsets.UTF_8))){String line;while((line=readBoundedLine(out))!=null) { if(!lines.offer(line) && !line.startsWith("info ")){lines.poll();lines.offer(line);} }}catch(IOException ignored){}},"Pulse chess UCI output");reader.setDaemon(true);reader.start();
        send("uci");long end=System.nanoTime()+TimeUnit.SECONDS.toNanos(8);boolean ready=false;
        while(System.nanoTime()<end){String line=lines.poll(100,TimeUnit.MILLISECONDS);if(line==null)continue;if(line.startsWith("id name "))name=line.substring(8);
            if(line.startsWith("option name UCI_Elo ")){var m=java.util.regex.Pattern.compile("min (\\d+) max (\\d+)").matcher(line);if(m.find()){minimum=Integer.parseInt(m.group(1));maximum=Integer.parseInt(m.group(2));}}
            if(line.equals("uciok")){ready=true;break;}}
        if(!ready){close();throw new IOException("Chess engine did not finish starting");}
        send("setoption name Threads value 1");send("setoption name Hash value 32");send("setoption name Ponder value false");send("isready");await("readyok",5000);
    }
    private static String readBoundedLine(Reader reader)throws IOException {
        StringBuilder line=new StringBuilder();
        for(int c;(c=reader.read())!=-1;){
            if(c=='\n')return line.toString();
            if(c!='\r')line.append((char)c);
            if(line.length()>8192)throw new IOException("Chess engine output line exceeds limit");
        }
        return line.isEmpty()?null:line.toString();
    }
    private void await(String token,long milliseconds)throws Exception{long end=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(milliseconds);while(System.nanoTime()<end){String line=lines.poll(100,TimeUnit.MILLISECONDS);if(token.equals(line))return;}close();throw new IOException("Chess engine timed out");}
    public synchronized Result search(ChessPosition position,int elo,int milliseconds)throws Exception{
        open();lines.clear();send("setoption name UCI_LimitStrength value "+(elo>0&&elo<3200));send("setoption name UCI_Elo value "+Math.clamp(elo,minimum,maximum));send("position fen "+position.fen());send("go movetime "+Math.clamp(milliseconds,50,2000));
        int score=0,depth=0;boolean mate=false;List<String> pv=List.of();long end=System.nanoTime()+TimeUnit.MILLISECONDS.toNanos(milliseconds+5000);
        while(System.nanoTime()<end){String line=lines.poll(100,TimeUnit.MILLISECONDS);if(line==null)continue;
            if(line.startsWith("info ")){String[] words=line.split(" ");for(int i=1;i<words.length-1;i++){
                try{if(words[i].equals("depth"))depth=Integer.parseInt(words[i+1]);if(words[i].equals("score")&&i+2<words.length){mate=words[i+1].equals("mate");score=Integer.parseInt(words[i+2]);}if(words[i].equals("pv")){pv=List.of(Arrays.copyOfRange(words,i+1,words.length));break;}}catch(NumberFormatException ignored){}}
            }else if(line.startsWith("bestmove ")){String best=line.split(" ")[1];return new Result(position.find(best)==null?"":best,position.white?score:-score,mate,pv,depth);}
        }close();throw new IOException("Chess search timed out");
    }
    public static String choose(ChessPosition position,Result result,int elo,Random random){
        var moves=position.legalMoves();if(moves.isEmpty())return "";
        double blunder=elo<1320?Math.clamp((1320-elo)/1320.0,0,1)*.96:0;
        if(random.nextDouble()<blunder||position.find(result.best())==null)return moves.get(random.nextInt(moves.size())).uci();
        return result.best();
    }
    @Override public synchronized void close(){if(process!=null){try{send("quit");}catch(Exception ignored){}process.destroy();process=null;}input=null;lines.clear();}
}
