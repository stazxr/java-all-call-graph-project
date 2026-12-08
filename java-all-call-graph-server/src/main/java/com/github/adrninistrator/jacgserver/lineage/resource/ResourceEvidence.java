package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

public final class ResourceEvidence {
    public final ResourceType resourceType;
    public final String resourceName, operation, originalOperation, ruleId;
    public final ResolveStatus resourceResolveStatus;
    public final ResourceCall evidence;
    public final List<String> warnings;
    public final FeignMetadata feignMetadata;
    public final ResourceRule matchedRule;
    public ResourceEvidence(ResourceType type, String name, String operation, String originalOperation, String ruleId, ResolveStatus status, ResourceCall call, List<String> warnings) {
        this(type, name, operation, originalOperation, ruleId, status, call, warnings, null);
    }

    public ResourceEvidence(ResourceType type, String name, String operation, String originalOperation, String ruleId, ResolveStatus status, ResourceCall call, List<String> warnings, FeignMetadata metadata) {
        this(type, name, operation, originalOperation, ruleId, status, call, warnings, metadata, null);
    }

    public ResourceEvidence(ResourceType type, String name, String operation, String originalOperation, String ruleId, ResolveStatus status, ResourceCall call, List<String> warnings, FeignMetadata metadata, ResourceRule matchedRule) {
        this.matchedRule = matchedRule;
        this.feignMetadata = metadata;
        this.resourceType = Objects.requireNonNull(type);
        this.resourceResolveStatus = Objects.requireNonNull(status);
        if ((status == ResolveStatus.RESOLVED) != (name != null && !name.trim().isEmpty()) || (status != ResolveStatus.RESOLVED && name != null))
            throw new IllegalArgumentException("Inconsistent resource name/status");
        this.resourceName = name;
        this.operation = ResourceRule.required(operation);
        this.originalOperation = ResourceRule.required(originalOperation);
        this.ruleId = ResourceRule.required(ruleId);
        this.evidence = Objects.requireNonNull(call);
        this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
    }

    public String getInvolvementStatus() {
        return "INVOLVED";
    }

    public enum ResolveStatus {RESOLVED, PARTIAL, UNRESOLVED, NOT_APPLICABLE}
}
