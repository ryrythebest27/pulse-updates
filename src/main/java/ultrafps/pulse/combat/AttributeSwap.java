package ultrafps.pulse.combat;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import ultrafps.pulse.Module;import ultrafps.pulse.Setting;

/** One slot cycle scoped to one real attack; it never schedules additional attacks. */
public final class AttributeSwap extends Module {
    public static AttributeSwap instance;
    private static Cycle running;private static long shownUntil;public static String status="Waiting for an attack";public static int[] lastRoute=new int[0];public static long cycles;
    public final Setting.Num first=num("first","First / return slot","Primary hotbar slot to return to after every cycle.",1,1,9,1,"");
    public final Setting.Num second=num("second","Second slot","Second hotbar slot in the same-tick cycle.",2,1,9,1,"");
    public final Setting.Bool useThird=bool("useThird","Use a third slot","Include a third hotbar slot before returning to the first.",false);
    public final Setting.Num third=num("third","Third slot","Optional third hotbar slot.",3,1,9,1,"");
    public final Setting.Bool primaryOnly=bool("primaryOnly","Only from first slot","Run only when an attack begins with the first slot selected.",true);
    public final Setting.Bool airSwings=bool("airSwings","Also on air swings","Cycle on a missed manual attack too. Turning this off limits it to entity attacks and spear thrusts.",true);
    public final Setting.Bool feedback=bool("feedback","Show cycle feedback","Show the selected slot route briefly after a cycle. The actual same-tick swap returns before the next frame.",true);
    // A new key replaces the old hit-first default without changing unrelated saved settings.
    public final Setting.Choice sequence=choice("attackOrder","Swap timing","Swap then hit sends the selected slot before the attack, then returns immediately. The packets flush together. Hit then swap keeps the older sequence. Paper can block the effect.",0,"Swap then hit","Hit then swap");
    public AttributeSwap(){super("attributeswap","Attribute Swap","Swaps before attacking and returns in the same tick. Sends the cycle together so the server can keep the first weapon's attributes with the final weapon's effects. Paper may block it.",Items.MACE,false,-1,Cat.PVP);third.when(()->useThird.v);action("status","Swap status","Shows sent cycles or why a click was skipped. A sent cycle does not prove the server allowed attribute transfer.",()->status,()->{});}
    public static int[] slots(int first,int second,boolean useThird,int third){
        if(first<1||first>9||second<1||second>9||first==second)return new int[0];
        if(useThird&&(third<1||third>9||third==first||third==second))return new int[0];
        return useThird?new int[]{first-1,second-1,third-1}:new int[]{first-1,second-1};
    }
    public static Cycle begin(Minecraft mc,Entity victim,boolean piercing){
        var m=instance;if(running!=null||m==null||!m.active()||!CombatActions.playing(mc)||!piercing&&!(victim instanceof LivingEntity))return null;
        int[] route=slots(m.first.i(),m.second.i(),m.useThird.v,m.third.i());if(route.length==0){notice("Choose different slots from 1 to 9");return null;}
        if(m.primaryOnly.v&&mc.player.getInventory().getSelectedSlot()!=route[0]){notice("Select first slot "+(route[0]+1)+" before attacking");return null;}
        for(int slot:route)if(mc.player.getInventory().getItem(slot).isEmpty()){notice("Slot "+(slot+1)+" is empty");return null;}
        Cycle cycle=new Cycle(mc,route,m.sequence.v==0);running=cycle;try{cycle.start();return cycle;}catch(Throwable error){cycle.close();throw error;}
    }
    /** Defer only this attack's writes on its own connection and calling thread. */
    public static boolean batching(Connection connection){return running!=null&&running.connection==connection&&running.owner==Thread.currentThread();}
    public static Cycle manualAir(Minecraft mc){return instance!=null&&instance.airSwings.v&&mc.hitResult!=null&&mc.hitResult.getType()==net.minecraft.world.phys.HitResult.Type.MISS?begin(mc,null,true):null;}
    private static void notice(String text){status=text;shownUntil=System.currentTimeMillis()+2000;}
    public static void overlay(net.minecraft.client.gui.GuiGraphicsExtractor graphics){
        if(instance==null||!instance.active()||!instance.feedback.v||System.currentTimeMillis()>shownUntil)return;
        var font=Minecraft.getInstance().font;String text="Attribute Swap: "+status;int w=font.width(text)+16,x=(graphics.guiWidth()-w)/2,y=graphics.guiHeight()-68;graphics.fill(x,y,x+w,y+19,0xe51b222c);graphics.text(font,text,x+8,y+6,0xffeec095,false);
    }
    public static final class Cycle implements AutoCloseable {
        private final Minecraft mc;private final int[] route;private final boolean before;private boolean closed;
        private final Connection connection;private final Thread owner=Thread.currentThread();
        private Cycle(Minecraft mc,int[] route,boolean before){this.mc=mc;this.route=route;this.before=before;this.connection=mc.player.connection.getConnection();}
        private void select(int slot){if(mc.player!=null)CombatActions.select(mc.player,slot);}
        private void start(){if(mc.player.getInventory().getSelectedSlot()!=route[0])select(route[0]);if(before)for(int i=1;i<route.length;i++)select(route[i]);}
        @Override public void close(){if(closed)return;closed=true;try{if(!before)for(int i=1;i<route.length;i++)select(route[i]);}finally{try{select(route[0]);lastRoute=route.clone();cycles++;StringJoiner text=new StringJoiner(" → ");for(int slot:route)text.add(""+(slot+1));text.add(""+(route[0]+1));notice(text+"  •  sent together");}finally{running=null;connection.flushChannel();}}}
    }
}
