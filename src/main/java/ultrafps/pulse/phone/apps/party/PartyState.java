package ultrafps.pulse.phone.apps.party;

/** A guest saves only its projected view and one durable command awaiting acknowledgment. */
public final class PartyState {
    public String self="",status="",membershipToken="";
    public PartyHost host;
    public PartyView view;
    public PartyInvite incoming,joining;
    public PartyCommand pending;
    public PartyDeparture departure;
    public long lastHostAt;
    public boolean isHost(){return host!=null&&host.owner.equals(self);}
    public boolean busy(){return host!=null&&!host.phase.equals("ended")||view!=null&&!view.phase.equals("ended")||joining!=null;}
    public PartyView current(long now){return host!=null?host.project(self,now):view;}
    public void validate(){
        if(self==null||!self.isEmpty()&&!PartyHost.identity(self)||status==null||status.length()>200||lastHostAt<0||host!=null&&view!=null)throw new IllegalArgumentException("Invalid saved party account");
        if(host!=null){host.validate();if(!host.owner.equals(self))throw new IllegalArgumentException("Wrong saved host account");}
        if(view!=null){view.validate();if(!view.recipient.equals(self))throw new IllegalArgumentException("Wrong private party recipient");}
        if(membershipToken==null||!membershipToken.isEmpty()&&!PartyHost.uuid(membershipToken)||view!=null&&!PartyHost.uuid(membershipToken))throw new IllegalArgumentException("Invalid party membership token");
        if(incoming!=null){incoming.validate();if(!incoming.to.equals(self))throw new IllegalArgumentException("Wrong invitation recipient");}
        if(joining!=null){joining.validate();if(!joining.to.equals(self)||view!=null||host!=null)throw new IllegalArgumentException("Invalid pending party acceptance");}
        if(pending!=null){pending.validate();if(view==null||host!=null||pending.sequence>view.nextSequence)throw new IllegalArgumentException("Party command without guest match");}
        if(departure!=null)departure.validate();
    }
}
