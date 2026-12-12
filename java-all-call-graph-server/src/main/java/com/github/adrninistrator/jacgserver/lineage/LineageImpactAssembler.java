package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.sql.*;

import java.util.*;

public final class LineageImpactAssembler {
    static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> rows(Map<String, Object> m, String k) {
        return (List<Map<String, Object>>) m.get(k);
    }

    public static List<Map<String, Object>> sqlDetails(SqlLineageService service, String full) {
        List<Map<String, Object>> out = new ArrayList<>();
        int c = full.indexOf(':'), p = full.indexOf('(', c);
        if (c < 1 || p < c) return out;
        String ns = full.substring(0, c), id = full.substring(c + 1, p);
        List<MapperSqlInfo> hits = service.query(ns, id);
        List<SqlLineageResult> group = new ArrayList<>();
        String path = null;
        for (MapperSqlInfo hit : hits) {
            if (!group.isEmpty() && (hit.sequence == 1 || !Objects.equals(path, hit.xmlPath))) {
                out.add(xmlDetail(ns, id, full, path, group));
                group = new ArrayList<>();
            }
            path = hit.xmlPath;
            group.add(hit.lineage);
        }
        if (!group.isEmpty()) out.add(xmlDetail(ns, id, full, path, group));
        return out;
    }

