package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;

import java.util.*;

/**
 * Query-local forward fragments. Native rows retain their original local levels and call IDs.
 */
public final class LiteFlowForwardTraversal {
    private final LiteFlowIndex index;
    private final Runner runner;

    public LiteFlowForwardTraversal(LiteFlowIndex index, Runner runner) {
        this.index = Objects.requireNonNull(index);
        this.runner = Objects.requireNonNull(runner);
    }

    private static boolean emit(Result r, List<Step> p) {
        if (r.paths.size() >= 10000) {
            r.diagnostics.add("PATH_LIMIT");
            return false;
        }
        r.paths.add(Collections.unmodifiableList(new ArrayList<>(p)));
        return true;
    }

    public Result query(String root, int depth) {
        if (depth < 1 || depth > 50) throw new IllegalArgumentException("depth");
        Result result = new Result();
        List<Task> pending = new ArrayList<>();
        pending.add(new Task(root, Collections.emptyList(), null));
        Map<String, List<? extends MethodCallLineData>> cache = new HashMap<>();
        while (!pending.isEmpty()) {
            List<Task> wave = pending;
            pending = new ArrayList<>();
            Map<Integer, Set<String>> groups = new TreeMap<>();
            for (Task t : wave) {
                int d = Math.max(1, depth - t.prefix.size());
                if (!cache.containsKey(d + "|" + t.method))
                    groups.computeIfAbsent(d, k -> new LinkedHashSet<>()).add(t.method);
            }
            for (Map.Entry<Integer, Set<String>> g : groups.entrySet()) {
                if (result.runnerRuns >= 64) {
                    result.diagnostics.add("RUNNER_LIMIT");
                    return result;
                }
                result.runnerRuns++;
                Map<String, ? extends List<? extends MethodCallLineData>> graphs = runner.run(g.getValue(), g.getKey());
                for (String method : g.getValue()) {
                    List<? extends MethodCallLineData> found = null;
                    int count = 0;
                    for (List<? extends MethodCallLineData> rows : graphs.values())
                        if (!rows.isEmpty() && method.equals(rows.get(0).getActualFullMethod())) {
                            found = rows;
                            count++;
                        }
                    if (count != 1) {
                        result.diagnostics.add("NATIVE_ROOT_UNRESOLVED: " + method);
                        found = Collections.emptyList();
                    }
                    cache.put(g.getKey() + "|" + method, found);
                }
            }
            for (Task t : wave) {
                List<Step> stack = new ArrayList<>();
                for (MethodCallLineData row : cache.get(Math.max(1, depth - t.prefix.size()) + "|" + t.method)) {
                    int level = row.getMethodCallLevel();
                    if (level < 0) {
                        result.diagnostics.add("NATIVE_LEVEL_INVALID");
                        break;
                    }
                    if (t.prefix.size() + level > depth) continue;
                    while (stack.size() > level) stack.remove(stack.size() - 1);
                    if (level < 0 || stack.size() != level) {
                        result.diagnostics.add("NATIVE_LEVEL_INVALID");
                        break;
                    }
                    Step step = new Step(row, level == 0 ? t.edge : null, "method:" + row.getActualFullMethod());
                    stack.add(step);
                    List<Step> path = new ArrayList<>(t.prefix);
                    path.addAll(stack);
                    if (!emit(result, path)) return result;
                    if (level == 0) continue;
                    // Match exact native suffix within this fragment; never match across a synthetic boundary.
                    for (int start = 0; start < level; start++) {
                        String hash = stack.get(start).nativeRow.getActualMethodHash();
                        List<Object> ids = new ArrayList<>();
                        for (int j = start + 1; j <= level; j++) ids.add(stack.get(j).nativeRow.getMethodCallId());
                        for (LiteFlowIndex.Row e : index.forward("methodHash:" + hash))
                            if (e.kind == LiteFlowIndex.Kind.ENTRY && e.evidence.startsWith(ids.toString() + " | ")) {
                                List<Step> prefix = new ArrayList<>(path);
                                expand(e, prefix, depth, pending, result, new HashSet<>());
                            }
                    }
                }
            }
        }
        return result;
    }

    private void expand(LiteFlowIndex.Row edge, List<Step> prefix, int depth, List<Task> pending, Result r, Set<String> active) {
        if (prefix.size() > depth) return;
        if (!active.add(edge.to)) {
            r.diagnostics.add("FRAMEWORK_CYCLE: " + edge.to);
            return;
        }
        try {
            if (edge.kind == LiteFlowIndex.Kind.COMPONENT_METHOD) {
                if (prefix.stream().anyMatch(s -> s.id.equals(edge.to))) {
                    r.diagnostics.add("METHOD_CYCLE: " + edge.to);
                    return;
                }
                if (pending.size() >= 10000) {
                    r.diagnostics.add("TASK_LIMIT");
                    return;
                }
                pending.add(new Task(edge.to.substring("method:".length()), new ArrayList<>(prefix), edge));
                return;
            }
            List<Step> next = new ArrayList<>(prefix);
            next.add(new Step(null, edge, edge.to));
            if (!emit(r, next)) return;
            for (LiteFlowIndex.Row child : index.forward(edge.to))
                if (child.kind == LiteFlowIndex.Kind.CHAIN_REF || child.kind == LiteFlowIndex.Kind.COMPONENT_REF || child.kind == LiteFlowIndex.Kind.COMPONENT_METHOD)
                    expand(child, next, depth, pending, r, active);
        } finally {
            active.remove(edge.to);
        }
    }

    public interface Runner {
        Map<String, ? extends List<? extends MethodCallLineData>> run(Set<String> roots, int depth);
    }

    public static final class Step {
        public final MethodCallLineData nativeRow;
        public final LiteFlowIndex.Row frameworkEdge;
        public final String id;

        Step(MethodCallLineData row, LiteFlowIndex.Row edge, String id) {
            nativeRow = row;
            frameworkEdge = edge;
            this.id = id;
        }
    }

    public static final class Result {
        public final List<List<Step>> paths = new ArrayList<>();
        public final Set<String> diagnostics = new LinkedHashSet<>();
        public int runnerRuns;
    }

    private static final class Task {
        final String method;
        final List<Step> prefix;
        final LiteFlowIndex.Row edge;

        Task(String method, List<Step> prefix, LiteFlowIndex.Row edge) {
            this.method = method;
            this.prefix = prefix;
            this.edge = edge;
        }
    }
}
