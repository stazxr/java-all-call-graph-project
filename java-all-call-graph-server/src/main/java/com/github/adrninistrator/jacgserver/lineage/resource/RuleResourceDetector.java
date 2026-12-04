package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

/**
 * Exact-signature rules with conservative optional resource-name resolution.
 */
public final class RuleResourceDetector implements ResourceDetector {
    private final ResourceType type;
    private final List<ResourceRule> rules;
    private final NameResolver resolver;

    public RuleResourceDetector(ResourceType type, List<ResourceRule> rules) {
        this(type, rules, null);
    }

    public RuleResourceDetector(ResourceType type, List<ResourceRule> rules, NameResolver resolver) {
        this.type = Objects.requireNonNull(type);
        this.resolver = resolver;
        Set<String> ids = new HashSet<>();
        if (rules == null || rules.isEmpty()) throw new IllegalArgumentException("Empty rules");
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
            if (r.matches(c)) {
                Set<String> names = new LinkedHashSet<>();
                List<String> warnings = new ArrayList<>();
                if (r.resourceArg == null) warnings.add("RESOURCE_ARGUMENT_NOT_CONFIGURED");
                else if (resolver == null) warnings.add("RESOURCE_RESOLVER_NOT_CONFIGURED");
                else {
                    ResourceArgumentResolver.Resolution resolved = resolver.resolve(c, r.resourceArg);
                    names.addAll(resolved.values);
                    warnings.addAll(resolved.warnings);
                }
                if (names.size() == 1 && warnings.isEmpty()) {
                    String name = names.iterator().next();
                    out.add(new ResourceEvidence(type, name, r.operation, r.method, r.id, ResourceEvidence.ResolveStatus.RESOLVED, c, warnings));
                } else {
                    if (names.size() > 1) warnings.add("MULTIPLE_RESOURCE_NAME_CANDIDATES");
                    if (names.isEmpty() && warnings.isEmpty()) warnings.add("RESOURCE_NAME_UNRESOLVED");
                    out.add(new ResourceEvidence(type, null, r.operation, r.method, r.id, ResourceEvidence.ResolveStatus.UNRESOLVED, c, warnings));
                }
            }
        return out;
    }

    public interface NameResolver {
        ResourceArgumentResolver.Resolution resolve(ResourceCall call, int argumentPosition);
    }
}
