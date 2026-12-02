package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.sql.*;

import java.util.*;

public class SqlV04Smoke {
    public static void main(String[] args) {
        String prefix = "org.apache.ibatis.annotations.";
        for (SqlDialect d : SqlDialect.values()) {
            SqlLineageResult r = MybatisAnnotationSqlExtractor.extract(prefix + "Select", Arrays.asList("SELECT *", "FROM users"), d).get(0);
            if (!r.pairs().contains("SELECT:users") || r.status != SqlParseStatus.SUCCESS)
                throw new AssertionError(r.pairs());
            for (String sql : Arrays.asList("CALL app.sync_user(?)", "{call app.sync_user(?)}")) {
                r = new DruidSqlDialectParser().parse(sql, d);
                if (!r.procedures.contains("app.sync_user") || !r.tables.isEmpty() || r.status != SqlParseStatus.SUCCESS)
                    throw new AssertionError(sql);
            }
            for (String kind : Arrays.asList("SelectProvider", "Select")) {
                r = MybatisAnnotationSqlExtractor.extract(prefix + kind, "<script>SELECT * FROM users</script>", d).get(0);
                if (r.status != (kind.endsWith("Provider") ? SqlParseStatus.PARTIAL : SqlParseStatus.SUCCESS)) throw new AssertionError(kind);
            }
            System.out.println(d + " annotation / CALL / unresolved PASS");
        }
    }
}
