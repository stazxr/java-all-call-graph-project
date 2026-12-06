package com.github.adrninistrator.jacgserver.lineage.change;

import java.util.*;
import java.util.function.Function;

/**
 * Serial batch execution; resource names are preserved exactly as returned by V0.4.2.
 */
public final class ChangeLineageBatch {
    private ChangeLineageBatch() {
    }

    static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> object(Object v) {
        if (!(v instanceof Map)) throw new IllegalArgumentException("Expected object");
        return (Map<String, Object>) v;
    }

    static Collection<?> array(Object v) {
        if (!(v instanceof Collection)) throw new IllegalArgumentException("Expected collection");
        return (Collection<?>) v;
    }

    static String required(Map<String, Object> m, String k) {
        Object v = m.get(k);
        if (!(v instanceof String) || ((String) v).trim().isEmpty()) throw new IllegalArgumentException("Missing " + k);
        return (String) v;
    }

    public static Map<String, Object> execute(Map<String, Object> resolved, Function<Map<String, Object>, Map<String, Object>> query) {
        Map<String, Map<String, Object>> targets = new TreeMap<>();
        for (Object v : array(resolved.get("queryTargets"))) {
            Map<String, Object> t = object(v);
            String sig = required(t, "fullMethod");
            required(t, "methodHash");
            required(t, "returnType");
            Map<String, Object> old = targets.putIfAbsent(sig, t);
            if (old != null && (!Objects.equals(old.get("methodHash"), t.get("methodHash")) || !Objects.equals(old.get("returnType"), t.get("returnType"))))
                throw new IllegalArgumentException("Conflicting target: " + sig);
        }
        List<Map<String, Object>> methods = new ArrayList<>(), unresolved = new ArrayList<>();
        Map<String, Set<String>> apis = new TreeMap<>(), procedures = new TreeMap<>();
        Map<String, Map<String, Set<String>>> tables = new TreeMap<>();
        List<Map<String, Object>> middlewareResults = new ArrayList<>();
        Map<Map<String, Object>, Set<String>> apiEndpointTargets = new LinkedHashMap<>();
        Object scan = null;
        int success = 0, failed = 0, withWarnings = 0, withUnresolved = 0;
        for (Map<String, Object> t : targets.values()) {
            String sig = required(t, "fullMethod");
            Map<String, Object> row = map("target", t);
            methods.add(row);
            try {
                Map<String, Object> result = new LinkedHashMap<>(query.apply(t));
                if (!sig.equals(result.get("target"))) throw new IllegalStateException("Unexpected lineage target");
                Map<String, Object> summary = object(result.get("impactSummary"));
                // Validate and stage all data before updating global aggregates.
                Set<String> a = strings(summary.get("apis")), p = strings(summary.get("procedures"));
                List<Map<String, Object>> localApis = new ArrayList<>();
                if (summary.get("apiEndpoints") instanceof Collection)
                    for (Object v : array(summary.get("apiEndpoints"))) {
                        Map<String, Object> endpoint = object(v);
                        localApis.add(map("uri", required(endpoint, "uri"), "httpMethod", required(endpoint, "httpMethod")));
                    }
                else for (String uri : a) localApis.add(map("uri", uri, "httpMethod", "UNKNOWN"));
                Map<String, Set<String>> localTables = new TreeMap<>();
                for (Object v : array(summary.get("tables"))) {
                    Map<String, Object> table = object(v);
                    localTables.computeIfAbsent(required(table, "tableName"), k -> new TreeSet<>()).addAll(strings(table.get("operations")));
                }
                List<Map<String, Object>> localUnresolved = new ArrayList<>();
                for (Object v : array(summary.get("unresolvedResources")))
                    localUnresolved.add(map("queryTarget", sig, "resource", object(v)));
                boolean warnings = !array(result.get("warnings")).isEmpty();
                Object localScan = result.remove("sqlScan");
                if (scan == null) scan = localScan;
                a.forEach(n -> apis.computeIfAbsent(n, k -> new TreeSet<>()).add(sig));
                localApis.forEach(n -> apiEndpointTargets.computeIfAbsent(n, k -> new TreeSet<>()).add(sig));
                p.forEach(n -> procedures.computeIfAbsent(n, k -> new TreeSet<>()).add(sig));
                localTables.forEach((n, ops) -> ops.forEach(op -> tables.computeIfAbsent(n, k -> new TreeMap<>()).computeIfAbsent(op, k -> new TreeSet<>()).add(sig)));
                unresolved.addAll(localUnresolved);
                if (summary.get("middleware") instanceof Map)
                    middlewareResults.add(map("queryTarget", sig, "middleware", summary.get("middleware")));
                row.put("queryStatus", "SUCCESS");
                row.put("lineage", result);
                success++;
                if (warnings) withWarnings++;
                if (!localUnresolved.isEmpty()) withUnresolved++;
            } catch (RuntimeException ex) {
                failed++;
                row.put("queryStatus", "FAILED");
                row.put("errorType", ex.getClass().getName());
                row.put("errorMessage", ex.getMessage());
            }
        }
        List<Map<String, Object>> tableRows = new ArrayList<>();
        tables.forEach((name, ops) -> {
            Set<String> refs = new TreeSet<>();
            ops.values().forEach(refs::addAll);
            tableRows.add(map("tableName", name, "operations", new ArrayList<>(ops.keySet()), "queryTargets", refs, "operationTargets", ops));
        });
        List<Map<String, Object>> apiRows = new ArrayList<>();
        apiEndpointTargets.forEach((endpoint, refs) -> {
            Map<String, Object> row = new LinkedHashMap<>(endpoint);
            row.put("queryTargets", refs);
            apiRows.add(row);
        });
        String queryStatus = targets.isEmpty() ? "NO_TARGETS" : failed == 0 ? "SUCCESS" : success == 0 ? "FAILED" : "PARTIAL";
        boolean upstreamPartial = !"SUCCESS".equals(resolved.get("status")) || !"SUCCESS".equals(resolved.get("resolutionStatus"));
        String status = failed > 0 && success == 0 ? "FAILED" : upstreamPartial || failed > 0 ? "PARTIAL" : queryStatus;
        return map("status", status, "queryStatus", queryStatus, "resolvedChanges", resolved, "methodResults", methods, "sqlScan", scan,
                "impactSummary", map("apis", new ArrayList<>(apis.keySet()), "apiTargets", apis, "apiEndpoints", apiRows, "tables", tableRows, "procedures", new ArrayList<>(procedures.keySet()), "procedureTargets", procedures, "unresolvedResources", unresolved, "middlewareResults", middlewareResults),
                "statistics", map("uniqueQueryTargets", targets.size(), "successfulQueries", success, "failedQueries", failed, "queriesWithWarnings", withWarnings, "queriesWithUnresolvedResources", withUnresolved));
    }

    private static Set<String> strings(Object value) {
        Set<String> out = new TreeSet<>();
        for (Object v : array(value)) {
            if (!(v instanceof String)) throw new IllegalArgumentException("Expected string");
            out.add((String) v);
        }
        return out;
    }
}
