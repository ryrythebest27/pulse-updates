package ultrafps.pulse.update;

import ultrafps.pulse.*;
import ultrafps.pulse.Module;
import net.minecraft.world.item.Items;

public final class UpdatesModule extends Module {
    public static UpdatesModule instance;
    public final Setting.Bool automatic=bool("automatic","Automatic updates","Download signed Pulse updates from Ryan's GitHub. Install after Minecraft closes, keep the previous JAR as a backup. Turning this off cancels a staged update.",true);
    public UpdatesModule(){
        super("pulseupdates","Updates","Signed Pulse releases. The updater replaces only Pulse, after Minecraft closes. Worlds, game saves, settings and other mods are preserved.",Items.COMPASS,true,-1,Cat.HUD);
        action("status","Update status","Current version and update state. Internet failures leave your current installation usable.",()->PulseUpdater.status(),()->{});
        action("check","Check for updates","Check the public signed manifest. With automatic updates off, checking does not download or install anything.",()->"CHECK NOW",()->PulseUpdater.check(false));
        action("download","Download available update","Download the verified release and queue it for the next clean Minecraft exit. No installer script or relaunch is used.",()->"DOWNLOAD",()->PulseUpdater.download());
        action("cancel","Cancel queued update","Keep using the installed version and discard its queued replacement.",()->"CANCEL UPDATE",()->PulseUpdater.cancel());
    }
    @Override public void open(net.minecraft.client.Minecraft mc){mc.gui.setScreen(new ultrafps.pulse.screen.PulseMenuScreen(mc.gui.screen(),this));}
    @Override public boolean toggleable(){return false;}
    @Override public boolean usesKey(){return false;}
    public static void register(){instance=Pulse.add(new UpdatesModule());PulseUpdater.register();}
}
