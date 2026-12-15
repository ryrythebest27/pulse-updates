package ultrafps.pulse.phone.apps;
import java.util.Set;
public final class FriendBoardState {
    public static final class Invite {
        public String id,game,host,guest;public long seed,expires;
        public void validate(){if(!FriendBoardSession.uuid(id)||!Set.of("connect4","mines").contains(game)||!FriendBoardSession.number(host)||!FriendBoardSession.number(guest)||host.equals(guest)||expires<0)throw new IllegalArgumentException("Invalid game invitation");}
        public FriendBoardSession session(){return new FriendBoardSession(id,game,host,guest,seed);}
    }
    public static final class Pending {public String id,kind;public int cell;public void validate(){if(!FriendBoardSession.uuid(id)||kind==null||kind.length()>12||cell<0||cell>900)throw new IllegalArgumentException("Invalid pending move");}}
    public String self="",ack="";
    public Invite incoming,outgoing;
    public FriendBoardSession session;
    public Pending pending;
    public boolean awaiting;
    public void validate(){
        if(self==null||!self.isEmpty()&&!FriendBoardSession.number(self)||ack==null||!ack.isEmpty()&&!FriendBoardSession.uuid(ack))throw new IllegalArgumentException("Invalid friend game identity");
        if(incoming!=null)incoming.validate();if(outgoing!=null)outgoing.validate();
        if(session!=null){session.validate();if(!session.contains(self))throw new IllegalArgumentException("Wrong friend game account");}
        if(pending!=null){pending.validate();if(session==null)throw new IllegalArgumentException("Pending move without game");}
    }
}
