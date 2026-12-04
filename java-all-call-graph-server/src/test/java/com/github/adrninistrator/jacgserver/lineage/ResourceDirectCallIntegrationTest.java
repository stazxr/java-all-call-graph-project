package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.github.adrninistrator.jacgserver.lineage.resource.ResourceCall;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class ResourceDirectCallIntegrationTest {

    @Test
    void directLibraryCallKeepsBusinessCallerAndExtendsVerifiedPath() {
        WriteDbData4MethodCall row = new WriteDbData4MethodCall();
        row.setCallId(510);
        row.setCallerFullMethod("demo.lineage.JvmCacheProbeService:j01(com.github.benmanes.caffeine.cache.Cache)");
        row.setCalleeFullMethod("com.github.benmanes.caffeine.cache.Cache:getIfPresent(java.lang.Object)");
        row.setCallerLineNumber(25);

        ResourceCall call = ResourceLineageIntegration.createDirectResourceCall(row, Collections.emptyList());

        assertEquals(ResourceCall.Direction.DOWNSTREAM, call.direction);
        assertEquals(row.getCallerFullMethod(), call.callerMethod);
        assertEquals(row.getCalleeFullMethod(), call.calleeMethod);
        assertEquals(510, call.callId);
        assertEquals(25, call.lineNumber);
        assertEquals(Collections.singletonList(510), call.callPath);
    }

    @Test
    void nestedDirectLibraryCallPreservesBusinessPathPrefix() {
        WriteDbData4MethodCall row = new WriteDbData4MethodCall();
        row.setCallId(900);
        row.setCallerFullMethod("demo.lineage.CacheService:load()");
        row.setCalleeFullMethod("com.google.common.cache.Cache:getIfPresent(java.lang.Object)");
        row.setCallerLineNumber(42);

        ResourceCall call = ResourceLineageIntegration.createDirectResourceCall(row, Arrays.asList(101, 205));
        assertEquals(Arrays.asList(101, 205, 900), call.callPath);
    }
    @Test
    void directCallRespectsDepthBoundary() {
        assertTrue(ResourceLineageIntegration.canAppendDirectCall(Collections.emptyList(), 1));
        assertFalse(ResourceLineageIntegration.canAppendDirectCall(Collections.singletonList(254), 1));
        assertTrue(ResourceLineageIntegration.canAppendDirectCall(Collections.singletonList(254), 2));
        assertFalse(ResourceLineageIntegration.canAppendDirectCall(Arrays.asList(254, 256), 2));
        assertFalse(ResourceLineageIntegration.canAppendDirectCall(null, 2));
    }

    @Test
    void sameCallIdOnDifferentPathsIsNotDuplicate() {
        WriteDbData4MethodCall row = new WriteDbData4MethodCall();
        row.setCallId(900);
        row.setCallerFullMethod("demo.lineage.CacheService:load()");
        row.setCalleeFullMethod("com.google.common.cache.Cache:getIfPresent(java.lang.Object)");
        row.setCallerLineNumber(42);
        java.util.Set<java.util.List<Integer>> paths = new java.util.HashSet<>();
        assertTrue(paths.add(ResourceLineageIntegration.createDirectResourceCall(row, Arrays.asList(101, 205)).callPath));
        assertTrue(paths.add(ResourceLineageIntegration.createDirectResourceCall(row, Arrays.asList(102, 205)).callPath));
        assertFalse(paths.add(ResourceLineageIntegration.createDirectResourceCall(row, Arrays.asList(101, 205)).callPath));
    }
}
