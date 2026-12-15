package ultrafps.pulse.ascension;
import ultrafps.pulse.Module;import ultrafps.pulse.Pulse;import ultrafps.pulse.Setting;
import net.minecraft.client.Minecraft;import net.minecraft.world.item.Items;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Path;import java.util.UUID;
public final class EmeraldAscension extends Module {
 public static EmeraldAscension instance;public static AscensionState state;public static AscensionEngine game;public static GroveEngine grove;private static Path file;private static UUID account;private static long last,lastSave;public static boolean freshAccount,persistenceBlocked;public static String status="";
 public final Setting.Num size=num("size","Window size","Scale of the Emerald Ascension window.",1,.6,1.5,.05,"");
 public final Setting.Num opacity=num("opacity","Window opacity","Background opacity; 100% is solid.",94,35,100,1,"%");
 public final Setting.Choice theme=choice("theme","Color theme","Meadow uses a bright palette; other themes use dark backgrounds.",0,"Meadow","Emerald","Redstone","Diamond","Amethyst");
 public final Setting.Bool badges=bool("badges","Pulse badges and server sync","Show Pulse heart logos. Automatic discovery also identifies your Pulse client through the phone relay. Allows Companion save/leaderboard sync when installed. Off disables both.",true);
 public EmeraldAscension(){super("emeraldascension","Emerald Ascension","An expanding Emerald Grove, villager rebirths, unique research and prestige projects, and Elytra Flight. Bind a key to open the game. Progress saves per Minecraft account and continues while away.",Items.EMERALD,true,-1,Cat.HUD,Cat.SURVIVAL);action("open","Open Emerald Ascension","Resource trees, reset layers and flight minigame.",()->"Open",()->openGame(Minecraft.getInstance()));}
 @Override public void onKey(Minecraft mc){openGame(mc);}
 public static void register(){instance=Pulse.add(new EmeraldAscension());ClientTickEvents.END_CLIENT_TICK.register(EmeraldAscension::update);ClientLifecycleEvents.CLIENT_STOPPING.register(mc->save());ClientPlayConnectionEvents.DISCONNECT.register((handler,mc)->save());PulsePresence.register();PersistentChat.register();}
 public static void ensure(Minecraft mc){
  UUID id=mc.getUser().getProfileId();if(state!=null&&id.equals(account))return;if(state!=null)save();account=id;
  file=FabricLoader.getInstance().getConfigDir().resolve("emerald-ascension").resolve(id+".json");freshAccount=!java.nio.file.Files.exists(file);
  try{AscensionState loaded=AscensionStore.load(file);if(loaded.grove==null)GroveMigration.prepareBackup(file);bind(loaded,true);}
  catch(Exception error){persistenceBlocked=true;state=new AscensionState();GroveMigration.initialize(state);game=new AscensionEngine(state);grove=new GroveEngine(state);status=error.getMessage()+". Use a valid Load Code or the matching client version.";Pulse.LOG.warn("Grove load",error);}
  last=System.nanoTime();
 }
 public static void bind(AscensionState loaded,boolean offline){
  state=loaded;boolean migrated=GroveMigration.initialize(state);game=new AscensionEngine(state);grove=new GroveEngine(state);
  double earned=offline?grove.offline((System.currentTimeMillis()-state.savedAt)/1000.0):0;
  status=migrated?state.grove.notice:earned>60?String.format(java.util.Locale.ROOT,"Offline progress: %.1f effective hours",earned/3600):"Progress loaded";
  last=System.nanoTime();
 }
 private static void update(Minecraft mc){
  ensure(mc);state.theme=instance.theme.v;state.opacity=instance.opacity.v/100;state.scale=instance.size.v;
  long now=System.nanoTime();double dt=Math.min(5,(now-last)/1e9);last=now;grove.advance(dt,mc.gui.screen() instanceof AscensionScreen);
  if(System.currentTimeMillis()-lastSave>15000)save();PulsePresence.tick(mc);
 }
 public static void openGame(Minecraft mc){ensure(mc);mc.gui.setScreen(new AscensionScreen(mc.gui.screen()));}
 public static void save(){if(state==null||file==null||persistenceBlocked)return;try{AscensionStore.save(file,state);lastSave=System.currentTimeMillis();}catch(Exception e){status="Save failed: "+e.getMessage();Pulse.LOG.warn("Ascension save",e);}}
 public static String forceSave()throws java.io.IOException {
  if(persistenceBlocked)throw new java.io.IOException("The existing profile is protected. Load a valid code or update the client first.");
  save();String localStatus=status;String code=GroveSaveCode.encode(state);Minecraft.getInstance().keyboardHandler.setClipboard(code);
  status=localStatus.startsWith("Save failed")?"Code copied; "+localStatus:"Force saved. Your portable save code is copied.";return code;
 }
 public static void importSave(String code){try{
  AscensionState loaded=GroveSaveCode.decode(code);
  if(file!=null&&java.nio.file.Files.isRegularFile(file)){Path archive=file.resolveSibling(file.getFileName()+".before-import-"+System.currentTimeMillis());java.nio.file.Files.copy(file,archive);}
  save();bind(loaded,false);persistenceBlocked=false;save();status="Save code loaded";
 }catch(java.io.IOException error){throw new IllegalArgumentException(error.getMessage(),error);}}
}
