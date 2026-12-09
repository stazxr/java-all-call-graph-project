package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowConfigLoaderTest {
    private static final String VALID = "{\"version\":1,\"enabled\":true,\"executionRules\":[{\"owner\":\"demo.Base\",\"method\":\"execute\",\"signature\":\"demo.Base:execute(java.lang.String,java.lang.Object)\",\"chainIdArg\":1}],\"componentRules\":[{\"baseClass\":\"demo.Action\",\"entryMethod\":\"execute()\"}]}";
    private final LiteFlowConfigLoader loader = new LiteFlowConfigLoader();
    @TempDir
    Path temp;

    @Test
    void projectIsolationAndFingerprint() throws Exception {
        Path a = Files.createDirectory(temp.resolve("a")), b = Files.createDirectory(temp.resolve("b"));
        Path template = Files.createDirectories(a.resolve("templates/default_template_4ee"));
        assertEquals(LiteFlowConfig.Status.MISSING, loader.load(a.toString()).status);
        Files.write(a.resolve(LiteFlowConfigLoader.FILE_NAME), VALID.getBytes(StandardCharsets.UTF_8));
        LiteFlowConfig c = loader.load(template.toString());
        assertTrue(c.enabled);
        assertEquals(1, c.executionRules.get(0).chainIdArg);
        assertEquals("execute()", c.componentRules.get(0).signature);
        assertEquals(64, c.fingerprint.length());
        assertEquals(c.fingerprint, loader.load(a.toString()).fingerprint);
        assertNotEquals(c.fingerprint, loader.parse(VALID + " ").fingerprint);
        assertFalse(loader.load(b.toString()).enabled);
        assertThrows(UnsupportedOperationException.class, () -> c.executionRules.clear());
    }

    @Test
    void defaultAndInvalid() {
        assertEquals(LiteFlowConfig.Status.DISABLED, loader.parse("{\"version\":1}").status);
        assertTrue(loader.parse("{\"version\":\"1\",\"enabled\":true}").enabled);
        for (String bad : new String[]{"{}", "null", "{", VALID + "{}", VALID.replace("true", "\"true\""),
                VALID.replace("\"version\":1", "\"version\":2"), VALID.replace("\"enabled\":true", "\"enabled\":true,\"enabled\":false"),
                VALID.replace("\"chainIdArg\":1", "\"chainIdArg\":3"), VALID.replace("\"chainIdArg\":1", "\"chainIdArg\":0"),
                VALID.replace("\"chainIdArg\":1", "\"chainIdArg\":1.5"), VALID.replace("execute()", "execute"),
                VALID.replace("demo.Base:execute", "demo.Other:execute"), VALID.replace("\"enabled\"", "\"enabeld\"")}) {
            LiteFlowConfig c = loader.parse(bad);
            assertEquals(LiteFlowConfig.Status.INVALID, c.status, bad);
            assertFalse(c.enabled);
            assertFalse(c.diagnostics.isEmpty());
            assertTrue(c.executionRules.isEmpty());
        }
    }

    @Test
    void conflicts() {
        String prefix = "{\"version\":1,\"enabled\":true,\"executionRules\":[";
        String first = "{\"owner\":\"demo.Base\",\"method\":\"execute\",\"chainIdArg\":1}";
        assertEquals(1, loader.parse(prefix + first + "," + first + "]}").executionRules.size());
        assertEquals(LiteFlowConfig.Status.INVALID, loader.parse(prefix + first + "," + first.replace(":1}", ":2}") + "]}").status);
        assertEquals(LiteFlowConfig.Status.INVALID, loader.parse(prefix + first.replace("demo.Base", "com.yomahub.liteflow.core.FlowExecutor").replace("execute", "execute2Resp").replace(":1}", ":2}") + "]}").status);
        assertEquals(LiteFlowConfig.Status.INVALID, loader.parse("{\"version\":1,\"componentRules\":[{\"baseClass\":\"demo.Action\",\"entryMethod\":\"execute()\"},{\"baseClass\":\"demo.Action\",\"entryMethod\":\"process()\"}]}").status);
    }

    @Test
    void badFile() throws Exception {
        Path file = temp.resolve(LiteFlowConfigLoader.FILE_NAME);
        Files.createDirectory(file);
        assertEquals(LiteFlowConfig.Status.INVALID, loader.load(temp.toString()).status);
        Files.delete(file);
        Files.write(file, new byte[1024 * 1024 + 1]);
        assertEquals(LiteFlowConfig.Status.INVALID, loader.load(temp.toString()).status);
    }
}
