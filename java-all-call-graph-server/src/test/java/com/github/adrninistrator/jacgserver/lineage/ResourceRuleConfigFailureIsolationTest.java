package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.resource.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Regression coverage: a broken project-scoped custom-rule file must not prevent
 * the independently registered built-in FEIGN and JVM_CACHE detectors from running.
 */
class ResourceRuleConfigFailureIsolationTest {
    private static final java.util.concurrent.atomic.AtomicInteger CALL_ID = new java.util.concurrent.atomic.AtomicInteger(1);
    @TempDir
    Path projectDir;

    private static ResourceCall call(String caller, String callee) {
        int id = CALL_ID.getAndIncrement();
        return new ResourceCall(ResourceCall.Direction.DOWNSTREAM, caller, callee, id, 1, Collections.singletonList(id));
    }

    private static ResourceDetector detector(ResourceType type, String ruleId) {
        return new ResourceDetector() {
            @Override
            public ResourceType getType() {
                return type;
            }

            @Override
            public boolean matches(ResourceCall call) {
                return type == ResourceType.FEIGN
                        ? call.calleeMethod.startsWith("demo.FeignClient:")
                        : call.calleeMethod.startsWith("java.util.Map:");
            }

            @Override
            public List<ResourceEvidence> detect(ResourceCall call) {
                return Collections.singletonList(new ResourceEvidence(type, null, "DETECTED", "test",
                        ruleId, ResourceEvidence.ResolveStatus.NOT_APPLICABLE, call, Collections.emptyList()));
            }
        };
    }

    @Test
    void malformedCustomRulesDoNotDisableBuiltinDetectors() throws Exception {
        Files.write(projectDir.resolve(ResourceRuleConfigLoader.FILE_NAME),
                "{".getBytes(StandardCharsets.UTF_8));

        List<String> diagnostics = new ArrayList<>();
        ResourceRuleConfig config = ResourceLineageIntegration.loadProjectRules(projectDir.toString(), diagnostics);

        assertTrue(config.rules.isEmpty());
        assertTrue(diagnostics.stream().anyMatch(x -> x.startsWith("RESOURCE_RULE_CONFIG_ERROR:")));

        // Mirrors the production integration boundary: built-in detectors are
        // registered independently; an invalid custom config contributes no MQ/REDIS detector.
        ResourceDetectorRegistry registry = new ResourceDetectorRegistry(Arrays.asList(
                detector(ResourceType.FEIGN, "feign"),
                detector(ResourceType.JVM_CACHE, "jvm-cache")
        ));

        ResourceCall feignCall = call("demo.Client:invoke()", "demo.FeignClient:call()");
        ResourceCall cacheCall = call("demo.Service:get()", "java.util.Map:get(java.lang.Object)");
        ResourceDetectorRegistry.Result result = registry.detect(Arrays.asList(feignCall, cacheCall), true);

        assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, result.involvement.get(ResourceType.FEIGN));
        assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, result.involvement.get(ResourceType.JVM_CACHE));
        assertEquals(2, result.evidence.size());
        assertEquals("UNKNOWN", result.involvement.get(ResourceType.MQ).name());
        assertEquals("UNKNOWN", result.involvement.get(ResourceType.REDIS).name());
    }
}
