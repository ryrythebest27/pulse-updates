package ultrafps.pulse.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.Items;

public final class CosmeticLayer extends RenderLayer<AvatarRenderState,PlayerModel> {
    public CosmeticLayer(RenderLayerParent<AvatarRenderState,PlayerModel> parent){super(parent);}
    @Override public void submit(PoseStack pose,SubmitNodeCollector collector,int light,AvatarRenderState state,float yRot,float xRot){
        if(!(state instanceof CosmeticHolder holder)||state.isInvisible||state.isSpectator||state.distanceToCameraSq>48*48)return;
        var look=holder.pulse$cosmeticLook();double time=CosmeticsClient.animate()?state.ageInTicks/20.0:0;
        if(!look.hat().isEmpty()){pose.pushPose();getParentModel().head.translateAndRotate(pose);pose.scale(1,-1,1);if(!state.headEquipment.isEmpty())pose.translate(0,.065,0);CosmeticRender.submit(pose,collector,CosmeticMesh.build(look.hat(),time,state.walkAnimationSpeed));pose.popPose();}
        if(!look.glasses().isEmpty()){pose.pushPose();getParentModel().head.translateAndRotate(pose);pose.scale(1,-1,1);if(!state.headEquipment.isEmpty())pose.translate(0,0,-.04);CosmeticRender.submit(pose,collector,CosmeticMesh.build(look.glasses(),time,state.walkAnimationSpeed));pose.popPose();}
        if(!look.cape().isEmpty()&&!state.chestEquipment.is(Items.ELYTRA)){
            pose.pushPose();getParentModel().body.translateAndRotate(pose);pose.scale(1,-1,1);if(!state.chestEquipment.isEmpty())pose.translate(0,0,.08);CosmeticRender.submit(pose,collector,CosmeticMesh.build(look.cape(),time,state.walkAnimationSpeed));pose.popPose();
        }
    }
}
