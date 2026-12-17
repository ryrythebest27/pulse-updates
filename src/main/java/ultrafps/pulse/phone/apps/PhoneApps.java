package ultrafps.pulse.phone.apps;
import fr.zeffut.mcphone.client.ui.PhoneOS;
import java.util.List;
public final class PhoneApps {
    public static final List<String> HOME=ultrafps.pulse.social.RelayEndpoint.DEPLOYED
        ?List.of("pulse_games","pulse_clips","pulse_stopwatch","pulse_fitness","pulse_tiktok","pulse_spotify","pulse_krillion","pulse_cosmetics","pulse_chat")
        :List.of("pulse_games","pulse_clips","pulse_stopwatch","pulse_fitness","pulse_tiktok","pulse_spotify","pulse_krillion","pulse_cosmetics");
    private PhoneApps(){}
    public static void install(PhoneOS os){
        os.register(new GameCenterApp());os.register(new ClipsApp());os.register(new StopwatchApp());os.register(new FitnessApp());
        os.register(new TilesApp());os.register(new WordleApp());os.register(new BlocksApp());os.register(new EmeraldGrowerApp());
        os.register(new SaveToolsApp());
        os.register(new ConnectFourApp());os.register(new MinesApp());
        os.register(new UnoApp());
        os.register(new PulseWalletApp());
        os.register(new DungeonApp());
        os.register(new BlockymonApp());os.register(new BedDefenseApp());os.register(new AutoPetsApp());
        os.register(new RedstoneRushApp());os.register(new CosmeticsApp());
        os.register(new TikTokApp());os.register(new KrillionApp());os.register(new SpotifyApp());
        os.register(new WorldGuessrApp());os.register(new PartyApp());
        if(ultrafps.pulse.social.RelayEndpoint.DEPLOYED){os.register(new PulseChatApp());os.register(new PulseLeaderboardApp());}
        os.register(new LaunchGameApp("pulse_chess","Chess","Play a bot or a contact. Review finished games, explore positions, and choose your time control.",()->ultrafps.pulse.chess.ChessClient.instance.open(net.minecraft.client.Minecraft.getInstance())));
        os.register(new LaunchGameApp("pulse_ascension","Emerald Ascension","Explore your upgrade tree, build your industry, and return stronger after every reset.",()->ultrafps.pulse.ascension.EmeraldAscension.openGame(net.minecraft.client.Minecraft.getInstance())));
        os.register(new LaunchGameApp("pulse_flight","Elytra Flight","Glide between obstacles, fire a boost, and earn a lasting production bonus from your best score.",()->net.minecraft.client.Minecraft.getInstance().gui.setScreen(ultrafps.pulse.ascension.AscensionScreen.flight(null))));
    }
}
