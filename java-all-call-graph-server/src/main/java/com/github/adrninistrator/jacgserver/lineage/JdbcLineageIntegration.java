package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.handler.method.*;
import com.adrninistrator.jacg.handler.methodcall.*;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.github.adrninistrator.jacgserver.lineage.jdbc.*;

import java.util.*;

import static com.github.adrninistrator.jacgserver.lineage.LineageService.map;

/*
-Dlineage.upDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.downDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4er"
-Dlineage.jdbc.demoJar="D:/jacg/lineage-test-demo-1.0.0.jar"
-Dlineage.mixed.result=target/lineage-mixed-acceptance.json
 */

/**
 * Integrate only execution points visible in the downstream graph.
 */
final class JdbcLineageIntegration {
    @SuppressWarnings("unchecked")
    static void attach(Map<String, Object> result, ServiceLineageContext ctx, LineageEngineAdapter engine) {
        Map<String, Object> down = (Map<String, Object>) result.get("downstream");
        List<Map<String, Object>> nodes = LineageImpactAssembler.rows(down, "nodes"), edges = LineageImpactAssembler.rows(down, "edges");
        List<Map<String, Object>> diagnostics = new ArrayList<>();
        down.put("jdbcDiagnostics", diagnostics);
        Map<Object, Map<String, Object>> incoming = new HashMap<>(), byId = new HashMap<>();
        Map<Object, List<Map<String, Object>>> outgoing = new HashMap<>();
        for (Map<String, Object> n : nodes) byId.put(n.get("id"), n);
        for (Map<String, Object> e : edges) {
            incoming.put(e.get("target"), e);
            outgoing.computeIfAbsent(e.get("source"), k -> new ArrayList<>()).add(e);
        }
        // Cache raw call records for this request, including absent records.
        QueryLookupCache<Integer, WriteDbData4MethodCall> calls = new QueryLookupCache<>();
        boolean hasNativeCall = edges.stream().anyMatch(e -> !NativeResourceContext.isBoundary(e)
                && e.get("callId") instanceof Number);
        if (!hasNativeCall) return;
        try (MethodCallHandler ch = new MethodCallHandler(engine.configuration(ctx.downDir))) {
            Map<Object, Map<Integer, Map<String, Object>>> candidates = new HashMap<>();
            for (Map<String, Object> n : nodes) {
                Map<Integer, Map<String, Object>> visible = new LinkedHashMap<>();
                for (Map<String, Object> e : outgoing.getOrDefault(n.get("id"), Collections.emptyList())) {
                    if (NativeResourceContext.isBoundary(e)) continue;
                    if (!(e.get("callId") instanceof Number)) continue;
                    int id = ((Number) e.get("callId")).intValue();
                    WriteDbData4MethodCall c = calls.get(id, ch::queryMethodCallByCallId);
                    if (c != null && jdbc(c.getCalleeFullMethod())) visible.put(id, byId.get(e.get("target")));
                }
                if (!visible.isEmpty()) candidates.put(n.get("id"), visible);
            }
            // Ordinary Java/MyBatis paths do not need bytecode or argument handlers.
            if (candidates.isEmpty()) return;
            try (MethodInfoHandler mh = new MethodInfoHandler(engine.configuration(ctx.downDir));
                 MethodCallInfoHandler ih = new MethodCallInfoHandler(engine.configuration(ctx.downDir));
                 MethodArgReturnHandler rh = new MethodArgReturnHandler(engine.configuration(ctx.downDir))) {
                JdbcBytecodeReader b = new JdbcBytecodeReader(ctx.jarPath, mh, ch, ih);
                JdbcSqlSourceResolver resolver = new JdbcSqlSourceResolver(ch, ih, rh, new JdbcBuilderResolver(b), new JdbcBatchResolver(b, ch, ih));
                JacgJdbcReader reader = new JacgJdbcReader(ch, ih);
                for (Map<String, Object> n : nodes) {
                    Map<Integer, Map<String, Object>> visible = candidates.get(n.get("id"));
                    if (visible == null) continue;
                    List<Integer> path = new ArrayList<>();
                    Map<String, Object> cursor = n;
                    while (incoming.containsKey(cursor.get("id"))) {
                        Map<String, Object> e = incoming.get(cursor.get("id"));
                        if (NativeResourceContext.isBoundary(e)) break;
                        if (!(e.get("callId") instanceof Number)) {
                            cursor = null;
                            break;
                        }
                        path.add(((Number) e.get("callId")).intValue());
                        cursor = byId.get(e.get("source"));
                    }
                    Collections.reverse(path);
                    String root = cursor == null ? null : (String) cursor.get("methodHash"), hash = root;
                    boolean valid = root != null && path.size() <= 10;
                    for (int id : path) {
                        if (!valid) break;
                        WriteDbData4MethodCall c = calls.get(id, ch::queryMethodCallByCallId);
                        if (c == null || c.getEnabled() != 1 || !Objects.equals(hash, c.getCallerMethodHash())) {
                            valid = false;
                            break;
                        }
                        hash = c.getCalleeMethodHash();
                    }
                    if (!valid || !Objects.equals(hash, n.get("methodHash"))) {
                        diagnostics.add(map("type", "JDBC", "nodeId", n.get("id"), "method", n.get("method"), "callPath", path, "reason", "JDBC_PATH_UNRESOLVED"));
                        continue;
                    }
                    JdbcExtractor.Result r = resolver.extract(root, path, reader, ctx.dialect);
                    for (JdbcExtractor.Evidence ev : r.evidence) {
                        Map<String, Object> target = visible.get(ev.executionCallId);
                        if (target == null) continue;
                        Map<String, Object> detail = map("type", "JDBC", "source", "JDBC", "method", ev.jdbcMethod, "callerMethod", n.get("method"), "rootMethodHash", root, "callPath", new ArrayList<>(path), "executionCallId", ev.executionCallId, "sqlCallId", ev.sqlCallId, "line", ev.line, "sql", ev.parsed.sql, "originalSql", ev.parsed.originalSql, "tables", ev.parsed.tables, "procedures", ev.parsed.procedures, "parseStatus", ev.parsed.status.name(), "coverageComplete", ev.parsed.coverageComplete, "warnings", ev.parsed.warnings, "sourceResolution", r.sourceResolutions.get(ev.sqlCallId), "receiverResolution", r.receiverResolutions.get(ev.executionCallId));
                        List<Object> details = new ArrayList<>((List<Object>) target.get("details"));
                        details.add(detail);
                        target.put("details", details);
                        List<String> types = new ArrayList<>((List<String>) target.get("types"));
                        if (!types.contains("JDBC")) types.add("JDBC");
                        target.put("types", types);
                        List<Map<String, Object>> paths = LineageImpactAssembler.rows(down, "paths");
                        if (paths.stream().noneMatch(x -> Objects.equals(x.get("endpointId"), target.get("id")) && ((List<?>) x.get("types")).contains("JDBC"))) {
                            List<Object> ids = new ArrayList<>();
                            Map<String, Object> t = target;
                            while (t != null) {
                                ids.add(t.get("id"));
                                Map<String, Object> edge = incoming.get(t.get("id"));
                                t = edge == null ? null : byId.get(edge.get("source"));
                            }
                            Collections.reverse(ids);
                            paths.add(map("nodeIds", ids, "endpointId", target.get("id"), "types", types));
                        }
                    }
                    r.unresolved.forEach((id, w) -> {
                        if (visible.containsKey(id))
                            diagnostics.add(map("type", "JDBC", "nodeId", visible.get(id).get("id"), "method", n.get("method"), "callPath", new ArrayList<>(path), "callId", id, "reason", "JDBC_UNRESOLVED", "warnings", w));
                    });
                }
            }
        }
    }

    private static boolean jdbc(String m) {
        return JdbcExtractor.isJdbcCall(m);
    }
}
