package com.github.adrninistrator.jacgserver.lineage.resource;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.*;

class ResourceRuleConfigServiceTest {
    @TempDir
    Path dir;

    @Test
    void defaultAndInvalidSavePreservesFile() throws Exception {
        ResourceRuleConfigService service = new ResourceRuleConfigService();
        String path = dir.toString();
        assertEquals(ResourceRuleConfigService.DEFAULT_JSON, service.read(path));
        service.save(path, service.read(path));
        assertTrue(Files.exists(dir.resolve(ResourceRuleConfigLoader.FILE_NAME)));
        assertThrows(IllegalArgumentException.class, () -> service.save(path, "{\"rules\":false}"));
        assertEquals(ResourceRuleConfigService.DEFAULT_JSON, service.read(path));
        assertTrue(new ResourceRuleConfigLoader().load(path).rules.isEmpty());
    }

    @Test
    void copiesAreIndependent() throws Exception {
        ResourceRuleConfigService service = new ResourceRuleConfigService();
        Path a = Files.createDirectory(dir.resolve("a")), b = Files.createDirectory(dir.resolve("b"));
        String json = "{\"rules\":[{\"id\":\"r\",\"type\":\"REDIS\",\"owner\":\"demo.Client\",\"method\":\"get\",\"operation\":\"READ\",\"resourceArg\":1}]}";
        service.save(a.toString(), json);
        service.save(b.toString(), service.read(a.toString()));
        service.save(b.toString(), ResourceRuleConfigService.DEFAULT_JSON);
        assertEquals(json, service.read(a.toString()));
        assertThrows(IllegalArgumentException.class, () -> service.save(a.toString(), json.replace(":1", ":1.5")));
    }
}
