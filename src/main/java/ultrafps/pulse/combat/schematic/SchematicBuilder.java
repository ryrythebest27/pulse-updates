package ultrafps.pulse.combat.schematic;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.*;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.CollisionContext;
import ultrafps.pulse.combat.*;

/** Plans normal placement interactions, stages real inventory items, then waits for world updates. */
public final class SchematicBuilder {
    private final Map<BlockPos,Integer> retry=new HashMap<>();
    private final Map<Integer,ItemStack> staged=new HashMap<>();
    private int nextTick,lastSwap=-100,lastSolid=-100,requestUntil;
    private BlockPos requested;
    public String status="Paused";
    public void clear(){retry.clear();staged.clear();requested=null;nextTick=0;lastSwap=lastSolid=-100;status="Paused";}
    public boolean hasRequest(){return requested!=null;}
    public void cancelRequest(){requested=null;}
    public static boolean ready(Minecraft mc){return CombatActions.playing(mc)&&!mc.player.isSpectator()&&!mc.player.isUsingItem()
        &&mc.player.containerMenu==mc.player.inventoryMenu&&mc.player.containerMenu.getCarried().isEmpty();}
    public static boolean needed(BlockState expected,BlockState actual){return !expected.isAir()&&!SchematicPlacement.matches(expected,actual);}
    private static boolean fluidStep(BlockState expected,BlockState actual){return expected.is(Blocks.WATER)
        ||SchematicPlacement.waterlogged(expected)&&SchematicPlacement.matches(SchematicPlacement.dry(expected),SchematicPlacement.dry(actual));}
    private static String at(BlockPos pos){return pos.getX()+", "+pos.getY()+", "+pos.getZ();}
    private static List<BlockPos> nearby(Minecraft mc,Schematics module){
        List<BlockPos> list=new ArrayList<>();if(module.selected==null)return list;
        int radius=(int)Math.ceil(mc.player.blockInteractionRange());BlockPos base=mc.player.blockPosition();
        for(BlockPos pos:BlockPos.betweenClosed(base.offset(-radius,-radius,-radius),base.offset(radius,radius,radius)))
            if(module.layer(pos.getY())&&module.selected.contains(pos)&&needed(module.selected.expected(pos),mc.level.getBlockState(pos)))list.add(pos.immutable());
        return list;
    }
    public boolean request(Minecraft mc,Schematics module){
        if(!ready(mc)||module.selected==null)return false;
        BlockPos target=module.target(mc);
        if(target==null){
            Vec3 eye=mc.player.getEyePosition(),look=mc.player.getViewVector(1);
            target=nearby(mc,module).stream().filter(p->{Vec3 delta=Vec3.atCenterOf(p).subtract(eye);return delta.lengthSqr()<=Math.pow(mc.player.blockInteractionRange()+.5,2)&&delta.normalize().dot(look)>.65;})
                .min(Comparator.comparingDouble(p->Vec3.atCenterOf(p).distanceToSqr(eye))).orElse(null);
        }
        if(target==null)return false;
        requested=target.immutable();requestUntil=mc.player.tickCount+80;nextTick=0;
        tick(mc,module,target);return true;
    }
    public void tick(Minecraft mc,Schematics module,BlockPos only){
        if(!ready(mc)){status="Close inventory / finish using your item";return;}
        int now=mc.player.tickCount;if(requested!=null&&now>requestUntil)requested=null;
        if(now<nextTick)return;nextTick=now+module.interval.i();retry.entrySet().removeIf(e->e.getValue()<now-40);
        var session=module.selected;if(session==null)return;
        if(only==null&&requested!=null)only=requested;
        List<BlockPos> positions=only!=null?new ArrayList<>(List.of(only)):module.building?nearby(mc,module):List.of();
        if(positions.isEmpty()){status=session.requirementsReady&&session.complete==session.total?"Build complete":"Move closer to missing blocks";return;}
        Comparator<BlockPos> order=Comparator.comparingInt(p->fluidStep(session.expected(p),mc.level.getBlockState(p))?1:0);
        if(module.bottomUp.v)order=order.thenComparingInt(BlockPos::getY);
        positions.sort(order.thenComparingDouble(p->p.distSqr(mc.player.blockPosition())));
        int placed=0;String reason=null;long deadline=System.nanoTime()+6_000_000;
        for(BlockPos pos:positions){
            if(System.nanoTime()>deadline||placed>=module.rate.i())break;
            BlockState desired=session.expected(pos),actual=mc.level.getBlockState(pos);
            if(!needed(desired,actual)){if(pos.equals(requested))requested=null;continue;}
            if(!module.layer(pos.getY())||retry.getOrDefault(pos,0)>now)continue;
            retry.put(pos,now+10); // Also back off impossible/unsupported candidates so they cannot starve later blocks.
            if(SchematicPlacement.needsAdjustment(SchematicPlacement.dry(desired),SchematicPlacement.dry(actual))){
                Plan adjustment=findAdjustment(mc,pos,actual);
                if(adjustment!=null&&place(mc,adjustment,module.heldSlot.v)){placed++;retry.put(pos,now+5);}
                else if(reason==null)reason="Move closer to adjust block at "+at(pos);
                continue;
            }
            boolean fluid=fluidStep(desired,actual);
            if(desired.is(Blocks.WATER)&&!SchematicPlacement.source(desired)){if(reason==null)reason="Waiting for water to flow";continue;}
            Item item=fluid?Items.WATER_BUCKET:SchematicMaterials.cost(desired).item();
            if(item==Items.AIR||!fluid&&SchematicMaterials.cost(desired).count()==0)continue;
            if(desired.is(Blocks.BARRIER)||desired.is(Blocks.COMMAND_BLOCK)||desired.is(Blocks.REPEATING_COMMAND_BLOCK)||desired.is(Blocks.CHAIN_COMMAND_BLOCK)||desired.is(Blocks.STRUCTURE_BLOCK))continue;
            if(fluid){
                if(desired.is(Blocks.WATER)&&!actual.canBeReplaced()&&!actual.is(Blocks.WATER)){if(reason==null)reason="Repair blocking block at "+at(pos);continue;}
                if(!module.water.v){if(reason==null)reason="Water placement is disabled";continue;}
                if(mc.level.dimension()==Level.NETHER){if(reason==null)reason="Water evaporates in this dimension";continue;}
                var info=mc.player.connection.getPlayerInfo(mc.player.getUUID());int wait=Math.max(10,info==null?10:info.getLatency()/50+4);
                if(now-lastSolid<wait){if(reason==null)reason="Waiting for containment blocks to settle";continue;}
                var safety=SchematicWater.containment(pos,session::expected,mc.level::getBlockState,mc.level::hasChunkAt,
                    (p,face)->mc.level.getBlockState(p).isFaceSturdy(mc.level,p,face));
                if(!safety.safe()){if(reason==null)reason=safety.reason()+" at "+at(safety.position());continue;}
            }
            int selected=mc.player.getInventory().getSelectedSlot();
            int slot=mc.player.getInventory().getItem(selected).is(item)?selected:BlockActions.slot(mc,item);
            if(slot<0&&module.restock.v)slot=SchematicStock.source(mc.player.getInventory()::getItem,item);
            if(slot<0){if(reason==null)reason="Need "+SchematicMaterials.name(item)+(module.restock.v?" in inventory":" in hotbar");continue;}
            BlockState placementTarget=SchematicPlacement.waterlogged(desired)&&actual.getFluidState().isEmpty()?SchematicPlacement.dry(desired):desired;
            Plan plan=fluid?findWater(mc,pos,desired,slot):find(mc,pos,placementTarget,slot);
            if(plan==null){if(reason==null)reason=actual.isAir()||actual.canBeReplaced()?"Need a reachable face / support at "+at(pos):"Repair blocking block at "+at(pos);continue;}
            if(slot>=9||module.heldSlot.v&&slot!=selected){
                int destination=SchematicStock.destination(mc.player.getInventory()::getItem,selected,session.required.keySet(),module.replace.v,staged,module.heldSlot.v);
                if(destination<0){if(reason==null)reason="Free a hotbar slot or enable Use held slot";continue;}
                if(now-lastSwap<2){status="Waiting for inventory swap";return;}
                ItemStack incoming=mc.player.getInventory().getItem(slot).copy();
                mc.gameMode.handleContainerInput(mc.player.inventoryMenu.containerId,SchematicStock.menuSlot(slot),destination,ContainerInput.SWAP,mc.player);
                staged.put(destination,incoming);lastSwap=now;nextTick=now+2;retry.remove(pos);
                status="Selected "+incoming.getHoverName().getString()+"; waiting for inventory";return;
            }
            if(place(mc,plan,module.heldSlot.v)){
                placed++;retry.put(pos,now+10);if(!fluid)lastSolid=now;
                if(pos.equals(requested)&&SchematicPlacement.matches(desired,plan.predicted))requested=null;
            }else if(reason==null)reason="Server did not accept placement at "+at(pos);
        }
        if(placed>0)status="Placed "+placed+"; verifying world";else if(reason!=null)status=reason;
    }
    public record Plan(BlockPos destination,int slot,BlockHitResult hit,float yaw,float pitch,BlockState predicted,boolean water,boolean sneak){}
    public static boolean acceptable(BlockState expected,BlockState predicted,BlockState actual){
        if(SchematicPlacement.placementMatches(expected,predicted))return true;
        if(predicted.getBlock()!=expected.getBlock())return false;
        if(expected.hasProperty(BlockStateProperties.SLAB_TYPE)&&expected.getValue(BlockStateProperties.SLAB_TYPE)==SlabType.DOUBLE&&actual.canBeReplaced())
            return predicted.getValue(BlockStateProperties.SLAB_TYPE)!=SlabType.DOUBLE;
        for(IntegerProperty p:List.of(BlockStateProperties.CANDLES,BlockStateProperties.PICKLES,BlockStateProperties.LAYERS))
            if(expected.hasProperty(p)&&predicted.getValue(p)<=expected.getValue(p)&&(actual.canBeReplaced()||actual.getBlock()==expected.getBlock()&&predicted.getValue(p)>actual.getValue(p)))
                return SchematicPlacement.matches(expected,predicted.setValue(p,expected.getValue(p)));
        return false;
    }
    private static boolean interactive(BlockState state){return state.hasBlockEntity()||state.is(Blocks.CRAFTING_TABLE)||state.is(Blocks.NOTE_BLOCK)
        ||state.getBlock() instanceof DoorBlock||state.getBlock() instanceof TrapDoorBlock||state.getBlock() instanceof FenceGateBlock
        ||state.getBlock() instanceof ButtonBlock||state.getBlock() instanceof LeverBlock||state.getBlock() instanceof AnvilBlock;}
    private static List<BlockHitResult> faces(Minecraft mc,BlockPos support,Direction face){
        List<BlockHitResult> result=new ArrayList<>();BlockState state=mc.level.getBlockState(support);
        if(state.isAir())return result;var shape=state.getShape(mc.level,support);if(shape.isEmpty())return result;
        for(AABB bounds:shape.toAabbs())for(double u:new double[]{.5,.2,.8})for(double v:new double[]{.5,.2,.8}){
            double x=face.getAxis()==Direction.Axis.X?(face.getStepX()>0?bounds.maxX:bounds.minX):bounds.minX+(bounds.maxX-bounds.minX)*u;
            double y=face.getAxis()==Direction.Axis.Y?(face.getStepY()>0?bounds.maxY:bounds.minY):bounds.minY+(bounds.maxY-bounds.minY)*(face.getAxis()==Direction.Axis.X?u:v);
            double z=face.getAxis()==Direction.Axis.Z?(face.getStepZ()>0?bounds.maxZ:bounds.minZ):bounds.minZ+(bounds.maxZ-bounds.minZ)*v;
            Vec3 point=Vec3.atLowerCornerOf(support).add(x,y,z);
            if(mc.player.getEyePosition().distanceToSqr(point)>Math.pow(mc.player.blockInteractionRange(),2))continue;
            var ray=mc.level.clip(new ClipContext(mc.player.getEyePosition(),point.subtract(face.getStepX()*.002,face.getStepY()*.002,face.getStepZ()*.002),ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,mc.player));
            if(ray.getType()==HitResult.Type.BLOCK&&ray.getBlockPos().equals(support)&&ray.getDirection()==face)result.add(new BlockHitResult(point,face,support,false));
        }
        return result;
    }
    public static Plan find(Minecraft mc,BlockPos pos,BlockState desired,int slot){
        if(!BlockActions.usablePosition(mc,pos))return null;
        ItemStack stack=mc.player.getInventory().getItem(slot);if(!(stack.getItem() instanceof BlockItem item))return null;
        BlockState actual=mc.level.getBlockState(pos);float oldYaw=mc.player.getYRot(),oldPitch=mc.player.getXRot();
        List<Float> yaws=new ArrayList<>();
        if(desired.hasProperty(BlockStateProperties.ROTATION_16))yaws.add(desired.getValue(BlockStateProperties.ROTATION_16)*22.5f-180);
        yaws.addAll(List.of(oldYaw,0f,90f,180f,-90f));
        try{
            for(Direction toward:new Direction[]{Direction.DOWN,Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST,Direction.UP}){
                BlockPos support=actual.canBeReplaced()?pos.relative(toward):pos;Direction face=toward.getOpposite();
                boolean sneak=interactive(mc.level.getBlockState(support));
                try(Sneak ignored=new Sneak(mc,sneak,false)){
                    for(BlockHitResult hit:faces(mc,support,face))for(float yaw:yaws)for(float pitch:new float[]{oldPitch,0,80,-80}){
                        mc.player.setYRot(yaw);mc.player.setXRot(pitch);
                        var context=item.updatePlacementContext(new BlockPlaceContext(mc.player,InteractionHand.MAIN_HAND,stack,hit));
                        if(context==null||!context.canPlace()||!context.getClickedPos().equals(pos))continue;
                        BlockState predicted=((ultrafps.pulse.combat.mixin.SchematicItemAccess)item).pulse$placementState(context);
                        if(predicted==null||!acceptable(desired,predicted,actual)||!predicted.canSurvive(mc.level,pos)||!mc.level.isUnobstructed(predicted,pos,CollisionContext.placementContext(mc.player)))continue;
                        return new Plan(pos.immutable(),slot,hit,yaw,pitch,predicted,false,sneak);
                    }
                }
            }
        }finally{mc.player.setYRot(oldYaw);mc.player.setXRot(oldPitch);}
        return null;
    }
    public static Plan findWater(Minecraft mc,BlockPos pos,BlockState desired,int slot){
        if(!BlockActions.usablePosition(mc,pos))return null;
        boolean logging=SchematicPlacement.waterlogged(desired);
        for(Direction toward:new Direction[]{Direction.DOWN,Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST,Direction.UP}){
            BlockPos support=logging?pos:pos.relative(toward);BlockState state=mc.level.getBlockState(support);
            // Bucket.use targets a waterloggable support itself; do not accidentally fill the wrong block.
            if(logging){if(!(state.getBlock() instanceof LiquidBlockContainer container)||!container.canPlaceLiquid(mc.player,mc.level,pos,state,Fluids.WATER))continue;}
            else if(state.getBlock() instanceof LiquidBlockContainer)continue;
            for(BlockHitResult hit:faces(mc,support,toward.getOpposite())){
                Vec3 point=hit.getLocation().subtract(hit.getDirection().getStepX()*.001,hit.getDirection().getStepY()*.001,hit.getDirection().getStepZ()*.001);
                float[] angles=CombatActions.angles(mc.player.getEyePosition(),point);
                return new Plan(pos.immutable(),slot,hit,angles[0],angles[1],desired,true,false);
            }
        }
        return null;
    }
    private static Plan findAdjustment(Minecraft mc,BlockPos pos,BlockState actual){
        for(Direction side:Direction.values())for(BlockHitResult hit:faces(mc,pos,side)){
            float[] angles=CombatActions.angles(mc.player.getEyePosition(),hit.getLocation());
            return new Plan(pos,mc.player.getInventory().getSelectedSlot(),hit,angles[0],angles[1],actual,false,false);
        }
        return null;
    }
    public static boolean place(Minecraft mc,Plan plan){return place(mc,plan,false);}
    public static boolean place(Minecraft mc,Plan plan,boolean keepHeld){
        if(!ready(mc)||plan.slot<0||plan.slot>=9)return false;int original=mc.player.getInventory().getSelectedSlot();
        try(Sneak sneak=new Sneak(mc,plan.sneak,true);CombatActions.Rotation rotation=new CombatActions.Rotation(mc.player,plan.yaw,plan.pitch)){
            mc.player.getInventory().setSelectedSlot(plan.slot);((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();
            return (plan.water?mc.gameMode.useItem(mc.player,InteractionHand.MAIN_HAND):mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,plan.hit)).consumesAction();
        }finally{if(!keepHeld)mc.player.getInventory().setSelectedSlot(original);((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();}
    }
    private static final class Sneak implements AutoCloseable{
        private final Minecraft mc;private final Input old;private final boolean send;
        Sneak(Minecraft mc,boolean sneak,boolean send){this.mc=mc;old=mc.player.input.keyPresses;this.send=send&&old.shift()!=sneak;
            mc.player.input.keyPresses=new Input(old.forward(),old.backward(),old.left(),old.right(),old.jump(),sneak,old.sprint());
            if(this.send)mc.player.connection.send(new ServerboundPlayerInputPacket(mc.player.input.keyPresses));
        }
        public void close(){mc.player.input.keyPresses=old;if(send)mc.player.connection.send(new ServerboundPlayerInputPacket(old));}
    }
}
