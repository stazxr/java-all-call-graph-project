package com.github.adrninistrator.jacgserver.lineage.sql;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class SpecialDmlTest {
    private void check(SqlDialect dialect, String sql, String... expected) {
        SqlLineageResult r = new DruidSqlDialectParser().parse(sql, dialect);
        assertEquals(SqlParseStatus.SUCCESS, r.status, r.warnings.toString());
        assertEquals(new TreeSet<>(Arrays.asList(expected)), r.pairs());
    }

    @Test
    public void mysqlUpsert() {
        check(SqlDialect.MYSQL, "INSERT INTO demo_user(id,user_name) VALUES(1,'x') ON DUPLICATE KEY UPDATE user_name=VALUES(user_name)", "INSERT:demo_user", "UPDATE:demo_user");
    }

    @Test
    public void mysqlPlainAndIgnore() {
        check(SqlDialect.MYSQL, "INSERT INTO demo_user(id) VALUES(1)", "INSERT:demo_user");
        check(SqlDialect.MYSQL, "INSERT IGNORE INTO demo_user(id) VALUES(1)", "INSERT:demo_user");
        check(SqlDialect.MYSQL, "INSERT INTO demo_user(user_name) VALUES('ON DUPLICATE KEY UPDATE')", "INSERT:demo_user");
    }

    @Test
    public void mysqlReplace() {
        check(SqlDialect.MYSQL, "REPLACE INTO demo_user(id) VALUES(1)", "INSERT:demo_user", "DELETE:demo_user");
    }

    @Test
    public void gaussMerge() {
        String base = "MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) ";
        String update = "WHEN MATCHED THEN UPDATE SET user_name=s.user_name ";
        String insert = "WHEN NOT MATCHED THEN INSERT (id,user_name) VALUES(s.id,s.user_name)";
        check(SqlDialect.GAUSS, base + update + insert, "SELECT:demo_user_stage", "INSERT:demo_user", "UPDATE:demo_user");
        check(SqlDialect.GAUSS, base + update, "SELECT:demo_user_stage", "UPDATE:demo_user");
        check(SqlDialect.GAUSS, base + insert, "SELECT:demo_user_stage", "INSERT:demo_user");
    }

    @Test
    public void gaussConflict() {
        check(SqlDialect.GAUSS, "INSERT INTO demo_user(id) VALUES(1) ON CONFLICT(id) DO UPDATE SET id=1", "INSERT:demo_user", "UPDATE:demo_user");
        check(SqlDialect.GAUSS, "INSERT INTO demo_user(id) VALUES(1) ON CONFLICT(id) DO NOTHING", "INSERT:demo_user");
    }
}
