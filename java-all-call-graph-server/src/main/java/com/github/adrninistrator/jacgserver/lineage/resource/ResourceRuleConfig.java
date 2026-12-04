package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

/**
 * Project-scoped JSON resource rule configuration.
 */
public final class ResourceRuleConfig {
    public final String version;
    public final List<ResourceRule> rules;

    public ResourceRuleConfig(String version, List<ResourceRule> rules) {
        this.version = version == null ? "1" : version;
        List<ResourceRule> copy = new ArrayList<>(Objects.requireNonNull(rules));
        Set<String> ids = new HashSet<>();
        for (ResourceRule rule : copy) {
            if (!ids.add(rule.id)) throw new IllegalArgumentException("Duplicate resource rule id: " + rule.id);
        }
        this.rules = Collections.unmodifiableList(copy);
    }

    public List<ResourceRule> rules(ResourceType type) {
        List<ResourceRule> out = new ArrayList<>();
        for (ResourceRule rule : rules) if (rule.type == type) out.add(rule);
        return Collections.unmodifiableList(out);
    }
}
