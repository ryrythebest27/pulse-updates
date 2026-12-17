package ultrafps.pulse.phone.apps.web;

import com.google.gson.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;

/** Bounded synthetic Unicode/queue regressions. Unsafe bypasses the browser
 * constructor: no helper, profile, process, account, clipboard or network exists. */
public final class WebTextInputChecks {
    private static int checks;
    private static void yes(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
    private static void rejects(Runnable r,String why){boolean bad=false;try{r.run();}catch(RuntimeException expected){bad=true;}yes(bad,why);}
    private static Field field(String name)throws Exception{var f=WebProcess.class.getDeclaredField(name);f.setAccessible(true);return f;}
    private static WebProcess fake(ArrayBlockingQueue<JsonObject> queue)throws Exception{var unsafe=Class.forName("sun.misc.Unsafe");var f=unsafe.getDeclaredField("theUnsafe");f.setAccessible(true);var p=(WebProcess)unsafe.getMethod("allocateInstance",Class.class).invoke(f.get(null),WebProcess.class);field("commands").set(p,queue);yes(field("process").get(p)==null&&field("reader").get(p)==null&&field("writer").get(p)==null,"constructor-free fixture has no process/threads");return p;}
    private static String joined(Queue<JsonObject> queue)throws Exception{var out=new StringBuilder();for(var value:queue){yes(value.keySet().equals(Set.of("cmd","text"))&&value.get("cmd").getAsString().equals("text"),"paste emits only bounded text packets");String text=value.get("text").getAsString();yes(WebTextInput.valid(text,256,true)&&!text.isEmpty(),"each packet is complete bounded Unicode");var bytes=new ByteArrayOutputStream();WebProtocol.write(new DataOutputStream(bytes),value);yes(bytes.size()<=4100,"actual UTF8 command framing remains bounded");out.append(text);}return out.toString();}
    private static void unicode(){
        yes(WebTextInput.MAX_PASTE==4096&&WebTextInput.PACKET==256,"public text limits");
        yes(WebTextInput.valid("",0,false)&&!WebTextInput.valid(null,256,true)&&!WebTextInput.valid("",-1,true),"empty/null/negative bound");
        for(String invalid:List.of("\uD800","\uDC00","\uD800x","x\uDC00","\uD800\uD800","\0","\t","\u007f","\u0085"))yes(!WebTextInput.valid(invalid,256,true),"malformed or control rejected");
        String emoji=new String(Character.toChars(0x1F680)),supplementary=new String(Character.toChars(0x1D800));yes(WebTextInput.valid(emoji+supplementary,4,false),"supplementary codepoints preserved");
        yes(WebTextInput.valid("one\ntwo",7,true)&&!WebTextInput.valid("one\ntwo",7,false),"newline policy explicit");
        yes(WebTextInput.paste("one\r\ntwo\rthree\t\0").equals("one\ntwo\nthree"),"paste normalizes CRLF/CR and removes other controls");
        yes(WebTextInput.paste("x".repeat(4096)).length()==4096&&WebTextInput.paste("x".repeat(4097))==null,"no partial overlimit paste");
        yes(WebTextInput.paste("\t".repeat(65536)).isEmpty()&&WebTextInput.paste("\t".repeat(65537))==null,"raw clipboard scan bounded");
        yes(WebTextInput.paste("a\uD800")==null&&WebTextInput.paste("\uDC00")==null,"malformed paste rejected whole");
        String boundary="a".repeat(255)+emoji+"z".repeat(255);var chunks=WebTextInput.chunks(boundary);yes(chunks.getFirst().length()==255&&String.join("",chunks).equals(boundary),"packet boundary never splits surrogate pair");rejects(()->chunks.add("x"),"chunks immutable");
        yes(WebTextInput.chunks(emoji.repeat(2048)).size()==16,"4096UTF16 emoji paste fully chunked");yes(WebTextInput.chunks("").isEmpty(),"empty paste sends no packet");rejects(()->WebTextInput.chunks("z".repeat(4097)),"chunks reject excess instead of truncating");
        var typed=new WebTextInput.Typed();yes(typed.push('\uD83D').isEmpty()&&typed.push('\uDE80').equals(emoji),"typed emoji emitted once when complete");yes(typed.push('\uDE80').isEmpty(),"isolated low never emitted");typed.push('\uD83D');typed.clear();yes(typed.push('\uDE80').isEmpty(),"clear prevents crossfocus pair");typed.push('\uD83D');yes(typed.push('a').equals("a")&&typed.push('\uDE80').isEmpty(),"ordinary char discards old pending high");typed.push('\uD83D');typed.push('\uD835');yes(typed.push('\uD800').isEmpty()&&typed.push('\uDC00').equals(new String(new char[]{'\uD800','\uDC00'})),"new high replaces malformed preceding high");typed.push('\uD83D');yes(typed.push('\n').isEmpty()&&typed.push('\uDE80').isEmpty(),"control clears pending state");
        var random=new Random(541);for(int n=0;n<3000;n++){var text=new StringBuilder();int length=random.nextInt(1600);for(int i=0;i<length;i++){int[] cps={0x61,0xE9,0x4E2D,0x1F680,0x1D800,0x10FFFF,0xA};text.appendCodePoint(cps[random.nextInt(cps.length)]);}if(text.length()>4096)continue;var packets=WebTextInput.chunks(text.toString());yes(String.join("",packets).contentEquals(text),"deterministicUnicode chunk roundtrip");for(String packet:packets)yes(WebTextInput.valid(packet,256,true),"fuzz packet has no isolated UTF16 unit");}
    }
    private static void queue()throws Exception{
        var queue=new ArrayBlockingQueue<JsonObject>(32);var p=fake(queue);
        try{
            String source="first\r\n"+"🟩".repeat(1200)+"\rlast";yes(p.paste(source)&&joined(queue).equals(WebTextInput.paste(source)),"process paste preserves complete multiline Unicode");queue.clear();
            for(int i=0;i<31;i++){var sentinel=new JsonObject();sentinel.addProperty("n",i);queue.add(sentinel);}var prior=List.copyOf(queue);yes(!p.paste("a".repeat(300))&&List.copyOf(queue).equals(prior),"insufficient queue space rejects all paste packets without reordering prior commands");queue.clear();
            yes(!p.paste("a".repeat(4097))&&queue.isEmpty()&&!p.paste("\uD800")&&queue.isEmpty(),"invalid/excess process paste sends nothing");
            p.text("\uD800");p.text("\uDC00");p.text("x".repeat(257));p.text("");p.text(null);yes(queue.isEmpty(),"raw text sender rejects half emoji/overlimit/empty/null");p.text("😀");yes(queue.size()==1&&joined(queue).equals("😀"),"complete emoji is one raw text packet");queue.clear();
            for(int mods=0;mods<16;mods++){p.key("ENTER",mods);var o=queue.remove();yes(o.size()==3&&o.get("mods").getAsInt()==mods,"key modifier bitset preserved exactly");}for(int invalid:new int[]{-1,16,31,Integer.MAX_VALUE})rejects(()->p.key("ENTER",invalid),"key modifiers strict0to15");yes(queue.isEmpty(),"invalid modifier emits nothing");p.key("ENTER");yes(!queue.remove().has("mods"),"legacy key API compatible");
            var start=new CountDownLatch(1);String a="A".repeat(3200),b="中".repeat(3200);var results=new boolean[2];Thread left=new Thread(()->{try{start.await();results[0]=p.paste(a);}catch(InterruptedException e){Thread.currentThread().interrupt();}}),right=new Thread(()->{try{start.await();results[1]=p.paste(b);}catch(InterruptedException e){Thread.currentThread().interrupt();}});left.start();right.start();start.countDown();left.join(3000);right.join(3000);yes(!left.isAlive()&&!right.isAlive()&&results[0]&&results[1],"concurrent bounded pastes finish");String actual=joined(queue);yes(actual.equals(a+b)||actual.equals(b+a),"concurrent paste packets never interleave");queue.clear();
            field("closed").setBoolean(p,true);yes(!p.paste("text")&&!p.paste("")&&queue.isEmpty(),"closed process queues no paste");
        }finally{field("closed").setBoolean(p,true);queue.clear();}
    }
    public static void main(String[] args)throws Exception{String old=System.getProperty("pulse.web.disabled");try{System.setProperty("pulse.web.disabled","true");yes(WebProcess.disabled(),"real helper absolutely disabled");unicode();queue();System.out.println("WEB TEXT INPUT PASS "+checks+" synthetic Unicode/atomicqueue cases; no helper/account/network/clipboard accessed");}finally{if(old==null)System.clearProperty("pulse.web.disabled");else System.setProperty("pulse.web.disabled",old);}}
}
