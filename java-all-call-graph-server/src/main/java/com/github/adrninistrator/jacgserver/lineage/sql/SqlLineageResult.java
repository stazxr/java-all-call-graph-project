package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.*;

public final class SqlLineageResult {
    public final String sql;
    public final SqlDialect dialect;
    public final Map<String, Set<SqlOperation>> tables = new TreeMap<>();
    public final Set<String> procedures = new TreeSet<>();
    public final List<String> warnings = new ArrayList<>();
    public String originalSql;
    public boolean coverageComplete = true;
    public SqlParseStatus status = SqlParseStatus.SUCCESS;

    public SqlLineageResult(String sql, SqlDialect dialect) {
        this.sql = sql;
        this.originalSql = sql;
        this.dialect = dialect;
    }

    void add(String table, SqlOperation op) {
        tables.computeIfAbsent(table, k -> EnumSet.noneOf(SqlOperation.class)).add(op);
    }

    void partial(String warning) {
        if (status != SqlParseStatus.FAILED) status = SqlParseStatus.PARTIAL;
        warnings.add(warning);
    }

    public Set<String> pairs() {
        Set<String> out = new TreeSet<>();
        tables.forEach((t, ops) -> ops.forEach(o -> out.add(o + ":" + t)));
        return out;
    }
}