package ultrafps.pulse.phone.apps.blockymon;

import java.util.*;

/** Replay-verified friend-match surface. Transport and live ranking are owned by Pulse services. */
public final class BlockymonDuel {
    public static final class Round {public String request;public String firstKind,secondKind;public int firstSlot,secondSlot;public Round(){}Round(String id,BlockymonBattle.Action a,BlockymonBattle.Action b){request=id;firstKind=a.kind();firstSlot=a.slot();secondKind=b.kind();secondSlot=b.slot();}}
    public String id,host,guest;
    public String forfeitedBy="";
    public long seed;
    public boolean normalized;
    public ArrayList<BlockymonCreature> first=new ArrayList<>(),second=new ArrayList<>();
    public ArrayList<Round> rounds=new ArrayList<>();
    private transient BlockymonBattle cache;
    private transient int cached=-1;
    public BlockymonDuel(){}
    public static BlockymonDuel create(String host,String guest,List<BlockymonCreature> a,List<BlockymonCreature> b,long seed,boolean normalized){
        BlockymonDuel d=new BlockymonDuel();d.id=new BlockymonRandom(seed).id();d.host=host;d.guest=guest;d.seed=seed;d.normalized=normalized;
        for(var c:a)d.first.add(prepared(c,normalized));for(var c:b)d.second.add(prepared(c,normalized));d.validate();return d;
    }
    private static BlockymonCreature prepared(BlockymonCreature original,boolean normalized){var c=original.copy();if(normalized){c.level=50;c.xp=0;Arrays.fill(c.genes,7);}c.heal();return c;}
    public BlockymonBattle battle(){
        if(cache!=null&&cached==rounds.size())return cache;
        var b=BlockymonBattle.create(first,second,seed,"duel","Friend duel",0);b.ranked=normalized;HashSet<String> ids=new HashSet<>();
        for(Round r:rounds)if(r==null||r.request==null||!r.request.matches("[0-9a-f-]{36}")||!ids.add(r.request)||!b.resolve(new BlockymonBattle.Action(r.firstKind,r.firstSlot),new BlockymonBattle.Action(r.secondKind,r.secondSlot)))throw new IllegalArgumentException("Invalid duel history");
        if(!forfeitedBy.isEmpty()){b.result=forfeitedBy.equals(host)?"loss":"win";b.note("A player ended this casual duel.");}cache=b;cached=rounds.size();return cache;
    }
    public boolean apply(String request,BlockymonBattle.Action a,BlockymonBattle.Action b){
        if(request==null||!request.matches("[0-9a-f-]{36}")||a==null||b==null||rounds.size()>=160)return false;
        for(Round prior:rounds)if(prior.request.equals(request))return prior.firstKind.equals(a.kind())&&prior.firstSlot==a.slot()&&prior.secondKind.equals(b.kind())&&prior.secondSlot==b.slot();
        if(!battle().resolve(a,b))return false;rounds.add(new Round(request,a,b));cached=rounds.size();return true;
    }
    public boolean forfeit(String player){if(!Objects.equals(player,host)&&!Objects.equals(player,guest)||battle().finished())return false;forfeitedBy=player;cache=null;cached=-1;return true;}
    public void validate(){
        if(id==null||!id.matches("[0-9a-f-]{36}")||host==null||guest==null||!host.matches("[0-9]{10}")||!guest.matches("[0-9]{10}")||host.equals(guest)||forfeitedBy==null||!forfeitedBy.isEmpty()&&!forfeitedBy.equals(host)&&!forfeitedBy.equals(guest)||first==null||second==null||first.isEmpty()||second.isEmpty()||first.size()>6||second.size()>6||rounds==null||rounds.size()>160)throw new IllegalArgumentException("Invalid Blockymon duel");
        for(var team:List.of(first,second)){HashSet<String> ids=new HashSet<>();for(var c:team){c.validate();if(!ids.add(c.id))throw new IllegalArgumentException("Duplicate team member");if(normalized&&(c.level!=50||Arrays.stream(c.genes).anyMatch(g->g!=7)))throw new IllegalArgumentException("Unnormalized ranked team");}}
        cache=null;cached=-1;battle();
    }
}
