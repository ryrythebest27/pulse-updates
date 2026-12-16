package ultrafps.pulse.phone.apps.rhythm;
import java.util.*;
/** Casual, asynchronously completed original-song duels. Imported music never leaves this computer. */
public final class RushDuelState {
 public static final class Invite {public String id,host,guest,song;public int difficulty;public long seed,expires;public void validate(){if(!RushSession.uuid(id)||!number(host)||!number(guest)||host.equals(guest)||!RushSongs.ALL.containsKey(song)||difficulty<0||difficulty>2||expires<0)throw new IllegalArgumentException("Invalid rhythm invitation");}}
 public static final class Performance {public int offset,score,maxCombo,perfect,great,good,miss,ghosts;public ArrayList<RushSession.Tap> taps=new ArrayList<>();
  public RushSession verify(Invite i){if(offset< -250||offset>250||taps==null||taps.size()>4000)throw new IllegalArgumentException("Invalid rhythm performance");RushSession s=RushSession.replay(i.song,i.difficulty,i.seed,offset,taps);if(s.score!=score||s.maxCombo!=maxCombo||s.perfect!=perfect||s.great!=great||s.good!=good||s.miss!=miss||s.ghosts!=ghosts)throw new IllegalArgumentException("Rhythm replay does not match claimed score");return s;}
  public static Performance from(RushSession s){Performance p=new Performance();p.offset=s.offset;p.score=s.score;p.maxCombo=s.maxCombo;p.perfect=s.perfect;p.great=s.great;p.good=s.good;p.miss=s.miss;p.ghosts=s.ghosts;for(var t:s.taps){RushSession.Tap n=new RushSession.Tap();n.lane=t.lane;n.ms=t.ms;p.taps.add(n);}return p;}
 }
 public static final class Match {public Invite invitation;public long accepted;public boolean awaiting,failed,localAck;public Performance local,remote;public void validate(){if(invitation==null||accepted<0)throw new IllegalArgumentException("Invalid rhythm match");invitation.validate();if(local!=null)local.verify(invitation);if(remote!=null)remote.verify(invitation);}public boolean finished(){return local!=null&&remote!=null;}}
 public String self="";public Invite incoming,outgoing;public Match match;
 public static boolean number(String n){return n!=null&&n.matches("[0-9]{10}");}
 public void validate(){if(self==null||!self.isEmpty()&&!number(self))throw new IllegalArgumentException("Invalid rhythm phone identity");if(incoming!=null){incoming.validate();if(!incoming.guest.equals(self))throw new IllegalArgumentException("Wrong rhythm guest");}if(outgoing!=null){outgoing.validate();if(!outgoing.host.equals(self))throw new IllegalArgumentException("Wrong rhythm host");}if(match!=null){match.validate();if(!match.invitation.host.equals(self)&&!match.invitation.guest.equals(self))throw new IllegalArgumentException("Wrong rhythm match account");}}
}

