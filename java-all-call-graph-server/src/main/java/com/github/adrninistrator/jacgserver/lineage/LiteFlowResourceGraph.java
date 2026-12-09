package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;

import java.util.*;
import java.util.function.Function;

/**
 * Converts verified query-order paths to the existing resource graph contract.
 */
final class LiteFlowResourceGraph {
    static Map<String, Object> assemble(LiteFlowForwardTraversal.Result traversal, boolean up, int depth,
                                        Function<Integer, WriteDbData4MethodCall> lookup,
                                        Function<MethodCallLineData, Map<String, Object>> classify, List<String> warnings) {
        List<Map<String, Object>> nodes = new ArrayList<>(), edges = new ArrayList<>(), paths = new ArrayList<>();
        Map<List<Object>, String> prefixes = new HashMap<>();
        warnings.addAll(traversal.diagnostics);
        for (List<LiteFlowForwardTraversal.Step> path : traversal.paths) {
            List<LiteFlowPathNormalizer.Node> normalized;
            try {
                normalized = LiteFlowPathNormalizer.normalize(path, up, lookup);
            } catch (IllegalArgumentException ex) {
                warnings.add("LITEFLOW_PATH_INVALID: " + ex.getMessage());
                continue;
            }
            String parent = null;
            List<String> ids = new ArrayList<>();
            for (LiteFlowPathNormalizer.Node n : normalized) {
                if (n.level > depth) break;
                MethodCallLineData r = n.nativeRow;
                List<Object> key = Arrays.asList(parent, n.id, n.frameworkEdge, r == null ? null : r.getActualMethodHash(), r == null ? null : r.getRawMethodHash(), r == null ? null : r.getMethodReturnType(), n.callId, r == null ? null : r.getCycleCallLevel());
                String id = prefixes.get(key);
                if (id == null) {
                    id = (up ? "u" : "d") + nodes.size();
                    Map<String, Object> node = r == null ? LineageService.map("method", n.id, "types", new ArrayList<String>(), "details", new ArrayList<Object>(), "frameworkNode", true) : new LinkedHashMap<>(classify.apply(r));
                    node.putAll(LineageService.map("id", id, "level", n.level, "methodHash", r == null ? null : r.getActualMethodHash(), "rawMethodHash", r == null ? null : r.getRawMethodHash(), "cycleLevel", r == null ? null : r.getCycleCallLevel()));
                    if (parent != null) {
                        Map<String, Object> edge = LineageService.map("source", up ? id : parent, "target", up ? parent : id);
                        if (n.frameworkEdge != null)
                            edge.putAll(LineageService.map("frameworkBoundary", true, "frameworkKind", n.frameworkEdge.kind.name(), "frameworkEvidence", n.frameworkEdge.evidence));
                        else {
                            if (n.callId == null || r == null) {
                                warnings.add("LITEFLOW_NATIVE_EDGE_MISSING: " + n.id);
                                break;
                            }
                            edge.putAll(LineageService.map("callId", n.callId, "lineNumber", r.getCallerLineNumber(), "callType", r.getCallType()));
                        }
                        edges.add(edge);
                    }
                    nodes.add(node);
                    prefixes.put(key, id);
                    if (!((List<?>) node.get("types")).isEmpty()) {
                        List<String> endpoint = new ArrayList<>(ids);
                        endpoint.add(id);
                        if (up) Collections.reverse(endpoint);
                        paths.add(LineageService.map("nodeIds", endpoint, "endpointId", id, "types", node.get("types")));
                    }
                }
                ids.add(id);
                parent = id;
            }
        }
        return LineageService.map("nodes", nodes, "edges", edges, "paths", paths);
    }
}
