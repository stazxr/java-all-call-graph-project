package com.github.adrninistrator.jacgserver.lineage.resource;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Locks down the current L1/L2 evidence contract for configured resource rules.
 */
public class ResourceEvidenceOutputContractTest {

    private ResourceCall call(String callee) {
        return new ResourceCall(ResourceCall.Direction.DOWNSTREAM,
                "demo.Service:run()", callee, 11, 42, Collections.singletonList(11));
    }

    private ResourceRule rule(ResourceType type, String operation) {
        return new ResourceRule("rule-1", type, "demo.TdmqClient", "send",
                "demo.TdmqClient:send(java.lang.String)", operation, 1);
    }

    @Test
    public void resolvedEvidenceKeepsResourceAndOperationFields() {
        ResourceCall call = call("demo.TdmqClient:send(java.lang.String)");
        RuleResourceDetector detector = new RuleResourceDetector(ResourceType.TDMQ,
                Collections.singletonList(rule(ResourceType.TDMQ, "SEND")),
                (c, position) -> {
                    ResourceArgumentResolver.Resolution result = new ResourceArgumentResolver.Resolution();
                    result.values.add("orders-topic");
                    return result;
                });

        List<ResourceEvidence> evidence = detector.detect(call);

        assertEquals(1, evidence.size());
        ResourceEvidence row = evidence.get(0);
        assertEquals(ResourceType.TDMQ, row.resourceType);
        assertEquals("orders-topic", row.resourceName);
        assertEquals(ResourceEvidence.ResolveStatus.RESOLVED, row.resourceResolveStatus);
        assertEquals("SEND", row.operation);
        assertEquals("send", row.originalOperation);
        assertEquals("rule-1", row.ruleId);
        assertNotNull(row.matchedRule);
        assertEquals(Integer.valueOf(1), row.matchedRule.resourceArg);
        assertEquals(call.calleeMethod, row.matchedRule.signature);
        assertTrue(row.warnings.isEmpty());
        assertEquals("INVOLVED", row.getInvolvementStatus());
    }

    @Test
    public void unresolvedEvidenceKeepsL1AndDiagnosticWarnings() {
        ResourceCall call = call("demo.TdmqClient:send(java.lang.String)");
        RuleResourceDetector detector = new RuleResourceDetector(ResourceType.TDMQ,
                Collections.singletonList(rule(ResourceType.TDMQ, "SEND")),
                (c, position) -> {
                    ResourceArgumentResolver.Resolution result = new ResourceArgumentResolver.Resolution();
                    result.warnings.add("ARG_SOURCE_MISSING:11:1");
                    return result;
                });

        List<ResourceEvidence> evidence = detector.detect(call);

        assertEquals(1, evidence.size());
        ResourceEvidence row = evidence.get(0);
        assertEquals("INVOLVED", row.getInvolvementStatus());
        assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED, row.resourceResolveStatus);
        assertNull(row.resourceName);
        assertNotNull(row.matchedRule);
        assertEquals("SEND", row.operation);
        assertEquals("send", row.originalOperation);
        assertTrue(row.warnings.contains("ARG_SOURCE_MISSING:11:1"));
    }

    @Test
    public void multipleCandidatesDoNotProduceFalseResolvedName() {
        ResourceCall call = call("demo.TdmqClient:send(java.lang.String)");
        RuleResourceDetector detector = new RuleResourceDetector(ResourceType.TDMQ,
                Collections.singletonList(rule(ResourceType.TDMQ, "SEND")),
                (c, position) -> {
                    ResourceArgumentResolver.Resolution result = new ResourceArgumentResolver.Resolution();
                    result.values.add("topic-a");
                    result.values.add("topic-b");
                    return result;
                });

        ResourceEvidence row = detector.detect(call).get(0);

        assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED, row.resourceResolveStatus);
        assertNull(row.resourceName);
        assertNotNull(row.matchedRule);
        assertTrue(row.warnings.contains("MULTIPLE_RESOURCE_NAME_CANDIDATES"));
    }

    @Test
    public void crsReadAndWriteOperationsArePreserved() {
        for (String operation : Arrays.asList("READ", "WRITE")) {
            ResourceRule crsRule = new ResourceRule("crs-" + operation, ResourceType.CRS,
                    "demo.CrsClient", "access", "demo.CrsClient:access(java.lang.String)", operation, 1);
            ResourceCall call = call("demo.CrsClient:access(java.lang.String)");
            RuleResourceDetector detector = new RuleResourceDetector(ResourceType.CRS,
                    Collections.singletonList(crsRule),
                    (c, position) -> new ResourceArgumentResolver.Resolution());

            ResourceEvidence row = detector.detect(call).get(0);
            assertEquals(operation, row.operation);
            assertEquals("access", row.originalOperation);
            assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED, row.resourceResolveStatus);
            assertEquals("INVOLVED", row.getInvolvementStatus());
        }
    }
}
