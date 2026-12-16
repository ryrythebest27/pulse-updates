package ultrafps.pulse.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import java.util.List;

/** Depth-tested colored geometry. No network-controlled textures, meshes or executable assets. */
public final class CosmeticRender {
    public static volatile int lastQuads;
    private CosmeticRender(){}
    public static void submit(PoseStack pose,SubmitNodeCollector collector,List<CosmeticMesh.Quad> mesh){
        if(mesh.isEmpty())return;lastQuads=mesh.size();
        collector.submitCustomGeometry(pose,RenderTypes.debugQuads(),(transform,out)->{
            for(var quad:mesh){for(int i=0;i<4;i++)out.addVertex(transform,quad.coordinate(i,0),quad.coordinate(i,1),quad.coordinate(i,2)).setColor(quad.color);
                // Both windings also cover negative-Y parent model transforms and two-sided cape strips.
                for(int i=3;i>=0;i--)out.addVertex(transform,quad.coordinate(i,0),quad.coordinate(i,1),quad.coordinate(i,2)).setColor(quad.color);
            }
        });
    }
}
