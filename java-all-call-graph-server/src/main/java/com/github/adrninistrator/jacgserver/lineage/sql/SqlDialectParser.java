package com.github.adrninistrator.jacgserver.lineage.sql;

public interface SqlDialectParser {
    SqlLineageResult parse(String sql, SqlDialect dialect);
}