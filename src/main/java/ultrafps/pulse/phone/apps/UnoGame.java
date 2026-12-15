package ultrafps.pulse.phone.apps;

import java.util.*;

/** Original card art is rendered separately. Rules use the standard 108-card four-color deck. */
public final class UnoGame {
    public ArrayList<ArrayList<Integer>> hands=new ArrayList<>();
    public ArrayList<Integer> deck=new ArrayList<>(),discard=new ArrayList<>();
    public String[] players=new String[0];public int turn,direction=1,color,winner=-1;
    public boolean[] declared=new boolean[0];public boolean drawn;public int drawnCard=-1;
    public long seed;public int shuffleCount;
    public int unoVulnerable=-1;
    public UnoGame(){}
    /** Card IDs 0..99: color*25 + zero/singles/pairs; IDs100..107: wild/wild draw four. */
    public UnoGame(String[] players,long seed){
        if(players.length<2||players.length>8||Arrays.stream(players).distinct().count()!=players.length)throw new IllegalArgumentException("Two to eight distinct players required");
        this.players=players.clone();this.seed=seed;declared=new boolean[players.length];
        for(int i=0;i<108;i++)deck.add(i);Collections.shuffle(deck,new Random(seed));
        for(int i=0;i<players.length;i++){hands.add(new ArrayList<>());draw(i,7);}
        int first;do{first=take();if(value(first)>=10)deck.add(0,first);}while(value(first)>=10);
        discard.add(first);color=cardColor(first);
    }
    public static int cardColor(int card){return card<100?card/25:-1;}
    /** 0..9 numbers,10skip,11reverse,12drawtwo,13wild,14wilddrawfour. */
    public static int value(int card){if(card>=100)return card<104?13:14;int v=card%25;return v==0?0:(v+1)/2;}
    public int top(){return discard.getLast();}
    private int next(int from){return Math.floorMod(from+direction,players.length);}
    public int seat(String id){return Arrays.asList(players).indexOf(id);}
    private int take(){
        if(deck.isEmpty()){
            int top=discard.removeLast();deck.addAll(discard);discard.clear();discard.add(top);
            Collections.shuffle(deck,new Random(seed+(++shuffleCount)*104729L));
        }
        return deck.isEmpty()?-1:deck.removeLast();
    }
    private void draw(int who,int count){for(int i=0;i<count;i++){int card=take();if(card<0)break;hands.get(who).add(card);}declared[who]=false;}
    public boolean legal(int who,int card){
        if(winner>=0||who<0||who>=players.length||card<0||card>=108||who!=turn||!hands.get(who).contains(card)||drawn&&card!=drawnCard)return false;
        int v=value(card);
        if(v==14){for(int other:hands.get(who))if(cardColor(other)==color)return false;return true;}
        return v==13||cardColor(card)==color||v==value(top());
    }
    public boolean play(String player,int card,int chosenColor,boolean sayUno){
        int who=seat(player);if(who<0||chosenColor<0||chosenColor>3||!legal(who,card))return false;
        unoVulnerable=-1;
        hands.get(who).remove(Integer.valueOf(card));discard.add(card);color=cardColor(card)<0?chosenColor:cardColor(card);
        declared[who]=hands.get(who).size()==1&&sayUno;
        if(hands.get(who).size()==1&&!sayUno)unoVulnerable=who;
        int value=value(card),target=next(who);
        if(value==11){direction=-direction;target=players.length==2?who:next(who);}
        if(value==10)target=next(target);
        if(value==12||value==14){draw(target,value==12?2:4);target=next(target);}
        drawn=false;drawnCard=-1;turn=target;
        if(hands.get(who).isEmpty())winner=who;
        return true;
    }
    public boolean draw(String player){
        int who=seat(player);if(who!=turn||winner>=0||drawn)return false;
        unoVulnerable=-1;
        int card=take();if(card>=0)hands.get(who).add(card);declared[who]=false;drawn=true;drawnCard=card;
        if(card<0||!legal(who,card))pass(player);
        return true;
    }
    public boolean pass(String player){if(seat(player)!=turn||winner>=0||!drawn)return false;turn=next(turn);drawn=false;drawnCard=-1;return true;}
    public boolean callUno(String player){int who=seat(player);if(who<0||hands.get(who).size()!=1||declared[who])return false;declared[who]=true;if(unoVulnerable==who)unoVulnerable=-1;return true;}
    public boolean catchUno(String player,int target){if(winner>=0||seat(player)<0||target!=unoVulnerable||target<0||target>=players.length||target==seat(player)||hands.get(target).size()!=1||declared[target])return false;draw(target,2);unoVulnerable=-1;return true;}
    public int preferredColor(int who){int[] count=new int[4];for(int card:hands.get(who))if(cardColor(card)>=0)count[cardColor(card)]++;int best=0;for(int i=1;i<4;i++)if(count[i]>count[best])best=i;return best;}
    public void bot(){if(winner>=0)return;int who=turn;for(int card:new ArrayList<>(hands.get(who)))if(legal(who,card)){play(players[who],card,preferredColor(who),true);return;}if(drawn)pass(players[who]);else draw(players[who]);}
    public void validate(){
        if(players==null||players.length<2||players.length>8||hands==null||hands.size()!=players.length||deck==null||discard==null||discard.isEmpty()||declared==null||declared.length!=players.length||turn<0||turn>=players.length||Math.abs(direction)!=1||color<0||color>3||winner< -1||winner>=players.length)throw new IllegalArgumentException("Invalid UNO table");
        if(Arrays.stream(players).anyMatch(p->p==null||p.isBlank()||p.length()>24)||Arrays.stream(players).distinct().count()!=players.length||unoVulnerable< -1||unoVulnerable>=players.length||shuffleCount<0)throw new IllegalArgumentException("Invalid UNO players");
        boolean[] seen=new boolean[108];int total=0;
        ArrayList<Integer> all=new ArrayList<>(deck);all.addAll(discard);for(var hand:hands)all.addAll(hand);
        for(int card:all){if(card<0||card>=108||seen[card])throw new IllegalArgumentException("Duplicate UNO card");seen[card]=true;total++;}
        if(total!=108||winner>=0&&!hands.get(winner).isEmpty())throw new IllegalArgumentException("UNO card count mismatch");
        if(drawn&&(drawnCard<0||!hands.get(turn).contains(drawnCard))||!drawn&&drawnCard!=-1)throw new IllegalArgumentException("UNO drawn-card mismatch");
    }
}
