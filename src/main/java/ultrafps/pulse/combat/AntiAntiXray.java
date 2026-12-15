package ultrafps.pulse.combat;

import java.util.*;
import java.util.concurrent.*;
import com.epicskydex.seedray.config.OreEntry;
import com.epicskydex.seedray.seed.SeedScanner;
import com.epicskydex.seedray.seed.SeedrayWorldgen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.gfx.Projector;

/** SeedRay's throwaway generation engine, with a single bounded worker and Pulse rendering. */
public final class AntiAntiXray extends Module implements Pulse.Overlay {
    public static AntiAntiXray instance;
    public final Setting.Text input=text("seed","Known world seed","Paste your numeric world seed here, then click Apply seed below. The seed is verified and saved for this world.","",24);
    public final Setting.Num range=num("range","Show distance","Distance of predicted ore outlines.",64,16,128,8," blocks");
    public final Setting.Num radius=num("radius","Scan radius","Chunk radius generated around you. One chunk runs at a time.",2,1,4,1," chunks");
    public final Setting.Num limit=num("limit","Maximum outlines","Closest predictions take priority.",300,25,1000,25,"");
    public final Setting.Num width=num("width","Line width","Pulse outline thickness.",1.5,0.5,4,0.5,"px");
    public final Setting.Bool mined=bool("mined","Hide visible mined blocks","Hide predictions where the server now reports air or fluid.",true);
    private final List<Group> groups=new ArrayList<>();
    private record Group(String name,Setting.Bool enabled,Setting.Color color,List<String> ids){}
    private record Found(BlockPos pos,int color){}
    private record Result(ClientLevel level,long epoch,long chunk,Map<BlockPos,OreEntry> ores,String error){}
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"pulse-seedray");t.setDaemon(true);t.setPriority(Thread.MIN_PRIORITY);return t;});
    private Future<Result> running;
    private final LinkedHashMap<Long,Map<BlockPos,OreEntry>> chunks=new LinkedHashMap<>();
    private final Map<Long,Long> retry=new HashMap<>();
    private List<Found> visible=List.of();
    private ClientLevel owner;
    private Long seed;
    private long epoch,workerEpoch=-1,nextSubmit;
    private String selection="",status="Enable with a verified seed";
    private final float[][] points=new float[8][3];
    private final boolean[] valid=new boolean[8];
    private static final int[][] EDGES={{0,1},{2,3},{4,5},{6,7},{0,2},{1,3},{4,6},{5,7},{0,4},{1,5},{2,6},{3,7}};

    public AntiAntiXray(){
        super("antiantixray","Anti Anti Xray","Predicts ores using your verified world seed and SeedRay's throwaway generation world. Outlines are predictions: mined ores and custom world generation may differ. Start seed recovery explicitly below if needed.",Items.DIAMOND_ORE,false,-1,Cat.SURVIVAL);
        action("applySeed","Apply seed","Verify and save the known seed entered above, then refresh ore predictions.",()->"Apply seed",()->{if(SeedFinder.applySeed(input.v))reset();});
        action("status","Prediction status","Current local generation progress.",()->status,()->SeedFinder.say(status));
        action("seedScan","Start seed scan","Find and save a verified seed, then feed it into prediction automatically.",()->"Start seed scan",SeedFinder::startScan);
        action("scan","Rescan predictions","Clear predicted chunks and scan again using the saved seed.",()->"Rescan",()->{setEnabled(true);reset();});
        add("Diamond",true,0xFF55E6FF,"diamond_ore","deepslate_diamond_ore");
        add("Ancient debris",true,0xFFBC927D,"ancient_debris");
        add("Emerald",false,0xFF4EE69B,"emerald_ore","deepslate_emerald_ore");
        add("Gold",false,0xFFFFD65A,"gold_ore","deepslate_gold_ore","nether_gold_ore");
        add("Iron",false,0xFFE0C8B0,"iron_ore","deepslate_iron_ore");
        add("Redstone",false,0xFFFF5555,"redstone_ore","deepslate_redstone_ore");
        add("Lapis",false,0xFF557DFF,"lapis_ore","deepslate_lapis_ore");
        add("Copper",false,0xFFDC9564,"copper_ore","deepslate_copper_ore");
        add("Coal",false,0xFFAAAAAA,"coal_ore","deepslate_coal_ore");
        add("Quartz",false,0xFFF0E7D7,"nether_quartz_ore");
    }
    private void add(String name,boolean enabled,int color,String... ids){String id=ids[0];groups.add(new Group(name,bool(id,name,"Predict "+name+" using the seed.",enabled),color(id+"Color",name+" color","Outline color.",color),Arrays.stream(ids).map(s->"minecraft:"+s).toList()));}
    private List<OreEntry> entries(){
        List<OreEntry> result=new ArrayList<>();
        for(Group g:groups)if(g.enabled.v)for(String id:g.ids){int c=g.color.get();result.add(new OreEntry(id,g.name,c>>16&255,c>>8&255,c&255,c>>>24,true,true));}
        return List.copyOf(result);
    }
    private String selection(){StringBuilder s=new StringBuilder();for(Group g:groups)s.append(g.enabled.v).append(':').append(g.color.get()).append(';');return s.toString();}
    public void reset(){epoch++;owner=null;seed=null;chunks.clear();retry.clear();visible=List.of();nextSubmit=0;status="Waiting for a verified seed";}
    @Override protected void onDisable(){reset();}
    @Override public void tick(Minecraft mc){
        Long current=SeedFinder.knownSeed(mc);String selected=selection();
        if(owner!=mc.level||!Objects.equals(current,seed)||!selection.equals(selected)){reset();owner=mc.level;seed=current;selection=selected;}
        if(running!=null&&running.isDone()){
            try{Result r=running.get();if(r.level==owner&&r.epoch==epoch){
                if(r.ores!=null){chunks.put(r.chunk,r.ores);retry.remove(r.chunk);while(chunks.size()>128)chunks.remove(chunks.keySet().iterator().next());}
                else{retry.put(r.chunk,System.currentTimeMillis()+10000);status=r.error;}
            }}catch(Exception e){Pulse.LOG.warn("Pulse seed prediction",e);status="Prediction failed; rescan to retry";}finally{running=null;}
        }
        if(mc.level==null||mc.player==null||seed==null){visible=List.of();status=mc.level==null?"Join a world":"Seed unknown — enter Known world seed and Apply seed, or Start seed scan";return;}
        long now=System.currentTimeMillis();
        if(running==null&&now>=nextSubmit){
            int cx=mc.player.getBlockX()>>4,cz=mc.player.getBlockZ()>>4;
            // Bound both stored predictions and retry bookkeeping to the nearby working set.
            chunks.keySet().removeIf(k->Math.abs((int)(long)k-cx)>radius.i()+2||Math.abs((int)(k>>32)-cz)>radius.i()+2);
            retry.keySet().removeIf(k->Math.abs((int)(long)k-cx)>radius.i()+2||Math.abs((int)(k>>32)-cz)>radius.i()+2);
            scan:for(int r=0;r<=radius.i();r++)for(int dx=-r;dx<=r;dx++)for(int dz=-r;dz<=r;dz++){
                if(Math.max(Math.abs(dx),Math.abs(dz))!=r)continue;
                int x=cx+dx,z=cz+dz;long key=(x&0xffffffffL)|((z&0xffffffffL)<<32);
                if(chunks.containsKey(key)||retry.getOrDefault(key,0L)>now)continue;
                if(!neighborsLoaded(owner,x,z))continue;
                ClientLevel level=owner;long ticket=epoch,worldSeed=seed;List<OreEntry> targets=entries();
                if(targets.isEmpty()){status="Select an ore group";break scan;}
                running=worker.submit(()->{
                    try{
                        if(workerEpoch!=ticket){SeedrayWorldgen.reset();workerEpoch=ticket;}
                        Map<BlockPos,OreEntry> found=SeedScanner.scan(level,worldSeed,x,z,targets);
                        return new Result(level,ticket,key,found==null?null:Map.copyOf(found),"Waiting for supported worldgen / neighboring chunks");
                    }catch(Throwable e){Pulse.LOG.warn("Pulse seed generation failed",e);return new Result(level,ticket,key,null,"Generation failed: "+e.getClass().getSimpleName());}
                });
                nextSubmit=now+150;break scan;
            }
        }
        ArrayList<Found> candidates=new ArrayList<>();
        double maxSq=range.v*range.v;
        for(var chunk:chunks.values())for(var entry:chunk.entrySet()){
            BlockPos p=entry.getKey();if(mc.player.blockPosition().distSqr(p)>maxSq||!mc.level.hasChunkAt(p))continue;
            var state=mc.level.getBlockState(p);if(mined.v&&(state.isAir()||!state.getFluidState().isEmpty()))continue;
            OreEntry ore=entry.getValue();int color=ore.colorA<<24|ore.colorR<<16|ore.colorG<<8|ore.colorB;candidates.add(new Found(p,color));
        }
        candidates.sort(Comparator.comparingDouble(f->mc.player.blockPosition().distSqr(f.pos)));
        visible=List.copyOf(candidates.subList(0,Math.min(limit.i(),candidates.size())));
        if(!chunks.isEmpty()||running!=null)status=chunks.size()+" chunks predicted / "+visible.size()+" outlines"+(running!=null?" / generating":"");
    }
    private static boolean neighborsLoaded(ClientLevel level,int x,int z){for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)if(!level.hasChunk(x+a,z+b))return false;return true;}
    @Override public void overlay(Draw draw,Minecraft mc,float w,float h){
        if(!active()||owner!=mc.level||mc.player==null||mc.gui.hud.isHidden()||mc.gui.screen()!=null)return;
        for(Found f:visible){BlockPos p=f.pos;if(!mc.level.hasChunkAt(p)||p.distSqr(mc.player.blockPosition())>range.v*range.v)continue;
            for(int i=0;i<8;i++)valid[i]=Projector.project(p.getX()+((i&1)==0?.02:.98),p.getY()+((i&2)==0?.02:.98),p.getZ()+((i&4)==0?.02:.98),points[i]);
            for(int[] e:EDGES)if(valid[e[0]]&&valid[e[1]]){float[] a=points[e[0]],b=points[e[1]];draw.line(a[0],a[1],b[0],b[1],(float)width.v,f.color);}
        }
    }
}
