package ultrafps.pulse.phone.apps;
import java.util.*;
/** Keeps existing icon order and appends newly available home apps once. */
public final class HomeLayout {
    private HomeLayout(){}
    public static List<String> merge(List<String> saved,List<String> defaults){
        return merge(saved,defaults,defaults::contains);
    }
    public static List<String> merge(List<String> saved,List<String> defaults,java.util.function.Predicate<String> installed){
        LinkedHashSet<String> order=new LinkedHashSet<>();
        if(saved!=null)for(String id:saved)if(id!=null&&id.length()<=80&&installed.test(id)&&order.size()<16)order.add(id);
        for(String id:defaults)if(order.size()<16)order.add(id);
        return new ArrayList<>(order);
    }
}
