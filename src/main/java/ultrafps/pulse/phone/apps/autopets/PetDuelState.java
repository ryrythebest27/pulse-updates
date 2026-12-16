package ultrafps.pulse.phone.apps.autopets;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/** Small frozen team snapshots: contact messages never supply trusted battle outcomes. */
public final class PetDuelState {
    public static final class Invitation {
        public String id,host,guest;public long seed,expires;public ArrayList<Pet> team=new ArrayList<>();
        public void validate(){if(!AutoPetsState.uuid(id)||!number(host)||!number(guest)||host.equals(guest)||expires<0)throw new IllegalArgumentException("Invalid pet duel invitation");team(team);}
        public String digest(){return id+":"+seed+":"+teamHash(team);}
    }
    public static final class Match {
        public Invitation invitation;public ArrayList<Pet> guests=new ArrayList<>();public PetBattle.Result result;public boolean awaitingAck,failed;public long accepted;
        public void validate(){if(invitation==null||accepted<0||result==null)throw new IllegalArgumentException("Invalid pet duel");invitation.validate();team(guests);result.validate();}
        public boolean host(String self){return invitation.host.equals(self);}
        public String outcome(String self){if(host(self)||result.outcome.equals("draw"))return result.outcome;return result.outcome.equals("win")?"loss":"win";}
    }
    public String self="";
    public Invitation incoming,outgoing;
    public Match match;
    public static boolean number(String value){return value!=null&&value.matches("[0-9]{10}");}
    public static void team(List<Pet> pets){if(pets==null||pets.isEmpty()||pets.size()>5)throw new IllegalArgumentException("Duel needs one to five pets");HashSet<Long> ids=new HashSet<>();for(Pet p:pets){if(p==null)throw new IllegalArgumentException("Empty duel slot");p.validate();if(!ids.add(p.uid))throw new IllegalArgumentException("Duplicate duel pet");}}
    public static ArrayList<Pet> freeze(Pet[] pets){ArrayList<Pet> out=new ArrayList<>();if(pets!=null)for(Pet p:pets)if(p!=null)out.add(p.copy());team(out);return out;}
    public static String teamHash(List<Pet> pets){
        team(pets);StringBuilder s=new StringBuilder();for(Pet p:pets)s.append(p.id).append(':').append(p.attack).append(':').append(p.health).append(':').append(p.xp).append(':').append(p.food).append(';');
        try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.toString().getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    public static Match accept(Invitation invitation,List<Pet> guests,long at){
        invitation.validate();team(guests);Match m=new Match();m.invitation=copy(invitation);for(Pet p:guests)m.guests.add(p.copy());m.accepted=at;m.awaitingAck=true;m.result=PetBattle.resolve(m.invitation.team,m.guests,invitation.seed);return m;
    }
    public static Invitation copy(Invitation source){Invitation n=new Invitation();n.id=source.id;n.host=source.host;n.guest=source.guest;n.seed=source.seed;n.expires=source.expires;for(Pet p:source.team)n.team.add(p.copy());return n;}
    public void validate(){
        if(self==null||!self.isEmpty()&&!number(self))throw new IllegalArgumentException("Invalid duel identity");
        if(incoming!=null){incoming.validate();if(!incoming.guest.equals(self))throw new IllegalArgumentException("Wrong incoming duel account");}
        if(outgoing!=null){outgoing.validate();if(!outgoing.host.equals(self))throw new IllegalArgumentException("Wrong outgoing duel account");}
        if(match!=null){match.validate();if(!match.invitation.host.equals(self)&&!match.invitation.guest.equals(self))throw new IllegalArgumentException("Wrong saved duel account");}
    }
}
