package ultrafps.pulse.chess;
import java.util.*;import java.io.*;import java.util.zip.GZIPOutputStream;
public final class ChessWireChecks {
 static int checks;
 static void check(boolean okay){if(!okay)throw new AssertionError();checks++;}
 interface Invalid {void run()throws Exception;}
 static void rejects(Invalid action)throws Exception{try{action.run();throw new AssertionError("Accepted invalid frame");}catch(IOException expected){checks++;}}
 public static void main(String[] args)throws Exception{
  String unicode="{\"player\":\"棋手 ♟\",\"moves\":\""+"e2e4 e7e5 ".repeat(2048)+"\"}";var parts=ChessWire.encode(unicode);check(unicode.equals(ChessWire.decode(parts)));
  StringBuilder varied=new StringBuilder();Random random=new Random(42);for(int i=0;i<50000;i++)varied.append((char)(' '+random.nextInt(90)));var split=ChessWire.encode(varied.toString());check(split.size()>1);check(split.stream().allMatch(s->s.length()<=ChessWire.CHUNK));check(varied.toString().equals(ChessWire.decode(split)));
  rejects(()->ChessWire.encode("x".repeat(ChessWire.MAX_TEXT+1)));rejects(()->ChessWire.decode(List.of()));rejects(()->ChessWire.decode(Collections.nCopies(ChessWire.MAX_PARTS+1,"a")));rejects(()->ChessWire.decode(List.of("x".repeat(ChessWire.CHUNK+1))));rejects(()->ChessWire.decode(List.of("!not-base64!")));rejects(()->ChessWire.decode(List.of("YQ==")));rejects(()->ChessWire.decode(List.of(split.getFirst())));
  var bytes=new ByteArrayOutputStream();try(var zip=new GZIPOutputStream(bytes)){zip.write(new byte[ChessWire.MAX_TEXT+1]);}rejects(()->ChessWire.decode(List.of(Base64.getEncoder().encodeToString(bytes.toByteArray()))));
  System.out.println("ALL "+checks+" CHESS WIRE CHECKS PASSED");
 }
}
