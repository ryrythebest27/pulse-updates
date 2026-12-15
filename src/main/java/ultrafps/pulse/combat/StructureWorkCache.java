package ultrafps.pulse.combat;
import java.util.LinkedHashMap;
import java.util.function.Supplier;
/** A bounded cache including negative results. Deferred work is never recorded as a miss. */
public final class StructureWorkCache<K,V> {
    private final LinkedHashMap<K,V> cache=new LinkedHashMap<>(128,.75f,true);
    private final int capacity;
    private long deadline;
    private int remaining;
    public StructureWorkCache(int capacity){this.capacity=capacity;}
    public void begin(int checks,long nanos){remaining=checks;deadline=System.nanoTime()+nanos;}
    public V get(K key,Supplier<V> calculation){
        if(cache.containsKey(key))return cache.get(key);
        if(remaining<=0||System.nanoTime()>=deadline)return null;
        remaining--;V result=calculation.get();cache.put(key,result);
        if(cache.size()>capacity)cache.remove(cache.keySet().iterator().next());
        return result;
    }
}
