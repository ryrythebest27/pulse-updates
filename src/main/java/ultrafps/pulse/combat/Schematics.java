package ultrafps.pulse.combat;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import com.google.gson.*;
import com.mojang.blaze3d.Blaze3D;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.*;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;
import ultrafps.pulse.combat.schematic.*;

public final class Schematics extends Module implements Pulse.Overlay {
    public static Schematics instance;
    public final Setting.Num opacity=num("opacity","Hologram opacity","Transparency of textured ghost blocks.",.45,.1,.9,.05,"");
    public final Setting.Num distance=num("distance","Render distance","Only nearby schematic sections are prepared for rendering.",48,8,128,8," blocks");
    public final Setting.Num limit=num("limit","Visible block budget","Maximum nearby ghost blocks. Reduce this for large dense builds.",4096,256,16384,256," blocks");
    public final Setting.Bool through=bool("through","Through walls","Show holograms even behind terrain.",false);
    public final Setting.Bool hide=bool("hide","Hide correct blocks","Hide completed blocks instead of showing a faint ghost.",true);
    public final Setting.Bool extra=bool("extra","Show extra blocks","Highlight real blocks where the file explicitly contains air. Nothing is automatically removed.",false);
    public final Setting.Bool outline=bool("outline","Schematic bounds","Draw the complete placement boundary.",true);
    public final Setting.Bool highlights=bool("highlights","Difference outlines","Outline missing, incorrect and extra blocks in distinct colors.",true);
    public final Setting.Color missing=color("missing","Missing color","Outline of required blocks that have not been placed.",0xff55d9ff);
    public final Setting.Color wrong=color("wrong","Incorrect color","Outline of an occupied position with the wrong block or state.",0xffffa047);
    public final Setting.Color excess=color("excess","Extra color","Outline of blocks where schematic air is expected.",0xffff5f83);
    public final Setting.Bool hud=bool("hud","Progress HUD","Small completion and targeted-block display.",true);
    public final Setting.Choice layers=choice("layers","Layer mode","World Y coordinates; also filters automatic building.",0,"All","Single layer","Vertical range");
    public final Setting.Num low=num("low","Lowest / selected Y","World Y for a selected layer or the bottom of a range.",64,-2048,2047,1,"");
    public final Setting.Num high=num("high","Highest Y","Top of a vertical range.",320,-2048,2047,1,"");
    public final Setting.Bool easy=bool("easy","Easy place","Right-click near a missing ghost to select its material and place it in the required orientation. The optional Easy-place key also works.",false);
    public final Setting.Bool highlight=bool("materialHighlight","Highlight needed materials","Green outlines mark required materials in your hotbar and inventory while Easy Place or auto-build is active.",true);
    public final Setting.Bool heldSlot=bool("useHeldSlot","Use held slot","Swap the needed material into your currently selected slot. Your held item moves safely into the source slot, including with a full inventory.",true);
    public final Setting.Bool water=bool("placeWater","Contained water placement","Place water sources and waterlog blocks only after their planned horizontal/downward flow area is enclosed. Flowing water forms naturally.",true);
    public final Setting.Key easyKey=keySetting("easyKey","Easy-place key","Held action key; ordinary right-click remains unchanged.",-1);
    public final Setting.Num rate=num("rate","Auto-build placements per tick","Maximum real interactions each tick. The server can limit speed. Only reachable supported placements are attempted.",2,1,8,1,"");
    public final Setting.Num interval=num("interval","Build interval","Ticks between batches. Increase when a server rejects placements.",2,1,20,1," ticks");
    public final Setting.Key buildKey=keySetting("buildKey","Start / pause builder","Toggles the currently selected placement's builder. Stops on world changes and when Schematics is disabled.",-1);
    public final Setting.Bool bottomUp=bool("bottomUp","Build bottom-up","Prefer the lowest reachable missing layer before higher blocks.",true);
    public final Setting.Bool restock=bool("restock","Inventory restock","Move required blocks from your main inventory into the hotbar using normal slot swaps. Closed shulkers must be unpacked first.",true);
    public final Setting.Bool replace=bool("replace","Replace spare hotbar items","When Use held slot is OFF: prefer empty slots, then ordinary spare items. Displaced items move into inventory; held items and equipment stay protected.",true);
    public final Setting.Key nudgeLeft=keySetting("nudgeLeft","Move -X","Move the selected placement one block.",-1),nudgeRight=keySetting("nudgeRight","Move +X","Move the selected placement one block.",-1),nudgeForward=keySetting("nudgeForward","Move -Z","Move the selected placement one block.",-1),nudgeBack=keySetting("nudgeBack","Move +Z","Move the selected placement one block.",-1);
    public final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Pulse schematics IO");t.setDaemon(true);return t;});
    public final LinkedHashMap<Path,SchematicSession> loaded=new LinkedHashMap<>();
    public SchematicSession selected;public String message="Import a schematic to begin";public boolean busy,building;
    private int generation;private Future<?> loading;private Object world;private boolean buildHeld;
    private final ArrayDeque<Path> dropQueue=new ArrayDeque<>();
    private boolean dropBatch;private int dropLoaded,dropFailed,dropSkipped;private String dropError="";
    private final Set<Integer> heldNudges=new HashSet<>();private final SchematicBuilder builder=new SchematicBuilder();
    public Schematics(){super("schematics","Schematics","Pulse's schematic manager: .litematic / .schem / .schematic ghosts, materials (including carried shulkers), placements and nearby automatic building. No Litematica dependency.",Items.STRUCTURE_BLOCK,false,-1,Cat.SURVIVAL);
        action("manager","Open schematic manager","Browse, import, position and build schematics.",()->"OPEN MANAGER",()->open(Minecraft.getInstance()));
        action("builder","Start / pause auto-builder","Uses real inventory blocks and normal reach. Move around the build to reach further blocks.",()->building?"PAUSE BUILDER":"START BUILDER",this::toggleBuild);
        action("folder","Open schematic folder","Open the managed library folder.",()->"OPEN FOLDER",()->openFolder(folder()));
    }
    @Override public String keyLabel(){return "Open manager key";}
    @Override public void onKey(Minecraft mc){open(mc);}
    @Override protected void onEnable(){world=Minecraft.getInstance().level;}
    @Override public void open(Minecraft mc){mc.gui.setScreen(new SchematicScreen(mc.gui.screen(),this));}
    public Path folder(){return Minecraft.getInstance().gameDirectory.toPath().resolve("schematics").toAbsolutePath().normalize();}
    public boolean openFolder(Path requested){
        try{Path path=requested.toAbsolutePath().normalize();if(path.equals(folder()))Files.createDirectories(path);
            if(!Files.isDirectory(path))throw new java.io.IOException("Folder does not exist");
            Blaze3D.openPath(path);message="Opened folder";return true;
        }catch(Exception|LinkageError e){message="Cannot open folder: "+errorText(e);Pulse.LOG.warn("Could not open schematic folder",e);return false;}
    }
    public void importFiles(List<Path> files){
        if(!dropBatch){dropBatch=true;dropLoaded=dropFailed=dropSkipped=0;dropError="";}
        int room=Math.max(0,4-loaded.size()-dropQueue.size()-(busy?1:0));
        for(Path path:files){if(path==null||!SchematicParser.accepts(path)||room<=0){dropSkipped++;continue;}dropQueue.add(path.toAbsolutePath().normalize());room--;}
        var mc=Minecraft.getInstance();if(mc.gui.screen() instanceof SchematicScreen screen)screen.showLibrary();else open(mc);
        if(!busy)finishImport(false,true);
    }
    private void finishImport(boolean dropped,boolean success){
        if(dropped){if(success)dropLoaded++;else{dropFailed++;dropError=message;}}
        if(busy)return;
        if(!dropQueue.isEmpty()){load(dropQueue.removeFirst(),true,true);return;}
        if(dropBatch){dropBatch=false;message="Imported "+dropLoaded+" schematic(s)"+(dropFailed>0?"; "+dropFailed+" failed: "+dropError:"")+(dropSkipped>0?"; "+dropSkipped+" skipped (supported files / 4 loaded limit)":"");if(Minecraft.getInstance().gui.screen() instanceof SchematicScreen screen)screen.refresh();}
    }
    public void toggleBuild(){if(selected==null){message="Load a schematic first";return;}setEnabled(true);building=!building;builder.clear();message=building?"Building reachable blocks; inventory restock available":"Builder paused";}
    public String builderStatus(){return builder.status;}
    public boolean easyClick(Minecraft mc){return active()&&easy.v&&selected!=null&&builder.request(mc,this);}
    public boolean highlightItem(net.minecraft.world.item.ItemStack stack){
        if(!active()||!highlight.v||(!easy.v&&!building)||selected==null||!selected.requirementsReady||stack.isEmpty())return false;
        return selected.required.getOrDefault(stack.getItem(),0)>selected.completedItems.getOrDefault(stack.getItem(),0);
    }
    public boolean layer(int y){return layers.v==0||layers.v==1&&y==low.i()||layers.v==2&&y>=Math.min(low.i(),high.i())&&y<=Math.max(low.i(),high.i());}
    public void load(Path requested,boolean copy){load(requested,copy,false);}
    private void load(Path requested,boolean copy,boolean dropped){
        if(busy){message="An import is already running";return;}busy=true;int token=++generation;message="Reading "+requested.getFileName();
        BlockPos origin=Minecraft.getInstance().player==null?BlockPos.ZERO:Minecraft.getInstance().player.blockPosition();
        loading=worker.submit(()->{try{
            Path source=requested.toRealPath();SchematicData data=SchematicParser.read(source);Path path=source;
            if(copy&&!source.getParent().equals(folder())){Files.createDirectories(folder());String name=source.getFileName().toString();Path dest=folder().resolve(name);int n=2;while(Files.exists(dest)){int dot=name.lastIndexOf('.');dest=folder().resolve(name.substring(0,dot)+"-"+(n++)+name.substring(dot));}Files.copy(source,dest);path=dest;}
            SchematicSession session=new SchematicSession(path,data,new SchematicData.Transform(origin,0,false,false));
            Minecraft.getInstance().execute(()->{if(token!=generation)return;busy=false;long cells=loaded.values().stream().filter(s->!s.path.equals(session.path)).mapToLong(s->s.data.volume).sum();if(loaded.size()>=4&&!loaded.containsKey(session.path)||cells+data.volume>SchematicData.MAX_CELLS){message="Unload a schematic first (4 files / 16M cells cache limit)";finishImport(dropped,false);return;}loaded.put(session.path,session);select(session);setEnabled(true);message="Loaded "+data.name+(data.warnings.isEmpty()?"":" — "+data.warnings.size()+" format notes");finishImport(dropped,true);});
        }catch(Exception e){Minecraft.getInstance().execute(()->{if(token==generation){busy=false;message="Import failed: "+errorText(e);finishImport(dropped,false);}});}});
    }
    public void select(SchematicSession session){selected=session;building=false;builder.clear();SchematicRenderer.clear();}
    public void unload(Path path){SchematicSession removed=loaded.remove(path);if(selected==removed)select(loaded.isEmpty()?null:loaded.values().iterator().next());message="Unloaded "+path.getFileName();}
    public void delete(Path path){try{Path real=path.toRealPath();if(!real.getParent().equals(folder().toRealPath())){message="Delete is available only for imported library files";return;}Path trash=folder().resolve("trash");Files.createDirectories(trash);Files.move(real,trash.resolve(System.currentTimeMillis()+"-"+real.getFileName()));unload(real);message="Moved to schematics/trash";}catch(Exception e){message="Cannot delete: "+e.getMessage();}}
    public void move(int x,int y,int z){if(selected==null)return;var t=selected.transform;transform(new SchematicData.Transform(t.origin().offset(x,y,z),t.turns(),t.mirrorX(),t.mirrorZ()));}
    public void transform(SchematicData.Transform t){if(selected!=null){selected.move(t);building=false;builder.clear();SchematicRenderer.clear();}}
    public void savePlacement(){placement(false);}
    public void loadPlacement(){placement(true);}
    private void placement(boolean read){
        if(selected==null)return;SchematicSession session=selected;var mc=Minecraft.getInstance();String worldName=mc.getCurrentServer()!=null?mc.getCurrentServer().ip:mc.getSingleplayerServer()!=null?mc.getSingleplayerServer().getWorldData().getLevelName():"offline";String dimension=mc.level==null?"unknown":mc.level.dimension().identifier().toString();
        Path config=folder().resolve("placements").resolve(session.path.getFileName()+"-"+Integer.toUnsignedString((worldName+dimension).hashCode(),16)+".json");
        try{if(read){JsonObject j=JsonParser.parseString(Files.readString(config)).getAsJsonObject();if(!j.get("world").getAsString().equals(worldName)||!j.get("dimension").getAsString().equals(dimension))throw new IllegalArgumentException("Placement belongs to another world");transform(new SchematicData.Transform(new BlockPos(j.get("x").getAsInt(),j.get("y").getAsInt(),j.get("z").getAsInt()),j.get("turns").getAsInt(),j.get("mirrorX").getAsBoolean(),j.get("mirrorZ").getAsBoolean()));low.set(j.get("low").getAsInt());high.set(j.get("high").getAsInt());layers.v=Math.clamp(j.get("layers").getAsInt(),0,2);Pulse.markDirty();message="Placement restored";}
            else{var t=session.transform;JsonObject j=new JsonObject();j.addProperty("world",worldName);j.addProperty("dimension",dimension);j.addProperty("x",t.origin().getX());j.addProperty("y",t.origin().getY());j.addProperty("z",t.origin().getZ());j.addProperty("turns",t.turns());j.addProperty("mirrorX",t.mirrorX());j.addProperty("mirrorZ",t.mirrorZ());j.addProperty("low",low.i());j.addProperty("high",high.i());j.addProperty("layers",layers.v);Files.createDirectories(config.getParent());Path temp=config.resolveSibling(config.getFileName()+".tmp");Files.writeString(temp,new GsonBuilder().setPrettyPrinting().create().toJson(j));Files.move(temp,config,StandardCopyOption.REPLACE_EXISTING);message="Placement saved for this world";}}
        catch(Exception e){message="Placement: "+e.getMessage();}
    }
    @Override public void tick(Minecraft mc){
        if(world!=mc.level){world=mc.level;building=false;builder.clear();if(selected!=null)selected.move(selected.transform);SchematicRenderer.clear();}
        if(mc.player==null||mc.level==null)return;
        boolean pressed=held(buildKey);if(mc.gui.screen()==null&&pressed&&!buildHeld)toggleBuild();buildHeld=pressed;
        Setting.Key[] keys={nudgeLeft,nudgeRight,nudgeForward,nudgeBack};for(int i=0;i<keys.length;i++){boolean down=held(keys[i]);if(down&&!heldNudges.contains(i)&&mc.gui.screen()==null){move(i==0?-1:i==1?1:0,0,i==2?-1:i==3?1:0);}if(down)heldNudges.add(i);else heldNudges.remove(i);}
        if(selected==null)return;selected.countRequirements(16384);selected.verify(mc,8192);selected.nearby(mc,distance.v,limit.i(),16384);
        if(!easy.v&&!building)builder.cancelRequest();
        if(CombatActions.playing(mc)){if(building||builder.hasRequest())builder.tick(mc,this,null);else if(easy.v&&held(easyKey)){BlockPos target=target(mc);if(target!=null)builder.tick(mc,this,target);}}
    }
    public BlockPos target(Minecraft mc){if(selected==null||mc.player==null)return null;Vec3 eye=mc.player.getEyePosition(),look=mc.player.getViewVector(1);BlockPos previous=null;for(double d=0;d<=mc.player.blockInteractionRange()+1;d+=.06){BlockPos p=BlockPos.containing(eye.add(look.scale(d)));if(p.equals(previous))continue;previous=p;if(layer(p.getY())&&selected.contains(p)&&!selected.expected(p).isAir()&&SchematicSession.status(mc,p,selected.expected(p))!=SchematicSession.CORRECT)return p;}return null;}
    @Override protected void onDisable(){building=false;builder.clear();SchematicRenderer.clear();}
    @Override public void overlay(Draw d,Minecraft mc,float w,float h){
        if(mc.player!=null&&mc.gui.screen()==null&&highlight.v&&(easy.v||building))for(int slot=0;slot<9;slot++)if(highlightItem(mc.player.getInventory().getItem(slot))){
            float x=w/2-90+slot*20,y=h-20;d.outline(x,y,x+18,y+18,1,0xff70ed86);d.fill(x+2,y+15,x+16,y+17,0xcc70ed86);
        }
        if(!hud.v||selected==null||mc.player==null||mc.gui.screen()!=null)return;
        float y=h-100;d.fill(7,y,177,y+39,0xc019191d);d.fill(7,y,9,y+39,0xffff5048);
        d.text(shorten("BUILD  "+selected.progress(),34),14,y+5,0xffeeeeee,false,.75f);
        d.text(shorten(building||easy.v?builder.status:message,34),14,y+16,0xffaaaaaa,false,.75f);
        BlockPos target=target(mc);d.text(shorten(target==null?"Unknown / unloaded: "+selected.unknown:"Need: "+selected.expected(target).getBlock().getName().getString(),34),14,y+27,0xff70d9ff,false,.75f);
    }
    public static String errorText(Throwable e){String text=e.getMessage();return text==null||text.isBlank()?e.getClass().getSimpleName():text;}
    public static String shorten(String s,int n){if(s==null||n<=0)return "";return s.length()>n?s.substring(0,n-1)+"…":s;}
}
