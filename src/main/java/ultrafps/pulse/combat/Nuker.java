package ultrafps.pulse.combat;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ultrafps.pulse.Module;
import ultrafps.pulse.Setting;

/** Uses the game's predicted mining actions and keeps one hard-block target until finished. */
public final class Nuker extends Module {
    public final Setting.Num radius=num("radius","Mining radius","Distance from your eyes to the block face. Limited by your game's block interaction range.",3,1,6,0.5," blocks");
    public final Setting.Num burst=num("burst","Instant blocks per tick","Maximum blocks per tick in Creative or when your held tool can break them instantly. Harder blocks use their normal mining time.",8,1,20,1,"");
    public final Setting.Bool hold=bool("hold","Hold attack to mine","Mine only while holding attack. Turn off for automatic mining while Nuker is enabled.",true);
    public final Setting.Bool floor=bool("floor","Keep floor intact","Skip blocks below your feet.",true);
    public final Setting.Bool containers=bool("containers","Preserve containers","Skip blocks with block entities, including chests, shulkers and spawners.",true);
    private BlockPos target;
    private MultiPlayerGameMode owner;

    public Nuker() {
        super("nuker","Nuker","Mines reachable blocks around you using your held tool. Removes the delay between blocks. Instant in Creative or on instant-mineable blocks; Survival hardness and server permissions still apply.",Items.DIAMOND_PICKAXE,false,-1,Cat.SURVIVAL);
    }

    public boolean controlling(Minecraft mc) {
        return active() && CombatActions.playing(mc) && !mc.player.isUsingItem()
            && !(mc.hitResult instanceof EntityHitResult) && (!hold.v || mc.options.keyAttack.isDown());
    }

    public boolean ownsMiningInput(Minecraft mc) {
        return controlling(mc) && owner == mc.gameMode && target != null;
    }

    @Override public void tick(Minecraft mc) {
        if(!controlling(mc)) { stop(); return; }
        if(owner!=mc.gameMode) { stop(); owner=mc.gameMode; }
        Set<BlockPos> tried=new HashSet<>();
        boolean swing=false;
        for(int i=0;i<burst.i();i++) {
            BlockHitResult hit=target==null?null:reachable(mc,target);
            if(hit==null) {
                if(target!=null) owner.stopDestroyBlock();
                target=null;
                hit=choose(mc,tried);
            }
            if(hit==null) break;
            BlockPos pos=hit.getBlockPos();
            tried.add(pos);
            ((MiningStateAccess)owner).pulse$clearMiningDelay();
            if(target==null) {
                target=pos.immutable();
                if(!owner.startDestroyBlock(target,hit.getDirection())) { target=null; break; }
            } else owner.continueDestroyBlock(target,hit.getDirection());
            swing=true;
            if(mc.level.getBlockState(target).isAir()) target=null;
            else break;
        }
        if(swing) {
            mc.player.swing(InteractionHand.MAIN_HAND,mc.player.getMainHandItem().getAttackAnimation(),false);
            mc.player.connection.send(ServerboundPunchPacket.INSTANCE);
        }
    }

    public BlockHitResult choose(Minecraft mc,Set<BlockPos> excluded) {
        int r=(int)Math.ceil(Math.min(radius.v,mc.player.blockInteractionRange()));
        BlockPos origin=BlockPos.containing(mc.player.getEyePosition());
        BlockHitResult best=null;
        double nearest=Double.MAX_VALUE;
        for(BlockPos mutable:BlockPos.betweenClosed(origin.offset(-r,-r,-r),origin.offset(r,r,r))) {
            if(excluded.contains(mutable)) continue;
            double distance=mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(mutable));
            if(distance>=nearest) continue;
            BlockHitResult hit=reachable(mc,mutable);
            if(hit!=null) { best=hit; nearest=distance; }
        }
        return best;
    }

    public BlockHitResult reachable(Minecraft mc,BlockPos pos) {
        if(!mc.level.hasChunkAt(pos) || mc.level.isOutsideBuildHeight(pos) || !mc.level.getWorldBorder().isWithinBounds(pos)
            || (floor.v && pos.getY()<mc.player.getBlockY())) return null;
        BlockState state=mc.level.getBlockState(pos);
        if(state.isAir() || state.getDestroySpeed(mc.level,pos)<0 || (containers.v && state.hasBlockEntity())) return null;
        Vec3 eye=mc.player.getEyePosition();
        BlockHitResult hit=mc.level.clip(new ClipContext(eye,Vec3.atCenterOf(pos),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,mc.player));
        double range=Math.min(radius.v,mc.player.blockInteractionRange());
        return hit.getType()==HitResult.Type.BLOCK && hit.getBlockPos().equals(pos)
            && eye.distanceToSqr(hit.getLocation())<=range*range ? hit : null;
    }

    @Override protected void onDisable() { stop(); }
    private void stop() { if(owner!=null && target!=null) owner.stopDestroyBlock(); target=null; owner=null; }
}
