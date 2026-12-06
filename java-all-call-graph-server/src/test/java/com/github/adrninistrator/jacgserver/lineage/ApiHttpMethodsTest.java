package com.github.adrninistrator.jacgserver.lineage;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ApiHttpMethodsTest {
    @Test
    void mappings() {
        for (String verb : Arrays.asList("Get", "Post", "Put", "Delete", "Patch"))
            assertEquals(Collections.singleton(verb.toUpperCase(Locale.ROOT)), ApiHttpMethods.resolve(Collections.singletonMap(ApiHttpMethods.PREFIX + verb + "Mapping", Collections.emptyMap()), Collections.emptyMap()));
        assertEquals(Collections.singleton("ANY"), ApiHttpMethods.resolve(Collections.singletonMap(ApiHttpMethods.PREFIX + "RequestMapping", Collections.emptyMap()), Collections.emptyMap()));
        assertEquals(Collections.singleton("UNKNOWN"), ApiHttpMethods.resolve(Collections.emptyMap(), Collections.emptyMap()));
        Map<String, Object> attrs = Collections.singletonMap("method", Arrays.asList("GET", "POST"));
        Set<String> methods = ApiHttpMethods.resolve(Collections.singletonMap(ApiHttpMethods.PREFIX + "RequestMapping", attrs), Collections.singletonMap("method", Collections.singletonList("HEAD")));
        assertEquals(new TreeSet<>(Arrays.asList("GET", "POST", "HEAD")), methods);
        assertEquals(3, ApiHttpMethods.endpoints(Arrays.asList("/same", "/same"), methods).size());
    }
}
