package ultrafps.pulse.combat.mixin;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Minecraft;import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;import net.minecraft.world.entity.LivingEntity;import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.PiercingWeapon;import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import ultrafps.pulse.combat.ComboAssist;import ultrafps.pulse.combat.AttributeSwap;import ultrafps.pulse.combat.RealisticAim;
@Mixin(MultiPlayerGameMode.class)
public class AttributeSwapMixin {
    @WrapMethod(method="attack")
    private void pulse$cycle(Player player,Entity target,Operation<Void> original){
        var cycle=AttributeSwap.begin(Minecraft.getInstance(),target,false);
        try{original.call(player,target);}finally{if(cycle!=null)cycle.close();}
    }
    @WrapMethod(method="piercingAttack")
    private void pulse$stab(SwingAnimation animation,PiercingWeapon weapon,Operation<Void> original){
        Minecraft mc=Minecraft.getInstance();if(mc.hitResult instanceof EntityHitResult hit&&hit.getEntity() instanceof LivingEntity){ComboAssist.attempted(mc,hit.getEntity());RealisticAim.attempted(mc,hit.getEntity());}
        var cycle=AttributeSwap.begin(mc,null,true);
        try{original.call(animation,weapon);}finally{if(cycle!=null)cycle.close();}
    }
}
