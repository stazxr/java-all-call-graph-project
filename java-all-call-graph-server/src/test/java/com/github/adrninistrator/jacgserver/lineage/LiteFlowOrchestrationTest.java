package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowOrchestrationTest {
    @Test
    void preservesNestedOrderAndRepeatedReferences() {
        LiteFlowIndex index = new LiteFlowIndex(Arrays.asList(
                new LiteFlowIndex.Row(LiteFlowIndex.Kind.CHAIN, "chain:a", "xml", "THEN(x,WHEN(y,x),b)"),
                new LiteFlowIndex.Row(LiteFlowIndex.Kind.COMPONENT_REF, "chain:a", "component:x", "xml | 0/THEN:0"),
                new LiteFlowIndex.Row(LiteFlowIndex.Kind.COMPONENT_REF, "chain:a", "component:x", "xml | 0/THEN:1/WHEN:1"),
                new LiteFlowIndex.Row(LiteFlowIndex.Kind.CHAIN_REF, "chain:a", "chain:b", "xml | 0/THEN:2"),
                new LiteFlowIndex.Row(LiteFlowIndex.Kind.CHAIN, "chain:b", "xml", "THEN(z)")));
        Map<String, Object> graph = LineageService.map("downstream", LineageService.map("nodes", Collections.singletonList(LineageService.map("frameworkNode", true, "method", "chain:a"))));
        List<Map<String, Object>> output = LiteFlowOrchestration.forQuery(index, graph);
        assertEquals(1, output.size());
        Map<?, ?> root = (Map<?, ?>) output.get(0).get("root");
        assertEquals("THEN", root.get("value"));
        List<?> children = (List<?>) root.get("children");
        Map<?, ?> first = (Map<?, ?>) children.get(0);
        Map<?, ?> parallel = (Map<?, ?>) children.get(1);
        Map<?, ?> repeated = (Map<?, ?>) ((List<?>) parallel.get("children")).get(1);
        assertEquals("WHEN", parallel.get("value"));
        assertEquals(first.get("target"), repeated.get("target"));
        assertNotEquals(first.get("position"), repeated.get("position"));
        assertEquals("CHAIN_REF", ((Map<?, ?>) children.get(2)).get("referenceKind"));
        assertEquals(output, LiteFlowOrchestration.forQuery(index, graph));
        root.clear();
        assertEquals("THEN", ((Map<?, ?>) LiteFlowOrchestration.forQuery(index, graph).get(0).get("root")).get("value"));
        assertTrue(LiteFlowOrchestration.forQuery(index, Collections.emptyMap()).isEmpty());
    }
}
