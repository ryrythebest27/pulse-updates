package ultrafps.pulse.security;

import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import jdk.jfr.*;
import ultrafps.pulse.Setting;
import ultrafps.pulse.chess.StockfishEngine;

public final class SecurityChecks {
    private static int checks;
    private static void check(boolean pass, String message) {
        if (!pass) throw new AssertionError(message);
        checks++;
    }
    public static void main(String[] args) throws Exception {
        RequestedText response = new RequestedText();
        check(response.accept("game",0,1,"unrequested",100)==null,"Unsolicited clipboard reply rejected");
        response.request("game",100);
        check(response.accept("other",0,1,"wrong game",100)==null,"Wrong game rejected");
        check(response.accept("game",-1,1,"negative index",100)==null,"Negative index rejected");
        check(response.accept("game",0,129,"too many",100)==null,"Too many chunks rejected");
        check(response.accept("game",0,1,"x".repeat(8193),100)==null,"Oversized chunk rejected");
        check(response.accept("game",1,2,"second",100)==null,"Out-of-order chunks wait");
        check(response.accept("game",0,3,"changed count",100)==null,"Changed chunk count rejected");
        check("firstsecond".equals(response.accept("game",0,2,"first",100)),"Ordered complete export returned");
        check(response.accept("game",0,1,"replayed",100)==null,"Completed response cannot replay");
        response.request("game",100);
        check(response.accept("game",0,1,"late",15101)==null,"Expired request rejected");
        response.request("game",200);
        response.clear();
        check(response.accept("game",0,1,"disconnected",200)==null,"Disconnect clears request");

        Setting.Num number = new Setting.Num("a","A","",5,0,10,.5,"");
        for(String malformed : List.of("NaN","Infinity","-Infinity")) {
            number.load(malformed);
            check(number.v==5,"Nonfinite setting restores default: "+malformed);
        }
        number.load("100");check(number.v==10,"Numeric upper limit enforced");
        number.load("-100");check(number.v==0,"Numeric lower limit enforced");
        Setting.Text text = new Setting.Text("text","Text","","",4);
        text.load("abcdef");check(text.v.equals("abcd"),"Saved text length bounded");

        Path temp = Files.createTempFile("pulse-hash-check-", ".bin");
        try {
            Files.write(temp,new byte[]{1,2,3,4});String expected=VerifiedFiles.sha256(temp);
            check(VerifiedFiles.matches(temp,expected),"Matching bytes accepted");
            Files.write(temp,new byte[]{1,2,3,5});
            check(!VerifiedFiles.matches(temp,expected),"Same-size tampering rejected");
            try { VerifiedFiles.require(temp,expected);throw new AssertionError("Bad executable accepted"); }
            catch(IOException good){checks++;}
        } finally { Files.deleteIfExists(temp); }
        if(args.length>0)check(VerifiedFiles.matches(Path.of(args[0]),VerifiedFiles.STOCKFISH_SHA256),"Actual bundled engine hash verified");

        Method read = StockfishEngine.class.getDeclaredMethod("readBoundedLine",Reader.class);
        read.setAccessible(true);
        check("uciok".equals(read.invoke(null,new StringReader("uciok\r\n"))),"UCI CRLF handled");
        check(read.invoke(null,new StringReader(""))==null,"Empty UCI EOF handled");
        try {read.invoke(null,new StringReader("x".repeat(8193)));throw new AssertionError("Oversized UCI line accepted");}
        catch(InvocationTargetException good){check(good.getCause() instanceof IOException,"Oversized UCI line rejected");}
        try(Recording recording=new Recording(Configuration.getConfiguration("profile"))) {
            RecordingPrivacy.apply(recording);
            for(String event:List.of("jdk.JVMInformation","jdk.InitialEnvironmentVariable","jdk.InitialSystemProperty","jdk.SystemProcess"))
                check("false".equals(recording.getSettings().get(event+"#enabled")),"Sensitive JFR event disabled: "+event);
        }
        System.out.println("SECURITY_CHECKS PASS "+checks);
    }
}
