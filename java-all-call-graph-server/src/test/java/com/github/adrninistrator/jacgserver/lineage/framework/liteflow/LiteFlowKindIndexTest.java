package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.util.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowKindIndexTest {
    @Test
    void preservesOrderAndDeduplication() {
        LiteFlowIndex.Row a = new LiteFlowIndex.Row(LiteFlowIndex.Kind.CHAIN, "chain:a", "xml", "a");
        LiteFlowIndex.Row b = new LiteFlowIndex.Row(LiteFlowIndex.Kind.CHAIN, "chain:b", "xml", "b");
        LiteFlowIndex.Row d = new LiteFlowIndex.Row(LiteFlowIndex.Kind.DIAGNOSTIC, "x", "y", "z");
        LiteFlowIndex index = new LiteFlowIndex(Arrays.asList(b, d, a, b));
        assertEquals(Arrays.asList(b, a), index.rowsOfKind(LiteFlowIndex.Kind.CHAIN));
        assertEquals(Collections.singletonList(d), index.rowsOfKind(LiteFlowIndex.Kind.DIAGNOSTIC));
        assertTrue(index.rowsOfKind(LiteFlowIndex.Kind.ENTRY).isEmpty());
        assertFalse(index.complete());
        assertThrows(UnsupportedOperationException.class, () -> index.rowsOfKind(LiteFlowIndex.Kind.CHAIN).clear());
    }
}
