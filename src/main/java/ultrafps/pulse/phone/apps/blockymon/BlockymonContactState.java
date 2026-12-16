package ultrafps.pulse.phone.apps.blockymon;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** Durable per-account contact protocol. Both sides commit before revealing their action. */
public final class BlockymonContactState {
    public static final class Invite {
        public String id,host,guest;public long seed,expires;public ArrayList<BlockymonCreature> team=new ArrayList<>();
        public void validate(){if(!uuid(id)||!number(host)||!number(guest)||host.equals(guest)||expires<0||team==null||team.isEmpty()||team.size()>6)throw new IllegalArgumentException("Invalid Blockymon invitation");for(var c:team){c.validate();if(c.level!=50||Arrays.stream(c.genes).anyMatch(g->g!=7))throw new IllegalArgumentException("Unnormalized preview");}}
    }
    public static final class Choice {
        public String kind,nonce;public int slot,round;
        public Choice(){}
        public Choice(String kind,int slot,int round,String nonce){this.kind=kind;this.slot=slot;this.round=round;this.nonce=nonce;}
        public void validate(){if(!Set.of("move","rest","switch").contains(kind)||slot<0||slot>5||round<0||round>160||nonce==null||!nonce.matches("[0-9a-f]{32}"))throw new IllegalArgumentException("Invalid friend action");}
        public BlockymonBattle.Action action(){return new BlockymonBattle.Action(kind,slot);}
    }
    public String self="",remoteCommit="";
    public Invite incoming,outgoing;
    public BlockymonDuel duel;
    public Choice pending,lastOwn,remoteReveal;
    public boolean awaiting,recorded,previewReady;
    public int acknowledgedRound;
    public static boolean number(String text){return text!=null&&text.matches("[0-9]{10}");}
    public static boolean uuid(String text){return text!=null&&text.matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");}
    public static String hash(String match,Choice choice){
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((match+":"+choice.round+":"+choice.kind+":"+choice.slot+":"+choice.nonce).getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    public boolean host(){return duel!=null&&duel.host.equals(self);}
    public String other(){return duel==null?"":host()?duel.guest:duel.host;}
    public boolean waiting(){return awaiting||pending!=null||duel!=null&&acknowledgedRound<duel.rounds.size();}
    public boolean choose(String kind,int slot,String nonce){
        if(duel==null||!previewReady||waiting()||duel.battle().finished()||!Set.of("move","rest","switch").contains(kind))return false;
        Choice choice=new Choice(kind,slot,duel.rounds.size(),nonce);choice.validate();if(!duel.battle().legal(choice.action(),host()))return false;pending=choice;return true;
    }
    public boolean commit(int round,String hash){
        if(duel==null||round!=duel.rounds.size()||hash==null||!hash.matches("[0-9a-f]{64}"))return false;
        if(!remoteCommit.isEmpty()&&!remoteCommit.equals(hash))return false;remoteCommit=hash;return true;
    }
    public boolean reveal(Choice choice){
        if(duel==null||choice==null)return false;choice.validate();
        if(choice.round!=duel.rounds.size()||!hash(duel.id,choice).equals(remoteCommit)||!duel.battle().legal(choice.action(),!host()))return false;remoteReveal=choice;return true;
    }
    public boolean resolve(){
        if(duel==null||pending==null||remoteReveal==null||!hash(duel.id,remoteReveal).equals(remoteCommit))return false;
        String request=UUID.nameUUIDFromBytes((duel.id+":"+duel.rounds.size()).getBytes(StandardCharsets.UTF_8)).toString();
        var first=host()?pending:remoteReveal;var second=host()?remoteReveal:pending;
        if(!duel.apply(request,first.action(),second.action()))return false;
        lastOwn=pending;pending=null;remoteReveal=null;remoteCommit="";return true;
    }
    public void validate(){
        if(self==null||!self.isEmpty()&&!number(self)||remoteCommit==null||!remoteCommit.isEmpty()&&!remoteCommit.matches("[0-9a-f]{64}")||acknowledgedRound<0||acknowledgedRound>160)throw new IllegalArgumentException("Invalid contact identity");
        if(incoming!=null)incoming.validate();if(outgoing!=null)outgoing.validate();
        if(duel!=null){duel.validate();if(!self.equals(duel.host)&&!self.equals(duel.guest)||acknowledgedRound>duel.rounds.size())throw new IllegalArgumentException("Wrong duel identity");}
        for(Choice c:new Choice[]{pending,lastOwn,remoteReveal})if(c!=null){c.validate();if(duel==null)throw new IllegalArgumentException("Choice without duel");}
        if(pending!=null&&pending.round!=duel.rounds.size()||lastOwn!=null&&lastOwn.round!=duel.rounds.size()-1||remoteReveal!=null&&(remoteReveal.round!=duel.rounds.size()||!hash(duel.id,remoteReveal).equals(remoteCommit)))throw new IllegalArgumentException("Invalid contact round");
    }
}
