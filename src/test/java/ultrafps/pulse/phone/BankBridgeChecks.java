package ultrafps.pulse.phone;

import com.google.gson.*;import java.lang.reflect.*;import java.util.*;
import fr.zeffut.mcphone.client.net.*;import ultrafps.pulse.phone.apps.*;import ultrafps.pulse.phone.bank.*;

/** Native handoff: two simulated mutual contacts, actual framed router and real atomic test saves. */
public final class BankBridgeChecks {
    private static final Gson JSON=new Gson();private static int checks;
    private static final class Peer {
        String number,name,selected="";PhoneGameState state=new PhoneGameState();ArrayList<Object> out=new ArrayList<>();Map<String,Object> caps=new HashMap<>();
        Peer(String number,String name){this.number=number;this.name=name;state.bank.bind(number);}
        Online.Person person(){return new Online.Person(number.equals("3333333333")?"00000000-0000-0000-0000-000000000043":"00000000-0000-0000-0000-000000000044",name,number,true);}
    }
    private static Peer current,amber,birch;private static Deque<Object> queue;private static Field netStatus;
    private static void yes(boolean b,String why){checks++;if(!b)throw new AssertionError(why);System.out.println("PULSE BANK BRIDGE PASS "+why);}
    private static Field field(Class<?> c,String name)throws Exception{Field f=c.getDeclaredField(name);f.setAccessible(true);return f;}
    @SuppressWarnings("unchecked")private static Map<String,Object> caps()throws Exception{return (Map<String,Object>)field(BankClient.class,"peers").get(null);}
    private static void capture()throws Exception{if(current==null)return;current.state=PhoneGameStore.get();current.caps=new HashMap<>(caps());current.selected=(String)field(BankClient.class,"selected").get(null);while(!queue.isEmpty())current.out.add(queue.removeFirst());}
    @SuppressWarnings("unchecked")private static void use(Peer peer)throws Exception{
        capture();current=peer;yes(PhoneGameStore.restore(peer.state),"Simulated account ledger persisted before next step");Online on=Online.get();on.me=peer.person();on.friends.clear();var other=(peer==amber?birch:amber).person();on.friends.add(other);on.people.put(other.number(),other);netStatus.set(null,PhoneNet.Status.ONLINE);
        caps().clear();caps().putAll(peer.caps);field(BankClient.class,"selected").set(null,peer.selected);field(BankClient.class,"identity").set(null,peer.number);field(BankClient.class,"retry").setLong(null,0);
        ((Map<String,Long>)field(BankClient.class,"received").get(null)).clear(); // Simulated >150ms relay spacing, without sleeping native render thread.
    }
    private static Object value(Object record,String key)throws Exception{return field(record.getClass(),key).get(record);}
    private static void deliver(Peer from,Peer to,boolean repeat)throws Exception{
        capture();var frames=new ArrayList<>(from.out);from.out.clear();use(to);for(Object frame:frames){yes(value(frame,"to").equals(to.number),"Framed gift addresses exact mutual contact");JsonObject body=((JsonObject)value(frame,"data")).deepCopy();yes(PhonePeers.receive(from.number,body),"Real framed router consumes bank message");if(repeat){((Map<?,?>)field(BankClient.class,"received").get(null)).clear();yes(PhonePeers.receive(from.number,body.deepCopy()),"Duplicate framed gift delivered after simulated relay delay");}}capture();
    }
    @SuppressWarnings("unchecked")public static int run()throws Exception{
        if(!ultrafps.pulse.phone.PhoneHook.installed())throw new IllegalStateException("Native helper requires the separately installed phone addon");
        PhoneGameState saved=PhoneGameStore.get();Online on=Online.get();var savedMe=on.me;var friends=new ArrayList<>(on.friends);var people=new HashMap<>(on.people);netStatus=field(PhoneNet.class,"status");Object priorStatus=netStatus.get(null);
        queue=(Deque<Object>)field(PhonePeers.class,"queue").get(null);var savedQueue=new ArrayList<>(queue);Map<String,Object> savedCaps=new HashMap<>(caps());String selected=(String)field(BankClient.class,"selected").get(null),identity=(String)field(BankClient.class,"identity").get(null);
        amber=new Peer("3333333333","Amber");birch=new Peer("4444444444","Birch");
        try{
            queue.clear();current=null;use(amber);BankClient.select(birch.number);capture();yes(!amber.out.isEmpty(),"Pulse Bank capability handshake queued");deliver(amber,birch,false);deliver(birch,amber,false);yes(BankClient.ready(birch.number),"Updated mutual-contact bank readiness verified");
            yes(BankClient.send(birch.number,75),"Pulse EM gift reserved in saved sender ledger");capture();yes(amber.state.wallet.balance==425&&amber.state.wallet.held()==75,"Sender keeps pending funds in escrow");PhoneGameState restarted=JSON.fromJson(JSON.toJson(amber.state),PhoneGameState.class);use(birch);amber.state=restarted;use(amber);BankClient.tick();capture();yes(!amber.out.isEmpty(),"Saved pending gift retries after simulated restart");
            deliver(amber,birch,true);yes(PhoneGameStore.get().wallet.balance==575&&PhoneGameStore.get().bank.receipts.size()==1,"Duplicate delivery credits exactly once");deliver(birch,amber,false);yes(PhoneGameStore.get().wallet.balance==425&&PhoneGameStore.get().wallet.held()==0,"Actual result frame durably settles sender escrow");deliver(amber,birch,false);deliver(birch,amber,false);yes(PhoneGameStore.get().bank.sent.isEmpty(),"Settlement/closing frames stop persisted retry");yes(amber.state.wallet.balance+birch.state.wallet.balance==1000,"Framed transfer conserves total available EM");
            use(amber);yes(!BankClient.send("5555555555",10)&&PhoneGameStore.get().wallet.balance==425,"Non-Pulse/non-mutual contact cannot reserve funds");
            var os=fr.zeffut.mcphone.client.ui.PhoneOS.get();((fr.zeffut.mcphone.client.apps.BankApp)os.app("bank")).payTo(birch.number);yes(os.current() instanceof PulseWalletApp,"Actual contact Bank shortcut opens Pulse gift UI");PulseWalletApp ui=(PulseWalletApp)os.current();yes(field(PulseWalletApp.class,"recipient").get(ui).equals(birch.number),"Contact shortcut preselects the actual mutual contact");yes(ui.charTyped('7')&&ui.charTyped('5')&&ui.keyPressed(259,0)&&field(PulseWalletApp.class,"digits").get(ui).toString().equals("7")&&PhoneGameStore.get().wallet.balance==425,"Gift amount entry and backspace do not spend until explicit Send");os.home();
            return checks;
        }finally{
            current=null;queue.clear();queue.addAll(savedQueue);on.me=savedMe;on.friends.clear();on.friends.addAll(friends);on.people.clear();on.people.putAll(people);netStatus.set(null,priorStatus);caps().clear();caps().putAll(savedCaps);field(BankClient.class,"selected").set(null,selected);field(BankClient.class,"identity").set(null,identity);PhoneGameStore.restore(saved);
        }
    }
}
