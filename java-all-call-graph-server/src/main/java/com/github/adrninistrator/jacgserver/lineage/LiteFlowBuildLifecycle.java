package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;

import java.util.*;
import java.util.concurrent.Callable;

/**
 * One event build, isolated from the native analysis result. No query-time build.
 */
final class LiteFlowBuildLifecycle {
    static Result build(LiteFlowConfig config, Callable<LiteFlowIndex> builder, Callable<Void> verify) {
        long start = System.nanoTime();
        if (!config.enabled) return new Result(Status.valueOf(config.status.name()), null, 0, config.diagnostics);
        try {
            LiteFlowIndex index = Objects.requireNonNull(builder.call());
            verify.call();
            List<String> diagnostics = new ArrayList<>();
            for (LiteFlowIndex.Row row : index.rows)
                if (row.kind == LiteFlowIndex.Kind.DIAGNOSTIC) diagnostics.add(row.evidence);
            if (index.rows.stream().noneMatch(r -> r.kind == LiteFlowIndex.Kind.ENTRY))
                diagnostics.add("NO_RESOLVED_ENTRY");
            return new Result(diagnostics.isEmpty() ? Status.SUCCESS : Status.PARTIAL, index, elapsed(start), diagnostics);
        } catch (Exception e) {
            return new Result(Status.FAILED, null, elapsed(start), Collections.singletonList(e.getClass().getSimpleName() + ": " + e.getMessage()));
        }
    }

    private static long elapsed(long start) {
        return (System.nanoTime() - start) / 1000000L;
    }

    enum Status {MISSING, DISABLED, INVALID, SUCCESS, PARTIAL, FAILED}

    static final class Result {
        final Status status;
        final LiteFlowIndex index;
        final long millis;
        final List<String> diagnostics;

        Result(Status status, LiteFlowIndex index, long millis, List<String> diagnostics) {
            this.status = status;
            this.index = index;
            this.millis = millis;
            this.diagnostics = Collections.unmodifiableList(new ArrayList<>(diagnostics));
        }
    }
}
