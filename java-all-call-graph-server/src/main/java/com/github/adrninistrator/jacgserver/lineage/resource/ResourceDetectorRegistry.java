package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

public final class ResourceDetectorRegistry {
    private final Map<ResourceType, ResourceDetector> detectors = new EnumMap<>(ResourceType.class);

    public ResourceDetectorRegistry(List<ResourceDetector> list) {
        for (ResourceDetector d : list)
            if (detectors.put(d.getType(), d) != null) throw new IllegalArgumentException("Duplicate detector type");
    }

    /**
     * complete means the supplied traversal completed within its declared scope.
     */
    public Result detect(List<ResourceCall> calls, boolean complete) {
        Objects.requireNonNull(calls);
        Map<ResourceType, Involvement> states = new EnumMap<>(ResourceType.class);
        List<ResourceEvidence> evidence = new ArrayList<>();
        List<String> diagnostics = new ArrayList<>();
        for (ResourceType t : Arrays.asList(ResourceType.FEIGN, ResourceType.JVM_CACHE, ResourceType.MQ, ResourceType.REDIS, ResourceType.FTP)) {
            ResourceDetector d = detectors.get(t);
            boolean failed = !complete, hit = false;
            if (d == null) {
                states.put(t, Involvement.UNKNOWN);
                diagnostics.add(t + ":DETECTOR_NOT_CONFIGURED");
                continue;
            }
            for (ResourceCall c : calls)
                try {
                    if (d.matches(c)) {
                        List<ResourceEvidence> rows = d.detect(c);
                        if (rows == null || rows.isEmpty()) throw new IllegalStateException("Matched without evidence");
                        for (ResourceEvidence e : rows)
                            if (e.resourceType != t || e.evidence != c)
                                throw new IllegalStateException("Invalid evidence");
                        evidence.addAll(rows);
                        hit = true;
                    }
                } catch (RuntimeException ex) {
                    failed = true;
                    diagnostics.add(t + ":DETECTOR_FAILED:" + c.callId + ":" + ex.getClass().getSimpleName());
                }
            states.put(t, hit ? Involvement.INVOLVED : failed ? Involvement.UNKNOWN : Involvement.NOT_DETECTED);
        }
        if (!complete) diagnostics.add("TRAVERSAL_INCOMPLETE");
        return new Result(states, evidence, diagnostics);
    }

    public enum Involvement {INVOLVED, NOT_DETECTED, UNKNOWN}

    public static final class Result {
        public final Map<ResourceType, Involvement> involvement;
        public final List<ResourceEvidence> evidence;
        public final List<String> diagnostics;

        Result(Map<ResourceType, Involvement> s, List<ResourceEvidence> e, List<String> d) {
            involvement = Collections.unmodifiableMap(new EnumMap<>(s));
            evidence = Collections.unmodifiableList(new ArrayList<>(e));
            diagnostics = Collections.unmodifiableList(new ArrayList<>(d));
        }
    }
}
