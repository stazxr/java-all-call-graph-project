package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.*;

public final class StatementEvidence {
    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    public static Map<String, Object> build(String ns, String id, List<SqlLineageResult> rs) {
        if (rs.isEmpty()) throw new IllegalArgumentException("Empty statement");
        List<Map<String, Object>> variants = new ArrayList<>();
        Map<String, Set<SqlOperation>> tables = new TreeMap<>();
        Set<String> procedures = new TreeSet<>(), warnings = new LinkedHashSet<>();
        boolean complete = true, all = true, failed = true;
        int seq = 0;
        for (SqlLineageResult r : rs) {
            variants.add(map("sequence", ++seq, "sql", r.sql, "parseStatus", r.status.name(), "tables", r.tables, "procedures", r.procedures, "warnings", r.warnings));
            r.tables.forEach((k, v) -> tables.computeIfAbsent(k, x -> EnumSet.noneOf(SqlOperation.class)).addAll(v));
            procedures.addAll(r.procedures);
            warnings.addAll(r.warnings);
            complete &= r.coverageComplete && r.status == SqlParseStatus.SUCCESS;
            all &= r.status == SqlParseStatus.SUCCESS;
            failed &= r.status == SqlParseStatus.FAILED;
        }
        SqlLineageResult first = rs.get(0);
        return map("mapperClass", ns, "sqlId", id, "statementId", ns + "." + id, "originalSql", first.originalSql, "sql", first.sql, "sequence", 1, "dialect", first.dialect.name(), "parseStatus", all && complete ? "SUCCESS" : failed ? "FAILED" : "PARTIAL", "coverageComplete", complete, "tables", tables, "procedures", procedures, "warnings", warnings, "sqlVariants", variants);
    }
}
