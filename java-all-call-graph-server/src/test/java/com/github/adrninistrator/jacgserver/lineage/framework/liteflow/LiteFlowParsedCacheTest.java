package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowParsedCacheTest {
    @Test
    void reuseAndIsolation() {
        LiteFlowIndex a = new LiteFlowIndex(Collections.emptyList());
        LiteFlowIndex b = new LiteFlowIndex(Collections.emptyList());
        String el = "THEN(x,WHEN(y,x))";
        assertSame(a.parseExpression(el), a.parseExpression(el));
        assertNotSame(a.parseExpression(el), b.parseExpression(el));
        assertThrows(UnsupportedOperationException.class, () -> a.parseExpression(el).children.clear());
        assertThrows(IllegalArgumentException.class, () -> a.parseExpression("UNKNOWN(x)"));
    }

    @Test
    void evictsLeastRecentlyUsed() {
        LiteFlowIndex a = new LiteFlowIndex(Collections.emptyList());
        LiteFlowElParser.Node old = a.parseExpression("old");
        LiteFlowElParser.Node hot = a.parseExpression("hot");
        for (int i = 0; i < 127; i++) {
            a.parseExpression("x" + i);
            assertSame(hot, a.parseExpression("hot"));
        }
        assertNotSame(old, a.parseExpression("old"));
    }

    @Test
    void characterBudget() {
        LiteFlowIndex a = new LiteFlowIndex(Collections.emptyList());
        String pad = String.join("", Collections.nCopies(60000, " "));
        String first = "x" + pad;
        LiteFlowElParser.Node old = a.parseExpression(first);
        for (int i = 0; i < 4; i++) a.parseExpression("x" + i + pad);
        assertNotSame(old, a.parseExpression(first));
    }
}
