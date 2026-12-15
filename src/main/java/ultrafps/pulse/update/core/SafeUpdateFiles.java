package ultrafps.pulse.update.core;

import java.io.*;
import java.nio.*;
import java.nio.channels.*;
import java.nio.file.*;
import java.util.*;

public final class SafeUpdateFiles {
    private SafeUpdateFiles() {}
    public static Path directory(Path path)throws IOException {
        Path n=path.toAbsolutePath().normalize();
        if(Files.isSymbolicLink(n))throw new IOException("Update directory cannot be a symbolic link");
        if(!Files.exists(n,LinkOption.NOFOLLOW_LINKS))Files.createDirectory(n);
        if(!Files.isDirectory(n,LinkOption.NOFOLLOW_LINKS)||!n.toRealPath().equals(n))throw new IOException("Update directory changed");
        return n;
    }
    public static Path child(Path parent,String name)throws IOException {
        if(name==null||name.length()>160||!name.matches("[A-Za-z0-9._+-]+")||name.equals(".")||name.equals(".."))throw new IOException("Invalid update path");
        Path result=parent.resolve(name).normalize();
        if(!result.getParent().equals(parent)||Files.isSymbolicLink(result))throw new IOException("Unsafe update path");
        return result;
    }
    public static byte[] read(Path file,int max)throws IOException {
        if(Files.isSymbolicLink(file)||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.size(file)>max)throw new IOException("Unsafe or oversized update file");
        try(var in=Files.newInputStream(file,LinkOption.NOFOLLOW_LINKS)){byte[] b=in.readNBytes(max+1);if(b.length>max)throw new IOException("Update file exceeds limit");return b;}
    }
    public static void create(Path file,byte[] data)throws IOException {
        try(var out=FileChannel.open(file,StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS)){
            ByteBuffer b=ByteBuffer.wrap(data);while(b.hasRemaining())out.write(b);out.force(true);
        }
    }
    public static FileChannel lockChannel(Path mods)throws IOException {
        Path file=child(mods,".pulse-update.lock");
        return FileChannel.open(file,StandardOpenOption.CREATE,StandardOpenOption.READ,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS);
    }
    public static void atomicMove(Path from,Path to)throws IOException {
        // Never fall back to a partial copy of an executable JAR.
        Files.move(from,to,StandardCopyOption.ATOMIC_MOVE);
    }
    /** Only our fixed staging files, never recursive removal or backup deletion. */
    public static void discardStage(Path updates,Path stage)throws IOException {
        updates=directory(updates);stage=directory(stage);
        if(!stage.getParent().equals(updates)||!stage.getFileName().toString().matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))throw new IOException("Not a Pulse stage directory");
        Set<String> known=Set.of("payload.jar","helper.jar","plan.json","cancel","result.txt");
        java.util.List<Path> files;try(var paths=Files.list(stage)){files=paths.limit(8).toList();}
        for(Path file:files)if(!known.contains(file.getFileName().toString())||!Files.isRegularFile(file,LinkOption.NOFOLLOW_LINKS)||Files.isSymbolicLink(file))throw new IOException("Unknown staging contents; preserved");
        for(Path file:files)Files.delete(file);Files.delete(stage);
    }
    /** Caller holds the exclusive runtime lock and has rechecked cancellation. */
    public static Path apply(Path mods,Path stage,String oldName,String oldHash,SignedRelease release)throws IOException {
        return apply(mods,stage,oldName,oldHash,release,SafeUpdateFiles::atomicMove);
    }
    @FunctionalInterface interface MoveAction {void move(Path from,Path to)throws IOException;}
    // Filesystem operation injection lets tests reproduce a failed install after backup.
    static Path apply(Path mods,Path stage,String oldName,String oldHash,SignedRelease release,MoveAction moves)throws IOException {
        mods=directory(mods);stage=directory(stage);
        Path old=child(mods,oldName),payload=child(stage,"payload.jar"),target=child(mods,release.fileName());
        if(!oldHash.matches("[0-9a-f]{64}")||!Files.isRegularFile(old,LinkOption.NOFOLLOW_LINKS)||Files.size(old)>SignedRelease.MAX_JAR||!SignedRelease.hash(old).equals(oldHash))throw new IOException("Installed JAR changed; update cancelled");
        String prior=SignedRelease.jarVersion(old,null);
        if(new ReleaseVersion(release.version()).compareTo(new ReleaseVersion(prior))<=0)throw new IOException("Release is not newer");
        release.checkJar(payload);
        if(Files.exists(target,LinkOption.NOFOLLOW_LINKS)&&!target.equals(old))throw new IOException("New JAR name is already occupied");
        Path backups=directory(child(mods,".pulse-update-backups"));
        Path backupDir=directory(child(backups,UUID.randomUUID().toString()));
        Path backup=child(backupDir,oldName),temporary=child(mods,".pulse-new-"+UUID.randomUUID()+".tmp");
        boolean oldMoved=false,newMoved=false;
        try{
            Files.copy(payload,temporary);release.checkJar(temporary);
            try(var ch=FileChannel.open(temporary,StandardOpenOption.WRITE)){ch.force(true);}
            if(!SignedRelease.hash(old).equals(oldHash))throw new IOException("Installed JAR changed while staging");
            moves.move(old,backup);oldMoved=true;
            // A destination that appeared meanwhile must not be replaced.
            if(Files.exists(target,LinkOption.NOFOLLOW_LINKS))throw new IOException("Release destination appeared");
            moves.move(temporary,target);newMoved=true;
            return backup;
        }catch(IOException failure){
            if(oldMoved&&!newMoved){try{if(Files.exists(old,LinkOption.NOFOLLOW_LINKS))throw new IOException("Rollback destination occupied");moves.move(backup,old);}catch(IOException rollback){failure.addSuppressed(rollback);}}
            throw failure;
        }finally{if(Files.isRegularFile(temporary,LinkOption.NOFOLLOW_LINKS))Files.deleteIfExists(temporary);}
    }
}
