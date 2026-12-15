package ultrafps.pulse.phone;

import ultrafps.pulse.phone.apps.*;
import ultrafps.pulse.chess.ChessWire;
import com.google.gson.Gson;
import java.util.*;

public final class FriendBoardChecks {
    private static int checks;
    private static final Gson JSON=new Gson();
    private static final String A="1111111111",B="2222222222";
    private static void check(boolean ok,String label){if(!ok)throw new AssertionError(label);checks++;}
    private static String id(){return UUID.randomUUID().toString();}
    private static FriendBoardSession copy(FriendBoardSession source){FriendBoardSession mirror=JSON.fromJson(JSON.toJson(source),FriendBoardSession.class);mirror.validate();return mirror;}
    public static void main(String[] args)throws Exception{
        Random random=new Random(7381);
        for(int round=0;round<45;round++){
            FriendBoardSession host=new FriendBoardSession(id(),"connect4",A,B,round),guest=copy(host);
            while(!host.finished()){
                int column=random.nextInt(7),turn=host.connect().turn;String player=turn==1?A:B,request=id();
                if(!host.apply(request,player,"drop",column))continue;
                int count=host.moves.size();check(host.apply(request,player,"drop",column)&&host.moves.size()==count,"Duplicate move idempotent");
                check(!host.apply(request,player,"drop",(column+1)%7),"Request id cannot be reused for another move");
                FriendBoardSession next=copy(host);check(next.extendsHistory(guest),"Snapshot extends accepted history");guest=next;
                check(Arrays.equals(host.connect().cells,guest.connect().cells)&&host.connect().winner==guest.connect().winner,"Two peers reconstruct same board");
            }
            check(host.connect().winner!=0,"Random legal contact game finishes");
            FriendBoardSession truncated=new FriendBoardSession(host.id,"connect4",A,B,host.seed);check(!truncated.extendsHistory(guest),"Cannot rewind accepted game");
        }
        FriendBoardSession coop=new FriendBoardSession(id(),"mines",A,B,7781);
        check(coop.apply(id(),A,"reveal",40)&&!coop.mines().finished,"Co-op first click is safe");
        for(int i=0;i<81&&!coop.finished();i++)if(!coop.mines().mines[i]&&!coop.mines().revealed[i]){
            check(coop.apply(id(),i%2==0?A:B,"reveal",i),"Both contacts may reveal safe cells");FriendBoardSession mirror=copy(coop);check(Arrays.equals(mirror.mines().revealed,coop.mines().revealed),"Co-op snapshot replays exactly");
        }
        check(coop.mines().won,"Two contacts complete minefield");
        check(!coop.apply(id(),"3333333333","flag",0),"Uninvited identity rejected");
        FriendBoardSession full=new FriendBoardSession(id(),"mines",A,B,9);
        for(int i=0;i<1024;i++)check(full.apply(id(),i%2==0?A:B,"flag",0),"Bounded long-session move");
        check(!full.apply(id(),A,"flag",0),"History bound enforced");
        check(full.apply(id(),A,"end",0)&&full.ended(),"A full history can still end cleanly");
        var parts=ChessWire.encode(JSON.toJson(full));check(parts.size()<=48,"Maximum session fits bounded app frames");check(ChessWire.decode(parts).equals(JSON.toJson(full)),"Framed maximum session round trips");
        FriendBoardSession hostile=copy(full);hostile.moves.get(0).player="3333333333";
        try{hostile.validate();throw new AssertionError("Forged player accepted");}catch(IllegalArgumentException expected){checks++;}
        FriendBoardState save=new FriendBoardState();save.self=A;save.session=coop;save.validate();FriendBoardState restored=JSON.fromJson(JSON.toJson(save),FriendBoardState.class);restored.validate();check(restored.session.mines().won,"Reconnect save retains complete shared board");
        System.out.println("Friend board checks: "+checks+" passed");
    }
}
