package it.unimi.dsi.fastutil.ints;
import java.util.Set;
public interface Int2ObjectMap<V> {
    interface Entry<V> {
        int getIntKey();
        V getValue();
    }
    Set<Entry<V>> int2ObjectEntrySet();
}
