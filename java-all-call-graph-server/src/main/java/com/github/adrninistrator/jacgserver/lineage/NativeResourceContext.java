package com.github.adrninistrator.jacgserver.lineage;

import java.util.*;

/**
 * Immutable downstream argument context, independent of the global graph depth.
 */
final class NativeResourceContext {
    final int level;
    final String rootHash;
    final List<Integer> callPath;

    private NativeResourceContext(int level, String rootHash, List<Integer> callPath) {
        if (level < 0) throw new IllegalArgumentException("Negative level");
        this.level = level;
        this.rootHash = rootHash;
        this.callPath = Collections.unmodifiableList(new ArrayList<>(callPath));
    }

    static NativeResourceContext root(String hash) {
        return new NativeResourceContext(0, requireHash(hash), Collections.emptyList());
    }

    // Only the trusted graph assembler may mark a framework edge. Missing Call ID alone is not a boundary.
    static boolean isBoundary(Map<String, Object> edge) {
        return Boolean.TRUE.equals(edge.get("frameworkBoundary")) && edge.get("callId") == null;
    }

    static NativeResourceContext advance(NativeResourceContext parent, Map<String, Object> edge,
                                         Map<String, Object> node, int maxDepth) {
        if (parent == null || parent.level >= maxDepth || !Objects.equals(node.get("level"), parent.level + 1))
            throw new IllegalArgumentException("Invalid graph depth or parent");
        if (isBoundary(edge)) return parent.boundary((String) node.get("methodHash"));
        if (Boolean.TRUE.equals(edge.get("frameworkBoundary")))
            throw new IllegalArgumentException("Mixed edge identity");
        return parent.append(((Number) edge.get("callId")).intValue());
    }

    private static String requireHash(String hash) {
        if (hash == null || hash.trim().isEmpty()) throw new IllegalArgumentException("Missing method hash");
        return hash;
    }

    /**
     * A verified framework transition consumes depth but carries no Java arguments.
     */
    NativeResourceContext boundary(String nextMethodHash) {
        return new NativeResourceContext(level + 1,
                nextMethodHash == null ? null : requireHash(nextMethodHash), Collections.emptyList());
    }

    /**
     * Caller must verify the real database edge identity before appending it.
     */
    NativeResourceContext append(int callId) {
        if (rootHash == null || callId <= 0) throw new IllegalArgumentException("Invalid native edge");
        List<Integer> next = new ArrayList<>(callPath);
        next.add(callId);
        return new NativeResourceContext(level + 1, rootHash, next);
    }

    boolean canAppend(int maxDepth) {
        return rootHash != null && level < maxDepth;
    }
}
