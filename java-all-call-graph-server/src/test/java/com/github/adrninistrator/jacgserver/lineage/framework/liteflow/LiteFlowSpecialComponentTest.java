package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowSpecialComponentTest {
    @Test
    void boundariesAndEntries() {
        String[] bases = {LiteFlowComponentResolver.NODE, LiteFlowComponentResolver.BOOLEAN, LiteFlowComponentResolver.SWITCH, LiteFlowComponentResolver.FOR, LiteFlowComponentResolver.ITERATOR};
        String[] methods = {"process()", "processBoolean()", "processSwitch()", "processFor()", "processIterator()"};
        for (int i = 0; i < bases.length; i++) {
            assertTrue(LiteFlowComponentResolver.isFrameworkBoundary(bases[i]));
            LiteFlowComponentResolver.Type base = new LiteFlowComponentResolver.Type("demo.Base", bases[i], false, null, false, Collections.singleton(methods[i]));
            LiteFlowComponentResolver.Type child = new LiteFlowComponentResolver.Type("demo.Child", "demo.Base", true, "x", true, Collections.emptyList());
            LiteFlowComponentResolver r = new LiteFlowComponentResolver(Arrays.asList(base, child), Collections.emptyList());
            assertEquals(Collections.singleton("demo.Base:" + methods[i]), r.resolve("x").methods);
            assertTrue(r.resolve("x").diagnostics.isEmpty());
            LiteFlowComponentResolver missing = new LiteFlowComponentResolver(Collections.singletonList(child), Collections.emptyList());
            assertTrue(missing.resolve("x").methods.isEmpty());
            assertTrue(missing.resolve("x").diagnostics.contains("COMPONENT_TYPE_UNRESOLVED"));
        }
        assertFalse(LiteFlowComponentResolver.isFrameworkBoundary("demo.Base"));
        assertFalse(LiteFlowComponentResolver.isFrameworkBoundary("com.yomahub.liteflow.core.Unknown"));
    }

    @Test
    void collectorMissingClassDiagnostics() {
        List<String> warnings = new ArrayList<>();
        for (String name : Arrays.asList(LiteFlowComponentResolver.NODE, LiteFlowComponentResolver.BOOLEAN,
                LiteFlowComponentResolver.SWITCH, LiteFlowComponentResolver.FOR, LiteFlowComponentResolver.ITERATOR))
            LiteFlowJacgIndexCollector.recordMissingClass(name, warnings);
        assertTrue(warnings.isEmpty());
        LiteFlowJacgIndexCollector.recordMissingClass("demo.Missing", warnings);
        LiteFlowJacgIndexCollector.recordMissingClass("com.yomahub.liteflow.core.Unknown", warnings);
        assertEquals(Arrays.asList("CLASS_METADATA_MISSING: demo.Missing",
                "CLASS_METADATA_MISSING: com.yomahub.liteflow.core.Unknown"), warnings);
    }

    @Test
    void missingBusinessMethodIsNotHidden() {
        LiteFlowComponentResolver r = new LiteFlowComponentResolver(Collections.singletonList(new LiteFlowComponentResolver.Type("demo.X", LiteFlowComponentResolver.FOR, true, "x", true, Collections.emptyList())), Collections.emptyList());
        assertTrue(r.resolve("x").diagnostics.contains("COMPONENT_ENTRY_NOT_FOUND: processFor()"));
    }
}
