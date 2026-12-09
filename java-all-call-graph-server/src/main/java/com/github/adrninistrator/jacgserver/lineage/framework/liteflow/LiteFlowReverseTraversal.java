package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;

import java.util.*;

import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;

import java.util.function.Function;

/**
 * Reverse paths in query order (callee to caller). ENTRY retains the original forward call-path evidence.
 */
public final class LiteFlowReverseTraversal {
    private final LiteFlowIndex index;
    private final LiteFlowForwardTraversal.Runner runner;
    private final Function<String, String> methodByHash;
    private final Function<Integer, WriteDbData4MethodCall> lookup;

    public LiteFlowReverseTraversal(LiteFlowIndex index, LiteFlowForwardTraversal.Runner runner, Function<String, String> methodByHash, Function<Integer, WriteDbData4MethodCall> lookup) {
        this.index = Objects.requireNonNull(index);
        this.runner = Objects.requireNonNull(runner);
        this.methodByHash = Objects.requireNonNull(methodByHash);
        this.lookup = Objects.requireNonNull(lookup);
    }

    private static LiteFlowForwardTraversal.Step callerStep(WriteDbData4MethodCall call) {
        MethodCallLineData row = new MethodCallLineData(1, call.getCallerSimpleClassName(), call.getCallerLineNumber(), call.getCallerFullMethod(), call.getCallerMethodHash(), call.getCallerMethodHash(), call.getCallerReturnType(), call.getCallId(), call.getCallFlags(), call.getCallType()) {
        };
        return new LiteFlowForwardTraversal.Step(row, null, "method:" + call.getCallerFullMethod());
    }

    private static boolean emit(LiteFlowForwardTraversal.Result r, List<LiteFlowForwardTraversal.Step> path, Set<List<Object>> seen) {
        List<Object> key = new ArrayList<>();
        for (LiteFlowForwardTraversal.Step s : path) {
            key.add(s.id);
            key.add(s.frameworkEdge);
            key.add(s.nativeRow == null ? null : s.nativeRow.getActualMethodHash());
            key.add(s.nativeRow == null ? null : s.nativeRow.getMethodCallId());
        }
        if (!seen.add(key)) return true;
        if (r.paths.size() >= 10000) {
            r.diagnostics.add("PATH_LIMIT");
            return false;
        }
        r.paths.add(Collections.unmodifiableList(new ArrayList<>(path)));
        return true;
    }

    public LiteFlowForwardTraversal.Result query(String root, int depth) {
        if (depth < 1 || depth > 50) throw new IllegalArgumentException("depth");
        LiteFlowForwardTraversal.Result r = new LiteFlowForwardTraversal.Result();
        List<Task> pending = new ArrayList<>();
        pending.add(new Task(root, null, Collections.emptyList(), null));
        Map<String, List<? extends MethodCallLineData>> cache = new HashMap<>();
        Map<String, String> names = new HashMap<>();
        Set<List<Object>> seen = new HashSet<>();
        while (!pending.isEmpty() && r.paths.size() < 10000) {
            List<Task> wave = pending;
            pending = new ArrayList<>();
            Map<Integer, Set<String>> groups = new TreeMap<>();
            for (Task t : wave) {
                int d = depth - t.prefix.size();
                if (!cache.containsKey(d + "|" + t.method))
                    groups.computeIfAbsent(d, k -> new LinkedHashSet<>()).add(t.method);
            }
            for (Map.Entry<Integer, Set<String>> g : groups.entrySet()) {
                if (r.runnerRuns >= 64) {
                    r.diagnostics.add("RUNNER_LIMIT");
                    return r;
                }
                r.runnerRuns++;
                Map<String, ? extends List<? extends MethodCallLineData>> graphs = runner.run(g.getValue(), Math.max(1, g.getKey()));
                for (String method : g.getValue()) {
                    List<? extends MethodCallLineData> found = Collections.emptyList();
                    int count = 0;
                    for (List<? extends MethodCallLineData> rows : graphs.values())
                        if (!rows.isEmpty() && method.equals(rows.get(0).getActualFullMethod())) {
                            found = rows;
                            count++;
                        }
                    if (count != 1) {
                        r.diagnostics.add("NATIVE_ROOT_UNRESOLVED: " + method);
                        found = Collections.emptyList();
                    }
                    cache.put(g.getKey() + "|" + method, found);
                }
            }
            for (Task t : wave) {
                List<LiteFlowForwardTraversal.Step> stack = new ArrayList<>();
                List<? extends MethodCallLineData> rows = cache.get((depth - t.prefix.size()) + "|" + t.method);
                if (!rows.isEmpty() && t.hash != null && !t.hash.equals(rows.get(0).getActualMethodHash())) {
                    r.diagnostics.add("ENTRY_HASH_MISMATCH: " + t.hash);
                    continue;
                }
                for (MethodCallLineData row : rows) {
                    int level = row.getMethodCallLevel();
                    if (level < 0) {
                        r.diagnostics.add("NATIVE_LEVEL_INVALID");
                        break;
                    }
                    if (t.prefix.size() + level > depth) continue;
                    while (stack.size() > level) stack.remove(stack.size() - 1);
                    if (stack.size() != level) {
                        r.diagnostics.add("NATIVE_LEVEL_INVALID");
                        break;
                    }
                    String id = "method:" + row.getActualFullMethod();
                    stack.add(level == 0 && t.first != null ? callerStep(t.first) : new LiteFlowForwardTraversal.Step(row, null, id));
                    List<LiteFlowForwardTraversal.Step> path = new ArrayList<>(t.prefix);
                    path.addAll(stack);
                    if (!emit(r, path, seen)) return r;
                    if (row.getCycleCallLevel() != null) continue;
                    for (LiteFlowIndex.Row edge : index.reverse(id))
                        if (edge.kind == LiteFlowIndex.Kind.COMPONENT_METHOD)
                            expand(edge, path, depth, pending, r, names, seen);
                }
            }
        }
        return r;
    }

