package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.util.*;

/**
 * Immutable snapshot. Entry edges carry the entire native path, not just its final call.
 */
public final class LiteFlowIndex {
    public final List<Row> rows;
    private final Map<String, List<Row>> forward, reverse;

    public LiteFlowIndex(Collection<Row> rows) {
        this.rows = Collections.unmodifiableList(new ArrayList<>(new LinkedHashSet<>(rows)));
        forward = group(true);
        reverse = group(false);
    }

    private Map<String, List<Row>> group(boolean f) {
        Map<String, List<Row>> m = new HashMap<>();
        for (Row r : rows)
            if (r.kind != Kind.DIAGNOSTIC && r.kind != Kind.CHAIN)
                m.computeIfAbsent(f ? r.from : r.to, k -> new ArrayList<>()).add(r);
        m.replaceAll((k, v) -> Collections.unmodifiableList(v));
        return m;
    }

    public List<Row> forward(String id) {
        return forward.getOrDefault(id, Collections.emptyList());
    }

    public List<Row> reverse(String id) {
        return reverse.getOrDefault(id, Collections.emptyList());
    }

    public boolean complete() {
        return rows.stream().noneMatch(r -> r.kind == Kind.DIAGNOSTIC);
    }

    public enum Kind {CHAIN, CHAIN_REF, COMPONENT_REF, COMPONENT_METHOD, ENTRY, DIAGNOSTIC}

    public static final class Row {
        public final Kind kind;
        public final String from, to, evidence;

        public Row(Kind kind, String from, String to, String evidence) {
            this.kind = Objects.requireNonNull(kind);
            this.from = Objects.requireNonNull(from);
            this.to = Objects.requireNonNull(to);
            this.evidence = Objects.requireNonNull(evidence);
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Row)) return false;
            Row r = (Row) o;
            return kind == r.kind && from.equals(r.from) && to.equals(r.to) && evidence.equals(r.evidence);
        }

        @Override
        public int hashCode() {
            return Objects.hash(kind, from, to, evidence);
        }
    }
}
