package ultrafps.pulse.ascension;
import java.util.*;import java.nio.charset.StandardCharsets;
public final class PulseBadgeChecks {
 static int checks;static void check(boolean p){if(!p)throw new AssertionError("Check "+checks);checks++;}
 public static void main(String[] args){
  check(PulseBadgeIndex.serverKey(null)==null);check(PulseBadgeIndex.serverKey(" ")==null);check(PulseBadgeIndex.serverKey("EXAMPLE.com:25565").equals(PulseBadgeIndex.serverKey(" example.com ")));check(!PulseBadgeIndex.serverKey("example.com:25566").equals(PulseBadgeIndex.serverKey("example.com")));check(PulseBadgeIndex.serverKey("example.com").matches("[0-9a-f]{32}"));check(!PulseBadgeIndex.serverKey("a.example").equals(PulseBadgeIndex.serverKey("b.example")));
  var index=new PulseBadgeIndex();var id=UUID.randomUUID();var unknown=UUID.randomUUID();var claim=new PulseBadgeIndex.Identity(id.toString().replace("-",""),"PulsePlayer",true);index.update(List.of(claim),100);
  check(index.has(id,null,100));check(!index.has(unknown,"PulsePlayer",100));check(index.has(UUID.nameUUIDFromBytes("OfflinePlayer:PulsePlayer".getBytes(StandardCharsets.UTF_8)),"PulsePlayer",100));check(!index.has(id,null,15100));check(index.size(15100)==0);
  index.update(List.of(claim),200);index.update(List.of(),300);check(!index.has(id,null,300));
  index.update(List.of(new PulseBadgeIndex.Identity(id.toString(),"PulsePlayer",false)),400);check(!index.has(id,null,400));
  index.update(List.of(new PulseBadgeIndex.Identity("broken","PulsePlayer",true),new PulseBadgeIndex.Identity(id.toString(),"bad name",true)),500);check(index.size(500)==0);
  index.update(List.of(claim),600);index.clear();check(!index.has(id,null,600));
  check(PulseBadgeIndex.samePlayer(id.toString(),"OldName",id,"NewName"));
  check(PulseBadgeIndex.samePlayer(id.toString().replace("-","").toUpperCase(Locale.ROOT),"OldName",id,"NewName"));
  UUID offline=UUID.nameUUIDFromBytes("OfflinePlayer:PulsePlayer".getBytes(StandardCharsets.UTF_8));
  check(PulseBadgeIndex.samePlayer(id.toString(),"pulseplayer",offline,"PulsePlayer"));
  check(!PulseBadgeIndex.samePlayer(id.toString(),"PulsePlayer",unknown,"PulsePlayer"));
  check(!PulseBadgeIndex.samePlayer(id.toString(),"OtherName",offline,"PulsePlayer"));
  check(!PulseBadgeIndex.samePlayer(null,"PulsePlayer",offline,"PulsePlayer"));
  check(!PulseBadgeIndex.samePlayer("broken","PulsePlayer",id,"PulsePlayer"));
  check(!PulseBadgeIndex.samePlayer(id.toString(),"bad name",id,"PulsePlayer"));
  check(!PulseBadgeIndex.samePlayer(id.toString(),"PulsePlayer",null,"PulsePlayer"));
  check(!PulseBadgeIndex.samePlayer(id.toString(),"PulsePlayer",unknown,null));
  index.update(Arrays.asList(null,new PulseBadgeIndex.Identity(null,"PulsePlayer",true),claim),700);check(index.has(id,"PulsePlayer",700));
  index.update(null,800);check(index.size(800)==0);
  System.out.println("ALL "+checks+" PULSE BADGE CHECKS PASSED");
 }
}
