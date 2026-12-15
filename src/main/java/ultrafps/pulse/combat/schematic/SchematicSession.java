package ultrafps.pulse.combat.schematic;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Incremental world verification and bounded nearby rendering, never a per-frame full scan. */
public final class SchematicSession {
    public static final byte UNKNOWN=0,MISSING=1,WRONG=2,EXTRA=3,CORRECT=4;
    public final Path path;public final SchematicData data;
    public SchematicData.Transform transform;
    public final Map<Item,Integer> required=new HashMap<>(),completedItems=new HashMap<>();
    public final int[] regionStarts;
    private final byte[] checked,credited;
    private final List<Section> sections=new ArrayList<>();
    private List<Section> plan=List.of();private int sectionCursor,cellCursor,verifyCursor;
    private BlockPos scanCenter;private double scanDistance;private int scanLimit;private long scans;
    private final PriorityQueue<View> candidates=new PriorityQueue<>(Comparator.comparingDouble(View::distance).reversed());
    private List<View> visible=List.of();public int complete,unknown,verified,total;public boolean requirementsReady;
    private int countCursor;
    private final IdentityHashMap<BlockState,BlockState> rotations=new IdentityHashMap<>();
    public SchematicSession(Path path,SchematicData data,SchematicData.Transform transform){
        this.path=path;this.data=data;this.transform=transform;checked=new byte[data.volume];credited=new byte[data.volume];regionStarts=new int[data.regions.size()+1];
        for(int r=0;r<data.regions.size();r++){var region=data.regions.get(r);regionStarts[r+1]=regionStarts[r]+region.cells().length;
            for(int y=0;y<region.sy();y+=16)for(int z=0;z<region.sz();z+=16)for(int x=0;x<region.sx();x+=16)
                sections.add(new Section(r,x,y,z,Math.min(16,region.sx()-x),Math.min(16,region.sy()-y),Math.min(16,region.sz()-z)));
        }
    }
    public void move(SchematicData.Transform value){transform=value;rotations.clear();Arrays.fill(checked,(byte)0);Arrays.fill(credited,(byte)0);complete=verified=0;completedItems.clear();unknown=total;verifyCursor=0;scanCenter=null;visible=List.of();candidates.clear();}
    public BlockState transformed(BlockState state){return rotations.computeIfAbsent(state,transform::apply);}
    public BlockState expected(BlockPos world){return transformed(data.state(transform.inverse(world)));}
    public boolean contains(BlockPos world){return data.owner(transform.inverse(world))!=null;}
    public AABB bounds(){BlockPos a=transform.apply(data.min),b=transform.apply(data.max);return new AABB(Math.min(a.getX(),b.getX()),Math.min(a.getY(),b.getY()),Math.min(a.getZ(),b.getZ()),Math.max(a.getX(),b.getX())+1,Math.max(a.getY(),b.getY())+1,Math.max(a.getZ(),b.getZ())+1);}
    private int regionAt(int index){int lo=0,hi=data.regions.size();while(lo+1<hi){int mid=(lo+hi)>>>1;if(regionStarts[mid]<=index)lo=mid;else hi=mid;}return lo;}
    private boolean owned(SchematicData.Region region,BlockPos local){return data.regions.size()==1||data.owner(local)==region;}
    public void countRequirements(int budget){
        if(requirementsReady)return;long until=System.nanoTime()+2_000_000;
        for(int n=0;n<budget&&countCursor<data.volume&&System.nanoTime()<until;n++,countCursor++){
            int r=regionAt(countCursor);var region=data.regions.get(r);int i=countCursor-regionStarts[r];var state=region.palette()[region.cells()[i]];
            if(state.isAir()||!owned(region,region.pos(i)))continue;total++;for(var cost:SchematicMaterials.costs(state))if(cost.item()!=Items.AIR&&cost.count()>0)required.merge(cost.item(),cost.count(),Integer::sum);
        }
        if(countCursor==data.volume){requirementsReady=true;unknown=total;}
    }
    public static byte status(Minecraft mc,BlockPos pos,BlockState expected){if(!mc.level.hasChunkAt(pos))return UNKNOWN;BlockState actual=mc.level.getBlockState(pos);if(SchematicPlacement.matches(expected,actual))return CORRECT;if(expected.isAir())return EXTRA;return actual.isAir()||actual.canBeReplaced()?MISSING:WRONG;}
    public void verify(Minecraft mc,int budget){
        if(!requirementsReady)return;long until=System.nanoTime()+2_000_000;
        for(int n=0;n<budget&&System.nanoTime()<until;n++){
            if(verifyCursor>=data.volume){verifyCursor=0;scans++;}
            int index=verifyCursor++,r=regionAt(index);var region=data.regions.get(r);int i=index-regionStarts[r];var state=region.palette()[region.cells()[i]];
            if(state.isAir()||!owned(region,region.pos(i)))continue;
            byte old=checked[index],now=status(mc,transform.apply(region.pos(i)),transformed(state));
            int credit=now==CORRECT?3:now!=UNKNOWN&&SchematicPlacement.placementMatches(SchematicPlacement.dry(transformed(state)),SchematicPlacement.dry(mc.level.getBlockState(transform.apply(region.pos(i)))))?1:0;
            var costs=SchematicMaterials.costs(state);
            for(int c=0;c<costs.size();c++){var cost=costs.get(c);int bit=1<<c;if(cost.item()!=Items.AIR&&((credited[index]^credit)&bit)!=0)completedItems.merge(cost.item(),(credit&bit)!=0?cost.count():-cost.count(),Integer::sum);}
            credited[index]=(byte)credit;if(old==now)continue;
            if(old==UNKNOWN){unknown--;verified++;}if(now==UNKNOWN){unknown++;verified--;}
            if(old==CORRECT)complete--;
            if(now==CORRECT)complete++;checked[index]=now;
        }
    }
    public List<SchematicMaterials.Row> materials(Minecraft mc){var inv=SchematicMaterials.inventory(mc.player,false);var shulker=SchematicMaterials.inventory(mc.player,true);return required.entrySet().stream().map(e->new SchematicMaterials.Row(e.getKey(),e.getValue(),Math.max(0,e.getValue()-completedItems.getOrDefault(e.getKey(),0)),inv.getOrDefault(e.getKey(),0),shulker.getOrDefault(e.getKey(),0))).sorted(Comparator.comparing((SchematicMaterials.Row row)->SchematicMaterials.name(row.item()))).toList();}
    private void plan(BlockPos eye,double distance,int limit){
        scanCenter=eye;scanDistance=distance;scanLimit=limit;sectionCursor=cellCursor=0;candidates.clear();
        plan=sections.stream().filter(s->s.distance(this,eye)<=Math.pow(distance+28,2)).sorted(Comparator.comparingDouble(s->s.distance(this,eye))).toList();
    }
    public void nearby(Minecraft mc,double distance,int limit,int budget){
        BlockPos eye=mc.player.blockPosition();if(scanCenter==null||eye.distSqr(scanCenter)>64||distance!=scanDistance||limit!=scanLimit)plan(eye,distance,limit);
        if(plan.isEmpty()){visible=List.of();return;}
        long until=System.nanoTime()+2_000_000;
        for(int n=0;n<budget&&sectionCursor<plan.size()&&System.nanoTime()<until;n++){
            Section section=plan.get(sectionCursor);var region=data.regions.get(section.region);
            int i=cellCursor++,x=section.x+i%section.sx,z=section.z+(i/section.sx)%section.sz,y=section.y+i/(section.sx*section.sz);
            if(cellCursor>=section.sx*section.sy*section.sz){cellCursor=0;sectionCursor++;}
            BlockPos local=region.min().offset(x,y,z);if(!owned(region,local))continue;
            BlockPos pos=transform.apply(local);double d=pos.distSqr(eye);if(d>distance*distance)continue;
            BlockState state=transformed(region.at(local));byte status=status(mc,pos,state);if(state.isAir()&&status!=EXTRA)continue;
            View view=new View(pos,state,status,d);if(candidates.size()<limit)candidates.add(view);else if(d<candidates.peek().distance){candidates.poll();candidates.add(view);}
        }
        if(sectionCursor==plan.size()){visible=candidates.stream().sorted(Comparator.comparingDouble(View::distance)).toList();plan(eye,distance,limit);}
        else if(visible.isEmpty()&&!candidates.isEmpty())visible=candidates.stream().sorted(Comparator.comparingDouble(View::distance)).toList();
    }
    public List<View> views(){return visible;}
    public String progress(){return requirementsReady?complete+" / "+total+"  ("+(total==0?100:Math.round(complete*100.0/total))+"%)":"Counting materials "+Math.round(countCursor*100.0/Math.max(1,data.volume))+"%";}
    public record View(BlockPos pos,BlockState state,byte status,double distance){}
    private record Section(int region,int x,int y,int z,int sx,int sy,int sz){double distance(SchematicSession s,BlockPos eye){var r=s.data.regions.get(region);return s.transform.apply(r.min().offset(x+sx/2,y+sy/2,z+sz/2)).distSqr(eye);}}
}
