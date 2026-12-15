package ultrafps.pulse.update.core;

import ultrafps.pulse.update.core.*;
import com.google.gson.*;
import java.io.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.jar.*;

/** Real filesystem and isolated process tests. Only disposable fixtures are modified. */
public final class UpdateChecks {
    private static int checks;
    private static final KeyPair KEY;
    static{try{KEY=KeyPairGenerator.getInstance("Ed25519").generateKeyPair();}catch(Exception e){throw new AssertionError(e);}}
    private static void yes(boolean v,String message){checks++;if(!v)throw new AssertionError(message);}
    private interface Attempt{void run()throws Exception;}
    private static void reject(Attempt a,String message)throws Exception{boolean failed=false;try{a.run();}catch(Exception e){failed=true;}yes(failed,message);}
    private static Path root;
    private static Path folder(String name)throws IOException{return Files.createDirectory(root.resolve(name));}
    private static void jar(Path file,String id,String version,String extra)throws Exception{
        try(var out=new JarOutputStream(Files.newOutputStream(file,StandardOpenOption.CREATE_NEW))){
            out.putNextEntry(new JarEntry("fabric.mod.json"));out.write(("{\"schemaVersion\":1,\"id\":\""+id+"\",\"version\":\""+version+"\",\"depends\":{\"minecraft\":\"~26.3\"}}").getBytes(StandardCharsets.UTF_8));out.closeEntry();
            out.putNextEntry(new JarEntry(extra));byte[] data=new byte[6000];new Random(31).nextBytes(data);out.write(data);out.closeEntry();
        }
    }
    private static JsonObject payload(Path file,String version)throws Exception{
        JsonObject p=new JsonObject();p.addProperty("schema",1);p.addProperty("modId","pulse");p.addProperty("minecraft","26.3");p.addProperty("version",version);p.addProperty("fileName","pulse-"+version+"+26.3.jar");p.addProperty("url","https://github.com/"+SignedRelease.REPOSITORY+"/releases/download/v"+version+"/pulse-"+version+"+26.3.jar");p.addProperty("sha256",SignedRelease.hash(file));p.addProperty("size",Files.size(file));p.addProperty("releasedAt",1800000000L);p.addProperty("notes","Original games and safe save improvements.");return p;
    }
    private static byte[] sign(JsonObject p)throws Exception{return sign(p.toString().getBytes(StandardCharsets.UTF_8));}
    private static byte[] sign(byte[] p)throws Exception{
        Signature s=Signature.getInstance("Ed25519");s.initSign(KEY.getPrivate());s.update(p);JsonObject o=new JsonObject();o.addProperty("signed",Base64.getEncoder().encodeToString(p));o.addProperty("signature",Base64.getEncoder().encodeToString(s.sign()));return o.toString().getBytes(StandardCharsets.UTF_8);
    }
    private static SignedRelease verify(byte[] b)throws Exception{return SignedRelease.verify(b,KEY.getPublic());}
    public static void main(String[] a)throws Exception{
        if(a.length==2&&a[0].equals("hold")){
            try(var ch=SafeUpdateFiles.lockChannel(Path.of(a[1]));var lock=ch.lock(0,Long.MAX_VALUE,true)){
                System.out.println("LOCKED");System.out.flush();while(System.in.read()!=-1){}
            }return;
        }
        root=Path.of(a[0]).toAbsolutePath().normalize();Files.createDirectories(root);
        root=folder("run-"+UUID.randomUUID());
        versions();json();
        Path newer=root.resolve("new.jar");jar(newer,"pulse","5.31.0","assets/sample.bin");JsonObject p=payload(newer,"5.31.0");byte[] signed=sign(p);SignedRelease release=verify(signed);release.checkJar(newer);yes(true,"verified valid release");
        reject(()->SignedRelease.verify(signed,KeyPairGenerator.getInstance("Ed25519").generateKeyPair().getPublic()),"reject foreign signing key");
        JsonObject envelope=JsonParser.parseString(new String(signed,StandardCharsets.UTF_8)).getAsJsonObject();envelope.addProperty("signed",Base64.getEncoder().encodeToString("{}".getBytes(StandardCharsets.UTF_8)));reject(()->verify(envelope.toString().getBytes(StandardCharsets.UTF_8)),"reject changed signed data");
        for(String key:List.of("schema","modId","minecraft","version","fileName","url","sha256","size","releasedAt","notes")){
            JsonObject bad=p.deepCopy();bad.remove(key);reject(()->verify(sign(bad)),"missing "+key);
        }
        Map<String,JsonElement> badValues=new LinkedHashMap<>();badValues.put("schema",new JsonPrimitive(2));badValues.put("modId",new JsonPrimitive("sodium"));badValues.put("minecraft",new JsonPrimitive("26.4"));badValues.put("version",new JsonPrimitive("../../evil"));badValues.put("fileName",new JsonPrimitive("../pulse.jar"));badValues.put("url",new JsonPrimitive("https://evil.example/pulse.jar"));badValues.put("sha256",new JsonPrimitive("0"));badValues.put("size",new JsonPrimitive(192L*1024*1024+1));badValues.put("releasedAt",new JsonPrimitive(0));badValues.put("notes",new JsonPrimitive("bad\0notes"));
        for(var entry:badValues.entrySet()){JsonObject bad=p.deepCopy();bad.add(entry.getKey(),entry.getValue());reject(()->verify(sign(bad)),"reject invalid "+entry.getKey());}
        JsonObject duplicate=p.deepCopy();duplicate.addProperty("url","https://github.com/"+SignedRelease.REPOSITORY+"/releases/download/v5.31.0/pulse-5.31.0+26.3.jar?other=1");reject(()->verify(sign(duplicate)),"reject release URL query");
        reject(()->verify(sign((p.toString().substring(0,p.toString().length()-1)+",\"version\":\"5.31.0\"}").getBytes(StandardCharsets.UTF_8))),"duplicate signed fields");
        reject(()->release.checkJar(root.resolve("absent.jar")),"missing download");
        Path other=root.resolve("other.jar");jar(other,"sodium","5.31.0","assets/sample.bin");reject(()->SignedRelease.jarVersion(other,null),"reject other mod");
        Path unsafe=root.resolve("unsafe.jar");jar(unsafe,"pulse","5.31.0","../escape");reject(()->SignedRelease.jarVersion(unsafe,null),"reject JAR traversal");
        reject(()->SignedRelease.jarVersion(newer,"5.32.0"),"reject wrong metadata version");
        hosts();apply(newer,release);plans(signed);
        if(a.length>1)processes(Path.of(a[1]),newer,signed,release);
        if(a.length>2){Path real=Path.of(a[2]);String realVersion=SignedRelease.jarVersion(real,null);verify(sign(payload(real,realVersion))).checkJar(real);yes(true,"actual release JAR passes signed updater validation");}
        System.out.println("SIGNED UPDATE CHECKS="+checks+" PASS");
    }
    private static void versions()throws Exception{
        String[] order={"1.0.0-alpha","1.0.0-alpha.1","1.0.0-alpha.beta","1.0.0-beta","1.0.0-beta.2","1.0.0-beta.11","1.0.0-rc.1","1.0.0","5.30.1","5.31.0-dev.2","5.31.0-dev.3","5.31.0","5.32.0"};
        for(int i=0;i<order.length;i++){yes(new ReleaseVersion(order[i]).compareTo(new ReleaseVersion(order[i]))==0,"same version");for(int j=i+1;j<order.length;j++)yes(new ReleaseVersion(order[i]).compareTo(new ReleaseVersion(order[j]))<0,"semantic order "+order[i]+" < "+order[j]);}
        for(String v:List.of("","1","1.2","v1.2.3","01.2.3","1.2.3-01","1.2.3-","1.2.3+evil","9999999.1.1","1.2.3-999999999999999","../1.2.3"))reject(()->new ReleaseVersion(v),"bad semantic version");
    }
    private static void json()throws Exception{
        for(String s:List.of("[]","{}{}","{\"a\":1,\"a\":2}","{a:1}","{\"a\":NaN}","{\"a\":1,}","{\"a\":/*x*/1}","{\"a\":"+"[".repeat(15)+"0"+"]".repeat(15)+"}"))reject(()->StrictJson.object(s.getBytes(StandardCharsets.UTF_8),1000),"reject ambiguous JSON");
        reject(()->StrictJson.object(new byte[]{(byte)0xff},100),"reject invalid UTF8");reject(()->StrictJson.object(new byte[20],10),"reject oversized JSON");
        JsonObject fractional=new JsonObject();fractional.addProperty("x",1.5);reject(()->StrictJson.integer(fractional,"x",0,10),"reject fractional integer");
    }
    private static void hosts(){
        for(String u:List.of("http://github.com/a","https://github.com.evil.example/a","https://user@github.com/a","https://github.com:444/a","https://127.0.0.1/a","file:///C:/secret","https://raw.githubusercontent.com/other/repo/main/a"))yes(!ReleaseDownload.allowed(java.net.URI.create(u),true),"reject host "+u);
        yes(ReleaseDownload.allowed(SignedRelease.MANIFEST,false),"fixed manifest");yes(ReleaseDownload.allowed(java.net.URI.create("https://release-assets.githubusercontent.com/asset?sig=abc"),true),"signed GitHub CDN redirect");yes(!ReleaseDownload.allowed(java.net.URI.create("https://github.com/a"),false),"manifest cannot redirect");
    }
    private static Path[] fixture(String name,Path newer)throws Exception{
        Path dir=folder(name),mods=Files.createDirectory(dir.resolve("mods")),stage=Files.createDirectory(dir.resolve("stage"));
        jar(mods.resolve("pulse-old.jar"),"pulse","5.30.1","assets/old.bin");Files.copy(newer,stage.resolve("payload.jar"));return new Path[]{mods,stage};
    }
    private static void apply(Path newer,SignedRelease release)throws Exception{
        for(String name:List.of("changed","occupied","badpayload","success")){
            Path[] f=fixture(name,newer);Path mods=f[0],stage=f[1],old=mods.resolve("pulse-old.jar");String hash=SignedRelease.hash(old);
            Files.writeString(mods.resolve("unrelated.jar"),"preserve other mods");Files.writeString(mods.getParent().resolve("world-save.dat"),"preserve world");
            if(name.equals("changed")){Files.writeString(old,"changed");reject(()->SafeUpdateFiles.apply(mods,stage,"pulse-old.jar",hash,release),"changed old file rejected");}
            else if(name.equals("occupied")){Files.writeString(mods.resolve(release.fileName()),"existing file");reject(()->SafeUpdateFiles.apply(mods,stage,"pulse-old.jar",hash,release),"occupied name rejected");yes(SignedRelease.hash(old).equals(hash),"old preserved");yes(Files.readString(mods.resolve(release.fileName())).equals("existing file"),"occupied file preserved");}
            else if(name.equals("badpayload")){Files.writeString(stage.resolve("payload.jar"),"tampered");reject(()->SafeUpdateFiles.apply(mods,stage,"pulse-old.jar",hash,release),"tampered payload rejected");yes(SignedRelease.hash(old).equals(hash),"old preserved after bad download");}
            else{
                Path backup=SafeUpdateFiles.apply(mods,stage,"pulse-old.jar",hash,release);yes(Files.isRegularFile(backup)&&SignedRelease.hash(backup).equals(hash),"backup exact");yes(!Files.exists(old),"old JAR no longer directly loaded");release.checkJar(mods.resolve(release.fileName()));yes(true,"new release exact");
                reject(()->SafeUpdateFiles.apply(mods,stage,release.fileName(),release.sha256(),release),"repeat update rejected");
            }
            yes(Files.readString(mods.resolve("unrelated.jar")).equals("preserve other mods"),"other mod untouched");yes(Files.readString(mods.getParent().resolve("world-save.dat")).equals("preserve world"),"world untouched");
        }
        Path safe=folder("paths");for(String name:List.of("..",".","../other","C:\\mods","a/b","a\\b","file:stream","x\0x"))reject(()->SafeUpdateFiles.child(safe,name),"path rejected");
        Path[] f=fixture("downgrade",newer);Files.delete(f[0].resolve("pulse-old.jar"));jar(f[0].resolve("pulse-old.jar"),"pulse","5.32.0","assets/old.bin");reject(()->SafeUpdateFiles.apply(f[0],f[1],"pulse-old.jar",SignedRelease.hash(f[0].resolve("pulse-old.jar")),release),"downgrade rejected");
        Path[] rollback=fixture("rollback",newer);String prior=SignedRelease.hash(rollback[0].resolve("pulse-old.jar"));int[] moves={0};
        reject(()->SafeUpdateFiles.apply(rollback[0],rollback[1],"pulse-old.jar",prior,release,(from,to)->{if(++moves[0]==2)throw new IOException("Simulated disk failure");SafeUpdateFiles.atomicMove(from,to);}),"disk failure after backup surfaced");
        yes(moves[0]==3&&SignedRelease.hash(rollback[0].resolve("pulse-old.jar")).equals(prior),"rollback restored exact old JAR");yes(!Files.exists(rollback[0].resolve(release.fileName())),"failed install left no replacement");
    }
    private static void plans(byte[] manifest)throws Exception{
        Path dir=folder("plans"),mods=Files.createDirectory(dir.resolve("mods")),file=dir.resolve("plan.json");
        UpdatePlan plan=new UpdatePlan(mods,"pulse.jar","a".repeat(64),ProcessHandle.current().pid(),System.currentTimeMillis()+60_000,manifest);SafeUpdateFiles.create(file,plan.bytes());
        UpdatePlan read=UpdatePlan.read(file,SignedRelease.hash(file));yes(read.mods().equals(mods)&&Arrays.equals(read.manifest(),manifest),"exact plan roundtrip");reject(()->UpdatePlan.read(file,"b".repeat(64)),"modified plan hash rejected");
        JsonObject bad=JsonParser.parseString(new String(plan.bytes(),StandardCharsets.UTF_8)).getAsJsonObject();bad.addProperty("oldName","../escape.jar");Files.writeString(file,bad.toString());reject(()->UpdatePlan.read(file,SignedRelease.hash(file)),"plan traversal rejected");
        bad.addProperty("oldName","pulse.jar");bad.addProperty("expires",System.currentTimeMillis()-1);Files.writeString(file,bad.toString());reject(()->UpdatePlan.read(file,SignedRelease.hash(file)),"expired plan rejected");
    }
    private static String java(){return Path.of(System.getProperty("java.home"),"bin","java.exe").toString();}
    private static Process hold(Path mods)throws Exception{
        Process p=new ProcessBuilder(java(),"-cp",System.getProperty("java.class.path"),UpdateChecks.class.getName(),"hold",mods.toString()).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        String line=new BufferedReader(new InputStreamReader(p.getInputStream(),StandardCharsets.UTF_8)).readLine();
        if(!"LOCKED".equals(line)){p.destroyForcibly();throw new AssertionError("Lock process failed");}return p;
    }
    private static void stop(Process p)throws Exception{if(p==null)return;p.getOutputStream().close();if(!p.waitFor(5,TimeUnit.SECONDS)){p.destroyForcibly();throw new AssertionError("Child process did not close");}}
    private static void finished(Process p,Path stage,String expected)throws Exception{
        yes(p.waitFor(8,TimeUnit.SECONDS),"helper completed");yes(p.exitValue()==0,"helper exited cleanly");
        String result=Files.readString(stage.resolve("result.txt"));yes(result.startsWith(expected),"expected helper result "+expected+"; got "+result);
    }
    private static Process helper(Path jar,Path stage,String hash)throws IOException{return new ProcessBuilder(java(),"-jar",jar.toString(),stage.resolve("plan.json").toString(),hash).redirectError(ProcessBuilder.Redirect.INHERIT).start();}
    private static void processes(Path ecj,Path newer,byte[] signed,SignedRelease release)throws Exception{
        // Compile a replacement public-key class into a test-only helper. Production key is never read.
        Path generated=folder("test-key-source"),keySource=generated.resolve("TrustedReleaseKey.java"),keyClasses=Files.createDirectory(generated.resolve("classes"));
        String publicKey=Base64.getEncoder().encodeToString(KEY.getPublic().getEncoded());
        Files.writeString(keySource,"package ultrafps.pulse.update.core; public final class TrustedReleaseKey { public static java.security.PublicKey get() throws java.security.GeneralSecurityException { return SignedRelease.publicKey(\""+publicKey+"\"); }}");
        Process compiler=new ProcessBuilder(java(),"-jar",ecj.toString(),"-25","-proc:none","-warn:none","-classpath",System.getProperty("java.class.path"),"-d",keyClasses.toString(),keySource.toString()).inheritIO().start();yes(compiler.waitFor(15,TimeUnit.SECONDS)&&compiler.exitValue()==0,"ephemeral test trust compiled");
        Path helperJar=generated.resolve("test-helper.jar");Map<String,byte[]> files=new TreeMap<>();
        files.put("META-INF/MANIFEST.MF","Manifest-Version: 1.0\r\nMain-Class: ultrafps.pulse.update.core.UpdateHelper\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
        for(String cp:System.getProperty("java.class.path").split(java.io.File.pathSeparator)){
            Path entry=Path.of(cp);
            if(Files.isDirectory(entry)){
                Path core=entry.resolve("ultrafps/pulse/update/core");if(Files.isDirectory(core))try(var paths=Files.list(core)){
                    for(Path file:paths.filter(f->f.toString().endsWith(".class")).toList()){
                        String n=file.getFileName().toString();if(!n.startsWith("TrustedReleaseKey")&&!n.startsWith("ReleaseDownload")&&!n.startsWith("UpdateChecks"))files.putIfAbsent("ultrafps/pulse/update/core/"+n,Files.readAllBytes(file));
                    }
                }
            }else if(cp.contains("gson")&&cp.endsWith(".jar"))try(var jar=new JarFile(entry.toFile())){
                var entries=jar.entries();while(entries.hasMoreElements()){var e=entries.nextElement();if(e.getName().startsWith("com/google/gson/")&&e.getName().endsWith(".class"))try(var in=jar.getInputStream(e)){files.put(e.getName(),in.readAllBytes());}}
            }
        }
        files.put("ultrafps/pulse/update/core/TrustedReleaseKey.class",Files.readAllBytes(keyClasses.resolve("ultrafps/pulse/update/core/TrustedReleaseKey.class")));
        try(var jar=new JarOutputStream(Files.newOutputStream(helperJar))){for(var e:files.entrySet()){jar.putNextEntry(new JarEntry(e.getKey()));jar.write(e.getValue());jar.closeEntry();}}
        Path[] f=fixture("two-runtimes",newer);Path mods=f[0],stage=f[1],old=mods.resolve("pulse-old.jar");String oldHash=SignedRelease.hash(old);Process one=null,two=null,installer=null;
        try{
            one=hold(mods);two=hold(mods);
            UpdatePlan plan=new UpdatePlan(mods,"pulse-old.jar",oldHash,one.pid(),System.currentTimeMillis()+60_000,signed);SafeUpdateFiles.create(stage.resolve("plan.json"),plan.bytes());
            installer=helper(helperJar,stage,SignedRelease.hash(stage.resolve("plan.json")));Thread.sleep(1200);
            yes(installer.isAlive()&&SignedRelease.hash(old).equals(oldHash),"waits for original process");
            stop(one);one=null;Thread.sleep(1200);yes(installer.isAlive()&&SignedRelease.hash(old).equals(oldHash),"second runtime shared lock blocks install");
            stop(two);two=null;finished(installer,stage,"INSTALLED 5.31.0");release.checkJar(mods.resolve(release.fileName()));yes(!Files.exists(old),"process-installed release exact");
        }finally{if(one!=null)one.destroyForcibly();if(two!=null)two.destroyForcibly();if(installer!=null&&installer.isAlive())installer.destroyForcibly();}
        for(String mode:List.of("cancel","changed-plan","bad-signature","bad-download")){
            Path[] test=fixture("process-"+mode,newer);Path m=test[0],s=test[1],original=m.resolve("pulse-old.jar");String h=SignedRelease.hash(original);
            byte[] manifest=signed;
            if(mode.equals("bad-signature")){JsonObject o=JsonParser.parseString(new String(signed,StandardCharsets.UTF_8)).getAsJsonObject();o.addProperty("signature",Base64.getEncoder().encodeToString(new byte[64]));manifest=o.toString().getBytes(StandardCharsets.UTF_8);}
            UpdatePlan plan=new UpdatePlan(m,"pulse-old.jar",h,ProcessHandle.current().pid(),System.currentTimeMillis()+60_000,manifest);Path pf=s.resolve("plan.json");SafeUpdateFiles.create(pf,plan.bytes());String ph=SignedRelease.hash(pf);
            if(mode.equals("changed-plan"))Files.writeString(pf,"{}");if(mode.equals("bad-download"))Files.writeString(s.resolve("payload.jar"),"tampered");if(mode.equals("cancel"))Files.writeString(s.resolve("cancel"),"");
            Process process=helper(helperJar,s,ph);try{finished(process,s,mode.equals("cancel")?"CANCELLED":"FAILED");yes(SignedRelease.hash(original).equals(h)&&!Files.exists(m.resolve(release.fileName())),"cancel/reject preserves original "+mode);}finally{if(process.isAlive())process.destroyForcibly();}
        }
    }
}
