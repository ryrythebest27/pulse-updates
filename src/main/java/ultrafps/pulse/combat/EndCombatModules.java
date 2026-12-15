package ultrafps.pulse.combat;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.*;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.*;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;
import ultrafps.pulse.gfx.Draw;

/** Reactive client helpers. None assumes access to hidden plugin cooldowns or cancels damage. */
public final class EndCombatModules {
    public static VoidGuard voidGuard;
    public static ImpactCanopy canopy;
    public static ProjectileGuard projectiles;
    public static Cleanse cleanse;
    public static DisarmRecover disarm;
    public static GemIntel intel;
    private static final List<Defense> modules=new ArrayList<>();
    private EndCombatModules(){}
    private static <T extends Defense>T add(T module){modules.add(module);return Pulse.add(module);}
    public static void register(){voidGuard=add(new VoidGuard());canopy=add(new ImpactCanopy());projectiles=add(new ProjectileGuard());cleanse=add(new Cleanse());disarm=add(new DisarmRecover());intel=add(new GemIntel());}
    public abstract static class Defense extends Module implements Pulse.Overlay {
        public final Setting.Bool hud=bool("hud","Show status","Show this module's current action or warning beside the combat panel.",true);
        protected String status="";
        protected ClientLevel level;
        protected LocalPlayer self;
        protected Defense(String id,String name,String desc,Item icon){super(id,name,desc,icon,false,-1,Cat.PVP,Cat.SURVIVAL);}
        @Override public final void tick(Minecraft mc){
            if(mc.level!=level||mc.player!=self){reset(mc);level=mc.level;self=mc.player;}
            if(!CombatActions.playing(mc)||mc.player.containerMenu!=mc.player.inventoryMenu){reset(mc);return;}
            run(mc);
        }
        protected abstract void run(Minecraft mc);
        protected void reset(Minecraft mc){status="";}
        @Override protected void onDisable(){reset(Minecraft.getInstance());level=null;self=null;}
        public String statusText(){return status;}
        @Override public void overlay(Draw d,Minecraft mc,float width,float height){
            if(!active()||!hud.v||status.isEmpty()||!CombatActions.playing(mc))return;
            int row=0;for(Defense m:modules){if(m==this)break;if(m.active()&&m.hud.v&&!m.status.isEmpty())row++;}
            float x=Math.max(4,width-226),y=height*.30f+row*35;
            d.fill(x,y,x+220,y+33,0xbb15171d);d.fill(x,y,x+2,y+33,0xffffad52);
            d.text(name,x+6,y+3,0xffffcf7d,false);
            String[] lines=status.split("\n",2);
            for(int i=0;i<lines.length;i++){String line=lines[i].length()>34?lines[i].substring(0,33)+"…":lines[i];d.text(line,x+6,y+13+i*10,0xffeeeeee,false);}
        }
    }
    public static boolean supported(Minecraft mc,Vec3 feet,double depth){
        BlockPos end=BlockPos.containing(feet.add(0,-depth,0));
        if(!mc.level.hasChunkAt(end))return false;
        var ray=mc.level.clip(new ClipContext(feet.add(0,.15,0),feet.add(0,-depth,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
        return ray.getType()==HitResult.Type.BLOCK&&ray.getDirection()==Direction.UP;
    }
    public static Vec3 constrain(LocalPlayer player,Vec3 movement){
        var mc=Minecraft.getInstance();
        if(voidGuard==null||!voidGuard.active()||!voidGuard.applies(mc)||!player.onGround()||movement.y>.05
            ||player.input.keyPresses.jump()||MovementModules.flight.active()||player.isFallFlying())return movement;
        Vec3 offset=movement.multiply(1,0,1);
        double distance=offset.horizontalDistance();if(distance<.0001)return movement;
        Vec3 look=player.position().add(offset.scale((distance+voidGuard.margin.v)/distance));
        if(supported(mc,look,voidGuard.drop.v))return movement;
        voidGuard.status="Edge brake — Jump to cross";
        Vec3 result=new Vec3(0,movement.y,0);player.setDeltaMovement(result);return result;
    }
    public static final class VoidGuard extends Defense {
        public final Setting.Bool endOnly=bool("endOnly","Only in the End","Restrict braking and rescue to the End dimension.",true);
        public final Setting.Num drop=num("drop","Allowed edge drop","Brake before moving over a drop deeper than this. Holding Jump permits deliberate jumps.",3,1,12,.5," blocks");
        public final Setting.Num margin=num("margin","Edge margin","Extra look-ahead beyond this tick's movement.",.35,.1,1,.05," blocks");
        public final Setting.Bool pearl=bool("pearl","Emergency return pearl","When falling without ground below, try a real pearl toward recently safe ground. Requires a ready hotbar pearl, more than 2.5 hearts and a predicted clear landing.",true);
        public final Setting.Num fallen=num("fallen","Rescue fall distance","React this far below the last safe ground. Rescue may fail if you fall too far or no valid landing remains.",2,1,12,.5," blocks");
        private Vec3 anchor;private int anchorTick,nextPearl;
        VoidGuard(){super("voidguard","Void Guard","Brakes at edges and can pearl back toward recent safe ground after a launch or knockback. No teleport or damage cancellation. It may fail on unknown terrain or server-created illusion blocks.",Items.RECOVERY_COMPASS);}
        boolean applies(Minecraft mc){return CombatActions.playing(mc)&&(!endOnly.v||mc.level.dimension()==Level.END)&&!mc.player.isPassenger()&&!MovementModules.flight.active()&&!mc.player.getAbilities().flying&&!mc.player.isFallFlying();}
        @Override protected void run(Minecraft mc){
            if(!applies(mc)){anchor=null;status="";return;}
            var p=mc.player;
            if(p.onGround()&&supported(mc,p.position(),1.2)){anchor=p.position();anchorTick=p.tickCount;status="Safe ground recorded";return;}
            if(anchor==null||p.tickCount-anchorTick>600||p.position().distanceToSqr(anchor)>48*48){status="No recent rescue ground";return;}
            if(p.getDeltaMovement().y>=-.1||anchor.y-p.getY()<fallen.v||supported(mc,p.position(),96)){status="Watching the edge";return;}
            status="Falling over void";
            if(pearl.v&&p.tickCount>=nextPearl){
                nextPearl=p.tickCount+10;
                PearlEscape.Throw aim=PearlEscape.returnTo(mc,anchor);
                if(aim!=null&&PearlEscape.throwPearl(mc,aim)){nextPearl=p.tickCount+40;status="Return pearl thrown";}
                else status="No ready pearl / clear landing";
            }
        }
        @Override protected void reset(Minecraft mc){super.reset(mc);anchor=null;nextPearl=0;}
    }
    public static final class ImpactCanopy extends Defense {
        public final Setting.Num height=num("height","Watch height","Track falling players holding any item, including last-second mace swaps.",26,5,64,1," blocks");
        public final Setting.Num fallSpeed=num("fallSpeed","Minimum fall speed","Ignore slow or rising players.",10,2,50,1," blocks/s");
        public final Setting.Num interval=num("interval","Placement interval","Ticks between real placements. Requires up to four obsidian blocks for a support and roof.",2,1,10,1," ticks");
        public final Setting.Bool hop=bool("hop","Hop to finish support","Make one normal jump when needed to reach the pillar's top face. The roof waits for your head to clear its block space.",true);
        private final Map<UUID,Vec3> previous=new HashMap<>();private int lastTick,nextPlace,deadline;private BlockPos base;private Direction side;
        ImpactCanopy(){super("impactcanopy","Impact Canopy","Builds a small obsidian roof before a descending enemy arrives. Uses a three-block side pillar then one roof block. Needs ground, room, hotbar obsidian and time; no instant or unsupported blocks. Honors Friends and Anti Mace's ignored names.",Items.OBSIDIAN);}
        @Override protected void run(Minecraft mc){
            Player threat=null;int now=mc.player.tickCount;Set<UUID>seen=new HashSet<>();
            for(Player p:mc.level.players()){
                if(p==mc.player||!p.isAlive()||p.isSpectator()||Friends.isFriend(p)||mc.player.isAlliedTo(p)||UtilityModules.fallDefense.ignores(p.getGameProfile().name()))continue;
                seen.add(p.getUUID());Vec3 old=previous.put(p.getUUID(),p.position());
                Vec3 v=old!=null&&now>lastTick&&now-lastTick<5?p.position().subtract(old).scale(1.0/(now-lastTick)):p.getDeltaMovement();
                if(FallDefense.approach(mc.player.position(),p.position(),v,height.v,fallSpeed.v,3)>=0
                    &&FallDefense.aimedOrNear(mc.player.position(),p.position(),p.getEyePosition(),p.getViewVector(1),3,35))threat=p;
            }
            previous.keySet().retainAll(seen);lastTick=now;
            if(threat!=null&&base==null&&mc.player.onGround()){base=mc.player.blockPosition();side=null;deadline=now+30;}
            if(base==null){status="Watching overhead";return;}
            if(now>deadline||mc.player.position().distanceToSqr(Vec3.atBottomCenterOf(base))>2){base=null;status="Canopy stopped: moved / timed out";return;}
            var roofState=mc.level.getBlockState(base.above(2));
            if(roofState.isCollisionShapeFullBlock(mc.level,base.above(2))){status="Roof in place";base=null;return;}
            if(!roofState.canBeReplaced()){status="Roof space obstructed";base=null;return;}
            int slot=BlockActions.slot(mc,Items.OBSIDIAN);
            if(slot<0){status="Need obsidian in hotbar";return;}
            if(side==null)for(Direction d:new Direction[]{Direction.NORTH,Direction.SOUTH,Direction.EAST,Direction.WEST}){
                BlockPos foot=base.relative(d);
                if(BlockActions.placement(mc,foot,slot)!=null&&mc.level.getBlockState(foot.above()).canBeReplaced()&&mc.level.getBlockState(foot.above(2)).canBeReplaced()){side=d;break;}
            }
            if(side==null){status="Need clear side-pillar support";return;}
            if(now<nextPlace||!BlockActions.ready(mc))return;
            BlockPos pillar=base.relative(side);
            for(BlockPos pos:List.of(pillar,pillar.above(),pillar.above(2),base.above(2))){
                if(mc.level.getBlockState(pos).isCollisionShapeFullBlock(mc.level,pos))continue;
                if(BlockActions.place(mc,pos,slot)){status="Building canopy";nextPlace=now+interval.i();}
                else if(hop.v&&pos.equals(pillar.above(2))&&mc.player.onGround()){mc.player.jumpFromGround();nextPlace=now+2;status="Hopping to finish support";}
                else status="Waiting for clear placement";
                return;
            }
        }
        @Override protected void reset(Minecraft mc){super.reset(mc);previous.clear();base=null;side=null;lastTick=nextPlace=0;}
    }
    public static double collisionTick(Vec3 position,Vec3 velocity,AABB target,int horizon){
        for(int t=0;t<horizon;t++){Vec3 next=position.add(velocity);if(target.contains(position)||target.clip(position,next).isPresent())return t;position=next;velocity=velocity.scale(.99).add(0,-.05,0);}return -1;
    }
    public static final class ProjectileGuard extends Defense {
        public final Setting.Num horizon=num("horizon","Look ahead","Predict approaching arrows and tridents this many ticks ahead. Shields need time to raise.",12,5,25,1," ticks");
        public final Setting.Num turn=num("turn","Shield aim speed","Turn toward the incoming projectile while holding a hotbar shield.",1440,180,1800,90," degrees/s");
        private final ShieldGuard shield=new ShieldGuard();
        ProjectileGuard(){super("projectileguard","Projectile Guard","Raises and aims a main-hand shield at predicted incoming arrows or tridents, including visible turret arrows. Skips your own and piercing arrows. Cannot block plugin beams, explosions or attacks that bypass shields.",Items.SHIELD);}
        @Override protected void run(Minecraft mc){
            AbstractArrow best=null;double time=100;
            for(AbstractArrow arrow:mc.level.getEntitiesOfClass(AbstractArrow.class,mc.player.getBoundingBox().inflate(24))){
                if(arrow.getOwner()==mc.player||arrow.getPierceLevel()>0||arrow.getDeltaMovement().lengthSqr()<.02)continue;
                double t=collisionTick(arrow.position(),arrow.getDeltaMovement().subtract(mc.player.getKnownMovement()),mc.player.getBoundingBox().inflate(.25),horizon.i());
                if(t<0||t>=time)continue;
                var wall=mc.level.clip(new ClipContext(arrow.position(),mc.player.getBoundingBox().getCenter(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,mc.player));
                if(wall.getType()==HitResult.Type.BLOCK)continue;
                best=arrow;time=t;
            }
            if(best==null){shield.release(mc);status="Watching arrows / tridents";return;}
            status=shield.guard(mc,best.position(),turn.v)?"Shielding incoming projectile":"Need an available hotbar shield";
        }
        @Override protected void reset(Minecraft mc){super.reset(mc);shield.release(mc);}
    }
    public static final class Cleanse extends Defense {
        public final Setting.Bool preserve=bool("preserve","Preserve useful effects","Skip milk while Resistance, Fire Resistance, Strength, Absorption or Regeneration is active. Milk removes good effects too.",true);
        public final Setting.Bool levitation=bool("levitation","Cleanse Levitation","Also drink for Levitation. Off by default because removing it over the void can make you fall.",false);
        public final Setting.Num cooldown=num("cooldown","Drink interval","Minimum time between drinks; repeated plugin effects can be reapplied after milk.",8,2,30,1," s");
        private int original=-1,slot=-1,heartbeat,deadline,nextUse;
        Cleanse(){super("autocleanse","Auto Cleanse","Drinks a real hotbar milk bucket for Poison, Wither, Blindness, Darkness or severe Slowness. Holds use until finished, then restores your slot. Cannot clear plugin-only stuns or custom damage marks.",Items.MILK_BUCKET);}
        public boolean harmful(LocalPlayer p){return p.hasEffect(MobEffects.POISON)||p.hasEffect(MobEffects.WITHER)||p.hasEffect(MobEffects.BLINDNESS)||p.hasEffect(MobEffects.DARKNESS)
            ||(p.hasEffect(MobEffects.SLOWNESS)&&p.getEffect(MobEffects.SLOWNESS).getAmplifier()>=2)||levitation.v&&p.hasEffect(MobEffects.LEVITATION);}
        public boolean beneficial(LocalPlayer p){return p.hasEffect(MobEffects.RESISTANCE)||p.hasEffect(MobEffects.FIRE_RESISTANCE)||p.hasEffect(MobEffects.STRENGTH)||p.hasEffect(MobEffects.ABSORPTION)||p.hasEffect(MobEffects.REGENERATION);}
        @Override protected void run(Minecraft mc){
            var p=mc.player;int now=p.tickCount;
            if(slot>=0){
                if(UtilityModules.fallDefense.active()&&UtilityModules.fallDefense.threat()!=null){release(mc);status="Cancelled: Anti Mace needs items";return;}
                if(p.getInventory().getSelectedSlot()!=slot){release(mc);status="Cancelled: manual slot change";return;}
                if(!p.getMainHandItem().is(Items.MILK_BUCKET)||now>deadline||!p.isUsingItem()){release(mc);status="Drink finished / interrupted";return;}
                heartbeat=now;status="Drinking milk";return;
            }
            if(!harmful(p)){status="No selected debuffs";return;}
            if(preserve.v&&beneficial(p)){status="Keeping useful effects";return;}
            if(now<nextUse||!BlockActions.ready(mc)){status="Waiting for item-use window";return;}
            if(UtilityModules.fallDefense.active()&&UtilityModules.fallDefense.threat()!=null){status="Waiting: Anti Mace is reacting";return;}
            int milk=BlockActions.slot(mc,Items.MILK_BUCKET);if(milk<0){status="Need milk in hotbar";return;}
            original=p.getInventory().getSelectedSlot();slot=milk;heartbeat=now;deadline=now+50;
            p.getInventory().setSelectedSlot(slot);((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();
            if(!mc.gameMode.useItem(p,InteractionHand.MAIN_HAND).consumesAction()){release(mc);return;}
            nextUse=now+(int)(cooldown.v*20);status="Drinking milk";
        }
        public boolean holding(LocalPlayer p){return active()&&p==self&&slot>=0&&p.getInventory().getSelectedSlot()==slot&&p.getMainHandItem().is(Items.MILK_BUCKET)&&p.tickCount-heartbeat<=2&&CombatActions.playing(Minecraft.getInstance());}
        private void release(Minecraft mc){int old=original,selected=slot;slot=original=-1;if(mc.player==null||mc.player!=self||mc.gameMode==null||mc.player.getInventory().getSelectedSlot()!=selected)return;
            if(mc.player.isUsingItem()&&mc.player.getUseItem().is(Items.MILK_BUCKET))mc.gameMode.releaseUsingItem(mc.player);
            if(old>=0){mc.player.getInventory().setSelectedSlot(old);((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();}}
        @Override protected void reset(Minecraft mc){release(mc);super.reset(mc);nextUse=0;}
    }
    public static boolean melee(ItemStack stack){return stack.is(ItemTags.SWORDS)||stack.is(ItemTags.AXES)||stack.is(Items.MACE)||stack.is(Items.TRIDENT);}
    public static final class DisarmRecover extends Defense {
        public final Setting.Bool same=bool("same","Same item only","Only switch to an identical backup item type. Off allows any sword, axe, mace or trident.",true);
        private int selected=-1;private Item last;
        DisarmRecover(){super("disarmrecover","Disarm Recover","If your held melee weapon disappears, selects a backup from the hotbar. Useful after a disarm or break. Does not recover dropped items; intentional weapon dropping also triggers it. Manual slot changes always win.",Items.NETHERITE_SWORD);}
        @Override protected void run(Minecraft mc){
            int current=mc.player.getInventory().getSelectedSlot();ItemStack held=mc.player.getMainHandItem();
            if(current==selected&&last!=null&&held.isEmpty()&&!mc.player.isUsingItem()){
                for(int i=0;i<9;i++){ItemStack backup=mc.player.getInventory().getItem(i);if(i!=current&&melee(backup)&&(!same.v||backup.is(last))){
                    mc.player.getInventory().setSelectedSlot(i);((MiningSelectionAccess)mc.gameMode).pulse$syncSelected();status="Backup weapon selected";current=i;held=backup;break;}}
                if(held.isEmpty())status="No matching backup in hotbar";
            }
            selected=current;last=melee(held)?held.getItem():null;
            if(status.isEmpty())status="Watching held weapon";
        }
        @Override protected void reset(Minecraft mc){super.reset(mc);selected=-1;last=null;}
    }
    public static String gemRisk(String name){
        String n=name.toLowerCase(Locale.ROOT);if(!n.contains("gem"))return null;
        if(n.contains("gravity")||n.contains("windy")||n.contains("puff")||n.contains("aqua"))return "Launch / pull: keep island cover";
        if(n.contains("sonic"))return "Piercing: shield may not help";
        if(n.contains("metal"))return "Disarm: keep a backup weapon";
        if(n.contains("techno"))return "Can jam pearls / shields";
        if(n.contains("shadow"))return "Buff theft / darkness: keep range";
        if(n.contains("chrono"))return "Stasis / rewind: keep distance";
        if(n.contains("sun"))return "Beam / blast: spread out";
        if(n.contains("toxic")||n.contains("frost")||n.contains("illusion"))return "Control / debuffs: keep distance";
        if(n.contains("terra")||n.contains("fire")||n.contains("storm"))return "Area damage: avoid grouping";
        if(n.contains("mecha"))return "Turret / fangs: watch projectiles";
        if(n.contains("flux"))return "Stun / armor damage: watch gear";
        if(n.contains("death"))return "Mark / low-health burst: heal";
        if(n.contains("diamond")||n.contains("wood"))return "Cage / roots: keep an escape";
        return "Visible gem; abilities unconfirmed";
    }
    public static final class GemIntel extends Defense {
        public final Setting.Num range=num("range","Watch range","Show the nearest non-friend holding an identifiable gem. Names are observations, not proof of active powers or cooldowns.",24,4,64,1," blocks");
        GemIntel(){super("gemintel","Gem Intel","Reads visible main/offhand gem names and shows a practical threat hint. Works only when the server sends identifiable item names. No hidden inventory, active-ability or cooldown claims.",Items.AMETHYST_SHARD);}
        @Override protected void run(Minecraft mc){
            Player nearest=null;String risk=null,gem=null;double distance=range.v*range.v;
            for(Player p:mc.level.players()){
                if(p==mc.player||!p.isAlive()||p.isSpectator()||Friends.isFriend(p)||mc.player.isAlliedTo(p))continue;
                double d=p.distanceToSqr(mc.player);if(d>distance)continue;
                String observed=p.getOffhandItem().getHoverName().getString(),hint=gemRisk(observed);if(hint==null){observed=p.getMainHandItem().getHoverName().getString();hint=gemRisk(observed);}
                if(hint!=null){nearest=p;risk=hint;gem=observed;distance=d;}
            }
            status=nearest==null?"No identifiable nearby gem":nearest.getGameProfile().name()+": "+gem+"\n"+risk;
        }
    }
}
