package ultrafps.pulse.phone.apps;
import java.util.*;
/** Keeps existing icon order and appends newly available home apps once. */
public final class HomeLayout {
    private HomeLayout(){}
    public static List<String> merge(List<String> saved,List<String> defaults){
        LinkedHashSet<String> order=new LinkedHashSet<>();
        if(saved!=null)for(String id:saved)if(defaults.contains(id))order.add(id);
        order.addAll(defaults);if(order.size()>16)throw new IllegalArgumentException("Phone home supports sixteen apps");
        return new ArrayList<>(order);
    }
}
