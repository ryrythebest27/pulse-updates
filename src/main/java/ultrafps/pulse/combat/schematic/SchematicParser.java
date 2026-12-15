package ultrafps.pulse.combat.schematic;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.Identifier;
import net.minecraft.util.datafix.fixes.BlockStateData;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** Independent readers for documented Litematica and Sponge palette layouts. */
public final class SchematicParser {
    private SchematicParser(){}
    public static boolean accepts(Path path){if(path==null||path.getFileName()==null)return false;String n=path.getFileName().toString().toLowerCase(Locale.ROOT);return n.endsWith(".litematic")||n.endsWith(".schem")||n.endsWith(".schematic");}
    public static SchematicData read(Path path)throws IOException{
        if(!accepts(path))throw new IOException("Choose a .litematic, .schem or .schematic file");
        if(Files.size(path)>64L*1024*1024)throw new IOException("Compressed file exceeds 64 MiB");
        CompoundTag root;
        try(var in=new BufferedInputStream(Files.newInputStream(path))){in.mark(2);int a=in.read(),b=in.read();in.reset();root=a==0x1f&&b==0x8b?NbtIo.readCompressed(in,NbtAccounter.create(256L*1024*1024)):NbtIo.read(new DataInputStream(in),NbtAccounter.create(256L*1024*1024));}
        try{return parse(root,path.getFileName().toString());}catch(IllegalArgumentException|ArithmeticException e){throw new IOException(e.getMessage(),e);}
    }
    public static SchematicData parse(CompoundTag root,String fallback){
        var warnings=new LinkedHashSet<String>();var regions=new ArrayList<SchematicData.Region>();String format;
        if(root.get("Regions") instanceof CompoundTag map){
            if(map.size()>1024)throw new IllegalArgumentException("Schematic exceeds 1024 regions");
            format="Litematic v"+root.getIntOr("Version",0);
            for(String name:map.keySet().stream().sorted().toList()){
                CompoundTag tag=requiredCompound(map,name);BlockPos position=vector(requiredCompound(tag,"Position")),size=vector(requiredCompound(tag,"Size"));
                int sx=dimension(size.getX()),sy=dimension(size.getY()),sz=dimension(size.getZ()),volume=volume(sx,sy,sz);
                ListTag list=tag.getList("BlockStatePalette").orElseThrow(()->new IllegalArgumentException("Missing region palette"));
                if(list.isEmpty()||list.size()>65536)throw new IllegalArgumentException("Invalid palette size");
                BlockState[] palette=new BlockState[list.size()];for(int i=0;i<palette.length;i++)palette[i]=state(list.getCompoundOrEmpty(i),warnings);
                int bits=Math.max(2,32-Integer.numberOfLeadingZeros(palette.length-1));
                long[] packed=tag.getLongArray("BlockStates").orElseThrow(()->new IllegalArgumentException("Missing packed block array"));
                int[] ids=unpack(packed,bits,volume,palette.length);
                BlockPos min=position.offset(Math.min(0,size.getX()+1),Math.min(0,size.getY()+1),Math.min(0,size.getZ()+1));
                regions.add(new SchematicData.Region(name,position,size,min,sx,sy,sz,palette,ids,compounds(tag.getListOrEmpty("TileEntities"))));
                if(!tag.getListOrEmpty("Entities").isEmpty())warnings.add("Entities are not spawned by a client-side build");
                checkTotal(regions);
            }
        }else{
            CompoundTag tag=root.getCompound("Schematic").orElse(root);
            int sx=tag.getShortOr("Width",(short)0)&65535,sy=tag.getShortOr("Height",(short)0)&65535,sz=tag.getShortOr("Length",(short)0)&65535;
            int volume=volume(sx,sy,sz);BlockState[] palette;int[] ids;BlockPos offset=BlockPos.ZERO;List<CompoundTag> blockEntities;
            if(tag.get("Palette") instanceof CompoundTag||tag.get("Blocks") instanceof CompoundTag){
                int version=tag.getIntOr("Version",1);if(version<1||version>3)throw new IllegalArgumentException("Unsupported Sponge schematic version "+version);
                format="Sponge v"+version;CompoundTag blocks=version>=3?requiredCompound(tag,"Blocks"):tag;
                CompoundTag map=requiredCompound(blocks,"Palette");if(map.isEmpty()||map.size()>65536)throw new IllegalArgumentException("Invalid Sponge palette");
                int maximum=-1;for(String key:map.keySet()){int id=map.getIntOr(key,-1);if(id<0||id>65535)throw new IllegalArgumentException("Invalid palette index");maximum=Math.max(maximum,id);}
                palette=new BlockState[maximum+1];for(String key:map.keySet()){int id=map.getIntOr(key,-1);if(palette[id]!=null)throw new IllegalArgumentException("Duplicate palette index");palette[id]=state(stateTag(key),warnings);}
                byte[] data=blocks.getByteArray(version>=3?"Data":"BlockData").orElseThrow(()->new IllegalArgumentException("Missing Sponge block data"));
                ids=varints(data,volume,palette.length);for(int id:ids)if(palette[id]==null)throw new IllegalArgumentException("Block refers to a missing palette entry");
                int[] off=tag.getIntArray("Offset").orElse(new int[3]);if(off.length!=3)throw new IllegalArgumentException("Offset must have three coordinates");offset=new BlockPos(off[0],off[1],off[2]);
                blockEntities=compounds(blocks.getListOrEmpty("BlockEntities"));root=tag;
            }else{
                format="MCEdit legacy";byte[] blocks=tag.getByteArray("Blocks").orElseThrow(()->new IllegalArgumentException("Unrecognized schematic format")),metadata=tag.getByteArray("Data").orElseThrow(()->new IllegalArgumentException("Missing legacy block metadata"));
                byte[] high=tag.getByteArray("AddBlocks").orElse(new byte[0]);
                if(blocks.length!=volume||metadata.length!=volume||(high.length!=0&&high.length<(volume+1)/2))throw new IllegalArgumentException("Legacy block-array length mismatch");
                var states=new ArrayList<BlockState>();var indices=new HashMap<Integer,Integer>();ids=new int[volume];
                for(int i=0;i<volume;i++){int id=(blocks[i]&255)|((high.length==0?0:(high[i/2]>>>((i&1)*4))&15)<<8),combined=id*16+(metadata[i]&15);Integer index=indices.get(combined);if(index==null){index=states.size();indices.put(combined,index);CompoundTag legacy=(CompoundTag)BlockStateData.getTag(combined).convert(NbtOps.INSTANCE).getValue();states.add(state(legacy,warnings));}ids[i]=index;}
                palette=states.toArray(BlockState[]::new);offset=new BlockPos(tag.getIntOr("WEOffsetX",0),tag.getIntOr("WEOffsetY",0),tag.getIntOr("WEOffsetZ",0));blockEntities=compounds(tag.getListOrEmpty("TileEntities"));
                warnings.add("Legacy IDs converted; verify old redstone and connected block states");
            }
            regions.add(new SchematicData.Region("Main",offset,new BlockPos(sx,sy,sz),offset,sx,sy,sz,palette,ids,blockEntities));
        }
        CompoundTag meta=root.getCompoundOrEmpty("Metadata");
        if(regions.stream().anyMatch(r->!r.blockEntities().isEmpty()))warnings.add("Block entity data retained; inventory contents and commands are not placed");
        return new SchematicData(meta.getStringOr("Name",fallback),meta.getStringOr("Author",""),format,regions,new ArrayList<>(warnings));
    }
    public static int[] unpack(long[] packed,int bits,int count,int paletteSize){
        if(bits<1||bits>16||(long)packed.length*64<(long)count*bits)throw new IllegalArgumentException("Truncated or invalid packed block array");
        int[] result=new int[count];long mask=(1L<<bits)-1;
        for(int i=0;i<count;i++){long start=(long)i*bits;int word=(int)(start>>>6),shift=(int)(start&63);long value=packed[word]>>>shift;if(shift+bits>64)value|=packed[word+1]<<(64-shift);int id=(int)(value&mask);if(id>=paletteSize)throw new IllegalArgumentException("Block palette index out of range");result[i]=id;}
        return result;
    }
    public static int[] varints(byte[] bytes,int count,int paletteSize){
        int[] result=new int[count];int cursor=0;for(int i=0;i<count;i++){int value=0,shift=0,b;do{if(cursor>=bytes.length||shift>=35)throw new IllegalArgumentException("Truncated or overlong VarInt");b=bytes[cursor++]&255;if(shift==28&&(b&0xf0)!=0)throw new IllegalArgumentException("VarInt overflow");value|=(b&127)<<shift;shift+=7;}while((b&128)!=0);if(value<0||value>=paletteSize)throw new IllegalArgumentException("Invalid Sponge palette index");result[i]=value;}if(cursor!=bytes.length)throw new IllegalArgumentException("Unexpected trailing block data");return result;
    }
    public static CompoundTag stateTag(String text){
        CompoundTag tag=new CompoundTag();int open=text.indexOf('[');tag.putString("Name",open<0?text:text.substring(0,open));if(open>=0){if(!text.endsWith("]"))throw new IllegalArgumentException("Malformed block state");CompoundTag props=new CompoundTag();String tail=text.substring(open+1,text.length()-1);if(!tail.isEmpty())for(String part:tail.split(",")){String[] pair=part.split("=",2);if(pair.length!=2)throw new IllegalArgumentException("Malformed property");props.putString(pair[0],pair[1]);}tag.put("Properties",props);}return tag;
    }
    private static BlockState state(CompoundTag tag,Set<String> warnings){
        String name=tag.getStringOr("Name","");Identifier id=Identifier.tryParse(name);
        if(id==null||!BuiltInRegistries.BLOCK.containsKey(id)){warnings.add("Unknown block: "+name+" (shown as barrier)");return Blocks.BARRIER.defaultBlockState();}
        BlockState state=BuiltInRegistries.BLOCK.getValue(id).defaultBlockState();CompoundTag props=tag.getCompoundOrEmpty("Properties");
        for(String key:props.keySet()){Property<?> property=state.getBlock().getStateDefinition().getProperty(key);if(property==null){warnings.add("Unknown property "+name+"."+key);continue;}state=property(state,property,props.getStringOr(key,""),warnings);}
        return state;
    }
    private static <T extends Comparable<T>>BlockState property(BlockState state,Property<T> property,String value,Set<String> warnings){var parsed=property.getValue(value);if(parsed.isPresent())return state.setValue(property,parsed.get());warnings.add("Invalid "+property.getName()+"="+value);return state;}
    private static int dimension(int n){if(n==0||n==Integer.MIN_VALUE||Math.abs(n)>1_000_000)throw new IllegalArgumentException("Invalid region dimension");return Math.abs(n);}
    private static int volume(int x,int y,int z){if(x<=0||y<=0||z<=0||(long)x*y*z>SchematicData.MAX_CELLS)throw new IllegalArgumentException("Region exceeds 16 million cells or has zero size");return Math.multiplyExact(Math.multiplyExact(x,y),z);}
    private static void checkTotal(List<SchematicData.Region> regions){if(regions.stream().mapToLong(r->r.cells().length).sum()>SchematicData.MAX_CELLS)throw new IllegalArgumentException("Schematic exceeds 16 million cells");}
    private static CompoundTag requiredCompound(CompoundTag tag,String key){return tag.getCompound(key).orElseThrow(()->new IllegalArgumentException("Missing "+key));}
    private static BlockPos vector(CompoundTag tag){return new BlockPos(tag.getInt("x").orElseThrow(),tag.getInt("y").orElseThrow(),tag.getInt("z").orElseThrow());}
    private static List<CompoundTag> compounds(ListTag list){var result=new ArrayList<CompoundTag>();for(int i=0;i<list.size();i++)list.getCompound(i).ifPresent(result::add);return result;}
}
