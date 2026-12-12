package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.util.*;

/**
 * Immutable snapshot. Entry edges carry the entire native path, not just its final call.
 */
public final class LiteFlowIndex {
    // Snapshot-local, bounded LRU. Only immutable parser nodes are shared.
    private static final int MAX_PARSED = 128, MAX_CHARS = 262144;
    public final List<Row> rows;
    private final Map<String, List<Row>> forward, reverse;
    private final Map<Kind, List<Row>> byKind;
    private final Map<String, LiteFlowElParser.Node> parsed = new LinkedHashMap<>(16, .75f, true);
    private int parsedChars;

    public LiteFlowIndex(Collection<Row> rows) {
        this.rows = Collections.unmodifiableList(new ArrayList<>(new LinkedHashSet<>(rows)));
        Map<Kind, List<Row>> kinds = new EnumMap<>(Kind.class);
        for (Row row : this.rows) kinds.computeIfAbsent(row.kind, k -> new ArrayList<>()).add(row);
        kinds.replaceAll((k, v) -> Collections.unmodifiableList(v));
        byKind = Collections.unmodifiableMap(kinds);
        forward = group(true);
        reverse = group(false);
    }

    public synchronized LiteFlowElParser.Node parseExpression(String expression) {
        LiteFlowElParser.Node node = parsed.get(expression);
        if (node != null) return node;
        node = new LiteFlowElParser().parse(expression);
        parsed.put(expression, node);
        parsedChars += expression.length();
        while (parsed.size() > MAX_PARSED || parsedChars > MAX_CHARS) {
            String eldest = parsed.keySet().iterator().next();
            parsed.remove(eldest);
            parsedChars -= eldest.length();
        }
        return node;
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

    public List<Row> rowsOfKind(Kind kind) {
        return byKind.getOrDefault(kind, Collections.emptyList());
    }

    public boolean complete() {
        return rowsOfKind(Kind.DIAGNOSTIC).isEmpty();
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
