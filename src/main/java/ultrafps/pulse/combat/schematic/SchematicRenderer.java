package ultrafps.pulse.combat.schematic;
import java.util.*;
import java.lang.reflect.*;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.*;
import net.minecraft.client.renderer.block.dispatch.*;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.Shapes;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.combat.Schematics;
import ultrafps.pulse.combat.mixin.SchematicRenderTypeAccess;
import ultrafps.pulse.combat.mixin.SchematicRenderSetupAccess;

/** Real resource-pack model quads, submitted as shared engine-managed render batches. */
public final class SchematicRenderer {
    private static final IdentityHashMap<BlockState,List<BakedQuad>> models=new IdentityHashMap<>();
    private static final IdentityHashMap<BlockState,BlockModelRenderState> special=new IdentityHashMap<>();
    private static final BlockDisplayContext DISPLAY=BlockDisplayContext.create();
    private static Object modelSet;
    public static int lastBlocks,lastQuads;
    private SchematicRenderer(){}
    public static void clear(){models.clear();special.clear();modelSet=null;lastBlocks=lastQuads=0;}
    private static List<BakedQuad> model(Minecraft mc,BlockState state){return models.computeIfAbsent(state,s->{var parts=new ArrayList<BlockStateModelPart>();mc.getModelManager().getBlockStateModelSet().get(s).collectParts(RandomSource.create(42),parts);var quads=new ArrayList<BakedQuad>();for(var part:parts){quads.addAll(part.getQuads(null));for(Direction face:Direction.values())quads.addAll(part.getQuads(face));}return List.copyOf(quads);});}
    public static void submit(LevelRenderState level,SubmitNodeCollector collector){
        var module=Schematics.instance;var mc=Minecraft.getInstance();if(module==null||!module.active()||module.selected==null||mc.level==null||mc.player==null)return;
        try{
            Object current=mc.getModelManager().getBlockStateModelSet();if(current!=modelSet){clear();modelSet=current;}
            var session=module.selected;Vec3 camera=level.cameraRenderState.pos;var batch=new ArrayList<Ghost>();PoseStack stack=new PoseStack();
            int alpha=(int)(module.opacity.v*255);lastBlocks=lastQuads=0;
            for(var view:session.views()){
                BlockPos pos=view.pos();if(!module.layer(pos.getY())||Vec3.atCenterOf(pos).distanceToSqr(camera)>module.distance.v*module.distance.v||!level.cameraRenderState.cullFrustum.isVisible(new AABB(pos)))continue;
                byte status=SchematicSession.status(mc,pos,view.state());if(status==SchematicSession.CORRECT&&module.hide.v||status==SchematicSession.EXTRA&&!module.extra.v)continue;
                stack.pushPose();stack.translate(pos.getX()-camera.x,pos.getY()-camera.y,pos.getZ()-camera.z);
                int color=status==SchematicSession.WRONG?module.wrong.get():status==SchematicSession.EXTRA?module.excess.get():module.missing.get();
                if(module.highlights.v&&status!=SchematicSession.CORRECT&&status!=SchematicSession.UNKNOWN)collector.submitShapeOutline(stack,Shapes.box(.003,.003,.003,.997,.997,.997),RenderTypes.linesTranslucentNoDepthWrite(),color,1.2f,false);
                if(!view.state().isAir()){
                    int opacity=status==SchematicSession.CORRECT?Math.max(12,alpha/5):alpha;
                    List<BakedQuad> quads=model(mc,view.state());
                    if(!quads.isEmpty()){
                        var sources=mc.getBlockColors().getTintSources(view.state());int[] colors=new int[sources.size()];for(int i=0;i<colors.length;i++)colors[i]=sources.get(i).colorInWorld(view.state(),mc.level,pos);
                        batch.add(new Ghost(pos,quads,colors,opacity));lastQuads+=quads.size();
                    }else{
                        BlockModelRenderState render=special.computeIfAbsent(view.state(),s->{var result=new BlockModelRenderState();new BlockModelResolver(mc.getModelManager()).update(result,s,DISPLAY);return result;});
                        render.submit(stack,alphaCollector(collector,opacity,module.through.v),0xf000f0,OverlayTexture.NO_OVERLAY,0);
                    }lastBlocks++;
                }
                stack.popPose();
            }
            if(!batch.isEmpty()){
                collector.submitCustomGeometry(stack,module.through.v?RenderTypes.textSeeThrough(TextureAtlas.LOCATION_BLOCKS):RenderTypes.entityTranslucent(TextureAtlas.LOCATION_BLOCKS,false),(pose,vertices)->{
                    QuadInstance instance=new QuadInstance();
                    for(Ghost ghost:batch)for(BakedQuad quad:ghost.quads){int index=quad.materialInfo().tintIndex();int tint=index>=0&&index<ghost.tints.length?ghost.tints[index]:0xffffff;float shade=switch(quad.direction()){case DOWN->.65f;case NORTH,SOUTH->.85f;case WEST,EAST->.75f;default->1f;};int rgb=((int)(((tint>>16)&255)*shade)<<16)|((int)(((tint>>8)&255)*shade)<<8)|(int)((tint&255)*shade);instance.setColor((ghost.alpha<<24)|rgb);vertices.putBlockBakedQuad((float)(ghost.pos.getX()-camera.x),(float)(ghost.pos.getY()-camera.y),(float)(ghost.pos.getZ()-camera.z),quad,instance);}
                });
            }
            if(module.outline.v){PoseStack border=new PoseStack();border.translate(-camera.x,-camera.y,-camera.z);collector.submitShapeOutline(border,Shapes.create(session.bounds()),RenderTypes.linesTranslucentNoDepthWrite(),0xffff6760,2,false);}
        }catch(Throwable e){Pulse.fail(module,e);clear();}
    }
    private static SubmitNodeCollector alphaCollector(SubmitNodeCollector target,int alpha,boolean through){
        return (SubmitNodeCollector)Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),new Class<?>[]{SubmitNodeCollector.class},(proxy,method,args)->{
            if(method.isDefault())return InvocationHandler.invokeDefault(proxy,method,args);
            if(method.getName().equals("submitModel")&&args.length==9){RenderType type=(RenderType)args[3];RenderSetup setup=((SchematicRenderTypeAccess)type).pulse$setup();var binding=((SchematicRenderSetupAccess)(Object)setup).pulse$textures().get("Sampler0");if(binding!=null)args[3]=through?RenderTypes.textSeeThrough(((ultrafps.pulse.combat.mixin.SchematicTextureBindingAccess)binding).pulse$location()):RenderTypes.entityTranslucent(((ultrafps.pulse.combat.mixin.SchematicTextureBindingAccess)binding).pulse$location(),false);args[6]=alpha<<24|((Integer)args[6]&0xffffff);}
            try{return method.invoke(target,args);}catch(InvocationTargetException e){throw e.getCause();}
        });
    }
    private record Ghost(BlockPos pos,List<BakedQuad> quads,int[] tints,int alpha){}
}
