package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.LiteFlowConfig;
import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.LiteFlowConfigLoader;
import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.LiteFlowIndex;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowHttpQueryTest {
    private final LiteFlowConfigLoader loader = new LiteFlowConfigLoader();
    private final LiteFlowConfig enabled = loader.parse("{\"version\":1,\"enabled\":true}");
    private final LiteFlowIndex index = new LiteFlowIndex(Collections.singletonList(
            new LiteFlowIndex.Row(LiteFlowIndex.Kind.ENTRY, "methodHash:a", "chain:a", "evidence")));

    private LiteFlowSnapshotManager.Result managed() {
        return new LiteFlowSnapshotManager.Result(new LiteFlowBuildLifecycle.Result(
                LiteFlowBuildLifecycle.Status.PARTIAL, index, 1, Collections.singletonList("PROJECT_DIAG")), "MEMORY");
    }

    private Map<String, Object> graph(boolean fused, String... diagnostics) {
        return LineageService.map("warnings", new ArrayList<>(Arrays.asList("native warning", "LITEFLOW_INDEX: project")),
                "upstream", LineageService.map("edges", Collections.emptyList()),
                "downstream", LineageService.map("edges", fused ? Collections.singletonList(LineageService.map("frameworkBoundary", true)) : Collections.emptyList(),
                        "liteflowQueryDiagnostics", Arrays.asList(diagnostics)));
    }

    private Object field(Map<String, Object> result, String key) {
        return ((Map<?, ?>) result.get("liteflow")).get(key);
    }

    @Test
    void timingDistinguishesFallbackAndDisabled() {
        Map<String, Object> result = LiteFlowHttpQuery.run(enabled, this::managed,
                () -> graph(false), i -> graph(true, "PATH_LIMIT"), () -> null, e -> {
                });
        Map<?, ?> timing = (Map<?, ?>) field(result, "timing");
        assertEquals(true, timing.get("fusedAttempted"));
        assertEquals(true, timing.get("nativeAttempted"));
        for (String key : Arrays.asList("fusedMs", "nativeMs", "orchestrationMs"))
            assertTrue(((Number) timing.get(key)).longValue() >= 0);
        result = LiteFlowHttpQuery.run(loader.parse("{\"version\":1}"), this::managed,
                () -> graph(false), i -> graph(true), () -> null, e -> {
                });
        timing = (Map<?, ?>) field(result, "timing");
        assertEquals(false, timing.get("fusedAttempted"));
        assertEquals(true, timing.get("nativeAttempted"));
    }

    @Test
    void disabledAndInvalidNeverAcquire() {
        for (String json : Arrays.asList("{\"version\":1}", "{\"version\":999}")) {
            LiteFlowConfig config = loader.parse(json);
            Map<String, Object> result = LiteFlowHttpQuery.run(config, () -> {
                throw new AssertionError();
            }, () -> graph(false), i -> {
                throw new AssertionError();
            }, () -> null, e -> {
            });
            assertEquals("LF05-04B-FIX-v4", field(result, "indexVersion"));
            assertEquals("NATIVE", field(result, "queryMode"));
            assertEquals(config.status.name(), field(result, "status"));
            assertEquals(false, result.get("liteflowEnabled"));
        }
    }

    @Test
    void fusedAndNativeWithoutBoundary() {
        for (boolean fused : new boolean[]{true, false}) {
            Map<String, Object> result = LiteFlowHttpQuery.run(enabled, this::managed, () -> {
                throw new AssertionError();
            }, i -> graph(fused), () -> null, e -> {
            });
            assertEquals("LF05-04B-FIX-v4", field(result, "indexVersion"));
            assertEquals(fused ? "FUSED" : "NATIVE", field(result, "queryMode"));
            assertEquals("PARTIAL", field(result, "status"));
            assertEquals("MEMORY", field(result, "source"));
            assertEquals(Collections.singletonList("PROJECT_DIAG"), field(result, "projectDiagnostics"));
            assertEquals(Collections.singletonList("native warning"), result.get("warnings"));
        }
    }

    @Test
    void failureAndStaleAndTraversalDiagnosticsFallback() {
        for (int scenario = 0; scenario < 4; scenario++) {
            final int n = scenario;
            AtomicInteger nativeCalls = new AtomicInteger(), checks = new AtomicInteger();
            Map<String, Object> result = LiteFlowHttpQuery.run(enabled, () -> {
                        if (n == 0) throw new IllegalStateException();
                        return managed();
                    },
                    () -> {
                        nativeCalls.incrementAndGet();
                        return graph(false);
                    }, i -> {
                        if (n == 1) throw new IllegalStateException();
                        return n == 2 ? graph(true, "PATH_LIMIT") : graph(true);
                    },
                    () -> {
                        if (n == 3 && checks.incrementAndGet() == 2) throw new IllegalStateException();
                        return null;
                    }, e -> {
                    });
            assertEquals(1, nativeCalls.get());
            assertEquals("FALLBACK", field(result, "queryMode"));
            assertFalse(((List<?>) field(result, "queryDiagnostics")).isEmpty());
            assertTrue(((List<?>) ((Map<?, ?>) result.get("downstream")).get("edges")).isEmpty());
        }
    }

    @Test
    void nativeFailurePropagates() {
        assertThrows(IllegalStateException.class, () -> LiteFlowHttpQuery.run(enabled, () -> {
                    throw new IllegalStateException();
                },
                () -> {
                    throw new IllegalStateException("native");
                }, i -> graph(true), () -> null, e -> {
                }));
    }
}
