package interpreter.model.adt;

import interpreter.exceptions.ADTException;

import java.util.Map;

public interface IDictionary<K, V> {
    boolean isDefined(K key);

    V lookup(K key) throws ADTException;

    void put(K key, V value);

    void update(K key, V value) throws ADTException;

    void remove(K key) throws ADTException;

    Map<K, V> toMap();

    /** A new dictionary with the same entries; later changes of one are not seen by the other. */
    IDictionary<K, V> copy();
}
