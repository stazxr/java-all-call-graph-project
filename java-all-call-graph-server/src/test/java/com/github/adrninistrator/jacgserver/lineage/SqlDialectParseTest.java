package com.github.adrninistrator.jacgserver.lineage;

import com.alibaba.druid.DbType;
import com.alibaba.druid.sql.SQLUtils;
import com.alibaba.druid.sql.ast.SQLStatement;
import com.alibaba.druid.sql.visitor.SchemaStatVisitor;
import com.alibaba.druid.stat.TableStat;
import com.adrninistrator.mybatismysqltableparser.dto.*;
import com.adrninistrator.mybatismysqltableparser.parser.MyBatisXmlSqlParser;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class SqlDialectParseTest {
    private final List<String> report = new ArrayList<>();

    private void log(String s) {
        report.add(s);
        System.out.println(s);
    }

    private boolean probe(String id, DbType dialect, String sql, String... expected) {
        Set<String> actual = new TreeSet<>();
        log("CASE " + id + " dialect=" + dialect + " SQL=" + sql);
        try {
            List<SQLStatement> statements = SQLUtils.parseStatements(sql, dialect);
            if (statements.isEmpty()) throw new IllegalStateException("Empty AST");
            for (SQLStatement statement : statements) {
                SchemaStatVisitor visitor = SQLUtils.createSchemaStatVisitor(dialect);
                statement.accept(visitor);
                for (Map.Entry<TableStat.Name, TableStat> e : visitor.getTables().entrySet()) {
                    String table = e.getKey().toString().toLowerCase(Locale.ROOT);
                    TableStat s = e.getValue();
                    if (s.getSelectCount() > 0) actual.add("SELECT:" + table);
                    if (s.getInsertCount() > 0) actual.add("INSERT:" + table);
                    if (s.getUpdateCount() > 0) actual.add("UPDATE:" + table);
                    if (s.getDeleteCount() > 0) actual.add("DELETE:" + table);
                    log("  TABLE " + table + " " + s);
                }
            }
            Set<String> wanted = new TreeSet<>(Arrays.asList(expected));
            boolean ok = actual.equals(wanted);
            log("  " + (expected.length == 0 ? "REVIEW" : ok ? "MATCH" : "MISMATCH") + " expected=" + wanted + " actual=" + actual);
            return ok;
        } catch (Exception e) {
            log("  FAILED " + e.getClass().getName() + ": " + e.getMessage());
            return false;
        }
    }

    @Test
    public void testDialect() throws Exception {
        DbType pg = DbType.postgresql;
        int total = 0, pass = 0;
        String[][] cases = {{"select", "SELECT * FROM app.users", "SELECT:app.users"}, {"insert", "INSERT INTO app.users(id) VALUES (1)", "INSERT:app.users"}, {"update", "UPDATE app.users SET name='x' WHERE id=1", "UPDATE:app.users"}, {"delete", "DELETE FROM app.users WHERE id=1", "DELETE:app.users"}, {"join", "SELECT u.id FROM app.users u JOIN app.roles r ON u.id=r.id", "SELECT:app.users", "SELECT:app.roles"}, {"subquery", "SELECT * FROM app.users WHERE id IN (SELECT id FROM app.roles)", "SELECT:app.users", "SELECT:app.roles"}, {"cte", "WITH x AS (SELECT id FROM app.roles) SELECT * FROM x", "SELECT:app.roles"}, {"insertSelect", "INSERT INTO app.users(id) SELECT id FROM app.roles", "INSERT:app.users", "SELECT:app.roles"}, {"updateFrom", "UPDATE app.users u SET name=r.name FROM app.roles r WHERE u.id=r.id", "UPDATE:app.users", "SELECT:app.roles"}, {"deleteUsing", "DELETE FROM app.users u USING app.roles r WHERE u.id=r.id", "DELETE:app.users", "SELECT:app.roles"}, {"merge", "MERGE INTO app.users u USING app.roles r ON (u.id=r.id) WHEN MATCHED THEN UPDATE SET name=r.name WHEN NOT MATCHED THEN INSERT (id,name) VALUES (r.id,r.name)", "UPDATE:app.users", "INSERT:app.users", "SELECT:app.roles"}, {"conflict", "INSERT INTO app.users(id) VALUES (1) ON CONFLICT (id) DO UPDATE SET id=1", "INSERT:app.users", "UPDATE:app.users"}, {"returning", "DELETE FROM app.users WHERE id=1 RETURNING id", "DELETE:app.users"}, {"cast", "SELECT id::text FROM app.users", "SELECT:app.users"}, {"quoted", "SELECT * FROM \"app\".\"users\"", "SELECT:app.users"}, {"multi", "UPDATE app.users SET name='x'; DELETE FROM app.roles", "UPDATE:app.users", "DELETE:app.roles"}};
        for (String[] c : cases) {
            total++;
            if (probe(c[0], pg, c[1], Arrays.copyOfRange(c, 2, c.length))) pass++;
        }
        total++;
        if (probe("mysqlBaseline", DbType.mysql, "UPDATE user_role_relation SET DELETED=1 WHERE USER_ID=1", "UPDATE:user_role_relation"))
            pass++;
        log("DIRECT SQL MATCH=" + pass + "/" + total);
        for (String name : Arrays.asList("mysql-mapper.xml", "gauss-mapper.xml")) {
            try (InputStream in = getClass().getResourceAsStream("/lineage/sql/" + name)) {
                assertNotNull(in, name);
                MyBatisMySqlInfo info = new MyBatisXmlSqlParser().parseMybatisXmlSql(in, name);
                assertNotNull(info, name);
                for (Map.Entry<String, MyBatisXmlElement4Statement> e : info.getStatementMap().entrySet()) {
                    int seq = 0;
                    for (String sql : e.getValue().getFullSqlList()) {
                        // XML output is deliberately not rewritten: observe author normalization.
                        probe(name + ":" + e.getKey() + ":" + (++seq), name.startsWith("mysql") ? DbType.mysql : pg, sql);
                    }
                }
            } catch (Exception e) {
                log("XML FAILED " + name + " " + e);
            }
        }
        Path out = Paths.get("target", "sql-dialect-report.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, report, StandardCharsets.UTF_8);
        System.out.println("REPORT=" + out.toAbsolutePath());
        // Compatibility gaps are evidence, not a reason to abort the entire probe.
    }
}