    private static Map<String, Object> xmlDetail(String ns, String id, String full, String path, List<SqlLineageResult> group) {
        Map<String, Object> m = StatementEvidence.build(ns, id, group);
        m.putAll(map("type", "MYBATIS", "method", full, "source", "MAPPER_XML", "xml", path));
        return m;
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> scanReport(SqlLineageService sqlService) {
        MapperScanResult scan = sqlService.scanResult();
        Map<String, Integer> counts = new TreeMap<>();
        List<Map<String, Object>> failed = new ArrayList<>();
        for (String key : scan.index.keys()) {
            int c = key.indexOf(':');
            for (MapperSqlInfo hit : scan.index.find(key.substring(0, c), key.substring(c + 1))) {
                counts.merge(hit.lineage.status.name(), 1, Integer::sum);
                if (hit.lineage.status != SqlParseStatus.SUCCESS)
                    failed.add(map("mapperClass", hit.namespace, "sqlId", hit.sqlId, "sequence", hit.sequence, "xml", hit.xmlPath, "statementId", hit.namespace + "." + hit.sqlId, "originalSql", hit.lineage.originalSql, "sql", hit.lineage.sql, "parseStatus", hit.lineage.status.name(), "warnings", hit.lineage.warnings));
            }
        }
        Map<String, Integer> statementCounts = new TreeMap<>();
        int statementCount = 0;
        List<Map<String, Object>> statementDetails = new ArrayList<>();
        for (String key : scan.index.keys()) {
            int c = key.indexOf(':');
            for (Map<String, Object> detail : sqlDetails(sqlService, key + "()")) {
                statementCount++;
                statementDetails.add(detail);
                statementCounts.merge(String.valueOf(detail.get("parseStatus")), 1, Integer::sum);
            }
        }
        return map("archives", scan.archives, "xmlFiles", scan.xmlFiles, "mapperFiles", scan.mapperFiles, "sqlCount", scan.sqlCount, "statementCount", statementCount, "sqlVariantCount", scan.sqlCount, "statementStatusCounts", statementCounts, "statementDetails", statementDetails, "statusCounts", counts, "nonSuccessSqlDetails", failed, "warnings", scan.warnings);
    }

    public static void assemble(Map<String, Object> result, ServiceLineageContext ctx) {
        Map<String, Object> up = (Map<String, Object>) result.get("upstream"), down = (Map<String, Object>) result.get("downstream");
        Set<String> apis = new TreeSet<>();
        Set<Map<String, Object>> apiEndpoints = new LinkedHashSet<>();
        Map<String, Set<String>> tables = new TreeMap<>();
        List<Map<String, Object>> unresolved = new ArrayList<>(), evidence = new ArrayList<>();
        for (Map<String, Object> n : rows(up, "nodes"))
            for (Map<String, Object> d : rows(n, "details"))
                if ("API".equals(d.get("type"))) {
                    apis.addAll((List<String>) d.get("uris"));
                    apiEndpoints.addAll(d.get("apiEndpoints") instanceof Collection ? (Collection<Map<String, Object>>) d.get("apiEndpoints") : ApiHttpMethods.endpoints((List<String>) d.get("uris"), Collections.singleton("UNKNOWN")));
                }
        Set<Object> mpParents = new HashSet<>(), mpChildren = new HashSet<>();
        for (Map<String, Object> n : rows(down, "nodes"))
            if (String.valueOf(n.get("method")).startsWith("com.baomidou.mybatisplus.core.mapper.BaseMapper:"))
                for (Map<String, Object> e : rows(down, "edges"))
                    if (Objects.equals(e.get("target"), n.get("id"))) {
                        mpParents.add(e.get("source"));
                        mpChildren.add(e.get("target"));
                    }
        for (Map<String, Object> n : rows(down, "nodes")) {
            boolean found = false;
            for (Map<String, Object> d : rows(n, "details"))
                if ("JDBC".equals(d.get("type"))) {
                    Map<String, Set<SqlOperation>> t = (Map<String, Set<SqlOperation>>) d.get("tables");
                    t.forEach((name, ops) -> {
                        for (SqlOperation op : ops) tables.computeIfAbsent(name, k -> new TreeSet<>()).add(op.name());
                    });
                    evidence.add(map("nodeId", n.get("id"), "detail", d));
                } else if ("MYBATIS".equals(d.get("type")) && ("MAPPER_XML".equals(d.get("source")) || "MAPPER_ANNOTATION".equals(d.get("source")))) {
                    found = true;
                    Map<String, Set<SqlOperation>> t = (Map<String, Set<SqlOperation>>) d.get("tables");
                    t.forEach((name, ops) -> {
                        for (SqlOperation op : ops) tables.computeIfAbsent(name, k -> new TreeSet<>()).add(op.name());
                    });
                    evidence.add(map("nodeId", n.get("id"), "detail", d));
                    if (!"SUCCESS".equals(d.get("parseStatus")))
                        unresolved.add(map("type", "MYBATIS", "nodeId", n.get("id"), "method", d.get("method"), "reason", d.get("parseStatus"), "warnings", d.get("warnings")));
                }
            if (!found && !mpChildren.contains(n.get("id")) && (mpParents.contains(n.get("id")) || String.valueOf(n.get("method")).startsWith("com.baomidou.mybatisplus.core.mapper.BaseMapper:"))) {
                unresolved.add(map("type", "MYBATIS_PLUS", "nodeId", n.get("id"), "method", n.get("method"), "reason", "GENERATED_SQL_NOT_SUPPORTED"));
            } else if (!found && !mpChildren.contains(n.get("id")) && ((List<?>) n.get("types")).contains("MAPPER_UNRESOLVED"))
                unresolved.add(map("type", "MYBATIS", "nodeId", n.get("id"), "method", n.get("method"), "reason", "MAPPER_SQL_NOT_FOUND"));
        }
        Object jdbcDiagnostics = down.get("jdbcDiagnostics");
        if (jdbcDiagnostics instanceof List) unresolved.addAll((List<Map<String, Object>>) jdbcDiagnostics);
        Set<String> procedures = new TreeSet<>();
        for (Map<String, Object> e : evidence) {
            Map<String, Object> d = (Map<String, Object>) e.get("detail");
            Object names = d.get("procedures");
            if (names instanceof Collection)
                for (Object name : (Collection<?>) names) procedures.add(String.valueOf(name));
        }
        List<Map<String, Object>> tableList = new ArrayList<>();
        tables.forEach((name, ops) -> tableList.add(map("tableName", name, "operations", ops)));
        result.put("serviceName", ctx.serviceName);
        result.put("sqlDialect", ctx.dialect.name());
        result.put("sqlScan", ctx.sqlScanReport());
        result.put("impactSummary", map("apis", apis, "apiEndpoints", apiEndpoints, "tables", tableList, "procedures", procedures, "databaseResources", DatabaseResources.from(tableList, procedures), "unresolvedResources", unresolved, "sqlEvidence", evidence));
    }
}
