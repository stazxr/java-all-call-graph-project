package com.github.adrninistrator.jacgserver.lineage.config;

import com.fasterxml.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.*;

class LineageVisualConfigServiceTest {
    private final LineageVisualConfigService service = new LineageVisualConfigService();
    @TempDir
    Path dir;

    @Test
    void defaultsAndIsolation() throws Exception {
        Path a = Files.createDirectory(dir.resolve("a")), b = Files.createDirectory(dir.resolve("b"));
        assertEquals(service.defaults(), service.read(a));
        service.save(a, service.defaults());
        assertTrue(Files.exists(a.resolve(LineageVisualConfigService.FILE_NAME)));
        ObjectNode custom = service.read(a).put("scanMode", "CUSTOM").put("nestedJarPrefix", "order-");
        service.save(a, custom);
        service.save(b, service.read(a));
        service.save(b, service.defaults());
        assertEquals(custom, service.read(a));
        assertEquals(service.defaults(), service.read(b));
    }

    @Test
    void invalidSavePreservesFile() throws Exception {
        service.save(dir, service.defaults());
        assertThrows(IllegalArgumentException.class, () -> service.save(dir, service.defaults().put("dialect", "INVALID")));
        assertThrows(IllegalArgumentException.class, () -> service.save(dir, service.defaults().put("scanMode", "CUSTOM")));
        assertThrows(IllegalArgumentException.class, () -> service.save(dir, service.defaults().put("resourcesMode", "CUSTOM").put("resourcesCustom", "../outside")));
        assertEquals(service.defaults(), service.read(dir));
    }

    @Test
    void variantLimitValidation() throws Exception {
        assertEquals(64, service.read(dir).path("maxSqlVariants").asInt());
        service.save(dir, service.defaults().put("maxSqlVariants", 128));
        for (int invalid : new int[]{0, -1, 513})
            assertThrows(IllegalArgumentException.class, () -> service.save(dir, service.defaults().put("maxSqlVariants", invalid)));
        assertThrows(IllegalArgumentException.class, () -> service.save(dir, service.defaults().put("maxSqlVariants", "128")));
        assertThrows(IllegalArgumentException.class, () -> service.save(dir, service.defaults().put("maxSqlVariants", 1.5)));
        assertEquals(128, service.read(dir).path("maxSqlVariants").asInt());
    }

    @Test
    void legacyPrefix() throws Exception {
        Files.write(dir.resolve(LineageVisualConfigService.FILE_NAME), "{\"nestedJarPrefix\":\"order-\"}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertEquals("CUSTOM", service.read(dir).path("scanMode").asText());
    }
}
