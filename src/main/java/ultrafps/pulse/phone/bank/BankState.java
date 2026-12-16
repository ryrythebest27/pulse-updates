package ultrafps.pulse.phone.bank;

import java.util.*;
import ultrafps.pulse.phone.apps.WalletState;

/** Durable Pulse game-token gifts. No upstream bank balance, payment or currency conversion. */
public final class BankState {
    public static final int MAX_PENDING=500,MAX_RECEIPTS=10000;
    public static final long MAX_GIFT=1_000_000_000L;
    public static final class Sent {
        public String id,to,epoch;public long sequence,amount,at;public boolean settled,accepted;
        public Sent(){}Sent(WalletState.Transfer transfer,long at){id=transfer.id;to=transfer.to;epoch=transfer.epoch;sequence=transfer.sequence;amount=transfer.amount;this.at=at;}
    }
    public static final class Receipt {
        public String id,from,epoch;public long sequence,amount,at;public boolean accepted,confirmed;
        public Receipt(){}Receipt(String from,Sent transfer,boolean accepted,long at){id=transfer.id;this.from=from;epoch=transfer.epoch;sequence=transfer.sequence;amount=transfer.amount;this.accepted=accepted;this.at=at;}
        public boolean same(String sender,Sent transfer){return from.equals(sender)&&id.equals(transfer.id)&&epoch.equals(transfer.epoch)&&sequence==transfer.sequence&&amount==transfer.amount;}
    }
    public int version=1;
    public String phone="";
    public boolean receiveGifts=true;
    public LinkedHashMap<String,Sent> sent=new LinkedHashMap<>();
    public LinkedHashMap<String,Receipt> receipts=new LinkedHashMap<>();
    public static boolean number(String text){return text!=null&&text.matches("[0-9]{10}");}
    public static boolean uuid(String text){try{return text!=null&&UUID.fromString(text).toString().equals(text);}catch(IllegalArgumentException invalid){return false;}}
    public boolean bind(String number){if(!number(number))return false;if(phone.isEmpty())phone=number;return phone.equals(number);}
    public boolean capacity(){return receiveGifts&&receipts.values().stream().filter(r->!r.confirmed).count()<MAX_RECEIPTS;}
    public Sent send(WalletState wallet,String to,long amount,long at){
        if(!number(phone)||!number(to)||phone.equals(to)||sent.size()>=MAX_PENDING||amount<1||amount>MAX_GIFT||at<0||at>4102444800000L||wallet.sentSequence.getOrDefault(to,0L)>=Long.MAX_VALUE-1||wallet.pending.size()>=500||wallet.escrow.size()>=1000)return null;
        var transfer=wallet.transfer(to,amount);if(transfer==null)return null;Sent gift=new Sent(transfer,at);sent.put(gift.id,gift);return gift;
    }
    public Receipt receive(WalletState wallet,String from,Sent gift,long at){
        validTransfer(gift);if(!number(phone)||!number(from)||from.equals(phone)||!gift.to.equals(phone)||at<0||at>4102444800000L)return null;
        Receipt prior=receipts.get(gift.id);if(prior!=null)return prior.same(from,gift)?prior:null;
        String key=from+":"+gift.epoch;long sequence=wallet.receivedSequence.getOrDefault(key,0L);if(sequence==Long.MAX_VALUE-1||gift.sequence!=sequence+1)return null;
        prune();if(receipts.size()>=MAX_RECEIPTS||!wallet.receivedSequence.containsKey(key)&&wallet.receivedSequence.size()>=20000)return null;
        boolean accept=receiveGifts&&wallet.balance<=WalletState.LIMIT-gift.amount;
        if(accept){if(!wallet.receive(from,gift.epoch,gift.sequence,gift.amount))return null;}
        else{wallet.receivedSequence.put(key,gift.sequence);wallet.log("Pulse EM gift declined",0);}
        Receipt receipt=new Receipt(from,gift,accept,at);receipts.put(receipt.id,receipt);return receipt;
    }
    /** An explicit persisted rejection refunds escrow; silence can never cause a double-credit refund. */
    public boolean result(WalletState wallet,String from,String id,String epoch,long sequence,long amount,boolean accepted){
        Sent gift=sent.get(id);if(gift==null||!gift.to.equals(from)||!gift.epoch.equals(epoch)||gift.sequence!=sequence||gift.amount!=amount)return false;
        if(gift.settled)return gift.accepted==accepted;
        var pending=wallet.pending.stream().filter(t->t.id.equals(id)&&t.to.equals(from)&&t.amount==amount&&t.sequence==sequence&&t.epoch.equals(epoch)).findFirst().orElse(null);if(pending==null)return false;
        if(!wallet.settle(id,accepted?0:amount,accepted?"Pulse EM gift sent":"Pulse EM gift returned"))return false;
        wallet.pending.remove(pending);gift.settled=true;gift.accepted=accepted;return true;
    }
    public boolean confirm(WalletState wallet,String from,String id,String epoch,long sequence){
        Receipt receipt=receipts.get(id);if(receipt!=null){if(!receipt.from.equals(from)||!receipt.epoch.equals(epoch)||receipt.sequence!=sequence)return false;receipt.confirmed=true;prune();return true;}
        return number(from)&&uuid(id)&&uuid(epoch)&&sequence>0&&sequence<=wallet.receivedSequence.getOrDefault(from+":"+epoch,0L);
    }
    public boolean close(String from,String id,String epoch,long sequence){Sent gift=sent.get(id);if(gift==null||!gift.settled||!gift.to.equals(from)||!gift.epoch.equals(epoch)||gift.sequence!=sequence)return false;sent.remove(id);return true;}
    private void prune(){if(receipts.size()<=1000)return;Iterator<Receipt> entries=receipts.values().iterator();while(receipts.size()>1000&&entries.hasNext())if(entries.next().confirmed)entries.remove();}
    private static void validTransfer(Sent s){if(s==null||!uuid(s.id)||!number(s.to)||!uuid(s.epoch)||s.sequence<1||s.sequence==Long.MAX_VALUE||s.amount<1||s.amount>MAX_GIFT||s.at<0||s.at>4102444800000L)throw new IllegalArgumentException("Invalid Pulse bank transfer");}
    public void validate(){
        if(version!=1||phone==null||!phone.isEmpty()&&!number(phone)||sent==null||sent.size()>MAX_PENDING||receipts==null||receipts.size()>MAX_RECEIPTS||phone.isEmpty()&&(!sent.isEmpty()||!receipts.isEmpty()))throw new IllegalArgumentException("Invalid Pulse bank ledger");
        for(var e:sent.entrySet()){validTransfer(e.getValue());if(!e.getKey().equals(e.getValue().id)||e.getValue().to.equals(phone)||!e.getValue().settled&&e.getValue().accepted)throw new IllegalArgumentException("Invalid outgoing Pulse gift");}
        Set<String> sequences=new HashSet<>();for(var e:receipts.entrySet()){Receipt r=e.getValue();if(r==null||!uuid(r.id)||!e.getKey().equals(r.id)||!number(r.from)||r.from.equals(phone)||!uuid(r.epoch)||r.sequence<1||r.sequence==Long.MAX_VALUE||r.amount<1||r.amount>MAX_GIFT||r.at<0||r.at>4102444800000L||!sequences.add(r.from+":"+r.epoch+":"+r.sequence))throw new IllegalArgumentException("Invalid received Pulse gift");}
    }
    public void validate(WalletState wallet){validate();for(Sent gift:sent.values()){boolean pending=wallet.pending.stream().anyMatch(t->t.id.equals(gift.id)&&t.to.equals(gift.to)&&t.epoch.equals(gift.epoch)&&t.sequence==gift.sequence&&t.amount==gift.amount);if(gift.settled?pending||wallet.escrow.containsKey(gift.id):!pending||!Objects.equals(wallet.escrow.get(gift.id),gift.amount))throw new IllegalArgumentException("Pulse gift escrow mismatch");}for(Receipt receipt:receipts.values())if(wallet.receivedSequence.getOrDefault(receipt.from+":"+receipt.epoch,0L)<receipt.sequence)throw new IllegalArgumentException("Pulse gift receipt sequence mismatch");}
}
