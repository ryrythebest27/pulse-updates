package ultrafps.pulse.phone.spotify;

import java.util.*;

/** Account-scoped local invitation receipts, not Spotify account/session membership. */
public final class SpotifyState {
    public static final long TTL=30*60_000L, MAX_TIME=253_402_300_799_000L;
    public static final int CAP=16, RECEIPTS=128;
    public String self="",jamLink="";
    public long linkSetAt;
    public ArrayList<Invite> incoming=new ArrayList<>(),outgoing=new ArrayList<>();
    public ArrayList<String> seen=new ArrayList<>();
    public static final class Invite {
        public String id="",from="",to="",url="",status="pending";
        public long created,expires,lastAttempt;public int attempts;
        public Invite(){}
        public Invite(String id,String from,String to,String url,long now){this.id=id;this.from=from;this.to=to;this.url=SpotifyLinks.invite(url);created=now;expires=Math.addExact(now,TTL);validate();}
        public void validate(){
            if(!uuid(id)||!number(from)||!number(to)||from.equals(to)||!SpotifyLinks.valid(url)||!Set.of("pending","received","opened","dismissed").contains(status)||created<0||created>MAX_TIME-TTL||expires!=created+TTL||lastAttempt<0||lastAttempt>MAX_TIME||attempts<0||attempts>6)throw new IllegalArgumentException("Invalid Spotify invitation");
        }
        public boolean active(long now){return now>=created-300_000L&&now<expires;}
    }
    public static boolean number(String value){return value!=null&&value.matches("[0-9]{10}");}
    public static boolean uuid(String value){try{return value!=null&&UUID.fromString(value).toString().equals(value);}catch(RuntimeException invalid){return false;}}
    public void validate(){
        if(self==null||!self.isEmpty()&&!number(self)||jamLink==null||!jamLink.isEmpty()&&!SpotifyLinks.valid(jamLink)||linkSetAt<0||linkSetAt>MAX_TIME||incoming==null||outgoing==null||seen==null||incoming.size()>CAP||outgoing.size()>CAP||seen.size()>RECEIPTS)throw new IllegalArgumentException("Invalid Spotify save");
        Set<String> all=new HashSet<>();
        for(var i:incoming){if(i==null)throw new IllegalArgumentException("Missing Spotify invite");i.validate();if(!i.to.equals(self)||!all.add(i.id))throw new IllegalArgumentException("Wrong Spotify recipient");}
        for(var i:outgoing){if(i==null)throw new IllegalArgumentException("Missing Spotify invite");i.validate();if(!i.from.equals(self)||!all.add(i.id))throw new IllegalArgumentException("Wrong Spotify sender");}
        Set<String> receipts=new HashSet<>();for(String key:seen)if(key==null||key.length()!=47||!number(key.substring(0,10))||key.charAt(10)!=':'||!uuid(key.substring(11))||!receipts.add(key))throw new IllegalArgumentException("Invalid Spotify receipt");
    }
    public void bind(String who){if(!number(who))throw new IllegalArgumentException("Phone identity unavailable");if(self.isEmpty()){self=who;return;}if(!self.equals(who)){self=who;jamLink="";linkSetAt=0;incoming.clear();outgoing.clear();seen.clear();}}
    public void prune(long now){incoming.removeIf(i->!i.active(now));outgoing.removeIf(i->!i.active(now));if(linkSetAt>0&&(now<linkSetAt-300_000L||now-linkSetAt>=24*60*60_000L)){jamLink="";linkSetAt=0;}}
    public Invite findIncoming(String id){for(var i:incoming)if(i.id.equals(id))return i;return null;}
    public Invite findOutgoing(String id){for(var i:outgoing)if(i.id.equals(id))return i;return null;}
    /** false means duplicate. A duplicate never resurrects a dismissed invitation. */
    public boolean accept(Invite invite,String actualSender,String who,long now){
        invite.validate();if(!number(who)||!invite.from.equals(actualSender)||!invite.to.equals(who)||!self.equals(who)||!invite.status.equals("pending")||invite.attempts!=0||invite.lastAttempt!=0||!invite.active(now)||invite.created>now+300_000L)throw new IllegalArgumentException("Untrusted Spotify invitation");
        String key=actualSender+":"+invite.id;if(seen.contains(key))return false;
        prune(now);if(incoming.size()>=CAP)throw new IllegalStateException("Spotify invitation inbox full");
        incoming.add(invite);seen.add(key);while(seen.size()>RECEIPTS)seen.removeFirst();return true;
    }
    public boolean acknowledge(String id,String sender,String next,long now){var i=findOutgoing(id);if(i==null||!i.to.equals(sender)||!i.active(now)||!Set.of("received","opened","dismissed").contains(next))return false;if(!i.status.equals("pending")&&next.equals("received"))return true;i.status=next;return true;}
}
