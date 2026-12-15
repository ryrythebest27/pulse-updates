package ultrafps.pulse.phone.apps;
public final class PhoneGameState {
    public int schema=1;
    public StopwatchState stopwatch=new StopwatchState();
    public FitnessState fitness=new FitnessState();
    public BlockPuzzle blocks=new BlockPuzzle();
    public WalletState wallet=new WalletState();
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
    public com.google.gson.JsonObject poker,pokerInvite;
    public void validate(){
        if(schema!=1||stopwatch==null||fitness==null||blocks==null||wallet==null||tiles==null||words==null||mines==null||grower==null||connectFour==null)throw new IllegalArgumentException("Unsupported phone game save");
        stopwatch.validate();fitness.validate();blocks.validate();wallet.validate();tiles.validate();words.validate();mines.validate();grower.validate();connectFour.validate();
        if(uno!=null)uno.validate();
        if(dungeon==null)throw new IllegalArgumentException("Missing dungeon save");dungeon.validate();
        if(friendBoards==null)throw new IllegalArgumentException("Missing contact game save");friendBoards.validate();
        if(connectBot<0||connectBot>3||minesWins<0||minesBestMillis<0)throw new IllegalArgumentException("Invalid game statistics");
    }
}
