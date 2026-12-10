package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowExtendedElTest {
    @Test
    void literalsNeverBecomeReferences() {
        String el = "FOR(3).DO(THEN(a,a)).BREAK(b).id(\"group\")";
        LiteFlowXmlScanner.Result scan = new LiteFlowXmlScanner.Result();
        scan.chains.add(new LiteFlowXmlScanner.Chain("x", "xml", el, new LiteFlowElParser().parse(el)));
        LiteFlowIndex index = new LiteFlowIndexBuilder().build(scan, new LiteFlowComponentResolver(Collections.emptyList(), Collections.emptyList()), Collections.emptyList(), Collections.emptyList());
        assertEquals(3, index.forward("chain:x").stream().filter(r -> r.kind == LiteFlowIndex.Kind.COMPONENT_REF).count());
        assertFalse(index.rows.stream().anyMatch(r -> r.to.equals("component:3") || r.to.equals("component:group")));
    }

    @Test
    void specializedEntries() {
        for (String[] pair : new String[][]{{"NodeSwitchComponent", "processSwitch()"}, {"NodeForComponent", "processFor()"}, {"NodeIteratorComponent", "processIterator()"}}) {
            LiteFlowComponentResolver r = new LiteFlowComponentResolver(Collections.singletonList(new LiteFlowComponentResolver.Type("demo.X", "com.yomahub.liteflow.core." + pair[0], true, "x", true, Collections.singleton(pair[1]))), Collections.emptyList());
            assertTrue(r.resolve("x").methods.contains("demo.X:" + pair[1]));
        }
    }
}
