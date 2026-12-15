package ultrafps.pulse.combat.schematic;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Immutable palette-backed regions. Coordinates retain the file's origin. */
public final class SchematicData {
    public static final int MAX_CELLS=16_000_000;
    public final String name,author,format;
    public final List<Region> regions;
    public final List<String> warnings;
    public final int volume,blocks;
    public final BlockPos min,max;
    public SchematicData(String name,String author,String format,List<Region> regions,List<String> warnings){
        this.name=name;this.author=author;this.format=format;this.regions=List.copyOf(regions);this.warnings=List.copyOf(warnings);
        long total=0;int count=0;BlockPos lo=null,hi=null;
        for(Region r:regions){total+=r.cells.length;for(int id:r.cells)if(!r.palette[id].isAir())count++;
            lo=lo==null?r.min:new BlockPos(Math.min(lo.getX(),r.min.getX()),Math.min(lo.getY(),r.min.getY()),Math.min(lo.getZ(),r.min.getZ()));
            BlockPos end=r.min.offset(r.sx-1,r.sy-1,r.sz-1);
            hi=hi==null?end:new BlockPos(Math.max(hi.getX(),end.getX()),Math.max(hi.getY(),end.getY()),Math.max(hi.getZ(),end.getZ()));}
        if(total>MAX_CELLS||regions.isEmpty())throw new IllegalArgumentException("Schematic has no regions or exceeds 16 million cells");
        volume=(int)total;blocks=count;min=lo;max=hi;
    }
    public Region owner(BlockPos p){for(int i=regions.size()-1;i>=0;i--)if(regions.get(i).contains(p))return regions.get(i);return null;}
    public BlockState state(BlockPos p){Region r=owner(p);return r==null?Blocks.AIR.defaultBlockState():r.at(p);}
    public record Region(String name,BlockPos position,BlockPos signedSize,BlockPos min,int sx,int sy,int sz,
                         BlockState[] palette,int[] cells,List<CompoundTag> blockEntities){
        public Region {
            for(long coordinate:new long[]{min.getX(),min.getY(),min.getZ(),(long)min.getX()+sx-1,(long)min.getY()+sy-1,(long)min.getZ()+sz-1})
                if(Math.abs(coordinate)>30_000_000)throw new IllegalArgumentException("Schematic coordinate exceeds world limits");
            palette=palette.clone();cells=cells.clone();blockEntities=List.copyOf(blockEntities);
        }
        public boolean contains(BlockPos p){return p.getX()>=min.getX()&&p.getY()>=min.getY()&&p.getZ()>=min.getZ()&&p.getX()-min.getX()<sx&&p.getY()-min.getY()<sy&&p.getZ()-min.getZ()<sz;}
        public BlockState at(BlockPos p){return palette[cells[((p.getY()-min.getY())*sz+p.getZ()-min.getZ())*sx+p.getX()-min.getX()]];}
        public BlockPos pos(int index){return min.offset(index%sx,index/(sx*sz),(index/sx)%sz);}
    }
    public record Transform(BlockPos origin,int turns,boolean mirrorX,boolean mirrorZ){
        public Transform{turns=Math.floorMod(turns,4);origin=origin.immutable();if(Math.abs((long)origin.getX())>30_000_000||Math.abs((long)origin.getZ())>30_000_000||Math.abs((long)origin.getY())>30_000_000)throw new IllegalArgumentException("Placement coordinate exceeds world limits");}
        public BlockPos apply(BlockPos p){int x=mirrorX?-p.getX():p.getX(),z=mirrorZ?-p.getZ():p.getZ();return switch(turns){case 1->origin.offset(-z,p.getY(),x);case 2->origin.offset(-x,p.getY(),-z);case 3->origin.offset(z,p.getY(),-x);default->origin.offset(x,p.getY(),z);};}
        public BlockPos inverse(BlockPos p){int x=p.getX()-origin.getX(),z=p.getZ()-origin.getZ(),a=x,b=z;switch(turns){case 1->{a=z;b=-x;}case 2->{a=-x;b=-z;}case 3->{a=-z;b=x;}}return new BlockPos(mirrorX?-a:a,p.getY()-origin.getY(),mirrorZ?-b:b);}
        public BlockState apply(BlockState state){if(mirrorX)state=state.mirror(Mirror.FRONT_BACK);if(mirrorZ)state=state.mirror(Mirror.LEFT_RIGHT);return state.rotate(switch(turns){case 1->Rotation.CLOCKWISE_90;case 2->Rotation.CLOCKWISE_180;case 3->Rotation.COUNTERCLOCKWISE_90;default->Rotation.NONE;});}
    }
}
