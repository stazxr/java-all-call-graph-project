package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

/**
 * A single observed call, with path in traversal order from the query root.
 */
public final class ResourceCall {
    public final Direction direction;
    public final String callerMethod, calleeMethod;
    public final int callId, lineNumber;
    public final List<Integer> callPath;

    public ResourceCall(Direction direction, String callerMethod, String calleeMethod, int callId, int lineNumber, List<Integer> path) {
        this.direction = Objects.requireNonNull(direction);
        this.callerMethod = Objects.requireNonNull(callerMethod);
        this.calleeMethod = Objects.requireNonNull(calleeMethod);
        if (callId <= 0 || path == null || path.isEmpty() || !Objects.equals(path.get(path.size() - 1), callId) || path.stream().anyMatch(x -> x == null || x <= 0))
            throw new IllegalArgumentException("Invalid call path");
        this.callId = callId;
        this.lineNumber = lineNumber;
        this.callPath = Collections.unmodifiableList(new ArrayList<>(path));
    }

    public enum Direction {UPSTREAM, DOWNSTREAM}
}
