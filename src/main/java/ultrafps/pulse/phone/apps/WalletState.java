package ultrafps.pulse.phone.apps;
import java.util.*;
/** Pulse-local, nonredeemable game currency. Honest peers persist transfers before acknowledgments. */
public final class WalletState {
    public static final long LIMIT=1_000_000_000_000L;
    public String epoch=UUID.randomUUID().toString(),lastDaily="";public long balance=500;
    public HashMap<String,Long> escrow=new HashMap<>(),sentSequence=new HashMap<>(),receivedSequence=new HashMap<>();
    public TreeMap<String,Long> dailyEarned=new TreeMap<>();
    public HashSet<String> settled=new HashSet<>(),rewards=new HashSet<>();public ArrayList<Entry> history=new ArrayList<>();public ArrayList<Transfer> pending=new ArrayList<>();
    public static final class Entry {public long at,amount;public String label;public Entry(){}public Entry(String label,long amount){this.label=label;this.amount=amount;at=System.currentTimeMillis();}}
    public static final class Transfer {public String id,to,epoch;public long sequence,amount;public Transfer(){}public Transfer(String id,String to,String epoch,long sequence,long amount){this.id=id;this.to=to;this.epoch=epoch;this.sequence=sequence;this.amount=amount;}}
    public void log(String label,long amount){history.add(0,new Entry(label,amount));while(history.size()>150)history.removeLast();}
    public boolean reserve(String id,long amount){if(amount<=0||amount>LIMIT||id==null||id.length()>100||settled.contains(id))return false;if(escrow.containsKey(id))return escrow.get(id)==amount;if(balance<amount)return false;balance-=amount;escrow.put(id,amount);return true;}
    public boolean settle(String id,long payout,String label){if(payout<0||payout>LIMIT||settled.contains(id)||!escrow.containsKey(id)||balance>LIMIT-payout)return false;long stake=escrow.remove(id);balance+=payout;settled.add(id);log(label,payout-stake);return true;}
    public boolean reward(String ref,long amount,String label){if(ref==null||ref.length()>120||amount<=0||amount>100000||rewards.contains(ref)||balance>LIMIT-amount)return false;balance+=amount;rewards.add(ref);log(label,amount);return true;}
    public Transfer transfer(String to,long amount){if(to==null||!to.matches("[0-9]{10}")||amount<=0||amount>1_000_000_000L)return null;String id=UUID.randomUUID().toString();if(!reserve(id,amount))return null;long next=sentSequence.getOrDefault(to,0L)+1;sentSequence.put(to,next);Transfer t=new Transfer(id,to,epoch,next,amount);pending.add(t);return t;}
    public boolean receive(String from,String senderEpoch,long sequence,long amount){if(from==null||!from.matches("[0-9]{10}")||senderEpoch==null||!senderEpoch.matches("[0-9a-f-]{36}")||sequence<1||amount<1||amount>1_000_000_000L)return false;String key=from+":"+senderEpoch;long prior=receivedSequence.getOrDefault(key,0L);if(sequence<=prior)return true;if(sequence!=prior+1)return false;if(balance>LIMIT-amount)return false;balance+=amount;receivedSequence.put(key,sequence);log("From "+from,amount);return true;}
    public boolean acknowledge(String from,String id){Transfer t=pending.stream().filter(p->p.id.equals(id)&&p.to.equals(from)).findFirst().orElse(null);if(t==null)return false;if(!settle(id,0,"Sent to "+from))return false;pending.remove(t);return true;}
    public long held(){long sum=0;for(long value:escrow.values())sum+=value;return sum;}
    public void validate(){
        if(balance<0||balance>LIMIT||!FriendBoardSession.uuid(epoch)||history==null||pending==null||escrow==null||receivedSequence==null||sentSequence==null||settled==null||rewards==null||dailyEarned==null||lastDaily==null)throw new IllegalArgumentException("Invalid wallet save");
        if(!lastDaily.isEmpty())java.time.LocalDate.parse(lastDaily);
        if(pending.size()>500||history.size()>150||receivedSequence.size()>20000||sentSequence.size()>20000||escrow.size()>1000||dailyEarned.size()>10000||settled.size()>200000||rewards.size()>200000)throw new IllegalArgumentException("Wallet save exceeds limits");
        long sum=0;
        for(var e:escrow.entrySet()){Long n=e.getValue();if(e.getKey()==null||e.getKey().length()>100||settled.contains(e.getKey())||n==null||n<1||n>LIMIT-sum)throw new IllegalArgumentException("Invalid held EMs");sum+=n;}
        for(var e:dailyEarned.entrySet())if(e.getKey()==null||e.getKey().length()>100||e.getValue()==null||e.getValue()<0||e.getValue()>LIMIT)throw new IllegalArgumentException("Invalid daily earnings");
        for(var e:sentSequence.entrySet())if(!FriendBoardSession.number(e.getKey())||e.getValue()==null||e.getValue()<1||e.getValue()==Long.MAX_VALUE)throw new IllegalArgumentException("Invalid outgoing sequence");
        for(var e:receivedSequence.entrySet())if(e.getKey()==null||!e.getKey().matches("[0-9]{10}:[0-9a-f-]{36}")||e.getValue()==null||e.getValue()<1||e.getValue()==Long.MAX_VALUE)throw new IllegalArgumentException("Invalid incoming sequence");
        for(String ref:settled)if(ref==null||ref.length()>100)throw new IllegalArgumentException("Invalid settled reference");
        for(String ref:rewards)if(ref==null||ref.length()>120)throw new IllegalArgumentException("Invalid reward reference");
        for(Entry e:history)if(e==null||e.at<0||e.amount< -LIMIT||e.amount>LIMIT||e.label==null||e.label.length()>160)throw new IllegalArgumentException("Invalid wallet history");
        Set<String> ids=new HashSet<>();
        for(Transfer t:pending)if(t==null||!FriendBoardSession.uuid(t.id)||!ids.add(t.id)||!FriendBoardSession.number(t.to)||!epoch.equals(t.epoch)||t.sequence<1||t.sequence==Long.MAX_VALUE||t.amount<1||t.amount>1_000_000_000L||!Objects.equals(escrow.get(t.id),t.amount))throw new IllegalArgumentException("Invalid pending transfer");
    }
}
