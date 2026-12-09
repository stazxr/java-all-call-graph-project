package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LiteFlowPathNormalizerTest {
    private MethodCallLineData row(int level, int id, String hash) {
        MethodCallLineData r = mock(MethodCallLineData.class);
        when(r.getMethodCallLevel()).thenReturn(level);
        when(r.getMethodCallId()).thenReturn(id);
        when(r.getActualMethodHash()).thenReturn(hash);
        return r;
    }

    @Test
    void boundary() {
        LiteFlowIndex.Row edge = new LiteFlowIndex.Row(LiteFlowIndex.Kind.COMPONENT_METHOD, "component:n", "method:n", "xml");
        List<LiteFlowForwardTraversal.Step> p = Arrays.asList(new LiteFlowForwardTraversal.Step(row(0, 0, "a"), null, "method:a"), new LiteFlowForwardTraversal.Step(row(1, 12, "b"), null, "method:b"), new LiteFlowForwardTraversal.Step(null, new LiteFlowIndex.Row(LiteFlowIndex.Kind.COMPONENT_REF, "chain:c", "component:n", "xml"), "component:n"), new LiteFlowForwardTraversal.Step(row(0, 0, "n"), edge, "method:n"), new LiteFlowForwardTraversal.Step(row(1, 34, "s"), null, "method:s"));
        List<LiteFlowPathNormalizer.Node> n = LiteFlowPathNormalizer.normalize(p, false, id -> null);
        assertEquals(4, n.get(4).level);
        assertEquals(Collections.singletonList(34), n.get(4).nativeContext);
        assertEquals("n", n.get(4).contextRootHash);
        assertNull(n.get(3).callId);
        assertEquals(Collections.singletonList(12), n.get(1).nativeContext);
        assertTrue(LiteFlowPathNormalizer.normalize(p, true, id -> null).get(4).nativeContext.isEmpty());
    }

    @Test
    void entryEvidence() {
        LiteFlowIndex.Row edge = new LiteFlowIndex.Row(LiteFlowIndex.Kind.ENTRY, "methodHash:a", "chain:c", "[12, 34] | b | demo.Flow:execute()");
        WriteDbData4MethodCall a = call(12, "a", "b", "demo.Relay:run()"), b = call(34, "b", "c", "demo.Flow:execute()");
        assertEquals(Arrays.asList(a, b), LiteFlowPathNormalizer.verifyEntry(edge, id -> id == 12 ? a : b));
        assertThrows(IllegalArgumentException.class, () -> LiteFlowPathNormalizer.verifyEntry(edge, id -> a));
    }

    private WriteDbData4MethodCall call(int id, String from, String to, String method) {
        WriteDbData4MethodCall r = mock(WriteDbData4MethodCall.class);
        when(r.getCallId()).thenReturn(id);
        when(r.getEnabled()).thenReturn(1);
        when(r.getCallType()).thenReturn("SPE");
        when(r.getCallerMethodHash()).thenReturn(from);
        when(r.getCalleeMethodHash()).thenReturn(to);
        when(r.getCalleeFullMethod()).thenReturn(method);
        return r;
    }
}
