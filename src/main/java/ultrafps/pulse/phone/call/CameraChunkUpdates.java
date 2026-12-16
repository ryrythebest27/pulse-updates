package ultrafps.pulse.phone.call;
import java.util.*;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.*;
import net.minecraft.client.renderer.state.level.ChunkLoadingRenderState;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

/** Copies primary update deltas, never flips or clears the primary cache's sets. */
public final class CameraChunkUpdates {
    private final HashMap<Long,Boolean> chunks=new HashMap<>(),empty=new HashMap<>();
    private int centerX,centerZ;
    public void initialize(ClientLevel world,ChunkPos center){centerX=center.x();centerZ=center.z();int radius=CallVideoPolicy.TERRAIN_RADIUS+1;for(int z=centerZ-radius;z<=centerZ+radius;z++)for(int x=centerX-radius;x<=centerX+radius;x++)if(world.hasChunk(x,z)){add(chunks,new ChunkPos(x,z).pack(),true,false);var sections=world.getChunk(x,z).getSections();for(int i=0;i<sections.length;i++)if(sections[i].hasOnlyAir())add(empty,SectionPos.asLong(x,world.getMinSectionY()+i,z),true,true);}}
    private boolean near(int x,int z){return Math.abs(x-centerX)<=CallVideoPolicy.TERRAIN_RADIUS+1&&Math.abs(z-centerZ)<=CallVideoPolicy.TERRAIN_RADIUS+1;}
    private void add(HashMap<Long,Boolean> map,long id,boolean value,boolean section){if(near(section?SectionPos.x(id):ChunkPos.getX(id),section?SectionPos.z(id):ChunkPos.getZ(id))){if(map.size()>=8192&&!map.containsKey(id))map.remove(map.keySet().iterator().next());map.put(id,value);}}
    public void collect(ClientChunkCache source,ClientLevel world){var player=Minecraft.getInstance().player;if(player==null||player.level()!=world)return;centerX=player.chunkPosition().x();centerZ=player.chunkPosition().z();chunks.keySet().removeIf(id->!near(ChunkPos.getX(id),ChunkPos.getZ(id)));empty.keySet().removeIf(id->!near(SectionPos.x(id),SectionPos.z(id)));for(long id:source.addedLoadedChunks())add(chunks,id,true,false);for(long id:source.removedLoadedChunks())add(chunks,id,false,false);for(long id:source.addedEmptySections())add(empty,id,true,true);for(long id:source.removedEmptySections())add(empty,id,false,true);}
    private static LongOpenHashSet matching(HashMap<Long,Boolean> values,boolean added){LongOpenHashSet result=new LongOpenHashSet();for(var entry:values.entrySet())if(entry.getValue()==added)result.add(entry.getKey().longValue());return result;}
    public void apply(ChunkLoadingRenderState state){state.addedLoadedChunks=matching(chunks,true);state.removedLoadedChunks=matching(chunks,false);state.addedEmptySections=matching(empty,true);state.removedEmptySections=matching(empty,false);chunks.clear();empty.clear();}
}
