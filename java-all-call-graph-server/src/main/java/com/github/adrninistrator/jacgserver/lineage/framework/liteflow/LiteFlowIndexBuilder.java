package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.util.*;

import static com.github.adrninistrator.jacgserver.lineage.framework.liteflow.LiteFlowIndex.Kind.*;

/**
 * Pure assembly, independent of database and traversal engine.
 */
public final class LiteFlowIndexBuilder {
    private static boolean standard(Entry e) {
        return e.result.callee.startsWith("com.yomahub.liteflow.core.FlowExecutor:execute2Resp(");
    }

    private static void add(List<LiteFlowIndex.Row> r, LiteFlowIndex.Kind k, String f, String t, String e) {
        r.add(new LiteFlowIndex.Row(k, f, t, e));
    }

    private static void diag(List<LiteFlowIndex.Row> r, String f, String d) {
        add(r, DIAGNOSTIC, f, "", d);
    }

    public LiteFlowIndex build(LiteFlowXmlScanner.Result scan, LiteFlowComponentResolver components, Collection<Entry> entries, Collection<String> warnings) {
        List<LiteFlowIndex.Row> rows = new ArrayList<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (LiteFlowXmlScanner.Chain c : scan.chains) {
            counts.merge(c.id, 1, Integer::sum);
            add(rows, CHAIN, "chain:" + c.id, c.source, c.expression);
        }
        for (String d : scan.diagnostics) diag(rows, "scan", d);
        for (String d : warnings) diag(rows, "metadata", d);
        Map<String, LiteFlowComponentResolver.Result> resolved = new HashMap<>();
        Map<String, Set<String>> graph = new LinkedHashMap<>();
        for (LiteFlowXmlScanner.Chain c : scan.chains) {
            if (counts.get(c.id) != 1 || c.tree == null) continue;
            walk(c.tree, "chain:" + c.id, "0", c.source, counts, components, resolved, graph, rows);
        }
        // Kahn's algorithm: remaining nodes include cycles and nodes downstream of cycles.
        Map<String, Integer> degree = new HashMap<>();
        for (String id : counts.keySet()) degree.put("chain:" + id, 0);
        graph.values().forEach(s -> s.forEach(t -> degree.merge(t, 1, Integer::sum)));
        Deque<String> queue = new ArrayDeque<>();
        degree.forEach((k, v) -> {
            if (v == 0) queue.add(k);
        });
        while (!queue.isEmpty()) {
            String n = queue.remove();
            for (String t : graph.getOrDefault(n, Collections.emptySet()))
                if (degree.merge(t, -1, Integer::sum) == 0) queue.add(t);
            degree.remove(n);
        }
        for (String n : degree.keySet()) diag(rows, n, "CHAIN_CYCLE_OR_DOWNSTREAM");
        // Only suppress custom entry candidates backed by a longer standard entry
        // in the same root and chain context. Keep diagnostics and independent calls.
        Set<List<?>> delegated = new HashSet<>();
        for (Entry e : entries) {
            if (!standard(e) || !e.result.diagnostics.isEmpty()) continue;
            for (String chain : e.result.chains) {
                for (int length = 1; length < e.path.size(); length++) {
                    delegated.add(Arrays.asList(e.rootHash, chain, e.path.subList(0, length)));
                }
            }
        }
        for (Entry e : entries) {
            String from = "methodHash:" + e.rootHash;
            String evidence = e.path.toString() + " | " + e.result.callerHash + " | " + e.result.callee;
            for (String c : e.result.chains)
                if (counts.getOrDefault(c, 0) == 1 && (standard(e) || !e.result.diagnostics.isEmpty() || !delegated.contains(Arrays.asList(e.rootHash, c, e.path))))
                    add(rows, ENTRY, from, "chain:" + c, evidence);
            for (String d : e.result.diagnostics) diag(rows, from, evidence + " | " + d);
        }
        return new LiteFlowIndex(rows);
    }

    private void walk(LiteFlowElParser.Node n, String from, String pos, String source, Map<String, Integer> counts, LiteFlowComponentResolver components, Map<String, LiteFlowComponentResolver.Result> resolved, Map<String, Set<String>> graph, List<LiteFlowIndex.Row> rows) {
        if (n.literal) return;
        if (n.operator) {
            for (int i = 0; i < n.children.size(); i++)
                walk(n.children.get(i), from, pos + "/" + n.value + ":" + i, source, counts, components, resolved, graph, rows);
            return;
        }
        String ev = source + " | " + pos;
        int count = counts.getOrDefault(n.value, 0);
        LiteFlowComponentResolver.Result r = resolved.computeIfAbsent(n.value, components::resolve);
        if (count > 1) {
            diag(rows, from, "CHAIN_AMBIGUOUS: " + n.value);
            return;
        }
        if (count == 1) {
            if (!r.methods.isEmpty()) {
                diag(rows, from, "CHAIN_COMPONENT_COLLISION: " + n.value);
                return;
            }
            String to = "chain:" + n.value;
            add(rows, CHAIN_REF, from, to, ev);
            graph.computeIfAbsent(from, k -> new LinkedHashSet<>()).add(to);
            return;
        }
        String to = "component:" + n.value;
        add(rows, COMPONENT_REF, from, to, ev);
        for (String m : r.methods) add(rows, COMPONENT_METHOD, to, "method:" + m, "");
        for (String d : r.diagnostics) diag(rows, to, d);
    }

    public static final class Entry {
        public final String rootHash;
        public final List<Integer> path;
        public final LiteFlowEntryResolver.Result result;

        public Entry(String rootHash, List<Integer> path, LiteFlowEntryResolver.Result result) {
            this.rootHash = Objects.requireNonNull(rootHash);
            this.path = Collections.unmodifiableList(new ArrayList<>(path));
            this.result = Objects.requireNonNull(result);
            if (path.isEmpty() || path.get(path.size() - 1) != result.callId)
                throw new IllegalArgumentException("Invalid entry path");
        }
    }
}
