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
                boolean bound = type == ResourceType.CRS && r.resourceArg == null
                        && "org.springframework.data.redis.core.BoundValueOperations".equals(r.owner)
                        && ("set".equals(r.method) || "get".equals(r.method));
                if (r.resourceArg == null && !bound) warnings.add("RESOURCE_ARGUMENT_NOT_CONFIGURED");
                else if (type == ResourceType.CRS && Integer.valueOf(1).equals(r.resourceArg)
                        && ("org.springframework.data.redis.core.ValueOperations:multiGet(java.util.Collection)".equals(c.calleeMethod)
                        || "org.springframework.data.redis.core.ValueOperations:multiSet(java.util.Map)".equals(c.calleeMethod))) {
                    warnings.add("BATCH_KEY_NOT_EXPANDED:" + c.calleeMethod);
                }
                else if (resolver == null) warnings.add("RESOURCE_RESOLVER_NOT_CONFIGURED");
                else {
                    // L1 is established by the rule match above. L2 is best-effort:
                    // resolver failures must never erase the resource involvement evidence.
                    try {
                        ResourceArgumentResolver.Resolution resolved = resolver.resolve(c, bound ? 0 : r.resourceArg);
                        if (resolved == null) {
                            warnings.add("RESOURCE_RESOLUTION_RETURNED_NULL");
                        } else {
                            if (resolved.values != null) names.addAll(resolved.values);
                            if (resolved.warnings != null) warnings.addAll(resolved.warnings);
                        }
                    } catch (RuntimeException ex) {
                        warnings.add("RESOURCE_RESOLUTION_FAILED:" + ex.getClass().getSimpleName());
                    }
                }
                if (names.size() == 1 && warnings.isEmpty()) {
                    String name = names.iterator().next();
                    out.add(new ResourceEvidence(type, name, r.operation, r.method, r.id, ResourceEvidence.ResolveStatus.RESOLVED, c, warnings, null, r));
                } else {
                    if (names.size() > 1) warnings.add("MULTIPLE_RESOURCE_NAME_CANDIDATES");
                    if (names.isEmpty() && warnings.isEmpty()) warnings.add("RESOURCE_NAME_UNRESOLVED");
                    out.add(new ResourceEvidence(type, null, r.operation, r.method, r.id, (type == ResourceType.CRS || type == ResourceType.TDMQ) && names.isEmpty() && !warnings.isEmpty()
                            && warnings.stream().allMatch(w -> w.startsWith("ROOT_ARG_UNRESOLVED:") || w.startsWith("DYNAMIC_KEY_SOURCE:") || (type == ResourceType.CRS && w.startsWith("BATCH_KEY_NOT_EXPANDED:")) || w.startsWith("STRING_BUILDER_KEY_SOURCE:"))
                            ? ResourceEvidence.ResolveStatus.PARTIAL : ResourceEvidence.ResolveStatus.UNRESOLVED, c, warnings, null, r));
                }
            }
        return out;
    }

    public interface NameResolver {
        ResourceArgumentResolver.Resolution resolve(ResourceCall call, int argumentPosition);
    }
}
