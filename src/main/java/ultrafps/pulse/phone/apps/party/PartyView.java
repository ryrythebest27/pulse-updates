package ultrafps.pulse.phone.apps.party;

import java.util.*;
import ultrafps.pulse.phone.apps.UnoGame;

/** The only match snapshot allowed onto the network: no seed, deck order or other private hands. */
public final class PartyView {
    public static final class Seat {public String name;public boolean bot,ready,connected;public int count;}
    public String party,host,recipient,phase,event="",ackId="",ackResult="";
    public long revision,ackSequence,nextSequence=1;
    public ArrayList<Seat> seats=new ArrayList<>();
    public ArrayList<Integer> hand=new ArrayList<>(),legal=new ArrayList<>();
    public int self,turn=-1,top=-1,color,direction=1,winner=-1,deckCount,discardCount,ownDrawn=-1,catchable=-1,round,waitingFor=-1;
    public boolean canDraw,canPass,canUno;
    public boolean playable(){return phase.equals("playing")&&waitingFor<0&&winner<0;}
    public void validate(){
        if(!PartyHost.uuid(party)||!PartyHost.identity(host)||!PartyHost.identity(recipient)||!Set.of("lobby","playing","won","ended").contains(phase)||revision<0||revision>1_000_000_000L||ackSequence<0||ackSequence>1_000_000_000L||nextSequence!=ackSequence+1||ackId==null||!ackId.isEmpty()&&!PartyHost.uuid(ackId)||ackResult==null||ackResult.length()>64||event==null||event.length()>160||seats==null||seats.isEmpty()||seats.size()>8||hand==null||legal==null||hand.size()>108||legal.size()>108||self<0||self>=seats.size()||waitingFor< -1||waitingFor>=seats.size()||round<0)throw new IllegalArgumentException("Invalid party view");
        int total=0;for(Seat seat:seats){if(seat==null||!PartyHost.name(seat.name)||seat.count<0||seat.count>108)throw new IllegalArgumentException("Invalid public seat");total+=seat.count;}
        Set<Integer> cards=new HashSet<>();for(Integer card:hand)if(card==null||card<0||card>107||!cards.add(card))throw new IllegalArgumentException("Invalid private hand");
        Set<Integer> allowed=new HashSet<>();for(Integer card:legal)if(card==null||!cards.contains(card)||!allowed.add(card))throw new IllegalArgumentException("Invalid legal move projection");
        if(turn< -1||turn>=seats.size()||winner< -1||winner>=seats.size()||top< -1||top>107||color<0||color>3||Math.abs(direction)!=1||ownDrawn< -1||ownDrawn>107||catchable< -1||catchable>=seats.size()||deckCount<0||discardCount<0||deckCount>108||discardCount>108||ownDrawn>=0&&!cards.contains(ownDrawn))throw new IllegalArgumentException("Invalid public UNO state");
        if(phase.equals("lobby")){if(!hand.isEmpty()||!legal.isEmpty()||top!=-1||turn!=-1||winner!=-1||total!=0||deckCount!=0||discardCount!=0)throw new IllegalArgumentException("Lobby exposed match state");}
        else if(top>=0){if(turn<0||discardCount<1||total+deckCount+discardCount!=108||hand.size()!=seats.get(self).count||cards.contains(top))throw new IllegalArgumentException("Projected card conservation mismatch");}
        if((phase.equals("playing")||phase.equals("won"))&&(top<0||turn<0)||phase.equals("won")&&winner<0||phase.equals("playing")&&winner>=0)throw new IllegalArgumentException("Invalid projected phase");
        if((canDraw||canPass||!legal.isEmpty())&&(!playable()||turn!=self)||canPass&&ownDrawn<0||canUno&&hand.size()!=1)throw new IllegalArgumentException("Invalid projected action");
    }
}
