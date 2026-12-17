package ultrafps.pulse.phone.apps.web;

import com.google.gson.JsonObject;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ArrayBlockingQueue;

/** Private no-process protocol/receipt checks; never included in the client. */
public final class WebUploadProtocolChecks {
    private static int checks;
    private static void check(boolean value,String text){if(!value)throw new AssertionError(text);checks++;}
    private static void set(Object target,String name,Object value)throws Exception{var field=target.getClass().getDeclaredField(name);field.setAccessible(true);field.set(target,value);}
    @SuppressWarnings("unchecked") private static ArrayBlockingQueue<JsonObject> queue(WebProcess value)throws Exception{var field=WebProcess.class.getDeclaredField("commands");field.setAccessible(true);return (ArrayBlockingQueue<JsonObject>)field.get(value);}
    private static WebProcess fake()throws Exception{Class<?> unsafe=Class.forName("sun.misc.Unsafe");var field=unsafe.getDeclaredField("theUnsafe");field.setAccessible(true);var result=(WebProcess)unsafe.getMethod("allocateInstance",Class.class).invoke(field.get(null),WebProcess.class);set(result,"commands",new ArrayBlockingQueue<JsonObject>(32));return result;}
    private static WebProtocol.Frame frame(String state,String code)throws Exception{var object=new JsonObject();object.addProperty("state",state);object.addProperty("code",code);byte[] raw=object.toString().getBytes(StandardCharsets.UTF_8);var output=new ByteArrayOutputStream();var data=new DataOutputStream(output);data.writeInt(raw.length+1);data.writeByte(2);data.write(raw);return WebProtocol.read(new DataInputStream(new ByteArrayInputStream(output.toByteArray())));}
    public static void main(String[] args)throws Exception{
        String a="a".repeat(32),b="b".repeat(32),path="C:\\clips\\11111111-1111-4111-8111-111111111111.mp4";
        var incoming=frame("ready","upload-"+a);check(WebProtocol.uploadTicket(incoming.state(),incoming.code()).equals(a),"Real framed status exposes exact pending ticket");
        for(String code:new String[]{"upload-selected","upload-canceled","upload-expired","upload-"+"A".repeat(32),"upload-"+"a".repeat(31),"prefix-upload-"+a,"upload-"+a+"0","",null})check(WebProtocol.uploadTicket("ready",code).isEmpty(),"Fixed/malformed code is never a picker request");
        check(WebProtocol.uploadTicket("blocked","upload-"+a).isEmpty()&&WebProtocol.uploadTicket(null,"upload-"+a).isEmpty(),"Only ready can request native selection");
        var process=fake();var queue=queue(process);process.acceptStatus("ready","upload-"+a);check(process.uploadTicket().equals(a)&&queue.isEmpty(),"Request metadata never chooses/sends a clip");
        process.acceptStatus("ready","official-full");check(process.uploadTicket().equals(a),"Ordinary late page-ready status does not lose request event");
        check(process.upload(a,path),"Explicit bounded selection queued");var command=queue.remove();check(command.size()==3&&command.get("cmd").getAsString().equals("upload")&&command.get("ticket").getAsString().equals(a)&&command.get("path").getAsString().equals(path),"Upload command has only exact schema fields");
        check(process.uploadTicket().isEmpty()&&!process.upload(a,path)&&queue.isEmpty(),"Selection is consumed locally before another click");process.acceptStatus("ready","upload-"+a);check(process.uploadTicket().isEmpty(),"Repeated heartbeat cannot reopen consumed picker");
        process.acceptStatus("ready","upload-"+b);check(process.upload(b,"")&&queue.remove().get("path").getAsString().isEmpty(),"Explicit cancellation sends empty path");
        process.acceptStatus("ready","upload-"+a);for(String invalid:new String[]{"relative.mp4","C:\\clips\\notes.txt","C:\\clips\\name.mp4","\\\\server\\clips\\11111111-1111-4111-8111-111111111111.mp4","C:\\clips\\bad\n.mp4","C:\\clips\\"+'\ud800'+".mp4","x".repeat(769)})check(!process.upload(a,invalid)&&queue.isEmpty(),"Malformed/UNC/nonclip/oversized selection is not queued");
        check(!process.upload("wrong",path)&&!process.upload(a,null),"Unrelated ticket and null selection rejected");
        for(int i=0;i<32;i++)queue.add(WebProtocol.command("ping"));check(!process.upload(a,path)&&process.uploadTicket().equals(a),"Queue backpressure preserves manual choice for retry");queue.clear();
        process.acceptStatus("ready","upload-canceled");check(process.uploadTicket().isEmpty(),"Cancellation event clears pending picker");String c="c".repeat(32);process.acceptStatus("ready","upload-"+c);check(process.uploadTicket().equals(c),"Fresh request exists before expiry");process.acceptStatus("blocked","upload-expired");check(process.uploadTicket().isEmpty(),"Expiration clears pending picker");
        process.acceptStatus("ready","upload-"+a);process.acceptStatus("error","browser-closed");check(process.uploadTicket().isEmpty(),"Browser error clears request metadata");
        set(process,"closed",true);process.acceptStatus("ready","upload-"+c);check(process.uploadTicket().isEmpty(),"Late status cannot revive a closed picker");check(!process.upload(c,path)&&queue.isEmpty(),"Closed process accepts no transfer");
        System.out.println("WEB UPLOAD JAVA CHECKS="+checks+" PASS; no process, filesystem or network operations");
    }
}
