package com.github.adrninistrator.jacgserver.lineage.resource;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class JvmCacheDetectorAcceptanceTest {
    private ResourceCall call(String callee, int id) {
        return new ResourceCall(ResourceCall.Direction.DOWNSTREAM, "demo.Service:test()", callee, id, 10, Collections.singletonList(id));
    }

    private JvmCacheCallInfoProvider provider(String type, String value) {
        return id -> Collections.singletonList(new JvmCacheCallInfoProvider.ObjectInfo(type, value, "java.util.HashMap"));
    }

    @Test
    void frameworkApisAreRecognizedByExactOwnerAndMethod() {
        JvmCacheDetector d = new JvmCacheDetector(JvmCacheOptions.defaults(), id -> Collections.emptyList());
        assertTrue(d.matches(call("com.github.benmanes.caffeine.cache.Cache:getIfPresent(java.lang.Object)", 1)));
        assertTrue(d.matches(call("com.google.common.cache.Cache:put(java.lang.Object,java.lang.Object)", 2)));
        assertTrue(d.matches(call("cn.hutool.cache.Cache:remove(java.lang.Object)", 3)));
        assertFalse(d.matches(call("demo.Cache:getIfPresent(java.lang.Object)", 4)));
    }

    @Test
    void memberMapRequiresOptInAndMemberFieldEvidence() {
        JvmCacheOptions off = new JvmCacheOptions(true, true, true, true, true, false, false);
        JvmCacheOptions on = new JvmCacheOptions(true, true, true, true, true, true, false);
        ResourceCall c = call("java.util.Map:get(java.lang.Object)", 5);
        assertFalse(new JvmCacheDetector(off, provider("nsf", "this:memberMap")).matches(c));
        assertTrue(new JvmCacheDetector(on, provider("nsf", "this:memberMap")).matches(c));
        assertFalse(new JvmCacheDetector(on, provider("nov", "temp")).matches(c));
        assertFalse(new JvmCacheDetector(on, provider("mas", "1")).matches(c));
    }

    @Test
    void getterReturnFieldCanBeUsedAsMemberEvidence() {
        JvmCacheOptions on = new JvmCacheOptions(true, true, true, true, true, true, false);
        ResourceCall c = call("java.util.Map:get(java.lang.Object)", 6);
        assertTrue(new JvmCacheDetector(on, provider("nsf", "demo.Service:memberMap")).matches(c));
    }

    @Test
    void collectionIsSeparatelyConfigured() {
        ResourceCall c = call("java.util.Set:contains(java.lang.Object)", 7);
        JvmCacheOptions mapOnly = new JvmCacheOptions(true, true, true, true, true, true, false);
        JvmCacheOptions both = new JvmCacheOptions(true, true, true, true, true, true, true);
        assertFalse(new JvmCacheDetector(mapOnly, provider("nsf", "this:set")).matches(c));
        assertTrue(new JvmCacheDetector(both, provider("nsf", "this:set")).matches(c));
    }
    @Test
    void hutoolKeyAndMaintenance() {
        JvmCacheDetector d = new JvmCacheDetector(JvmCacheOptions.defaults(), id -> Collections.emptyList(), Collections.emptyList(), (c, pos) -> {
            assertEquals(1, pos);
            ResourceArgumentResolver.Resolution r = new ResourceArgumentResolver.Resolution();
            r.values.add("hutool:timed");
            return r;
        });
        ResourceEvidence put = d.detect(call("cn.hutool.cache.impl.TimedCache:put(java.lang.Object,java.lang.Object)", 1174)).get(0);
        assertEquals("hutool:timed", put.resourceName);
        assertEquals(ResourceEvidence.ResolveStatus.RESOLVED, put.resourceResolveStatus);
        assertTrue(put.warnings.isEmpty());
        assertEquals("READ", d.detect(call("cn.hutool.cache.impl.TimedCache:containsKey(java.lang.Object)", 2)).get(0).operation);
        for (String method : Arrays.asList("clear()", "prune()", "schedulePrune(long)", "cancelPruneSchedule()")) {
            ResourceEvidence ev = d.detect(call("cn.hutool.cache.impl.TimedCache:" + method, 3)).get(0);
            assertNull(ev.resourceName);
            assertEquals(ResourceEvidence.ResolveStatus.PARTIAL, ev.resourceResolveStatus);
            assertTrue(ev.warnings.contains("CACHE_WIDE_OPERATION"));
        }
    }

    @Test
    void dynamicAndUnknownRemainDistinct() {
        for (String warning : Arrays.asList("DYNAMIC_KEY_SOURCE:demo.Bo:getKey()", "STRING_BUILDER_KEY_SOURCE:java.lang.StringBuilder:toString()", "ROOT_ARG_UNRESOLVED:1", "INVALID_CALL_PATH")) {
            JvmCacheDetector d = new JvmCacheDetector(JvmCacheOptions.defaults(), id -> Collections.emptyList(), Collections.emptyList(), (c, pos) -> {
                ResourceArgumentResolver.Resolution r = new ResourceArgumentResolver.Resolution();
                r.warnings.add(warning);
                return r;
            });
            ResourceEvidence ev = d.detect(call("cn.hutool.cache.Cache:get(java.lang.Object)", 1)).get(0);
            assertNull(ev.resourceName);
            assertEquals(warning.equals("INVALID_CALL_PATH") ? ResourceEvidence.ResolveStatus.UNRESOLVED : ResourceEvidence.ResolveStatus.PARTIAL, ev.resourceResolveStatus);
        }
    }
}
