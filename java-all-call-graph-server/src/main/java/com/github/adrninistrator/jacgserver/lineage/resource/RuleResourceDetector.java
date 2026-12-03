package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

/**
 * Rules identify involvement only. No speculative argument extraction.
 */
public final class RuleResourceDetector implements ResourceDetector {
    private final ResourceType type;
    private final List<ResourceRule> rules;

    public RuleResourceDetector(ResourceType type, List<ResourceRule> rules) {
        this.type = Objects.requireNonNull(type);
        Set<String> ids = new HashSet<>();
        if (rules.isEmpty()) throw new IllegalArgumentException("Empty rules");
        for (ResourceRule r : rules)
            if (r.type != type || !ids.add(r.id)) throw new IllegalArgumentException("Invalid or duplicate rule");
        this.rules = Collections.unmodifiableList(new ArrayList<>(rules));
    }

    public ResourceType getType() {
        return type;
    }

    public boolean matches(ResourceCall c) {
        return rules.stream().anyMatch(r -> r.matches(c));
    }

    public List<ResourceEvidence> detect(ResourceCall c) {
        List<ResourceEvidence> out = new ArrayList<>();
        for (ResourceRule r : rules)
            if (r.matches(c))
                out.add(new ResourceEvidence(type, null, r.operation, r.method, r.id, ResourceEvidence.ResolveStatus.UNRESOLVED, c, Collections.singletonList("RESOURCE_NAME_UNRESOLVED")));
        return out;
    }
}
