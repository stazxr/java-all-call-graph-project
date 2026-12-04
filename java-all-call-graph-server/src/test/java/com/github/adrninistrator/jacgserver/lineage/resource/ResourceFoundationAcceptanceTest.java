package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ResourceFoundationAcceptanceTest {
    static void verify() {
        ResourceRule rule = new ResourceRule("send", ResourceType.TDMQ, "demo.Client", "send", "demo.Client:send(java.lang.String)", "SEND", 1);
        ResourceCall a = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, "demo.Service:run()", "demo.Client:send(java.lang.String)", 3, 20, Arrays.asList(1, 3));
        ResourceCall b = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, "demo.Service:run()", "demo.Client:send(java.lang.String)", 3, 20, Arrays.asList(2, 3));
        ResourceCall other = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, "demo.Service:run()", "demo.Client:send(int)", 4, 21, Arrays.asList(4));
        ResourceDetectorRegistry registry = new ResourceDetectorRegistry(Collections.singletonList(new RuleResourceDetector(ResourceType.TDMQ, Collections.singletonList(rule))));
        ResourceDetectorRegistry.Result r = registry.detect(Arrays.asList(a, b, other), true);
        assertEquals(2, r.evidence.size());
        assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, r.involvement.get(ResourceType.TDMQ));
        assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED, r.evidence.get(0).resourceResolveStatus);
        assertNotEquals(r.evidence.get(0).evidence.callPath, r.evidence.get(1).evidence.callPath);
        assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN, r.involvement.get(ResourceType.CRS));
        assertEquals(ResourceDetectorRegistry.Involvement.NOT_DETECTED, registry.detect(Collections.singletonList(other), true).involvement.get(ResourceType.TDMQ));
        assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN, registry.detect(Collections.singletonList(other), false).involvement.get(ResourceType.TDMQ));
        assertThrows(IllegalArgumentException.class, () -> new ResourceRule("bad", ResourceType.TDMQ, "demo.Client", "send", null, "SEND", 0));
        ResourceDetector broken = new ResourceDetector() {
            public ResourceType getType() {
                return ResourceType.CRS;
            }

            public boolean matches(ResourceCall c) {
                return true;
            }

            public List<ResourceEvidence> detect(ResourceCall c) {
                throw new IllegalStateException();
            }
        };
        assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN, new ResourceDetectorRegistry(Collections.singletonList(broken)).detect(Collections.singletonList(a), true).involvement.get(ResourceType.CRS));

        // A matched rule must remain L1=INVOLVED even when best-effort L2 resolution throws.
        RuleResourceDetector resolverFailure = new RuleResourceDetector(ResourceType.TDMQ,
                Collections.singletonList(rule), (call, position) -> { throw new IllegalStateException("resolver failure"); });
        ResourceDetectorRegistry.Result resolverFailureResult = new ResourceDetectorRegistry(
                Collections.singletonList(resolverFailure)).detect(Collections.singletonList(a), true);
        assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
                resolverFailureResult.involvement.get(ResourceType.TDMQ));
        assertEquals(1, resolverFailureResult.evidence.size());
        assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,
                resolverFailureResult.evidence.get(0).resourceResolveStatus);
        assertTrue(resolverFailureResult.evidence.get(0).warnings.stream()
                .anyMatch(w -> w.startsWith("RESOURCE_RESOLUTION_FAILED:")));
    }

    @Test
    public void acceptance() {
        verify();
    }
}
