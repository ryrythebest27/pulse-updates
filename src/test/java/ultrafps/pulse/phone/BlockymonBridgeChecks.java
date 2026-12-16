package ultrafps.pulse.phone;

import java.lang.reflect.*;
import java.util.*;
import com.google.gson.*;
import fr.zeffut.mcphone.client.net.*;
import ultrafps.pulse.phone.apps.*;
import ultrafps.pulse.phone.apps.blockymon.*;

/** Native-only, simulated mutual contacts through the actual framed app router. */
public final class BlockymonBridgeChecks {
    private static final class Peer {String number,name;PhoneGameState games=new PhoneGameState();ArrayList<Object> out=new ArrayList<>();Peer(String n,String name,int starter){number=n;this.name=name;games.blockymon.chooseStarter(starter,starter+739);}Online.Person person(){return new Online.Person(number.equals("3333333333")?"00000000-0000-0000-0000-000000000043":"00000000-0000-0000-0000-000000000044",name,number,true);}}
    private static Peer current,amber,birch;
    private static Deque<Object> queue;
    private static Field status;
    private static int count;
    private static void check(boolean okay,String label){if(!okay)throw new AssertionError(label);count++;System.out.println("BLOCKYMON BRIDGE PASS "+label);}
    private static Object field(Object o,String name)throws Exception{Field f=o.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(o);}
    private static void capture(){if(current==null)return;current.games=PhoneGameStore.get();while(!queue.isEmpty())current.out.add(queue.removeFirst());}
    private static void use(Peer p)throws Exception{capture();current=p;check(PhoneGameStore.restore(p.games),"Simulated peer persisted");Online.get().me=p.person();Online.get().friends.clear();var other=(p==amber?birch:amber).person();Online.get().friends.add(other);Online.get().people.put(other.number(),other);status.set(null,PhoneNet.Status.ONLINE);}
    private static void deliver(Peer from,Peer to)throws Exception{capture();var frames=new ArrayList<>(from.out);from.out.clear();use(to);for(Object frame:frames){check(field(frame,"to").equals(to.number),"Frame addresses chosen mutual contact");check(PhonePeers.receive(from.number,((JsonObject)field(frame,"data")).deepCopy()),"App frame consumed by real router");}capture();}
    public static int run()throws Exception{
        count=0;String original=PhoneSaveCode.encode(PhoneGameStore.get());Online online=Online.get();var me=online.me;var friends=new ArrayList<>(online.friends);var people=new HashMap<>(online.people);
        status=PhoneNet.class.getDeclaredField("status");status.setAccessible(true);Object before=status.get(null);Field pending=PhonePeers.class.getDeclaredField("queue");pending.setAccessible(true);@SuppressWarnings("unchecked") Deque<Object> q=(Deque<Object>)pending.get(null);queue=q;
        try{
            queue.clear();amber=new Peer("3333333333","Amber Blocks",0);birch=new Peer("4444444444","Birch Blocks",1);use(amber);
            check(BlockymonContacts.challenge(birch.number),"Challenge saved before dispatch");deliver(amber,birch);check(PhoneGameStore.get().blockymon.contacts.incoming!=null,"Invitation arrives with team preview");
            BlockymonContacts.answer(true);deliver(birch,amber);deliver(amber,birch);check(!PhoneGameStore.get().blockymon.contacts.awaiting,"Explicit acceptance confirms normalized teams");
            use(amber);BlockymonContacts.ready();use(birch);BlockymonContacts.ready();deliver(birch,amber);deliver(amber,birch);
            use(amber);check(BlockymonContacts.choose("rest",0),"First player commits action");deliver(amber,birch);check(BlockymonContacts.choose("rest",0),"Second player commits before reveal");deliver(birch,amber);deliver(amber,birch);deliver(birch,amber);
            check(PhoneGameStore.get().blockymon.contacts.duel.rounds.size()==1,"Committed friend turn resolves");use(birch);check(PhoneGameStore.get().blockymon.contacts.duel.rounds.size()==1,"Both peers persist identical turn count");
            String battle=new Gson().toJson(PhoneGameStore.get().blockymon.contacts.duel.battle());use(amber);check(battle.equals(new Gson().toJson(PhoneGameStore.get().blockymon.contacts.duel.battle())),"Both peers replay identical battle");
            check(BlockymonContacts.choose("rest",0),"Next choice persisted");capture();amber.out.clear();String portable=PhoneSaveCode.encode(amber.games);amber.games=PhoneSaveCode.decode(portable);use(amber);
            Field retry=BlockymonContacts.class.getDeclaredField("last");retry.setAccessible(true);retry.setLong(null,0);BlockymonContacts.tick();deliver(amber,birch);check(BlockymonContacts.choose("rest",0),"Other player continues after dropped send");deliver(birch,amber);deliver(amber,birch);deliver(birch,amber);check(PhoneGameStore.get().blockymon.contacts.duel.rounds.size()==2,"Saved pending choice retries across a reload");
            int coins=PhoneGameStore.get().blockymon.coins;BlockymonContacts.leave();deliver(amber,birch);check(PhoneGameStore.get().blockymon.contacts.duel.battle().finished(),"Explicit departure reaches friend");check(PhoneGameStore.get().blockymon.friendWins==1&&PhoneGameStore.get().blockymon.coins==coins,"Casual record saved without campaign coin rewards");
            check(PhoneGameStore.get().blockymon.creatures.get(0).level==5,"Normalized duel leaves owned creature level untouched");BlockymonContacts.dismiss();check(PhoneGameStore.get().blockymon.contacts.duel==null,"Completed friend match can be dismissed");
        }finally{queue.clear();current=null;online.me=me;online.friends.clear();online.friends.addAll(friends);online.people.clear();online.people.putAll(people);status.set(null,before);PhoneGameStore.restore(PhoneSaveCode.decode(original));}
        return count;
    }
}
