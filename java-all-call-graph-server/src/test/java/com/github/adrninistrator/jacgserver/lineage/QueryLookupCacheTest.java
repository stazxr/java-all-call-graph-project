package com.github.adrninistrator.jacgserver.lineage;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class QueryLookupCacheTest {
    @Test
    void cachesValuesAndNullButNotExceptions() {
        QueryLookupCache<String, String> cache = new QueryLookupCache<>();
        AtomicInteger loads = new AtomicInteger();
        assertEquals("value", cache.get("a", k -> {
            loads.incrementAndGet();
            return "value";
        }));
        assertEquals("value", cache.get("a", k -> {
            fail("duplicate lookup");
            return null;
        }));
        assertNull(cache.get("b", k -> {
            loads.incrementAndGet();
            return null;
        }));
        assertNull(cache.get("b", k -> {
            fail("duplicate null lookup");
            return null;
        }));
        assertEquals(2, loads.get());
        assertThrows(IllegalStateException.class, () -> cache.get("c", k -> {
            throw new IllegalStateException();
        }));
        assertEquals("retry", cache.get("c", k -> "retry"));
        assertEquals("new request", new QueryLookupCache<String, String>().get("a", k -> "new request"));
    }
}
