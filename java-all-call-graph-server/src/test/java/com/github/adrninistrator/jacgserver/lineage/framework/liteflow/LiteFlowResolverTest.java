package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowResolverTest {
    private static LiteFlowComponentResolver.Type type(String name, String parent, String id, boolean concrete, String method) {
        return new LiteFlowComponentResolver.Type(name, parent, true, id, concrete, Collections.singleton(method));
    }

    @Test
    void entries() {
        LiteFlowEntryResolver r = new LiteFlowEntryResolver(Collections.singletonList(new LiteFlowEntryResolver.Rule("demo.lineage.controller.flow.BaseFlowController", "execute", "demo.lineage.controller.flow.BaseFlowController:execute(java.lang.String,java.lang.Object,javax.servlet.http.HttpServletRequest)", 1)), Arrays.asList(new LiteFlowXmlScanner.Chain("lfDirect", "demo.xml", "THEN(lfRead)", null), new LiteFlowXmlScanner.Chain("lfNested", "demo.xml", "THEN(lfDirect)", null)));
        String nativeCall = "com.yomahub.liteflow.core.FlowExecutor:execute2Resp(java.lang.String,java.lang.Object)";
        assertEquals(Collections.singleton("lfDirect"), r.resolve(1, "a", nativeCall, p -> new LiteFlowEntryResolver.Values(Collections.singleton("lfDirect"), Collections.emptyList())).chains);
        assertEquals(Collections.singleton("lfNested"), r.resolve(2, "b", nativeCall, p -> new LiteFlowEntryResolver.Values(Collections.singleton("lfNested"), Collections.emptyList())).chains);
        assertTrue(r.resolve(3, "c", nativeCall, p -> new LiteFlowEntryResolver.Values(Collections.emptyList(), Collections.emptyList())).diagnostics.contains("CHAIN_ID_UNRESOLVED"));
        assertTrue(r.resolve(4, "d", nativeCall, p -> new LiteFlowEntryResolver.Values(Collections.singleton("missing"), Collections.emptyList())).chains.isEmpty());
        assertNull(r.resolve(5, "e", "other.FlowExecutor:execute2Resp(java.lang.String)", p -> {
            throw new AssertionError();
        }));
        assertEquals(Collections.singleton("lfNested"), r.resolve(6, "f", "demo.lineage.controller.flow.BaseFlowController:execute(java.lang.String,java.lang.Object,javax.servlet.http.HttpServletRequest)", p -> new LiteFlowEntryResolver.Values(Collections.singleton("lfNested"), Collections.emptyList())).chains);
    }

    @Test
    void components() {
        String base = "demo.lineage.service.flow.AbstractBusinessAction";
        LiteFlowComponentResolver r = new LiteFlowComponentResolver(Arrays.asList(
                type(base, LiteFlowComponentResolver.NODE, null, false, "process()"),
                type("demo.FlowWriteAction", base, "lfWrite", true, "execute()"),
                type("demo.FlowReadNode", LiteFlowComponentResolver.NODE, "lfRead", true, "process()"),
                type("demo.FlowChoiceNode", LiteFlowComponentResolver.BOOLEAN, "lfChoice", true, "processBoolean()"),
                type("demo.FlowOrdinaryBean", "java.lang.Object", "lfOrdinary", true, "execute()"),
                type("demo.DefaultNode", LiteFlowComponentResolver.NODE, null, true, "process()")
        ), Collections.singletonList(new LiteFlowComponentResolver.Rule(base, "execute()")));
        assertEquals(Collections.singleton("demo.FlowWriteAction:execute()"), r.resolve("lfWrite").methods);
        assertEquals(Collections.singleton("demo.FlowReadNode:process()"), r.resolve("lfRead").methods);
        assertEquals(Collections.singleton("demo.FlowChoiceNode:processBoolean()"), r.resolve("lfChoice").methods);
        assertEquals(Collections.singleton("demo.DefaultNode:process()"), r.resolve("defaultNode").methods);
        assertTrue(r.resolve("lfOrdinary").methods.isEmpty());
        assertTrue(r.resolve("missing").methods.isEmpty());
    }
}
