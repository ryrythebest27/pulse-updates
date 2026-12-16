package ultrafps.pulse.phone.apps.web;

import com.google.gson.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

public final class WebPhoneChecks {
    private static int checks;
    private interface Attempt{void run()throws Exception;}
    private static void check(boolean value,String label){if(!value)throw new AssertionError(label);checks++;}
    private static void reject(Attempt action,String label)throws Exception{boolean failed=false;try{action.run();}catch(IOException|IllegalArgumentException|IllegalStateException e){failed=true;}check(failed,label);}
    private static byte[] framed(byte type,byte[] data)throws IOException{var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);out.writeInt(data.length+1);out.writeByte(type);out.write(data);return bytes.toByteArray();}
    private static WebProtocol.Frame read(byte[] bytes)throws IOException{return WebProtocol.read(new DataInputStream(new ByteArrayInputStream(bytes)));}
    public static void main(String[] args)throws Exception{
        var image=new BufferedImage(560,936,BufferedImage.TYPE_INT_RGB);var g=image.createGraphics();g.setColor(Color.CYAN);g.fillRect(0,0,560,936);g.dispose();var png=new ByteArrayOutputStream();ImageIO.write(image,"png",png);var frame=read(framed((byte)1,png.toByteArray()));check(frame.image().getWidth()==560&&frame.image().getRGB(10,10)==Color.CYAN.getRGB(),"Native PNG decodes exactly");
        for(int[] dimensions:new int[][]{{1,1},{561,936},{560,937}}){var wrong=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(dimensions[0],dimensions[1],BufferedImage.TYPE_INT_RGB),"png",wrong);reject(()->read(framed((byte)1,wrong.toByteArray())),"Wrong image dimensions rejected");}
        for(int n:new int[]{-1,0,1,WebProtocol.MAX_FRAME+1}){var b=new ByteArrayOutputStream();new DataOutputStream(b).writeInt(n);reject(()->read(b.toByteArray()),"Unsafe frame size rejected");}
        reject(()->read(new byte[]{0,0,0,20,1,2}),"Truncated frame rejected");reject(()->read(framed((byte)8,new byte[]{1})),"Unknown frame type rejected");reject(()->read(framed((byte)1,"jpeg".getBytes(StandardCharsets.US_ASCII))),"Non-PNG rejected");
        var status=read(framed((byte)2,"{\"state\":\"ready\",\"code\":\"official-site\"}".getBytes(StandardCharsets.UTF_8)));check(status.state().equals("ready")&&status.code().equals("official-site"),"Fixed status accepted");
        for(String bad:List.of("{\"state\":\"ready\",\"code\":\"x\",\"extra\":1}","{\"state\":\"ready\",\"state\":\"error\",\"code\":\"x\"}","{\"state\":\"execute\",\"code\":\"x\"}","{\"state\":\"ready\",\"code\":\"http://secret\"}"))reject(()->read(framed((byte)2,bad.getBytes(StandardCharsets.UTF_8))),"Malformed status rejected");
        reject(()->WebProtocol.command("executeScript"),"Arbitrary command rejected");var out=new ByteArrayOutputStream();WebProtocol.write(new DataOutputStream(out),WebProtocol.command("ping"));var in=new DataInputStream(new ByteArrayInputStream(out.toByteArray()));check(in.readInt()==14&&new String(in.readAllBytes(),StandardCharsets.UTF_8).equals("{\"cmd\":\"ping\"}"),"Command is length-prefixed UTF8");
        Path root=Path.of(args[0]).toAbsolutePath().resolve("run-"+UUID.randomUUID());Files.createDirectories(root);Path game=Files.createDirectory(root.resolve("game")),config=Files.createDirectory(root.resolve("config"));Path exe=WebBundle.extract(game);check(Files.isRegularFile(exe),"Only packaged helper extracted");check(WebBundle.extract(game).equals(exe),"Same verified bundle reused");
        Path profile=WebBundle.profile(config,UUID.fromString("00000000-0000-0000-0000-000000000078"),"krillion");check(profile.getFileName().toString().equals("krillion")&&profile.getParent().getParent().getFileName().toString().equals("pulse-web"),"Profile is app/account isolated");reject(()->WebBundle.profile(config,UUID.randomUUID(),"other"),"Unknown app profile rejected");
        Files.writeString(exe.getParent().resolve("extra.dll"),"unexpected");reject(()->WebBundle.extract(game),"Adjacent unknown library rejected");Files.delete(exe.getParent().resolve("extra.dll"));byte[] original=Files.readAllBytes(exe);Files.writeString(exe,"changed");reject(()->WebBundle.extract(game),"Changed helper executable rejected");check(Files.readString(exe).equals("changed"),"Changed file never silently replaced");Files.write(exe,original);
        if(args.length>1&&args[1].equals("live")){
            try(var browser=WebProcess.open(game,config,UUID.fromString("00000000-0000-0000-0000-000000000078"),"krillion")){
                reject(()->WebProcess.open(game,config,UUID.fromString("00000000-0000-0000-0000-000000000078"),"krillion"),"Concurrent use of the same profile is rejected");
                long until=System.currentTimeMillis()+20000;while((browser.image()==null||!browser.state().equals("ready"))&&browser.alive()&&System.currentTimeMillis()<until)Thread.sleep(50);long settled=browser.sequence();while(browser.sequence()<settled+8&&browser.alive()&&System.currentTimeMillis()<until)Thread.sleep(50);check(browser.image()!=null,"Actual Java bridge receives browser pixels: "+browser.state()+" / "+browser.code());browser.route("party");long seq=browser.sequence();until=System.currentTimeMillis()+8000;while(browser.sequence()<seq+10&&browser.alive()&&System.currentTimeMillis()<until)Thread.sleep(50);check(browser.sequence()>=seq+3,"Frames continue after fixed route command");
                ImageIO.write(browser.image(),"png",root.resolve("java-browser.png").toFile());var field=WebProcess.class.getDeclaredField("process");field.setAccessible(true);Process child=(Process)field.get(browser);browser.close();check(child.waitFor(3,java.util.concurrent.TimeUnit.SECONDS)&&!child.isAlive(),"Actual helper process exits through its lifecycle API");
            }
            check(WebBundle.extract(game).equals(exe),"Windows browser startup leaves no unexpected files beside its pinned DLLs");
            try(var browser=WebProcess.open(game,config,UUID.fromString("00000000-0000-0000-0000-000000000078"),"tiktok")){
                long until=System.currentTimeMillis()+20000;while((browser.image()==null||!browser.state().equals("ready"))&&browser.alive()&&System.currentTimeMillis()<until)Thread.sleep(50);long settled=browser.sequence();while(browser.sequence()<settled+8&&browser.alive()&&System.currentTimeMillis()<until)Thread.sleep(50);
                check(browser.image()!=null&&browser.state().equals("ready"),"Second app starts after Krillion: "+browser.state()+" / "+browser.code());
                ImageIO.write(browser.image(),"png",root.resolve("java-tiktok.png").toFile());
            }
            check(WebBundle.extract(game).equals(exe),"TikTok exit preserves the verified helper for another start");
        }
        System.out.println("WEB PHONE CHECKS="+checks+" PASS");
    }
}