    private void expand(LiteFlowIndex.Row edge, List<LiteFlowForwardTraversal.Step> prefix, int depth, List<Task> pending, LiteFlowForwardTraversal.Result r, Map<String, String> names, Set<List<Object>> seen) {
        if (prefix.size() > depth || r.paths.size() >= 10000) return;
        if (edge.kind == LiteFlowIndex.Kind.ENTRY) {
            String hash = edge.from.substring("methodHash:".length());
            String method = names.computeIfAbsent(hash, methodByHash);
            if (method == null) {
                r.diagnostics.add("ENTRY_METHOD_UNRESOLVED: " + hash);
                return;
            }
            if (prefix.stream().anyMatch(s -> s.id.equals("method:" + method))) {
                r.diagnostics.add("METHOD_CYCLE: " + method);
                return;
            }
            if (pending.size() >= 10000) {
                r.diagnostics.add("TASK_LIMIT");
                return;
            }
            List<WriteDbData4MethodCall> evidence;
            try {
                evidence = LiteFlowPathNormalizer.verifyEntry(edge, lookup);
            } catch (IllegalArgumentException ex) {
                r.diagnostics.add("ENTRY_EVIDENCE_INVALID: " + edge.evidence);
                return;
            }
            List<LiteFlowForwardTraversal.Step> next = new ArrayList<>(prefix);
            WriteDbData4MethodCall last = evidence.get(evidence.size() - 1);
            MethodCallLineData endpoint = new MethodCallLineData(0, null, null, last.getCalleeFullMethod(), last.getCalleeMethodHash(), last.getCalleeMethodHash(), last.getRawReturnType(), 0, null, null) {
            };
            next.add(new LiteFlowForwardTraversal.Step(endpoint, edge, "method:" + last.getCalleeFullMethod()));
            if (next.size() > depth + 1 || !emit(r, next, seen)) return;
            for (int k = evidence.size() - 1; k > 0; k--) {
                if (next.size() > depth) return;
                next.add(callerStep(evidence.get(k)));
                if (!emit(r, next, seen)) return;
            }
            if (next.size() > depth) return;
            pending.add(new Task(method, hash, next, evidence.get(0)));
            return;
        }
        if (prefix.stream().anyMatch(s -> s.id.equals(edge.from))) {
            r.diagnostics.add("FRAMEWORK_CYCLE: " + edge.from);
            return;
        }
        List<LiteFlowForwardTraversal.Step> next = new ArrayList<>(prefix);
        next.add(new LiteFlowForwardTraversal.Step(null, edge, edge.from));
        if (!emit(r, next, seen)) return;
        for (LiteFlowIndex.Row parent : index.reverse(edge.from))
            if (parent.kind == LiteFlowIndex.Kind.COMPONENT_REF || parent.kind == LiteFlowIndex.Kind.CHAIN_REF || parent.kind == LiteFlowIndex.Kind.ENTRY)
                expand(parent, next, depth, pending, r, names, seen);
    }

    private static final class Task {
        final String method, hash;
        final List<LiteFlowForwardTraversal.Step> prefix;
        final WriteDbData4MethodCall first;

        Task(String method, String hash, List<LiteFlowForwardTraversal.Step> prefix, WriteDbData4MethodCall first) {
            this.method = method;
            this.hash = hash;
            this.prefix = prefix;
            this.first = first;
        }
    }
}
