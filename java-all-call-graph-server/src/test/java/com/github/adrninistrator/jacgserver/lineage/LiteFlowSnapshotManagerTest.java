package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowSnapshotManagerTest {
    @TempDir
    Path dir;

    @Test
    void versionUpgradeRebuildsInsteadOfRestoringOldDiagnostics() throws Exception {
        LiteFlowConfig cfg = new LiteFlowConfigLoader().parse("{\"version\":1,\"enabled\":true}");
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:lf54fix_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        LiteFlowIndexRepository repo = new LiteFlowIndexRepository(ds);
        LiteFlowIndex.Row entry = new LiteFlowIndex.Row(LiteFlowIndex.Kind.ENTRY, "methodHash:a", "chain:a", "evidence");
        LiteFlowIndex old = new LiteFlowIndex(Arrays.asList(entry, new LiteFlowIndex.Row(
                LiteFlowIndex.Kind.DIAGNOSTIC, "a", "b", "CLASS_METADATA_MISSING: " + LiteFlowComponentResolver.FOR)));
        LiteFlowIndex fresh = new LiteFlowIndex(Collections.singletonList(entry));
        LiteFlowSnapshotManager manager = new LiteFlowSnapshotManager(repo);
        assertEquals("BUILD", manager.ensure("p", "b", "LF05-04B-v3", cfg, () -> old, () -> null).source);
        LiteFlowSnapshotManager restarted = new LiteFlowSnapshotManager(new LiteFlowIndexRepository(ds));
        LiteFlowSnapshotManager.Result result = restarted.ensure("p", "b", LiteFlowIndexVersion.VALUE, cfg, () -> fresh, () -> null);
        assertEquals("BUILD", result.source);
        assertTrue(result.build.diagnostics.isEmpty());
        assertFalse(repo.load("p", "b", "LF05-04B-v3").isPresent());
        assertEquals("MEMORY", restarted.ensure("p", "b", LiteFlowIndexVersion.VALUE, cfg, () -> {
            throw new AssertionError();
        }, () -> null).source);
        assertEquals("DATABASE", new LiteFlowSnapshotManager(new LiteFlowIndexRepository(ds)).ensure("p", "b", LiteFlowIndexVersion.VALUE, cfg, () -> {
            throw new AssertionError();
        }, () -> null).source);
    }

    @Test
    void buildRestoreInvalidateAndDelete() throws Exception {
        Files.write(dir.resolve("lineage-liteflow.json"), "{\"version\":1,\"enabled\":true}".getBytes(StandardCharsets.UTF_8));
        LiteFlowConfig cfg = new LiteFlowConfigLoader().load(dir.toString());
        assertTrue(cfg.enabled);
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:lf53_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        LiteFlowIndexRepository repo = new LiteFlowIndexRepository(ds);
        LiteFlowSnapshotManager manager = new LiteFlowSnapshotManager(repo);
        LiteFlowIndex index = new LiteFlowIndex(Arrays.asList(
                new LiteFlowIndex.Row(LiteFlowIndex.Kind.ENTRY, "methodHash:a", "chain:a", "[1] | a | demo.Flow:execute()"),
                new LiteFlowIndex.Row(LiteFlowIndex.Kind.DIAGNOSTIC, "a", "b", "TEST_DIAGNOSTIC")));
        AtomicInteger builds = new AtomicInteger();
        java.util.concurrent.Callable<LiteFlowIndex> builder = () -> {
            builds.incrementAndGet();
            return index;
        };
        assertEquals("BUILD", manager.ensure("p", "b", "f", cfg, builder, () -> null).source);
        assertEquals("MEMORY", manager.ensure("p", "b", "f", cfg, builder, () -> null).source);
        LiteFlowSnapshotManager restored = new LiteFlowSnapshotManager(new LiteFlowIndexRepository(ds));
        LiteFlowSnapshotManager.Result result = restored.ensure("p", "b", "f", cfg, builder, () -> null);
        assertEquals("DATABASE", result.source);
        assertEquals(index.rows, result.build.index.rows);
        assertEquals(LiteFlowBuildLifecycle.Status.PARTIAL, result.build.status);
        assertEquals(1, builds.get());
        assertEquals("BUILD", restored.ensure("q", "b", "f", cfg, builder, () -> null).source);
        assertEquals("BUILD", restored.ensure("p", "b", "f2", cfg, builder, () -> null).source);
        assertFalse(repo.load("p", "b", "f").isPresent());
        assertEquals("BUILD", restored.ensure("p", "b2", "f2", cfg, builder, () -> null).source);
        assertFalse(repo.load("p", "b", "f2").isPresent());
        assertTrue(repo.load("q", "b", "f").isPresent());
        assertThrows(IllegalStateException.class, () -> restored.ensure("p", "b2", "f2", cfg, builder, () -> {
            throw new IllegalStateException("stale");
        }));
        Files.write(dir.resolve("lineage-liteflow.json"), "{\"version\":1,\"enabled\":false}".getBytes(StandardCharsets.UTF_8));
        LiteFlowConfig disabled = new LiteFlowConfigLoader().load(dir.toString());
        assertEquals("NONE", restored.ensure("p", "b2", "f2", disabled, () -> {
            throw new AssertionError();
        }, () -> null).source);
        restored.deleteProject("p");
        assertFalse(repo.load("p", "b2", "f2").isPresent());
        assertTrue(repo.load("q", "b", "f").isPresent());
    }
}
