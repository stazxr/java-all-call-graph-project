package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;

import java.util.*;
import java.util.concurrent.Callable;
import java.util.function.*;

/**
 * HTTP-only policy: never publish a failed or stale fused result.
 */
final class LiteFlowHttpQuery {
    static Map<String, Object> run(LiteFlowConfig config,
                                   Callable<LiteFlowSnapshotManager.Result> acquire,
                                   Supplier<Map<String, Object>> nativeQuery,
                                   Function<LiteFlowIndex, Map<String, Object>> fusedQuery,
                                   Callable<Void> verify, Consumer<Exception> log) {
        String status = config.status.name(), source = "NONE", mode = "NATIVE";
        int rows = 0;
        List<Map<String, Object>> orchestration = Collections.emptyList();
        List<String> projectDiagnostics = new ArrayList<>(config.diagnostics);
        List<String> queryDiagnostics = new ArrayList<>();
        Map<String, Object> result = null;
        long indexMillis = 0, fusedMillis = 0, orchestrationMillis = 0, nativeMillis = 0;
        boolean fusedAttempted = false, nativeAttempted = false;
        if (config.enabled) {
            try {
                LiteFlowSnapshotManager.Result managed;
                long stage = System.nanoTime();
                try {
                    managed = acquire.call();
                } finally {
                    indexMillis = elapsed(stage);
                }
                status = managed.build.status.name();
                source = managed.source;
                projectDiagnostics = new ArrayList<>(managed.build.diagnostics);
                LiteFlowIndex index = managed.build.index;
                if (index == null) {
                    mode = "FALLBACK";
                    queryDiagnostics.add("LITEFLOW_INDEX_UNAVAILABLE");
                } else {
                    rows = index.rows.size();
                    verify.call();
                    Map<String, Object> candidate;
                    fusedAttempted = true;
                    stage = System.nanoTime();
                    try {
                        candidate = fusedQuery.apply(index);
                    } finally {
                        fusedMillis = elapsed(stage);
                    }
                    verify.call();
                    collect(candidate, "upstream", queryDiagnostics);
                    collect(candidate, "downstream", queryDiagnostics);
                    // Invalid graph evidence or traversal limits can omit native paths.
                    // Prefer a fresh native graph rather than publish an incomplete splice.
                    if (!queryDiagnostics.isEmpty()) {
                        mode = "FALLBACK";
                        queryDiagnostics.add("LITEFLOW_TRAVERSAL_DIAGNOSTICS");
                    } else {
                        List<Map<String, Object>> candidateOrchestration;
                        stage = System.nanoTime();
                        try {
                            candidateOrchestration = LiteFlowOrchestration.forQuery(index, candidate);
                        } finally {
                            orchestrationMillis = elapsed(stage);
                        }
                        verify.call();
                        orchestration = candidateOrchestration;
                        result = candidate;
                        mode = boundary(candidate, "upstream") || boundary(candidate, "downstream") ? "FUSED" : "NATIVE";
                    }
                }
            } catch (Exception e) {
                log.accept(e);
                mode = "FALLBACK";
                queryDiagnostics.add("LITEFLOW_QUERY_FAILED: " + e.getClass().getSimpleName());
                if ("ENABLED".equals(status)) status = "FAILED";
            }
        }
        // Outside the catch: native failures must propagate, not masquerade as success.
        if (result == null) {
            nativeAttempted = true;
            long stage = System.nanoTime();
            result = nativeQuery.get();
            nativeMillis = elapsed(stage);
        }
        if (config.enabled || config.status == LiteFlowConfig.Status.INVALID) {
            Object warnings = result.get("warnings");
            List<Object> clean = new ArrayList<>();
            if (warnings instanceof List<?>) for (Object w : (List<?>) warnings)
                if (!(w instanceof String) || !((String) w).startsWith("LITEFLOW_INDEX: ")) clean.add(w);
            if ("FALLBACK".equals(mode)) clean.add("LITEFLOW_FALLBACK: native Java graph returned");
            result.put("warnings", clean);
        }
        result.put("liteflowEnabled", config.enabled);
        result.put("liteflow", LineageService.map("indexVersion", LiteFlowIndexVersion.VALUE, "status", status, "source", source, "rows", rows,
                "indexMillis", indexMillis, "queryMode", mode, "projectDiagnostics", projectDiagnostics,
                "queryDiagnostics", queryDiagnostics, "orchestrationVersion", 1,
                "orchestration", orchestration, "timing", LineageService.map(
                        "fusedAttempted", fusedAttempted, "fusedMs", fusedMillis,
                        "orchestrationMs", orchestrationMillis, "nativeAttempted", nativeAttempted, "nativeMs", nativeMillis)));
        return result;
    }

    private static long elapsed(long start) {
        return (System.nanoTime() - start) / 1000000L;
    }

    private static void collect(Map<String, Object> result, String direction, List<String> diagnostics) {
        Object graph = result.get(direction);
        if (!(graph instanceof Map)) return;
        Object values = ((Map<?, ?>) graph).get("liteflowQueryDiagnostics");
        if (values instanceof List<?>) for (Object value : (List<?>) values) diagnostics.add(direction + ": " + value);
    }

    private static boolean boundary(Map<String, Object> result, String direction) {
        Object graph = result.get(direction);
        if (!(graph instanceof Map)) return false;
        Object edges = ((Map<?, ?>) graph).get("edges");
        if (edges instanceof List<?>) for (Object edge : (List<?>) edges)
            if (edge instanceof Map && Boolean.TRUE.equals(((Map<?, ?>) edge).get("frameworkBoundary"))) return true;
        return false;
    }
}
