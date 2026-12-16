package ultrafps.pulse.social;
import java.util.*;
/** All scores are client reported; profile authentication does not verify gameplay. */
public record RelayBoards(List<Industry> industry,List<Flight> flight) {
    public static final RelayBoards EMPTY=new RelayBoards(List.of(),List.of());
    public RelayBoards {industry=List.copyOf(industry);flight=List.copyOf(flight);}
    public record Industry(UUID uuid,String name,int tier,double log) {}
    public record Flight(UUID uuid,String name,int score) {}
}
