package ultrafps.pulse.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.AABB;

public final class CosmeticPets {
    private CosmeticPets(){}
    public static void submit(LevelRenderState state,SubmitNodeCollector collector){
        var camera=state.cameraRenderState.pos;double time=System.nanoTime()/1e9;
        for(var pet:CosmeticsClient.pets()){
            double partial=Math.clamp(state.worldPartialTicks,0,1);double x=pet.px()+(pet.x()-pet.px())*partial-camera.x,y=pet.py()+(pet.y()-pet.py())*partial-camera.y,z=pet.pz()+(pet.z()-pet.pz())*partial-camera.z;if(x*x+y*y+z*z>48*48)continue;
            if(!state.cameraRenderState.cullFrustum.isVisible(new AABB(x+camera.x-.6,y+camera.y-.1,z+camera.z-.6,x+camera.x+.6,y+camera.y+1,z+camera.z+.6)))continue;
            PoseStack pose=new PoseStack();pose.translate(x,y,z);pose.rotate(Axis.YP,(float)pet.yaw());
            CosmeticRender.submit(pose,collector,CosmeticMesh.build(pet.item(),pet.animate()?time:0,pet.walking()));
        }
    }
}
