package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that one resource detector cannot suppress evidence from another type.
 */
class ResourceDetectorIsolationTest {

    private static ResourceDetector detector(ResourceType type, ResourceCall expected,
                                             String operation, boolean fail) {
        return new ResourceDetector() {
            @Override
            public ResourceType getType() {
                return type;
            }

            @Override
            public boolean matches(ResourceCall call) {
                return expected == null || call.callId == expected.callId;
            }

            @Override
            public List<ResourceEvidence> detect(ResourceCall call) {
                if (fail) throw new IllegalStateException("synthetic detector failure");
                return Collections.singletonList(new ResourceEvidence(type, null, operation,
                        call.calleeMethod, "test-" + type.name(),
                        ResourceEvidence.ResolveStatus.UNRESOLVED, call,
                        Collections.singletonList("TEST_RESOURCE_NAME_UNRESOLVED")));
            }
        };
    }

    @Test
    void sameCallCanProduceFeignAndTdmqEvidenceIndependently() {
        ResourceCall call = new ResourceCall(ResourceCall.Direction.DOWNSTREAM,
                "demo.Service:run()", "demo.Client:send(java.lang.String)",
                11, 42, Collections.singletonList(11));

        ResourceDetector feign = detector(ResourceType.FEIGN, call, "FeignClient", false);
        ResourceDetector tdmq = detector(ResourceType.TDMQ, call, "SEND", false);
        ResourceDetectorRegistry registry = new ResourceDetectorRegistry(Arrays.asList(feign, tdmq));

        ResourceDetectorRegistry.Result result = registry.detect(Collections.singletonList(call), true);

        assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
                result.involvement.get(ResourceType.FEIGN));
        assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
                result.involvement.get(ResourceType.TDMQ));
        assertEquals(2, result.evidence.size());
        assertTrue(result.evidence.stream().anyMatch(e -> e.resourceType == ResourceType.FEIGN));
        assertTrue(result.evidence.stream().anyMatch(e -> e.resourceType == ResourceType.TDMQ));
    }

    @Test
    void oneDetectorFailureDoesNotSuppressOtherDetectorEvidence() {
        ResourceCall call = new ResourceCall(ResourceCall.Direction.DOWNSTREAM,
                "demo.Service:run()", "demo.Client:send(java.lang.String)",
                12, 43, Collections.singletonList(12));

        ResourceDetector brokenJvmCache = detector(ResourceType.JVM_CACHE, call, "GET", true);
        ResourceDetector tdmq = detector(ResourceType.TDMQ, call, "SEND", false);
        ResourceDetectorRegistry registry = new ResourceDetectorRegistry(Arrays.asList(brokenJvmCache, tdmq));

        ResourceDetectorRegistry.Result result = registry.detect(Collections.singletonList(call), true);

        assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN,
                result.involvement.get(ResourceType.JVM_CACHE));
        assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
                result.involvement.get(ResourceType.TDMQ));
        assertEquals(1, result.evidence.size());
        assertEquals(ResourceType.TDMQ, result.evidence.get(0).resourceType);
        assertTrue(result.diagnostics.stream().anyMatch(d -> d.startsWith("JVM_CACHE:DETECTOR_FAILED:")));
    }

    @Test
    void duplicateDetectorTypeCannotSilentlyOverrideExistingDetector() {
        ResourceDetector first = detector(ResourceType.TDMQ, null, "SEND", false);
        ResourceDetector second = detector(ResourceType.TDMQ, null, "SEND_ASYNC", false);

        assertThrows(IllegalArgumentException.class,
                () -> new ResourceDetectorRegistry(Arrays.asList(first, second)));
    }
}
