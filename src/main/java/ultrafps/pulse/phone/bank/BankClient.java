package ultrafps.pulse.phone.bank;
import com.google.gson.JsonObject;import java.util.*;import ultrafps.pulse.phone.apps.*;
/** Pulse-only gifts persist before every economic acknowledgement and retry after reconnect. */
public final class BankClient {
    private record Peer(String nonce,long asked,long ready,boolean receive){}
    private static final HashMap<String,Peer> peers=new HashMap<>();private static final HashMap<String,Long> received=new HashMap<>();
    private static String identity="",selected="";private static long retry;public static String status="";
    private BankClient(){}
    private static boolean bind(){if(!PhonePeers.available()||PhoneGameStore.blocked)return false;String me=PhonePeers.me();var state=PhoneGameStore.get().bank;if(!state.phone.isEmpty()){boolean same=state.phone.equals(me);if(!same)status="This saved bank belongs to another phone identity. Its pending gifts are protected.";return same;}return Boolean.TRUE.equals(PhoneGameStore.transaction(s->s.bank.bind(me)));}
    public static void select(String number){String next=BankState.number(number)?number:"";if(!next.equals(selected))status=next.isEmpty()?"Choose a Pulse phone friend.":"Checking your friend's Pulse Bank…";selected=next;if(!selected.isEmpty())check(selected);}
    public static boolean ready(String number){Peer p=peers.get(number);return bind()&&PhonePeers.friend(number)!=null&&p!=null&&p.ready>System.currentTimeMillis()-15000&&p.receive;}
    private static void check(String number){if(!bind()||PhonePeers.friend(number)==null)return;long now=System.currentTimeMillis();Peer old=peers.get(number);if(old!=null&&now-old.asked<5000)return;if(peers.size()>=64&&!peers.containsKey(number))peers.clear();String nonce=UUID.randomUUID().toString();peers.put(number,new Peer(nonce,now,old==null?0:old.ready,old!=null&&old.receive));JsonObject o=BankWire.base("hello");o.addProperty("nonce",nonce);PhonePeers.send(number,"bank",o);}
    public static boolean send(String number,long amount){if(!bind()){if(status.isEmpty())status="Connect your phone before sending gifts.";return false;}if(!ready(number)){status="Your friend must be online with an updated Pulse Bank and gift receiving enabled.";check(number);return false;}BankState.Sent gift=PhoneGameStore.transaction(s->s.bank.send(s.wallet,number,amount,System.currentTimeMillis()));if(gift==null){status="Use 1–1,000,000,000 available EM and keep room for pending gifts.";return false;}status="Gift reserved and queued. It will retry until confirmed.";retry=0;return true;}
    public static boolean receiveGifts(boolean value){boolean okay=Boolean.TRUE.equals(PhoneGameStore.transaction(s->{s.bank.receiveGifts=value;return true;}));if(okay)status=value?"Pulse friends can send you game EM.":"New gifts are declined and returned to their senders.";return okay;}
    public static void tick(){
        String me=PhonePeers.me();if(!me.equals(identity)){identity=me;peers.clear();received.clear();selected="";retry=0;}
        if(!bind())return;long now=System.currentTimeMillis();if(!selected.isEmpty())check(selected);peers.entrySet().removeIf(e->now-e.getValue().asked>30000);received.entrySet().removeIf(e->now-e.getValue()>10000);
        if(now-retry<5000)return;retry=now;Set<String> sentTo=new HashSet<>();int count=0;for(var gift:PhoneGameStore.get().bank.sent.values()){if(count>=8)break;if(!sentTo.add(gift.to)||PhonePeers.friend(gift.to)==null)continue;JsonObject body=gift.settled?BankWire.receipt("settled",gift.id,gift.epoch,gift.sequence):BankWire.transfer(gift);if(PhonePeers.send(gift.to,"bank",body))count++;}
    }
    public static void receive(String from,JsonObject body){
        if(PhonePeers.friend(from)==null||!bind())return;try{String type=BankWire.header(body);long now=System.currentTimeMillis();Long prior=received.get(from);if(prior!=null&&now-prior<150)return;if(received.size()>=64&&!received.containsKey(from))return;received.put(from,now);
            if(type.equals("hello")){String nonce=BankWire.id(body,"nonce");JsonObject answer=BankWire.base("ready");answer.addProperty("nonce",nonce);answer.addProperty("receive",PhoneGameStore.get().bank.capacity());PhonePeers.send(from,"bank",answer);return;}
            if(type.equals("ready")){String nonce=BankWire.id(body,"nonce");boolean receive=BankWire.bool(body,"receive");Peer p=peers.get(from);if(p==null||!p.nonce.equals(nonce)||now-p.asked>15000)return;peers.put(from,new Peer(nonce,p.asked,now,receive));status=receive?"Your friend is ready to receive Pulse EM.":"Your friend has paused gifts or their bank is full.";return;}
            if(type.equals("transfer")){var gift=BankWire.readTransfer(body);var receipt=PhoneGameStore.transaction(s->s.bank.receive(s.wallet,from,gift,now));if(receipt!=null){PhonePeers.send(from,"bank",BankWire.result(receipt));status=receipt.accepted?"Pulse EM gift received.":"Gift declined; sender's reserved EM will be returned.";}return;}
            String id=BankWire.id(body,"id"),epoch=BankWire.id(body,"epoch");long seq=BankWire.integer(body,"seq",1,Long.MAX_VALUE-1);
            if(type.equals("result")){long amount=BankWire.integer(body,"amount",1,BankState.MAX_GIFT);boolean accepted=BankWire.bool(body,"accepted");if(Boolean.TRUE.equals(PhoneGameStore.transaction(s->s.bank.result(s.wallet,from,id,epoch,seq,amount,accepted)))){PhonePeers.send(from,"bank",BankWire.receipt("settled",id,epoch,seq));status=accepted?"Gift delivered and saved.":"Gift returned to your available EM.";}return;}
            if(type.equals("settled")){if(Boolean.TRUE.equals(PhoneGameStore.transaction(s->s.bank.confirm(s.wallet,from,id,epoch,seq))))PhonePeers.send(from,"bank",BankWire.receipt("closed",id,epoch,seq));return;}
            if(type.equals("closed"))PhoneGameStore.transaction(s->s.bank.close(from,id,epoch,seq));
        }catch(RuntimeException invalid){/* Malformed/forged peer data never modifies an upstream bank. */}
    }
}
