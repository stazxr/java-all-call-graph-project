package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.util.*;

/**
 * Immutable project configuration. Invalid configurations never enable traversal.
 */
public final class LiteFlowConfig {
    public final Status status;
    public final boolean enabled;
    public final String fingerprint;
    public final List<LiteFlowEntryResolver.Rule> executionRules;
    public final List<LiteFlowComponentResolver.Rule> componentRules;
    public final List<String> diagnostics;
    LiteFlowConfig(Status status, String fingerprint, List<LiteFlowEntryResolver.Rule> executionRules,
                   List<LiteFlowComponentResolver.Rule> componentRules, List<String> diagnostics) {
        this.status = status;
        this.enabled = status == Status.ENABLED;
        this.fingerprint = fingerprint;
        this.executionRules = Collections.unmodifiableList(new ArrayList<>(executionRules));
        this.componentRules = Collections.unmodifiableList(new ArrayList<>(componentRules));
        this.diagnostics = Collections.unmodifiableList(new ArrayList<>(diagnostics));
    }

    public enum Status {MISSING, DISABLED, ENABLED, INVALID}
}
