package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;

import java.util.*;
import java.util.concurrent.Callable;

/**
 * Single-process publication and bounded, lazy-restored cache.
 */
final class LiteFlowSnapshotManager {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger(LiteFlowSnapshotManager.class);
    private static final long TTL = 15L * 60 * 1000000000L;
    private final LiteFlowIndexRepository repository;
    private final Map<String, Cached> cache = new LinkedHashMap<>(4, .75f, true);
    private boolean initialized;

    LiteFlowSnapshotManager(LiteFlowIndexRepository repository) {
        this.repository = repository;
    }

    private void init() throws Exception {
        if (!initialized) {
            repository.initialize();
            initialized = true;
        }
    }

    synchronized Result ensure(String project, String batch, String fingerprint, LiteFlowConfig config,
                               Callable<LiteFlowIndex> builder, Callable<Void> verify) throws Exception {
        cache.values().removeIf(c -> System.nanoTime() - c.touched >= TTL);
        if (!config.enabled) {
            cache.remove(project);
            // Invalid/disabled configurations must not expose any cached index.
            return new Result(LiteFlowBuildLifecycle.build(config, builder, verify), "NONE");
        }
        verify.call();
        Cached c = cache.get(project);
        if (c != null && c.batch.equals(batch) && c.fingerprint.equals(fingerprint)) {
            verify.call();
            c.touched = System.nanoTime();
            return new Result(LiteFlowBuildLifecycle.build(config, () -> c.index, verify), "MEMORY");
        }
        cache.remove(project);
        init();
        Optional<LiteFlowIndex> stored = repository.load(project, batch, fingerprint);
        LiteFlowBuildLifecycle.Result result = LiteFlowBuildLifecycle.build(config,
                () -> stored.isPresent() ? stored.get() : builder.call(), verify);
        if (!stored.isPresent()) {
            LOG.info("LiteFlow index build version={} projectId={} execId={} status={} rows={} diagnostics={} millis={}",
                    LiteFlowIndexVersion.VALUE, project, batch, result.status,
                    result.index == null ? 0 : result.index.rows.size(), result.diagnostics.size(), result.millis);
        }
        if (result.index == null) return new Result(result, "NONE");
        verify.call();
        if (!stored.isPresent()) repository.save(project, batch, fingerprint, result.index);
        verify.call();
        repository.retain(project, batch, fingerprint);
        verify.call();
        cache.put(project, new Cached(batch, fingerprint, result.index));
        while (cache.size() > 2) cache.remove(cache.keySet().iterator().next());
        return new Result(result, stored.isPresent() ? "DATABASE" : "BUILD");
    }

    synchronized void deleteProject(String project) throws Exception {
        cache.remove(project);
        init();
        repository.deleteProject(project);
    }

    private static final class Cached {
        final String batch, fingerprint;
        final LiteFlowIndex index;
        long touched = System.nanoTime();

        Cached(String b, String f, LiteFlowIndex i) {
            batch = b;
            fingerprint = f;
            index = i;
        }
    }

    static final class Result {
        final LiteFlowBuildLifecycle.Result build;
        final String source;

        Result(LiteFlowBuildLifecycle.Result b, String s) {
            build = b;
            source = s;
        }
    }
}
