package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowProjectSettingsTest {
    private final LiteFlowProjectSettings settings = new LiteFlowProjectSettings();
    @TempDir
    Path dir;

    private ObjectNode input(Map<String, Object> old, String content) {
        return new ObjectMapper().createObjectNode().put("status", (String) old.get("status")).put("original", (String) old.get("content")).put("content", content);
    }

    @Test
    void saveAndRejectInvalid() throws Exception {
        Map<String, Object> old = settings.read(dir);
        assertEquals("MISSING", old.get("status"));
        String enabled = "{\"version\":1,\"enabled\":true}";
        Map<String, Object> saved = settings.save(dir, input(old, enabled));
        assertEquals("ENABLED", saved.get("status"));
        assertThrows(IllegalArgumentException.class, () -> settings.save(dir, input(saved, "{\"version\":2}")));
        assertThrows(IllegalStateException.class, () -> settings.save(dir, input(old, enabled)));
        assertEquals(enabled, settings.read(dir).get("content"));
        assertEquals("DISABLED", settings.save(dir, input(saved, "{\"version\":1,\"enabled\":false}")).get("status"));
    }

    @Test
    void isolatedProjects() throws Exception {
        Path other = Files.createDirectory(dir.resolve("other"));
        settings.save(dir, input(settings.read(dir), "{\"version\":1,\"enabled\":true}"));
        assertEquals("MISSING", settings.read(other).get("status"));
    }
}
