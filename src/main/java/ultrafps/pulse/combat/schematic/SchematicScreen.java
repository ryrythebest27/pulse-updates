package ultrafps.pulse.combat.schematic;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.combat.Schematics;
import ultrafps.pulse.gfx.*;
import ultrafps.pulse.screen.PulseMenuScreen;

/** Pulse-native manager. Rendering settings reuse the existing ClickGUI components. */
public final class SchematicScreen extends Screen {
    private final Screen parent;private final Schematics module;private final Draw d=new Draw();
    private final List<Hit> hits=new ArrayList<>();private List<Path> files=List.of();private Path directory,chosen;
    private boolean browsing,reading,refreshPending,wasBusy,replaceText;private int tab;private String search="",editing="",buffer="";
    private float ui=1,x,y,w=690,h=398,scroll,targetScroll,maxScroll;private long lastFrame,changed=System.currentTimeMillis();
    private Setting.Num sliding;private float slideX,slideWidth;private int mx,my;
    private List<SchematicMaterials.Row> materials=List.of();private int ticks;
    private SchematicSession previewOwner;private SchematicData.Transform previewTransform;private List<Preview> previewPoints=List.of();private BlockPos previewMin,previewMax;
    public SchematicScreen(Screen parent,Schematics module){super(Component.literal("Pulse Schematics"));this.parent=parent;this.module=module;directory=module.folder();refresh();}
    public void showLibrary(){editing="";buffer="";tab=0;search="";scroll=targetScroll=0;directory=module.folder();browsing=false;refresh();}
    @Override public void onFilesDrop(List<Path> paths){module.importFiles(paths);}
    @Override public boolean isPauseScreen(){return false;}
    @Override protected void init(){super.init();minecraft.textInputManager().startTextInput(this);}
    @Override public void removed(){minecraft.textInputManager().stopTextInput(this);super.removed();}
    @Override public void onClose(){commit();minecraft.gui.setScreen(parent);}
    @Override public void tick(){if(wasBusy&&!module.busy)refresh();wasBusy=module.busy;if(++ticks%10==0&&module.selected!=null)materials=module.selected.materials(minecraft);}
    public void refresh(){if(reading){refreshPending=true;return;}reading=true;refreshPending=false;Path folder=directory;module.worker.submit(()->{List<Path> result;try{if(folder.equals(module.folder()))Files.createDirectories(folder);try(var stream=Files.list(folder)){result=stream.filter(p->Files.isDirectory(p)||SchematicParser.accepts(p)).sorted(Comparator.comparing((Path p)->!Files.isDirectory(p)).thenComparing(p->p.getFileName().toString().toLowerCase(Locale.ROOT))).limit(1000).toList();}}catch(Exception e){result=List.of();}List<Path> captured=result;minecraftSafe(()->{if(directory.equals(folder))files=captured;reading=false;targetScroll=0;if(refreshPending)refresh();});});}
    private void minecraftSafe(Runnable run){net.minecraft.client.Minecraft.getInstance().execute(run);}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float partial){}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float partial){
        ui=Math.max(.25f,Math.min(PulseMenuScreen.menuScale(),Math.min((width-16)/690f,(height-16)/398f)));x=(width/ui-w)/2;y=(height/ui-h)/2;mx=(int)(mouseX/ui);my=(int)(mouseY/ui);
        long now=System.currentTimeMillis();float dt=lastFrame==0?1/60f:Math.min(.1f,(now-lastFrame)/1000f);lastFrame=now;scroll+=(targetScroll-scroll)*(1-(float)Math.exp(-18*dt));
        hits.clear();d.begin(g,0,0,width,height);d.origin(0,0,ui);d.fill(x,y,x+w,y+h,Colors.BG);d.outline(x,y,x+w,y+h,1,Colors.DUST_DIM);Redstone.logo(d,x+15,y+12,1.1f,now,1);
        d.text("SCHEMATICS",x+68,y+17,Colors.TEXT,false);d.text("Pulse 5.13.0",x+190,y+18,Colors.TEXT_FAINT,false);
        button("Settings",x+w-165,y+10,73,21,()->{commit();minecraft.gui.setScreen(new PulseMenuScreen(this,module));});button("< Back",x+w-83,y+10,72,21,this::onClose);
        String[] tabs={"Library","Placement","Materials","Build"};for(int i=0;i<tabs.length;i++){int target=i;float tx=x+12+i*167;button(tabs[i],tx,y+42,161,24,()->{commit();tab=target;search="";scroll=targetScroll=0;changed=System.currentTimeMillis();});if(tab==i)d.fill(tx,y+64,tx+161,y+66,Colors.DUST_ON);}
        float cx=x+14,cy=y+80,contentH=272;
        d.scissorLocal(cx,cy-1,x+w-12,cy+contentH);float offset=(1-(1-(float)Math.pow(1-Math.min(1,(now-changed)/180f),3)))*8;
        if(tab==0)library(cx,cy+offset,contentH);else if(module.selected==null)d.text("Load a schematic from Library first.",cx+10,cy+25,Colors.TEXT_DIM,false);else if(tab==1)placement(cx,cy+offset);else if(tab==2)materials(cx,cy+offset,contentH);else build(cx,cy+offset);
        d.noScissor();d.fill(x+12,y+h-40,x+w-12,y+h-39,Colors.LINE);d.text(Schematics.shorten(module.message,103),x+15,y+h-31,Colors.TEXT_DIM,false);
        d.text(module.selected==null?"No placement selected":Schematics.shorten(module.selected.data.name,46)+"  |  "+module.selected.progress(),x+15,y+h-17,Colors.TEXT,false);
        d.end();
    }
    private void library(float cx,float cy,float ch){
        field("search",search.isEmpty()?"Search files / loaded builds...":search,cx,cy,265,20);button(browsing?"Library":"Import / Browse",cx+275,cy,122,20,()->{browsing=!browsing;directory=browsing?Path.of(System.getProperty("user.home"),"Downloads"):module.folder();chosen=null;refresh();});button("Refresh",cx+407,cy,74,20,this::refresh);button("Folder",cx+491,cy,69,20,()->module.openFolder(directory));
        field("path",directory.toString(),cx,cy+28,560,20);button("Up",cx+570,cy+28,73,20,()->{if(directory.getParent()!=null){browsing=true;directory=directory.getParent();refresh();}});
        float top=cy+58,bottom=cy+ch-31;List<Path> shown=files.stream().filter(p->p.getFileName().toString().toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();maxScroll=Math.max(0,shown.size()*25-(bottom-top));targetScroll=Math.clamp(targetScroll,0,maxScroll);
        d.fill(cx,top,cx+303,bottom,0xff141519);d.scissorLocal(cx,top,cx+303,bottom);
        for(int i=0;i<shown.size();i++){Path path=shown.get(i);float yy=top+i*25-scroll;if(yy+24<top||yy>bottom)continue;boolean dir=Files.isDirectory(path),loaded=module.loaded.containsKey(path);d.fill(cx+1,yy,cx+302,yy+23,path.equals(chosen)?0xff3a262a:hover(cx,yy,302,23)?Colors.CARD_HOVER:Colors.CARD);d.text(Schematics.shorten((dir?"> ":"")+path.getFileName(),37),cx+7,yy+4,Colors.TEXT,false);if(loaded)d.text("LOADED",cx+242,yy+13,0xff6ed796,false);hit(cx,Math.max(top,yy),302,Math.min(bottom,yy+23)-Math.max(top,yy),()->{if(dir){directory=path;browsing=true;chosen=null;refresh();}else{chosen=path;if(module.loaded.containsKey(path))module.select(module.loaded.get(path));}});}
        d.noScissor();d.scissorLocal(x+14,y+79,x+w-12,y+352);
        if(shown.isEmpty())d.text(reading?"Reading folder...":"No schematic files here",cx+8,top+14,Colors.TEXT_DIM,false);
        float right=cx+316;d.fill(right,top,right+327,bottom,0xff131519);
        if(module.selected!=null){var s=module.selected;d.text(Schematics.shorten(s.data.name,44),right+8,top+8,Colors.TEXT,false);d.text(s.data.format+"  |  "+s.data.regions.size()+" regions",right+8,top+23,Colors.TEXT_DIM,false);preview(s,right+8,top+41,310,bottom-top-69);d.text(s.data.blocks+" blocks  |  "+s.data.volume+" cells",right+8,bottom-18,Colors.TEXT_DIM,false);}
        else d.text("Load a file for its 3D preview",right+13,top+33,Colors.TEXT_DIM,false);
        button(browsing?"Import selected":"Load selected",cx,bottom+8,110,20,()->{if(chosen!=null)module.load(chosen,browsing);});button("Unload",cx+119,bottom+8,74,20,()->{if(chosen!=null)module.unload(chosen);});button("Delete",cx+202,bottom+8,74,20,()->{if(chosen!=null){module.delete(chosen);refresh();}});d.text("Loaded: "+module.loaded.size()+" / 4  |  Drop schematic files here",cx+324,bottom+14,Colors.TEXT_DIM,false);
    }
    private void preview(SchematicSession s,float px,float py,float width,float height){
        if(previewOwner!=s||!s.transform.equals(previewTransform)){
            previewOwner=s;previewTransform=s.transform;var t=new SchematicData.Transform(BlockPos.ZERO,s.transform.turns(),s.transform.mirrorX(),s.transform.mirrorZ());BlockPos a=t.apply(s.data.min),b=t.apply(s.data.max);
            previewMin=new BlockPos(Math.min(a.getX(),b.getX()),Math.min(a.getY(),b.getY()),Math.min(a.getZ(),b.getZ()));previewMax=new BlockPos(Math.max(a.getX(),b.getX()),Math.max(a.getY(),b.getY()),Math.max(a.getZ(),b.getZ()));
            var points=new ArrayList<Preview>();int stride=Math.max(1,(s.data.volume+2199)/2200);for(var r:s.data.regions)for(int i=0;i<r.cells().length;i+=stride){var state=r.palette()[r.cells()[i]];if(!state.isAir())points.add(new Preview(t.apply(r.pos(i)),0xff000000|state.getMapColor(EmptyBlockGetter.INSTANCE,r.pos(i)).col));}
            points.sort(Comparator.comparingInt(p->p.pos.getX()+p.pos.getZ()+p.pos.getY()));previewPoints=List.copyOf(points);
        }
        int sx=previewMax.getX()-previewMin.getX()+1,sy=previewMax.getY()-previewMin.getY()+1,sz=previewMax.getZ()-previewMin.getZ()+1;float scale=Math.min(width/(sx+sz+2),height/(sy+(sx+sz)*.5f+2));float center=px+width/2-(sx-sz)*scale*.5f,base=py+sy*scale+scale;
        d.scissorLocal(px,py,px+width,py+height);
        for(Preview p:previewPoints){int dx=p.pos.getX()-previewMin.getX(),dy=p.pos.getY()-previewMin.getY(),dz=p.pos.getZ()-previewMin.getZ();float xx=center+(dx-dz)*scale,yy=base+(dx+dz)*scale*.5f-dy*scale;int color=p.color;
            quad(xx,yy-scale,xx+scale,yy-scale*.5f,xx,yy,xx-scale,yy-scale*.5f,color);
            quad(xx-scale,yy-scale*.5f,xx,yy,xx,yy+scale,xx-scale,yy+scale*.5f,Colors.mix(color,0xff000000,.3f));
            quad(xx,yy,xx+scale,yy-scale*.5f,xx+scale,yy+scale*.5f,xx,yy+scale,Colors.mix(color,0xff000000,.15f));}
        d.noScissor();d.scissorLocal(x+14,y+79,x+w-12,y+352);
    }
    private void quad(float ax,float ay,float bx,float by,float cx,float cy,float dx,float dy,int color){d.tri(ax,ay,cx,cy,bx,by,color);d.tri(ax,ay,dx,dy,cx,cy,color);}
    private void placement(float cx,float cy){
        var s=module.selected;var t=s.transform;d.text("Origin (schematic pivot)",cx,cy+4,Colors.TEXT,false);
        String[] axes={"x","y","z"};int[] values={t.origin().getX(),t.origin().getY(),t.origin().getZ()};for(int i=0;i<3;i++){int axis=i;float xx=cx+i*211;d.text(axes[i].toUpperCase(Locale.ROOT),xx,cy+31,Colors.TEXT_DIM,false);field(axes[i],Integer.toString(values[i]),xx+17,cy+25,105,22);button("-",xx+128,cy+25,31,22,()->module.move(axis==0?-1:0,axis==1?-1:0,axis==2?-1:0));button("+",xx+164,cy+25,31,22,()->module.move(axis==0?1:0,axis==1?1:0,axis==2?1:0));}
        button("Place at my feet",cx,cy+60,135,23,()->{if(minecraft.player!=null)module.transform(new SchematicData.Transform(minecraft.player.blockPosition(),t.turns(),t.mirrorX(),t.mirrorZ()));});
        button("Rotate +90",cx+147,cy+60,105,23,()->module.transform(new SchematicData.Transform(t.origin(),t.turns()+1,t.mirrorX(),t.mirrorZ())));button("180",cx+262,cy+60,62,23,()->module.transform(new SchematicData.Transform(t.origin(),2,t.mirrorX(),t.mirrorZ())));button("270",cx+334,cy+60,62,23,()->module.transform(new SchematicData.Transform(t.origin(),3,t.mirrorX(),t.mirrorZ())));
        button("Mirror X: "+(t.mirrorX()?"ON":"OFF"),cx+406,cy+60,112,23,()->module.transform(new SchematicData.Transform(t.origin(),t.turns(),!t.mirrorX(),t.mirrorZ())));button("Mirror Z: "+(t.mirrorZ()?"ON":"OFF"),cx+528,cy+60,112,23,()->module.transform(new SchematicData.Transform(t.origin(),t.turns(),t.mirrorX(),!t.mirrorZ())));
        d.text("Rotation: "+t.turns()*90+" degrees",cx,cy+96,Colors.TEXT_DIM,false);d.text("Mirror first, then rotate around the origin.",cx+211,cy+96,Colors.TEXT_DIM,false);
        button("Layers: "+new String[]{"All","Single","Range"}[module.layers.v],cx,cy+118,135,23,()->{module.layers.v=(module.layers.v+1)%3;module.building=false;Pulse.markDirty();});field("low",Integer.toString(module.low.i()),cx+147,cy+118,105,23);field("high",Integer.toString(module.high.i()),cx+262,cy+118,105,23);button("Use my Y",cx+380,cy+118,101,23,()->{if(minecraft.player!=null){module.low.set(minecraft.player.getBlockY());module.high.set(minecraft.player.getBlockY());Pulse.markDirty();}});
        d.text("World Y: selected / lowest         highest",cx+147,cy+148,Colors.TEXT_DIM,false);slider(module.opacity,cx,cy+172,306);slider(module.distance,cx+334,cy+172,306);
        button("Save placement",cx,cy+222,146,25,module::savePlacement);button("Load placement",cx+157,cy+222,146,25,module::loadPlacement);button("Rendering & color settings",cx+334,cy+222,306,25,()->minecraft.gui.setScreen(new PulseMenuScreen(this,module)));
    }
    private void materials(float cx,float cy,float ch){
        field("search",search.isEmpty()?"Search materials...":search,cx,cy,260,21);d.text("Green = enough in inventory + carried shulkers",cx+280,cy+6,0xff6ed796,false);
        d.text("MATERIAL",cx+6,cy+33,Colors.TEXT_DIM,false);String[] titles={"TOTAL","NEED","INV","SHULKER","MISSING"};for(int i=0;i<5;i++)d.textRight(titles[i],cx+365+i*68,cy+33,Colors.TEXT_DIM,false);
        var rows=materials.stream().filter(r->SchematicMaterials.name(r.item()).toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT))).toList();float top=cy+49,bottom=cy+ch-24;maxScroll=Math.max(0,rows.size()*25-(bottom-top));targetScroll=Math.clamp(targetScroll,0,maxScroll);d.scissorLocal(cx,top,cx+647,bottom);
        for(int i=0;i<rows.size();i++){float yy=top+i*25-scroll;if(yy+25<top||yy>bottom)continue;var row=rows.get(i);d.fill(cx,yy,cx+647,yy+23,i%2==0?Colors.CARD:0xff1c1d21);d.item(new ItemStack(row.item()),cx+4,yy+3,1,false);d.text(Schematics.shorten(SchematicMaterials.name(row.item()),39),cx+27,yy+7,Colors.TEXT,false);int color=row.missing()==0?0xff6ee49a:0xffff6b78;int[] counts={row.total(),row.remaining(),row.inventory(),row.shulkers(),row.missing()};for(int k=0;k<5;k++)d.textRight(Integer.toString(counts[k]),cx+365+k*68,yy+7,k==1||k==4?color:Colors.TEXT_DIM,false);}
        d.noScissor();d.scissorLocal(x+14,y+79,x+w-12,y+352);d.text(module.selected.requirementsReady?"NEED excludes verified correct blocks. Unloaded blocks remain required.":"Counting requirements; checklist is incomplete until counting finishes.",cx,cy+ch-12,Colors.TEXT_DIM,false);
    }
    private void build(float cx,float cy){
        button(module.building?"PAUSE AUTO-BUILDER":"START AUTO-BUILDER",cx,cy,306,30,module::toggleBuild);button(module.active()?"Hologram: ON":"Hologram: OFF",cx+334,cy,306,30,()->module.setEnabled(!module.enabled));
        d.text("Places matching blocks within ordinary interaction reach.",cx,cy+44,Colors.TEXT,false);d.text("Walk around your build to reach further blocks. It never breaks obstructions.",cx,cy+60,Colors.TEXT_DIM,false);
        slider(module.rate,cx,cy+85,306);slider(module.interval,cx+334,cy+85,306);
        button("Easy place: "+(module.easy.v?"ON":"OFF"),cx,cy+136,210,24,()->{module.easy.v=!module.easy.v;Pulse.markDirty();});button("Bottom-up: "+(module.bottomUp.v?"ON":"OFF"),cx+225,cy+136,210,24,()->{module.bottomUp.v=!module.bottomUp.v;Pulse.markDirty();});button("Inventory restock: "+(module.restock.v?"ON":"OFF"),cx+450,cy+136,190,24,()->{module.restock.v=!module.restock.v;Pulse.markDirty();});
        d.text("Needed materials glow green. Easy Place uses right-click near a ghost.",cx,cy+178,Colors.TEXT_DIM,false);d.text("Held-slot swaps preserve your items. Water waits for containment.",cx,cy+194,Colors.TEXT_DIM,false);
        d.text(Schematics.shorten(module.builderStatus(),100),cx,cy+210,0xff70ed86,false);
        var notes=module.selected.data.warnings;for(int i=0;i<Math.min(3,notes.size());i++)d.text(Schematics.shorten(notes.get(i),101),cx,cy+230+i*15,0xffffb16d,false);
    }
    private void slider(Setting.Num setting,float xx,float yy,float width){d.text(setting.name,xx,yy,Colors.TEXT_DIM,false);d.textRight(String.format(Locale.ROOT,"%.2f",setting.v),xx+width,yy,0xffffcf7d,false);float track=yy+20;d.fill(xx,track,xx+width,track+4,Colors.DUST_DIM);float fraction=(float)((setting.v-setting.min)/(setting.max-setting.min));d.fill(xx,track,xx+width*fraction,track+4,Colors.DUST_ON);d.fill(xx+width*fraction-3,track-3,xx+width*fraction+3,track+7,Colors.IRON_HI);hit(xx,track-5,width,15,()->{sliding=setting;slideX=xx;slideWidth=width;slide(mx);});}
    private void slide(double mouse){if(sliding!=null){sliding.set(sliding.min+Math.clamp((mouse-slideX)/slideWidth,0,1)*(sliding.max-sliding.min));Pulse.markDirty();}}
    private boolean hover(float xx,float yy,float width,float height){return mx>=xx&&mx<=xx+width&&my>=yy&&my<=yy+height;}
    private void hit(float xx,float yy,float width,float height,Runnable action){if(height>0)hits.add(new Hit(xx,yy,width,height,action));}
    private void button(String label,float xx,float yy,float width,float height,Runnable action){boolean over=hover(xx,yy,width,height);d.fill(xx,yy,xx+width,yy+height,over?Colors.CARD_HOVER:Colors.CARD);d.fill(xx,yy+height-1,xx+width,yy+height,over?Colors.DUST_HOT:Colors.DUST_DIM);d.textCentered(label,xx+width/2,yy+(height-8)/2,Colors.TEXT,false);hit(xx,yy,width,height,action);}
    private void field(String id,String value,float xx,float yy,float width,float height){d.fill(xx,yy,xx+width,yy+height,0xff111216);d.fill(xx,yy+height-1,xx+width,yy+height,editing.equals(id)?Colors.DUST_ON:Colors.LINE);d.text(Schematics.shorten(editing.equals(id)?buffer+"_":value,Math.max(5,(int)(width/5.7))),xx+5,yy+(height-8)/2,Colors.TEXT,false);hit(xx,yy,width,height,()->{commit();editing=id;buffer=id.equals("search")?search:value;replaceText=true;});}
    private void commit(){if(editing.isEmpty())return;try{switch(editing){case "search"->search=buffer;case "path"->{Path p=Path.of(buffer.replace("\"","")).toAbsolutePath().normalize();if(Files.isDirectory(p)){directory=p;browsing=!directory.equals(module.folder());refresh();}else if(Files.isRegularFile(p)&&SchematicParser.accepts(p)){chosen=p;module.load(p,true);}}case "low"->module.low.set(Integer.parseInt(buffer));case "high"->module.high.set(Integer.parseInt(buffer));default->{if(module.selected!=null){var t=module.selected.transform;int n=Integer.parseInt(buffer);module.transform(new SchematicData.Transform(new BlockPos(editing.equals("x")?n:t.origin().getX(),editing.equals("y")?n:t.origin().getY(),editing.equals("z")?n:t.origin().getZ()),t.turns(),t.mirrorX(),t.mirrorZ()));}}}Pulse.markDirty();}catch(Exception e){module.message="Invalid value: "+buffer;}editing="";}
    @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){if(event.button()!=1)return super.mouseClicked(event,twice);double xx=event.x()/ui,yy=event.y()/ui;for(int i=hits.size()-1;i>=0;i--){Hit hit=hits.get(i);if(xx>=hit.x&&xx<=hit.x+hit.w&&yy>=hit.y&&yy<=hit.y+hit.h){hit.action.run();return true;}}commit();return true;}
    @Override public boolean mouseDragged(MouseButtonEvent event,double dx,double dy){if(sliding!=null){slide(event.x()/ui);return true;}return super.mouseDragged(event,dx,dy);}
    @Override public boolean mouseReleased(MouseButtonEvent event){if(sliding!=null){slide(event.x()/ui);sliding=null;return true;}return super.mouseReleased(event);}
    @Override public boolean mouseScrolled(double xx,double yy,double horizontal,double vertical){targetScroll=(float)Math.clamp(targetScroll-vertical*32,0,maxScroll);return true;}
    @Override public boolean keyPressed(KeyEvent event){if(editing.isEmpty())return super.keyPressed(event);if(event.key()==41){editing="";return true;}if(event.key()==40){commit();return true;}if(event.key()==42){if(replaceText)buffer="";else if(!buffer.isEmpty())buffer=buffer.substring(0,buffer.length()-1);replaceText=false;}else if(event.isPaste()){buffer=minecraft.keyboardHandler.getClipboard().replace("\n","");replaceText=false;}if(editing.equals("search")){search=buffer;targetScroll=0;}return true;}
    @Override public boolean charTyped(CharacterEvent event){if(!editing.isEmpty()&&event.isAllowedChatCharacter()&&buffer.length()<2048){if(replaceText){buffer="";replaceText=false;}buffer+=event.codepointAsString();if(editing.equals("search")){search=buffer;targetScroll=0;}return true;}return super.charTyped(event);}
    private record Hit(float x,float y,float w,float h,Runnable action){}
    private record Preview(BlockPos pos,int color){}
}
