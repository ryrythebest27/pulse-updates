package ultrafps.pulse.phone.apps.party;

import java.util.*;
import ultrafps.pulse.phone.apps.UnoGame;

/** Host-authoritative, saved UNO table. Never serialize this object into a network packet. */
public final class PartyHost {
    public static final class Seat {public String key,number,name;public boolean bot,ready;public long heard;}
    public static final class Ack {public String id="",digest="",result="";public long sequence;}
    public String id=UUID.randomUUID().toString(),owner,phase="lobby",event="Welcome to the table.";
    public long revision,created,lastActive;
    public int round;
    public ArrayList<Seat> seats=new ArrayList<>();
    public LinkedHashMap<String,PartyInvite> invitations=new LinkedHashMap<>();
    public HashMap<String,String> acceptedTokens=new HashMap<>();
    public HashMap<String,Ack> acknowledgments=new HashMap<>();
    public HashSet<String> retired=new HashSet<>();
    public HashSet<String> requests=new HashSet<>();
    public UnoGame game;
    public PartyHost(){}
    public PartyHost(String owner,String name,long now){if(!identity(owner)||!name(name)||now<0)throw new IllegalArgumentException("Invalid party owner");this.owner=owner;created=lastActive=now;Seat seat=new Seat();seat.key=key();seat.number=owner;seat.name=name;seat.ready=true;seat.heard=now;seats.add(seat);}
    public static boolean number(String n){return n!=null&&n.matches("[0-9]{10}");}
    public static boolean identity(String n){return number(n)||n!=null&&n.matches("local:[0-9a-f]{16}");}
    public static boolean uuid(String id){return id!=null&&id.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    public static boolean name(String name){return name!=null&&!name.isBlank()&&name.length()<=24&&name.chars().noneMatch(c->Character.isISOControl(c)||c=='§');}
    private static String key(){return "seat:"+UUID.randomUUID().toString().replace("-","").substring(0,16);}
    public int seat(String number){for(int i=0;i<seats.size();i++)if(!seats.get(i).bot&&seats.get(i).number.equals(number))return i;return -1;}
    public boolean hasHumans(){return seats.stream().anyMatch(s->!s.bot&&!s.number.equals(owner));}
    public boolean bind(String actualNumber){if(!number(actualNumber)||!owner.startsWith("local:")||!phase.equals("lobby")||hasHumans()||!invitations.isEmpty())return false;acknowledgments.remove(owner);owner=actualNumber;seats.getFirst().number=actualNumber;revision++;return true;}
    public boolean addBot(long now){
        if(!phase.equals("lobby")||seats.size()+invitations.size()>=8)return false;Seat seat=new Seat();seat.key=key();seat.number="";String[] names={"Birch","Copper","Moss","Quartz","Cinder","Iris","Slate"};Set<String> used=new HashSet<>();for(Seat s:seats)used.add(s.name);seat.name="Birch bot";for(String name:names)if(!used.contains(name+" bot")){seat.name=name+" bot";break;}seat.bot=true;seat.ready=true;seat.heard=now;seats.add(seat);revision++;event=seat.name+" joined.";return true;
    }
    public boolean removeBot(int index){if(!phase.equals("lobby")||index<1||index>=seats.size()||!seats.get(index).bot)return false;event=seats.remove(index).name+" removed.";revision++;return true;}
    public PartyInvite invite(String number,String displayName,long now){
        if(!phase.equals("lobby")||!number(owner)||!number(number)||owner.equals(number)||seat(number)>=0||invitations.containsKey(number)||seats.size()+invitations.size()>=8)return null;
        PartyInvite invite=new PartyInvite();invite.party=id;invite.host=owner;invite.to=number;invite.hostName=seats.getFirst().name;invite.expires=now+60000;invite.validate();invitations.put(number,invite);revision++;event="Invitation sent.";return invite;
    }
    public boolean answer(String from,String token,boolean accepted,String displayName,long now){
        if(seat(from)>=0)return accepted&&Objects.equals(acceptedTokens.get(from),token);
        PartyInvite invitation=invitations.get(from);if(invitation==null||!invitation.token.equals(token)||invitation.expires<now||!phase.equals("lobby"))return false;
        invitations.remove(from);revision++;
        if(!accepted){event=displayName+" declined.";return true;}
        if(seats.size()>=8||!name(displayName))return false;
        Seat seat=new Seat();seat.key=key();seat.number=from;seat.name=displayName;seat.heard=now;seats.add(seat);acceptedTokens.put(from,token);retired.remove(from);event=displayName+" joined. Mark ready to begin.";return true;
    }
    public boolean cancelInvite(String number){if(invitations.remove(number)==null)return false;revision++;return true;}
    private void retire(String number){if(retired.size()>=64&&!retired.contains(number))retired.remove(retired.iterator().next());retired.add(number);}
    public boolean kick(String number){int at=seat(number);if(!phase.equals("lobby")||at<=0)return false;retire(number);acknowledgments.remove(number);acceptedTokens.remove(number);event=seats.remove(at).name+" left the lobby.";revision++;return true;}
    public boolean start(long seed,long now){if(!phase.equals("lobby")||seats.size()<2||!invitations.isEmpty()||seats.stream().anyMatch(s->!s.ready||!s.bot&&!s.number.equals(owner)&&now-s.heard>20000))return false;game=new UnoGame(seats.stream().map(s->s.key).toArray(String[]::new),seed);phase="playing";if(round<Integer.MAX_VALUE)round++;lastActive=now;revision++;event="Cards dealt. Match the color or symbol.";for(Seat seat:seats)seat.heard=now;return true;}
    public int waitingFor(long now){if(!phase.equals("playing"))return -1;for(int i=1;i<seats.size();i++)if(!seats.get(i).bot&&now-seats.get(i).heard>20000)return i;return -1;}
    public void heard(String number,long now){int index=seat(number);if(index>=0){seats.get(index).heard=now;lastActive=now;}}
    public boolean maintain(long now){boolean changed=false;for(Iterator<Map.Entry<String,PartyInvite>> it=invitations.entrySet().iterator();it.hasNext();)if(it.next().getValue().expires<now){it.remove();changed=true;event="An invitation expired.";}if(timedOut(now)){end("Party ended after a contact could not reconnect.");return true;}if(changed)revision++;return changed;}
    public boolean timedOut(long now){return phase.equals("playing")&&seats.stream().anyMatch(s->!s.bot&&!s.number.equals(owner)&&now-s.heard>180000);}
    public boolean replaceWithBot(String number,long now){
        int at=seat(number);if(!phase.equals("playing")||at<=0||now-seats.get(at).heard<=20000)return false;
        Seat seat=seats.get(at);String previous=seat.name;retire(number);acceptedTokens.remove(number);acknowledgments.remove(number);seat.bot=true;seat.number="";seat.ready=true;seat.name="Rescue bot "+at;event=previous+" was replaced by a bot after disconnecting.";revision++;return true;
    }
    public boolean rematch(){if(!phase.equals("won"))return false;game=null;phase="lobby";event="New round. Everyone marks ready again.";for(Seat seat:seats)seat.ready=seat.bot||seat.number.equals(owner);revision++;return true;}
    public void end(String reason){if(phase.equals("ended"))return;phase="ended";event=reason.substring(0,Math.min(160,reason.length()));revision++;}
    public Ack execute(String from,PartyCommand command,long now){
        command.validate();int index=seat(from);if(index<0)return null;heard(from,now);Ack previous=acknowledgments.getOrDefault(from,new Ack());
        if(command.sequence<=previous.sequence){if(command.sequence==previous.sequence&&command.id.equals(previous.id)&&!command.digest().equals(previous.digest)){Ack conflict=new Ack();conflict.id=command.id;conflict.sequence=command.sequence;conflict.digest=command.digest();conflict.result="conflicting_replay";return conflict;}return previous;}
        if(command.sequence!=previous.sequence+1)return previous;
        Ack ack=new Ack();ack.id=command.id;ack.sequence=command.sequence;ack.digest=command.digest();ack.result="illegal_action";
        if(requests.contains(command.id)){ack.result="replayed_id";acknowledgments.put(from,ack);revision++;return ack;}
        if(requests.size()>=8192){end("This saved table reached its action limit. Start a fresh party.");ack.result="table_full";acknowledgments.put(from,ack);return ack;}
        requests.add(command.id);
        boolean accepted=false;Seat seat=seats.get(index);
        if(command.kind.equals("leave")){if(from.equals(owner))end("The host ended this party.");else if(phase.equals("lobby"))kick(from);else end(seat.name+" left. This round has ended.");accepted=true;}
        else if(command.kind.equals("ready")&&phase.equals("lobby")){seat.ready=command.ready;accepted=true;}
        else if(phase.equals("playing")&&waitingFor(now)<0&&game!=null){
            accepted=switch(command.kind){case "play"->game.play(seat.key,command.card,command.color,command.uno);case "draw"->game.draw(seat.key);case "pass"->game.pass(seat.key);case "uno"->game.callUno(seat.key);case "catch"->game.catchUno(seat.key,command.target);default->false;};
            if(accepted){event=switch(command.kind){case "play"->seat.name+" played a card.";case "draw"->seat.name+" drew one card.";case "pass"->seat.name+" kept the drawn card.";case "uno"->seat.name+" called UNO!";default->seat.name+" caught a missed UNO.";};finish();}
        }else if(phase.equals("playing"))ack.result="reconnecting";
        if(accepted)ack.result="accepted";
        if(seat(from)>=0)acknowledgments.put(from,ack);revision++;return ack;
    }
    public boolean bot(long now){if(!phase.equals("playing")||game==null||waitingFor(now)>=0||!seats.get(game.turn).bot)return false;int who=game.turn;if(game.unoVulnerable>=0&&game.unoVulnerable!=who)game.catchUno(seats.get(who).key,game.unoVulnerable);game.bot();event=seats.get(who).name+" played.";finish();revision++;lastActive=now;return true;}
    private void finish(){if(game.winner>=0){phase="won";event=seats.get(game.winner).name+" wins the round!";}}
    public PartyView project(String recipient,long now){
        int index=seat(recipient);if(index<0)return null;PartyView view=new PartyView();view.party=id;view.host=owner;view.recipient=recipient;view.phase=phase;view.revision=revision;view.round=round;view.event=event;view.self=index;view.waitingFor=waitingFor(now);Ack ack=acknowledgments.getOrDefault(recipient,new Ack());view.ackId=ack.id;view.ackSequence=ack.sequence;view.nextSequence=ack.sequence+1;view.ackResult=ack.result;
        for(int i=0;i<seats.size();i++){Seat seat=seats.get(i);PartyView.Seat publicSeat=new PartyView.Seat();publicSeat.name=seat.name;publicSeat.bot=seat.bot;publicSeat.ready=seat.ready;publicSeat.connected=seat.bot||now-seat.heard<=20000||seat.number.equals(owner);publicSeat.count=game==null?0:game.hands.get(i).size();view.seats.add(publicSeat);}
        if(game!=null){view.turn=game.turn;view.top=game.top();view.color=game.color;view.direction=game.direction;view.winner=game.winner;view.deckCount=game.deck.size();view.discardCount=game.discard.size();view.hand.addAll(game.hands.get(index));view.catchable=game.unoVulnerable==index?-1:game.unoVulnerable;view.canUno=game.hands.get(index).size()==1&&!game.declared[index]&&phase.equals("playing");
            if(view.playable()&&game.turn==index){for(int card:view.hand)if(game.legal(index,card))view.legal.add(card);view.canDraw=!game.drawn;view.canPass=game.drawn;view.ownDrawn=game.drawn?game.drawnCard:-1;}
        }view.validate();return view;
    }
    public void validate(){
        if(!uuid(id)||!identity(owner)||!Set.of("lobby","playing","won","ended").contains(phase)||event==null||event.length()>160||revision<0||revision>1_000_000_000L||created<0||lastActive<0||round<0||seats==null||seats.isEmpty()||seats.size()>8||invitations==null||invitations.size()>7||acceptedTokens==null||acceptedTokens.size()>7||acknowledgments==null||acknowledgments.size()>8||retired==null||retired.size()>64||requests==null||requests.size()>8192)throw new IllegalArgumentException("Invalid UNO party host");
        Set<String> keys=new HashSet<>(),humans=new HashSet<>();for(Seat seat:seats){if(seat==null||seat.key==null||!seat.key.matches("seat:[0-9a-f]{16}")||!keys.add(seat.key)||!name(seat.name)||seat.heard<0||seat.number==null||!seat.bot&&(!identity(seat.number)||!humans.add(seat.number))||seat.bot&&!seat.number.isEmpty())throw new IllegalArgumentException("Invalid party seat");}
        if(seats.getFirst().bot||!seats.getFirst().number.equals(owner))throw new IllegalArgumentException("Wrong party host seat");
        for(var entry:invitations.entrySet()){entry.getValue().validate();if(!entry.getValue().host.equals(owner)||!entry.getValue().party.equals(id)||!entry.getKey().equals(entry.getValue().to)||humans.contains(entry.getKey()))throw new IllegalArgumentException("Invalid reserved party seat");}
        if(seats.size()+invitations.size()>8)throw new IllegalArgumentException("Party reservation overflow");for(var entry:acceptedTokens.entrySet())if(!number(entry.getKey())||!uuid(entry.getValue())||seat(entry.getKey())<0)throw new IllegalArgumentException("Invalid accepted party token");
        for(var entry:acknowledgments.entrySet()){Ack ack=entry.getValue();if(!identity(entry.getKey())||ack==null||ack.sequence<0||ack.sequence>1_000_000_000L||ack.id==null||!ack.id.isEmpty()&&!uuid(ack.id)||ack.digest==null||!ack.digest.isEmpty()&&!ack.digest.matches("[0-9a-f]{64}")||ack.result==null||ack.result.length()>64)throw new IllegalArgumentException("Invalid party acknowledgment");}
        for(String retired:retired)if(!number(retired))throw new IllegalArgumentException("Invalid retired guest");
        for(String request:requests)if(!uuid(request))throw new IllegalArgumentException("Invalid processed command ID");
        if(game!=null){game.validate();if(game.players.length!=seats.size())throw new IllegalArgumentException("Party game seats mismatch");for(int i=0;i<seats.size();i++)if(!game.players[i].equals(seats.get(i).key))throw new IllegalArgumentException("Party player identity mismatch");}
        if((phase.equals("playing")||phase.equals("won"))&&game==null||phase.equals("lobby")&&game!=null||phase.equals("won")&&game.winner<0||phase.equals("playing")&&game.winner>=0)throw new IllegalArgumentException("Invalid party phase");
    }
}
