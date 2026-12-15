package ultrafps.pulse.combat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;
import ultrafps.pulse.Pulse;
import ultrafps.pulse.Setting;

/** One confirmed manual hit starts a combo. Automatic actions never acquire a new opponent. */
public final class ComboAssist extends Module {
    public static ComboAssist instance;
    public final Setting.Bool aimPart=bool("aimPart","Aim tracking","Follow the opponent after your first successful manual hit.",true);
    public final Setting.Bool spinPart=bool("spinPart","360 Assist","Leave the beginning of your manual spin free, then catch your aim as you return to the opponent.",true);
    public final Setting.Bool hitPart=bool("hitPart","Auto Hit + movement","Fully charged attacks, critical options and predictive movement against your locked opponent.",true);
    public final Setting.Key release=keySetting("release","Release target key","Release the current opponent and wait for another manual hit.",-1);
    private static LivingEntity target,pending;
    private static Object owner,world;
    private static long pendingAt;
    private static boolean applying;
    private boolean lastAim,lastSpin,lastHit;
    private boolean partsInitialized;
    public ComboAssist(){
        super("comboassist","Combo Assist","Aim Assist, manual 360 catches, and Auto Hit with predictive spacing. Hit a player once to start. The three sections can be adjusted separately. Attribute Swap stays a separate module.",Items.IRON_SWORD,false,-1,Cat.PVP);
        action("controls","Three-part controls","Open the aim, 360 and automatic hit sections.",()->"OPEN",()->open(Minecraft.getInstance()));
        action("target","Combo target","Release this opponent before starting another combo.",()->target==null?"Hit a target first":"Release "+target.getName().getString(),ComboAssist::clear);
    }
    public static boolean enabled(){return instance!=null&&instance.active();}
    public static boolean aiming(){return enabled()&&(CombatModules.aim.active()||SpinAssist.enabled());}
    public static boolean hitting(){return enabled()&&CombatModules.autoHit.active();}
    public static void syncPart(int part,boolean value){
        if(instance==null||applying)return;
        if(part==0)instance.aimPart.v=value;else if(part==1)instance.spinPart.v=value;else instance.hitPart.v=value;
        instance.remember();Pulse.markDirty();
    }
    private void remember(){lastAim=aimPart.v;lastSpin=spinPart.v;lastHit=hitPart.v;partsInitialized=true;}
    public void applyParts(){
        applying=true;try{CombatModules.aim.setEnabled(aimPart.v);SpinAssistModule.instance.setEnabled(spinPart.v);CombatModules.autoHit.setEnabled(hitPart.v);}finally{applying=false;remember();}
    }
    public void setPart(int part,boolean value){if(part==0)aimPart.v=value;else if(part==1)spinPart.v=value;else hitPart.v=value;applyParts();Pulse.markDirty();}
    public static LivingEntity target(Minecraft mc){
        if(!enabled()||mc.player==null||mc.level==null||owner!=mc.player||world!=mc.level)return null;
        if(target==null)return null;
        double limit=Math.max(CombatModules.aim.lockRange.v,CombatModules.aim.customRange.v?CombatModules.aim.acquireRange.v:0);
        if(!CombatActions.targetAllowed(mc,target,CombatModules.aim.targets.v)||mc.player.distanceToSqr(target)>limit*limit){clear();return null;}
        return target;
    }
    public static void attempted(Minecraft mc,Entity entity){
        if(!enabled()||target(mc)!=null||!CombatActions.playing(mc)||!(entity instanceof LivingEntity living)
            ||!CombatActions.targetAllowed(mc,living,CombatModules.aim.targets.v))return;
        owner=mc.player;world=mc.level;pending=living;pendingAt=System.nanoTime();
    }
    public static void confirmed(Minecraft mc,Entity victim,Entity cause,Entity direct){
        if(!enabled()||target(mc)!=null||mc.player!=owner||mc.level!=world||cause!=mc.player||direct!=mc.player
            ||victim!=pending||System.nanoTime()-pendingAt>1_200_000_000L)return;
        target=pending;pending=null;CombatActions.followComboTarget(mc,target);
    }
    public static void clear(){target=pending=null;owner=world=null;pendingAt=0;CombatActions.clearAimLock();AutoHitActions.reset();CooldownSpacing.clear();}
    @Override public void tick(Minecraft mc){if(!partsInitialized||lastAim!=aimPart.v||lastSpin!=spinPart.v||lastHit!=hitPart.v)applyParts();LivingEntity focus=target(mc);if(focus!=null&&aiming())CombatActions.followComboTarget(mc,focus);}
    @Override public void onAnyKey(Minecraft mc,int key){if(active()&&release.v>=0&&release.v==key){clear();Pulse.toast("Combo target released",false);}}
    @Override protected void onEnable(){clear();applyParts();}
    @Override protected void onDisable(){applying=true;try{CombatModules.aim.setEnabled(false);SpinAssistModule.instance.setEnabled(false);CombatModules.autoHit.setEnabled(false);}finally{applying=false;}clear();}
    @Override public void open(Minecraft mc){mc.gui.setScreen(new ComboAssistScreen(mc.gui.screen()));}
}
