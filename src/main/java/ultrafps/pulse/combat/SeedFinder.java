package ultrafps.pulse.combat;
import java.util.Locale;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import kaptainwutax.seedcrackerX.SeedCracker;
import kaptainwutax.seedcrackerX.api.SeedCrackerAPI;
import kaptainwutax.seedcrackerX.config.Config;
import kaptainwutax.seedcrackerX.finder.FinderQueue;
import dev.xpple.seedmapper.command.CustomClientCommandSource;
import dev.xpple.seedmapper.command.arguments.BiomeArgument;
import dev.xpple.seedmapper.command.arguments.StructurePredicateArgument;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.ChunkPos;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;

/** Local-only bridge: observed features -> verified world seed -> SeedMapper prediction. */
public final class SeedFinder extends Module implements SeedCrackerAPI {
    public static SeedFinder instance;
    private static Pending pending;
    private ClientLevel scanLevel;
    private final java.util.ArrayDeque<ChunkPos> initialScan=new java.util.ArrayDeque<>();
    public final ultrafps.pulse.Setting.Text input=text("seed","World seed","Paste a numeric world seed, then use Apply seed. Verified against this world's seed hash before saving.","",24);
    private record Pending(ClientPacketListener connection,String dimension,String command,int rank,String biome){}
    public SeedFinder(){
        super("seedfinder","Seed Finder","Recovers a seed from observed world features for .locate biome <name> and .locate structure <name>. Starts collecting when enabled or when .locate is used. Recovery can take exploration and may fail with custom world generation. Online seed databases are disabled.",Items.COMPASS,false,-1,Cat.SURVIVAL);
        action("status","Recovery status","Show locally known seed and observation progress.",()->"Show in chat",()->status(Minecraft.getInstance()));
        action("help","Locate help","Show command examples and recovery instructions.",()->"Show commands",SeedFinder::help);
        action("rescan","Start seed scan","Collect loaded and newly explored chunks until a verified seed is found. A saved seed is reused instead of scanning again.",()->knownSeed(Minecraft.getInstance())!=null?"Seed saved":"Start scan",SeedFinder::startScan);
        action("stop","Stop seed scan","Stop collecting observations.",()->"Stop scan",()->setEnabled(false));
        action("applySeed","Apply seed","Verify and save the entered seed for this world.",()->"Apply seed",()->applySeed(input.v));
    }
    public static boolean applySeed(String input){
        try{return remember(Minecraft.getInstance(),Long.parseLong(input.trim()));}
        catch(NumberFormatException e){say("Enter a signed 64-bit numeric seed.");return false;}
    }
    public static void privateConfig(){
        Config c=Config.get();c.databaseSubmits=false;c.anonymusSubmits=false;
        c.antiXrayBypass=false;c.render=Config.RenderType.OFF;c.active=collecting();
        c.emeraldOre.set(false);c.endGateway.set(false);c.biome.set(false);c.desertWell.set(false);c.warpedFungus.set(false);
    }
    @Override public void tick(Minecraft mc){
        privateConfig();
        if(knownSeed(mc)!=null){initialScan.clear();return;}
        if(pending!=null&&(mc.getConnection()!=pending.connection||mc.level==null||!mc.level.dimension().identifier().toString().equals(pending.dimension)))pending=null;
        if(mc.level!=scanLevel){
            scanLevel=mc.level;initialScan.clear();
            if(mc.level!=null&&mc.player!=null&&knownSeed(mc)==null){
                int radius=Math.min(32,mc.options.renderDistance().get()),x=mc.player.getBlockX()>>4,z=mc.player.getBlockZ()>>4;
                for(int r=0;r<=radius;r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++)
                    if(Math.max(Math.abs(dx),Math.abs(dz))==r&&mc.level.hasChunk(x+dx,z+dz))initialScan.add(new ChunkPos(x+dx,z+dz));
            }
        }
        // Feed existing chunks gradually; subsequent chunk packets are handled by SeedCrackerX itself.
        if(mc.level!=null&&!initialScan.isEmpty()){
            ChunkPos pos=initialScan.removeFirst();
            if(mc.level.hasChunk(pos.x(),pos.z()))FinderQueue.get().onChunkData(mc.level,pos);
        }
    }
    @Override protected void onEnable(){privateConfig();scanLevel=null;}
    @Override protected void onDisable(){privateConfig();pending=null;initialScan.clear();scanLevel=null;}
    public static boolean collecting(){Minecraft mc=Minecraft.getInstance();return instance!=null&&instance.active()&&mc!=null&&mc.level!=null&&knownSeed(mc)==null;}
    public static void startScan(){
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null){say("Join a world first.");return;}
        if(knownSeed(mc)!=null){say("This world's seed is already saved. Recovery is stopped.");privateConfig();return;}
        if(instance==null)return;
        instance.setEnabled(true);instance.scanLevel=null;privateConfig();say("Seed scan started. Explore structures; recovery stops when the seed is verified.");
    }
    public static boolean remember(Minecraft mc,long seed){
        Long current=hash();
        if(mc.level==null){say("Join a world first.");return false;}
        Long local=mc.getSingleplayerServer()==null?null:knownSeed(mc);
        if((local!=null&&local!=seed)||(local==null&&(current==null||BiomeManager.obfuscateSeed(seed)!=current))){say("Seed does not match this world's seed hash; it was not saved.");return false;}
        if(current!=null){Pulse.EXTRA.put("locator.seed."+current,Long.toString(seed));Pulse.markDirty();}
        if(instance!=null)instance.initialScan.clear();
        Config.get().active=false;
        say("Seed verified and saved. Seed recovery stopped; Anti Anti Xray and the seed map can use it.");return true;
    }
    private static Long hash(){
        Minecraft mc=Minecraft.getInstance();
        return mc==null||mc.level==null?null:((ultrafps.pulse.combat.mixin.WorldSeedHashAccess)(Object)mc.level.getBiomeManager()).pulse$seedHash();
    }
    public static Long knownSeed(Minecraft mc){
        if(mc.level==null)return null;
        if(mc.getSingleplayerServer()!=null){
            var level=mc.getSingleplayerServer().getLevel(mc.level.dimension());
            if(level!=null)return level.getSeed();
        }
        Long hash=hash();return hash==null?null:cachedSeed(hash);
    }
    public static Long cachedSeed(long hash){
        String saved=Pulse.EXTRA.get("locator.seed."+hash);
        if(saved==null)return null;
        try{long seed=Long.parseLong(saved);return BiomeManager.obfuscateSeed(seed)==hash?seed:null;}catch(NumberFormatException e){return null;}
    }
    @Override public void pushWorldSeed(long seed){
        Minecraft mc=Minecraft.getInstance();
        mc.execute(()->{
            Long current=hash();
            if(mc.level==null||current==null||BiomeManager.obfuscateSeed(seed)!=current)return;
            if(!remember(mc,seed))return;
            Pending request=pending;pending=null;
            if(request!=null&&request.connection==mc.getConnection()&&request.dimension.equals(mc.level.dimension().identifier().toString()))execute(mc,request.command,seed,request.rank,request.biome);
        });
    }
    public static boolean owns(String message){return message.trim().equalsIgnoreCase(".locate")||message.trim().toLowerCase(Locale.ROOT).startsWith(".locate ");}
    public static String mappedCommand(String kind,String name){
        name=name.toLowerCase(Locale.ROOT);
        if(name.startsWith("minecraft:"))name=name.substring(10);
        if(name.startsWith("#minecraft:"))name=name.substring(11);
        if(!name.matches("[a-z0-9_]+"))throw new IllegalArgumentException("Use a vanilla biome/structure name, or 'list' for supported names.");
        if(kind.equals("biome"))return "sm:locate biome "+name;
        if(!kind.equals("structure"))throw new IllegalArgumentException("Use .locate biome <name> or .locate structure <name>.");
        // SeedMapper searches families; do not silently widen exact variant requests.
        if(name.equals("stronghold"))return "sm:locate feature stronghold";
        return "sm:locate feature "+name;
    }
    public static void handle(Minecraft mc,String message){
        try{
            String[] parts=message.trim().toLowerCase(Locale.ROOT).split("\\s+");
            if(parts.length==1||parts[1].equals("help")){help();return;}
            if(parts[1].equals("status")){status(mc);return;}
            if(parts.length==2)parts=new String[]{parts[0],"structure",parts[1]};
            if(parts.length==3&&!parts[1].equals("structure")&&!parts[1].equals("biome"))parts=new String[]{parts[0],"structure",parts[1],parts[2]};
            if(parts.length!=3&&parts.length!=4){help();return;}
            if(!parts[1].equals("biome")&&!parts[1].equals("structure")){help();return;}
            if(parts.length==3&&parts[2].equals("list")){
                java.util.Collection<String> names=parts[1].equals("biome")?BiomeArgument.biome().listSuggestions(null,new SuggestionsBuilder("",0)).join().getList().stream().map(s->s.getText()).toList():StructurePredicateArgument.STRUCTURES.keySet();
                say(String.join(", ",names.stream().sorted().toList())+(parts[1].equals("structure")?", stronghold":""));return;
            }
            LocateTarget target=LocateTarget.parse(parts[1],parts[2],parts.length==4?parts[3]:null);
            String command=mappedCommand(target.kind(),target.name());
            if(target.biome()!=null)RankedStructureLocator.biomeId(target.biome());
            var source=CustomClientCommandSource.makeFakeCommandSource();var dispatcher=ClientCommands.getActiveDispatcher();
            if(source==null||dispatcher==null){say("Join a world first.");return;}
            var parsed=dispatcher.parse(command,source);
            if(parsed.getReader().canRead()||!parsed.getExceptions().isEmpty()){
                say("Unsupported "+target.kind()+" name. Use .locate "+target.kind()+" list (for villages, use village).");return;
            }
            Long seed=knownSeed(mc);
            if(seed!=null){execute(mc,command,seed,target.rank(),target.biome());return;}
            instance.setEnabled(true);privateConfig();
            pending=new Pending(mc.getConnection(),mc.level.dimension().identifier().toString(),command,target.rank(),target.biome());
            say("Seed recovery started. Explore shipwrecks, temples and igloos (or end cities plus central End pillars). Your latest locate request will run when a verified seed is recovered. .locate status shows progress.");
        }catch(Exception e){say("Locate could not start: "+e.getMessage());Pulse.LOG.warn("Pulse local locate",e);}
    }
    private static void execute(Minecraft mc,String command,long seed,int rank,String biome){
        try{
            var source=CustomClientCommandSource.makeFakeCommandSource();var dispatcher=ClientCommands.getActiveDispatcher();
            if(source==null||dispatcher==null)return;
            source.withMeta("seed",seed);
            say("Searching locally from your position. Results predict vanilla generation; custom generation or structure salts can change them.");
            if(rank>1||biome!=null){RankedStructureLocator.start(mc,source,command.substring("sm:locate feature ".length()),rank,seed,biome);return;}
            dispatcher.execute(command,source);
        }catch(Exception e){say("Locate failed: "+e.getMessage());}
    }
    private static void status(Minecraft mc){
        Long seed=knownSeed(mc);
        if(seed!=null){say("Seed ready: "+seed+". Use .locate biome <name> or .locate structure <name>.");return;}
        if(SeedCracker.get()==null){say("Seed tools are not initialized yet.");return;}
        var data=SeedCracker.get().getDataStorage();
        say("Seed unknown. Collection "+(instance!=null&&instance.active()?"ON":"OFF")+"; structure bits: "+String.format(Locale.ROOT,"%.1f",data.getBaseBits())+", liftable bits: "+String.format(Locale.ROOT,"%.1f",data.getLiftingBits())+". More distinct shipwrecks/temples/igloos can help. Bits are evidence, not a completion percentage.");
    }
    private static void help(){say(".locate structure village desert | .locate biome desert village | .locate village2 desert | .locate mansion3 | .locate biome cherry_grove | .locate structure list | .locate biome list | .locate status. Filtered searches return structure coordinates in the requested map biome. A structure's trailing number selects the Nth closest matching prediction (1–1000). Multiplayer needs a known seed; singleplayer uses the local world's seed.");}
    public static void say(String message){Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.literal("[Pulse] "+message));}
}
