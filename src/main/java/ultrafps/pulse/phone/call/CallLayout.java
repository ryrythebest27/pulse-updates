package ultrafps.pulse.phone.call;
import java.util.*;
/** Phone points. Participant content and labels never intersect the bottom controls. */
public final class CallLayout {
    public static final int CONTROLS_Y=424,VIDEO_TOP=38,VIDEO_BOTTOM=414,MAX_PEOPLE=6;
    public record Tile(int slot,double x,double y,double width,double height){public double imageHeight(){return Math.max(1,height-19);}}
    private CallLayout(){}
    public static List<Tile> tiles(List<Integer> participants,int pinned){
        ArrayList<Integer> seats=new ArrayList<>(participants.subList(0,Math.min(MAX_PEOPLE,participants.size())));if(new HashSet<>(seats).size()!=seats.size())throw new IllegalArgumentException("Duplicate call participant");ArrayList<Tile> result=new ArrayList<>();if(seats.isEmpty())return result;
        if(seats.remove(Integer.valueOf(pinned))){result.add(new Tile(pinned,8,VIDEO_TOP,264,seats.isEmpty()?VIDEO_BOTTOM-VIDEO_TOP:196));if(!seats.isEmpty())grid(result,seats,VIDEO_TOP+204,VIDEO_BOTTOM-(VIDEO_TOP+204));}
        else grid(result,seats,VIDEO_TOP,VIDEO_BOTTOM-VIDEO_TOP);return List.copyOf(result);
    }
    private static void grid(ArrayList<Tile> result,List<Integer> seats,double top,double height){int cols=seats.size()==1?1:seats.size()>4&&height<240?3:2,rows=(seats.size()+cols-1)/cols;double w=(264-(cols-1)*7)/(double)cols,h=(height-(rows-1)*7)/rows;for(int i=0;i<seats.size();i++)result.add(new Tile(seats.get(i),8+i%cols*(w+7),top+i/cols*(h+7),w,h));}
}
