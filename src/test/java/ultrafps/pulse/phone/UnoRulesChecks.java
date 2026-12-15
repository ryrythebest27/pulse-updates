package ultrafps.pulse.phone;
import java.util.*;
import ultrafps.pulse.phone.apps.UnoGame;
public final class UnoRulesChecks {
    private static int checks;
    private static void check(boolean okay,String label){if(!okay)throw new AssertionError(label);checks++;}
    private static UnoGame vulnerable(long seed){
        UnoGame game=new UnoGame(new String[]{"A","B","C","D"},seed);
        for(int turn=0;turn<4000&&game.winner<0;turn++){
            int who=game.turn;
            if(game.hands.get(who).size()==2)for(int card:new ArrayList<>(game.hands.get(who)))if(game.legal(who,card)){
                game.play(game.players[who],card,game.preferredColor(who),false);
                if(game.unoVulnerable==who&&game.turn!=who)return game;break;
            }
            game.bot();
        }
        return null;
    }
    public static void main(String[] args){
        for(int seed=0;seed<180;seed++){
            int seats=2+seed%7;String[] players=new String[seats];for(int i=0;i<seats;i++)players[i]="Player "+i;
            UnoGame game=new UnoGame(players,seed*7381L);int turn=0;
            while(game.winner<0&&turn++<8000){game.bot();game.validate();}
            check(game.winner>=0,"Bot table finishes with two to eight players");
            check(game.hands.get(game.winner).isEmpty(),"Winner has no cards");
        }
        UnoGame immediate=null;
        for(int seed=0;seed<50&&immediate==null;seed++)immediate=vulnerable(seed);
        check(immediate!=null,"Reach a missed declaration");int target=immediate.unoVulnerable;
        check(immediate.catchUno(immediate.players[immediate.turn],target)&&immediate.hands.get(target).size()==3,"Immediate missed UNO draws exactly two");
        check(!immediate.catchUno(immediate.players[immediate.turn],target),"Same penalty cannot be repeated");immediate.validate();
        UnoGame expired=vulnerable(4);if(expired==null)throw new AssertionError("Expected declaration fixture");int prior=expired.unoVulnerable;
        expired.draw(expired.players[expired.turn]);check(!expired.catchUno(expired.players[expired.turn],prior),"Next player action closes missed-UNO window");expired.validate();
        UnoGame declared=vulnerable(7);if(declared==null)throw new AssertionError("Expected declaration fixture");int who=declared.unoVulnerable;
        check(declared.callUno(declared.players[who])&&!declared.catchUno(declared.players[declared.turn],who),"Timely declaration prevents penalty");declared.validate();
        check(!declared.legal(-1,0)&&!declared.legal(99,108),"Out-of-range seat and card rejected");
        System.out.println("UNO rules checks: "+checks+" passed");
    }
}
