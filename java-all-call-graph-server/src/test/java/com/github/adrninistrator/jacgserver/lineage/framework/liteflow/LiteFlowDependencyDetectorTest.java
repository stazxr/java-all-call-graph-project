package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowDependencyDetectorTest {
    @Test
    void dependencyStates() throws Exception {
        Path p = Files.createTempFile("lf-detect", ".jar");
        try {
            for (String name : Arrays.asList("BOOT-INF/lib/liteflow-core-2.13.2.jar", "demo/Test.class", "com/yomahub/liteflow/core/FlowExecutor.class")) {
                try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(p))) {
                    out.putNextEntry(new ZipEntry(name));
                    out.closeEntry();
                }
                assertEquals(name.startsWith("demo/") ? "NOT_DETECTED" : "DETECTED", LiteFlowDependencyDetector.detect(Collections.singletonList(p.toString())).get("status"));
            }
            assertEquals("UNKNOWN", LiteFlowDependencyDetector.detect(Collections.emptyList()).get("status"));
        } finally {
            Files.deleteIfExists(p);
        }
    }
}
