package com.github.adrninistrator.jacgserver.lineage.resource;

import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ResourceRuleConfigAcceptanceTest {
    @Test
    void loadsProjectScopedRulesAndMatchesExactSignature() throws Exception {
        Path dir = Files.createTempDirectory("lineage-rules-");
        try {
            String json = "{\"version\":\"1\",\"rules\":[{\"id\":\"tdmq-send\",\"type\":\"MQ\",\"owner\":\"demo.Client\",\"method\":\"send\",\"signature\":\"demo.Client:send(java.lang.String,java.lang.Object)\",\"operation\":\"SEND\",\"resourceArg\":1}]}";
            Files.write(dir.resolve(ResourceRuleConfigLoader.FILE_NAME), json.getBytes("UTF-8"));
            ResourceRule rule = new ResourceRuleConfigLoader().load(dir.toString()).rules(ResourceType.MQ).get(0);
            ResourceCall hit = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, "demo.Service:run()", "demo.Client:send(java.lang.String,java.lang.Object)", 3, 20, Collections.singletonList(3));
            ResourceCall miss = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, "demo.Service:run()", "demo.Client:send(int)", 4, 21, Collections.singletonList(4));
            assertTrue(rule.matches(hit));
            assertFalse(rule.matches(miss));
        } finally {
            Files.deleteIfExists(dir.resolve(ResourceRuleConfigLoader.FILE_NAME));
            Files.deleteIfExists(dir);
        }
    }

    @Test
    void missingFileIsEmptyConfig() throws Exception {
        Path dir = Files.createTempDirectory("lineage-rules-empty-");
        try {
            assertTrue(new ResourceRuleConfigLoader().load(dir.toString()).rules.isEmpty());
        } finally {
            Files.deleteIfExists(dir);
        }
    }

    @Test
    void rejectsUnsupportedType() throws Exception {
        Path dir = Files.createTempDirectory("lineage-rules-invalid-");
        try {
            Files.write(dir.resolve(ResourceRuleConfigLoader.FILE_NAME), "{\"rules\":[{\"id\":\"bad\",\"type\":\"FEIGN\",\"owner\":\"demo.Client\",\"method\":\"send\",\"operation\":\"SEND\"}]}".getBytes("UTF-8"));
            assertThrows(IllegalArgumentException.class, () -> new ResourceRuleConfigLoader().load(dir.toString()));
        } finally {
            Files.deleteIfExists(dir.resolve(ResourceRuleConfigLoader.FILE_NAME));
            Files.deleteIfExists(dir);
        }
    }

    @Test
    void ruleDetectorUsesResolverAndKeepsAmbiguousValuesUnresolved() {
        ResourceRule rule = new ResourceRule("send", ResourceType.MQ, "demo.Client", "send", "demo.Client:send(java.lang.String)", "SEND", 1);
        ResourceCall call = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, "demo.Service:run()", "demo.Client:send(java.lang.String)", 9, 10, Collections.singletonList(9));
        RuleResourceDetector detector = new RuleResourceDetector(ResourceType.MQ, Collections.singletonList(rule), (c, p) -> {
            ResourceArgumentResolver.Resolution r = new ResourceArgumentResolver.Resolution();
            r.values.add("orders");
            return r;
        });
        ResourceEvidence evidence = detector.detect(call).get(0);
        assertEquals(ResourceEvidence.ResolveStatus.RESOLVED, evidence.resourceResolveStatus);
        assertEquals("orders", evidence.resourceName);
        RuleResourceDetector ambiguous = new RuleResourceDetector(ResourceType.MQ, Collections.singletonList(rule), (c, p) -> {
            ResourceArgumentResolver.Resolution r = new ResourceArgumentResolver.Resolution();
            r.values.add("orders");
            r.values.add("payments");
            return r;
        });
        assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED, ambiguous.detect(call).get(0).resourceResolveStatus);
    }

    @Test
    void fourTypesAndLegacyAliasesAreExplicitOnly() {
        for (String raw : Arrays.asList("FTP", "MQ", "REDIS", "JVM_CACHE", "TDMQ", "CRS")) {
            String json = "{\"rules\":[{\"id\":\"r\",\"type\":\"" + raw + "\",\"owner\":\"demo.Client\",\"method\":\"send\",\"operation\":\"WRITE\",\"resourceArg\":1}]}";
            ResourceRule rule = new ResourceRuleConfigLoader().parse(json).rules.get(0);
            ResourceType type = ResourceType.valueOf(raw.equals("TDMQ") ? "MQ" : raw.equals("CRS") ? "REDIS" : raw);
            assertEquals(type, rule.type);
            ResourceCall call = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, "demo.Service:run()", "demo.Client:send(java.lang.String)", 1, 1, Collections.singletonList(1));
            assertFalse(new RuleResourceDetector(type, Collections.emptyList()).matches(call));
            assertTrue(new RuleResourceDetector(type, Collections.singletonList(rule)).matches(call));
        }
    }
}
