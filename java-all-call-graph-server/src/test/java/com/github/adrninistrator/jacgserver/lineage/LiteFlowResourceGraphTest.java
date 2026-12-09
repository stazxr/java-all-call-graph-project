package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LiteFlowResourceGraphTest {
    private LiteFlowForwardTraversal.Step step(MethodCallLineData row, LiteFlowIndex.Row edge, String id) throws Exception {
        java.lang.reflect.Constructor<LiteFlowForwardTraversal.Step> c = LiteFlowForwardTraversal.Step.class.getDeclaredConstructor(MethodCallLineData.class, LiteFlowIndex.Row.class, String.class);
        c.setAccessible(true);
        return c.newInstance(row, edge, id);
    }

    private MethodCallLineData row(String hash, int level, int call) {
        MethodCallLineData r = mock(MethodCallLineData.class);
        when(r.getActualMethodHash()).thenReturn(hash);
        when(r.getRawMethodHash()).thenReturn(hash);
        when(r.getMethodCallLevel()).thenReturn(level);
        when(r.getMethodCallId()).thenReturn(call);
        return r;
    }

    @Test
    void sharedActionKeepsDistinctBranches() throws Exception {
        LiteFlowForwardTraversal.Result result = new LiteFlowForwardTraversal.Result();
        LiteFlowForwardTraversal.Step root = step(row("root", 0, 0), null, "method:root");
        for (String chain : Arrays.asList("a", "b")) {
            LiteFlowForwardTraversal.Step c = step(null, new LiteFlowIndex.Row(LiteFlowIndex.Kind.CHAIN_REF, "chain:parent", "chain:" + chain, ""), "chain:" + chain);
            LiteFlowForwardTraversal.Step action = step(row("action", 0, 0), new LiteFlowIndex.Row(LiteFlowIndex.Kind.COMPONENT_METHOD, "component:x", "method:action", ""), "method:action");
            LiteFlowForwardTraversal.Step service = step(row("service", 1, 42), null, "method:service");
            result.paths.add(Arrays.asList(root, c, action, service));
            result.paths.add(Arrays.asList(root, c, action));
        }
        List<String> warnings = new ArrayList<>();
        Map<String, Object> graph = LiteFlowResourceGraph.assemble(result, false, 3, id -> null, r -> LineageService.map("method", r.getActualMethodHash(), "types", "service".equals(r.getActualMethodHash()) ? Collections.singletonList("MYBATIS") : Collections.emptyList(), "details", Collections.emptyList()), warnings);
        assertTrue(warnings.isEmpty());
        assertEquals(7, LineageImpactAssembler.rows(graph, "nodes").size());
        assertEquals(2, LineageImpactAssembler.rows(graph, "paths").size());
        assertEquals(4, LineageImpactAssembler.rows(graph, "edges").stream().filter(NativeResourceContext::isBoundary).count());
        assertEquals(2, LineageImpactAssembler.rows(graph, "edges").stream().filter(e -> Objects.equals(42, e.get("callId"))).count());
    }
}
