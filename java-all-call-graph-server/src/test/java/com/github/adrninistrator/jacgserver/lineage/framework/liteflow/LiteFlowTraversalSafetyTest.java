package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LiteFlowTraversalSafetyTest {
    private static LiteFlowIndex.Row edge(LiteFlowIndex.Kind kind, String from, String to, String evidence) {
        return new LiteFlowIndex.Row(kind, from, to, evidence);
    }

    private static MethodCallLineData row(int level, int id, String hash, String method) {
        MethodCallLineData r = mock(MethodCallLineData.class);
        when(r.getMethodCallLevel()).thenReturn(level);
        when(r.getMethodCallId()).thenReturn(id);
        when(r.getActualMethodHash()).thenReturn(hash);
        when(r.getActualFullMethod()).thenReturn(method);
        return r;
    }

    @Test
    void cycleAndIndependentEntries() {
        String root = "demo.Root:run()", target = "demo.Executor:run()";
        LiteFlowIndex index = new LiteFlowIndex(Arrays.asList(
                edge(LiteFlowIndex.Kind.ENTRY, "methodHash:r", "chain:a", "[11] | r | " + target),
                edge(LiteFlowIndex.Kind.ENTRY, "methodHash:r", "chain:a", "[21] | r | " + target),
                edge(LiteFlowIndex.Kind.CHAIN_REF, "chain:a", "chain:b", "xml"),
                edge(LiteFlowIndex.Kind.CHAIN_REF, "chain:b", "chain:a", "xml")));
        LiteFlowForwardTraversal.Result result = new LiteFlowForwardTraversal(index, (roots, depth) -> Collections.singletonMap(root, Arrays.asList(row(0, 0, "r", root), row(1, 11, "e", target), row(1, 21, "e", target)))).query(root, 10);
        assertTrue(result.diagnostics.contains("FRAMEWORK_CYCLE: chain:a"));
        assertEquals(1, result.runnerRuns);
        Set<Integer> entries = new TreeSet<>();
        for (List<LiteFlowForwardTraversal.Step> path : result.paths) {
            assertTrue(path.size() <= 11);
            if (path.get(path.size() - 1).id.equals("chain:a")) entries.add(path.get(1).nativeRow.getMethodCallId());
        }
        assertEquals(new TreeSet<>(Arrays.asList(11, 21)), entries);
        assertEquals(2, result.paths.stream().filter(p -> p.get(p.size() - 1).id.equals("chain:a")).count());
    }

    @Test
    void malformedAndStaleEntryRejected() {
        for (String evidence : Arrays.asList("bad", "[] | r | demo.Executor:run()", "[11] | r | demo.Executor:run()", "[999999999999] | r | demo.Executor:run()")) {
            LiteFlowIndex.Row e = edge(LiteFlowIndex.Kind.ENTRY, "methodHash:r", "chain:a", evidence);
            assertThrows(IllegalArgumentException.class, () -> LiteFlowPathNormalizer.verifyEntry(e, id -> null), evidence);
        }
    }
}
