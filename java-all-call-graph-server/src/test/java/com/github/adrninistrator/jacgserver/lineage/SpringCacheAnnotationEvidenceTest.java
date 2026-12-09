package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.dto.annotation.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SpringCacheAnnotationEvidenceTest {
    @Test
    void rootClearAndInheritedName() {
        Map<String, BaseAnnotationAttribute> attrs = new HashMap<>();
        attrs.put("allEntries", new StringAnnotationAttribute("true"));
        Map<String, BaseAnnotationAttribute> defaults = Collections.singletonMap("cacheNames", new ListStringAnnotationAttribute(Collections.singletonList("lineage-users")));
        Map<String, Object> ev = ResourceLineageIntegration.springCacheEvidence("demo.Cache:clear()", Collections.singletonMap("org.springframework.cache.annotation.CacheEvict", attrs), defaults, Collections.emptyList()).get(0);
        assertEquals("CLEAR", ev.get("operation"));
        assertEquals("lineage-users", ev.get("resourceName"));
        assertEquals("RESOLVED", ev.get("resourceResolveStatus"));
        assertFalse(((Map<?, ?>) ev.get("evidence")).containsKey("callId"));
    }

    @Test
    void cacheableNames() {
        Map<String, BaseAnnotationAttribute> attrs = Collections.singletonMap("value", new ListStringAnnotationAttribute(Arrays.asList("a", "b")));
        List<Map<String, Object>> ev = ResourceLineageIntegration.springCacheEvidence("demo.Cache:read()", Collections.singletonMap("org.springframework.cache.annotation.Cacheable", attrs), null, Collections.emptyList());
        assertEquals(2, ev.size());
        assertEquals("READ_OR_LOAD", ev.get(0).get("operation"));
    }
}
