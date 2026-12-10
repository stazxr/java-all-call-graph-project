package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowBuildLifecycleTest {
    private final LiteFlowConfigLoader loader = new LiteFlowConfigLoader();

    private LiteFlowConfig enabled() {
        return loader.parse("{\"version\":1,\"enabled\":true}");
    }

    private LiteFlowIndex index() {
        return new LiteFlowIndex(Collections.singletonList(new LiteFlowIndex.Row(
                LiteFlowIndex.Kind.ENTRY, "methodHash:a", "chain:test", "evidence")));
    }

    @Test
    void disabledAndInvalidNeverBuild() {
        for (String json : Arrays.asList("{\"version\":1}", "bad")) {
            LiteFlowBuildLifecycle.Result r = LiteFlowBuildLifecycle.build(loader.parse(json),
                    () -> {
                        throw new AssertionError("unexpected build");
                    },
                    () -> {
                        throw new AssertionError("unexpected verification");
                    });
            assertNull(r.index);
            assertEquals(json.equals("bad") ? LiteFlowBuildLifecycle.Status.INVALID : LiteFlowBuildLifecycle.Status.DISABLED, r.status);
        }
    }

    @Test
    void successAndPartial() {
        LiteFlowIndex i = index();
        LiteFlowBuildLifecycle.Result r = LiteFlowBuildLifecycle.build(enabled(), () -> i, () -> null);
        assertSame(i, r.index);
        assertEquals(LiteFlowBuildLifecycle.Status.SUCCESS, r.status);
        r = LiteFlowBuildLifecycle.build(enabled(), () -> new LiteFlowIndex(Collections.emptyList()), () -> null);
        assertEquals(LiteFlowBuildLifecycle.Status.PARTIAL, r.status);
        assertTrue(r.diagnostics.contains("NO_RESOLVED_ENTRY"));
    }

    @Test
    void failureAndStaleBuildNeverReturnIndex() {
        LiteFlowBuildLifecycle.Result r = LiteFlowBuildLifecycle.build(enabled(),
                () -> {
                    throw new IllegalStateException("database unavailable");
                }, () -> null);
        assertEquals(LiteFlowBuildLifecycle.Status.FAILED, r.status);
        assertNull(r.index);
        r = LiteFlowBuildLifecycle.build(enabled(), this::index,
                () -> {
                    throw new IllegalStateException("batch changed");
                });
        assertEquals(LiteFlowBuildLifecycle.Status.FAILED, r.status);
        assertNull(r.index);
    }
}
