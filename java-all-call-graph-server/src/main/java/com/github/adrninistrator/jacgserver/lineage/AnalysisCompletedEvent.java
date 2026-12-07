package com.github.adrninistrator.jacgserver.lineage;

/**
 * Published after successful static analysis has been persisted and released.
 */
public final class AnalysisCompletedEvent {
    public final String projectId;
    public final String execId;

    public AnalysisCompletedEvent(String projectId, String execId) {
        this.projectId = projectId;
        this.execId = execId;
    }
}
