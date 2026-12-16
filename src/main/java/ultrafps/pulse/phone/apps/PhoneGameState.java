package ultrafps.pulse.phone.apps;
public final class PhoneGameState {
    public static final int SCHEMA=3;
    public int schema=SCHEMA;
    public StopwatchState stopwatch=new StopwatchState();
    public FitnessState fitness=new FitnessState();
    public BlockPuzzle blocks=new BlockPuzzle();
    public WalletState wallet=new WalletState();
    public ultrafps.pulse.phone.bank.BankState bank=new ultrafps.pulse.phone.bank.BankState();
    public Tile2048State tiles=new Tile2048State();
    public WordPuzzleState words=new WordPuzzleState();
    public MinesweeperState mines=new MinesweeperState();
    public EmeraldGrowerState grower=new EmeraldGrowerState();
    // Preserve earlier development data without loading an executable game from it.
    public com.google.gson.JsonObject hilo,cases;
    public ConnectFourState connectFour=new ConnectFourState();
    public int connectBot=1,minesWins;
    public long minesBestMillis;
    public FriendBoardState friendBoards=new FriendBoardState();
    public UnoGame uno;
    public ultrafps.pulse.phone.apps.doom.DungeonState dungeon=new ultrafps.pulse.phone.apps.doom.DungeonState();
    public ultrafps.pulse.phone.apps.blockymon.BlockymonState blockymon=new ultrafps.pulse.phone.apps.blockymon.BlockymonState();
    public ultrafps.pulse.phone.apps.beddefense.BedDefenseState bedDefense=new ultrafps.pulse.phone.apps.beddefense.BedDefenseState();
    public ultrafps.pulse.phone.apps.autopets.AutoPetsState autoPets=new ultrafps.pulse.phone.apps.autopets.AutoPetsState();
    public ultrafps.pulse.phone.apps.rhythm.RhythmState rhythm=new ultrafps.pulse.phone.apps.rhythm.RhythmState();
    public ultrafps.pulse.cosmetics.CosmeticsState cosmetics=new ultrafps.pulse.cosmetics.CosmeticsState();
    public ultrafps.pulse.phone.apps.geo.GeoState geo=new ultrafps.pulse.phone.apps.geo.GeoState();
    public ultrafps.pulse.phone.apps.party.PartyState party=new ultrafps.pulse.phone.apps.party.PartyState();
    public ultrafps.pulse.phone.spotify.SpotifyState spotify=new ultrafps.pulse.phone.spotify.SpotifyState();
    public boolean networkEnabled=true;
    public java.util.TreeSet<String> socialBlocked=new java.util.TreeSet<>();
    public com.google.gson.JsonObject poker,pokerInvite;
    public void validate(){
        if((schema<1||schema>SCHEMA)||stopwatch==null||fitness==null||blocks==null||wallet==null||tiles==null||words==null||mines==null||grower==null||connectFour==null)throw new IllegalArgumentException("Unsupported phone game save");
        schema=SCHEMA;
        stopwatch.validate();fitness.validate();blocks.validate();wallet.validate();tiles.validate();words.validate();mines.validate();grower.validate();connectFour.validate();
        if(bank==null)throw new IllegalArgumentException("Missing Pulse bank save");bank.validate(wallet);
        if(uno!=null)uno.validate();
        if(dungeon==null)throw new IllegalArgumentException("Missing dungeon save");dungeon.validate();
        if(blockymon==null||bedDefense==null||autoPets==null)throw new IllegalArgumentException("Missing adventure save");
        blockymon.validate();bedDefense.validate();autoPets.validate();
        if(rhythm==null||cosmetics==null)throw new IllegalArgumentException("Missing rhythm or cosmetic save");rhythm.validate();cosmetics.validate();
        if(geo==null||party==null)throw new IllegalArgumentException("Missing expedition or party save");geo.validate();party.validate();
        if(spotify==null)throw new IllegalArgumentException("Missing Spotify invitation save");spotify.validate();
        if(socialBlocked==null||socialBlocked.size()>128)throw new IllegalArgumentException("Invalid blocked-player list");
        for(String id:socialBlocked)if(id==null||!java.util.UUID.fromString(id).toString().equals(id))throw new IllegalArgumentException("Invalid blocked player");
        if(friendBoards==null)throw new IllegalArgumentException("Missing contact game save");friendBoards.validate();
        if(connectBot<0||connectBot>3||minesWins<0||minesBestMillis<0)throw new IllegalArgumentException("Invalid game statistics");
    }
}
