package com.github.adrninistrator.jacgserver.lineage;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Request-local lookup cache; null results are cached, exceptions are not.
 */
final class QueryLookupCache<K, V> {
    private final Map<K, V> values = new HashMap<>();

    V get(K key, Function<K, V> loader) {
        if (!values.containsKey(key)) values.put(key, loader.apply(key));
        return values.get(key);
    }
}
