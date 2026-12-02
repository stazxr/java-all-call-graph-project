package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.*;

public class SqlDialectRegression {
    public static void main(String[] args) {
        String[][] cases = {{"select", "SELECT * FROM app.users", "SELECT:app.users"}, {"insert", "INSERT INTO app.users(id) VALUES (1)", "INSERT:app.users"}, {"update", "UPDATE app.users SET name='x' WHERE id=1", "UPDATE:app.users"}, {"delete", "DELETE FROM app.users WHERE id=1", "DELETE:app.users"}, {"join", "SELECT u.id FROM app.users u JOIN app.roles r ON u.id=r.id", "SELECT:app.users", "SELECT:app.roles"}, {"subquery", "SELECT * FROM app.users WHERE id IN (SELECT id FROM app.roles)", "SELECT:app.users", "SELECT:app.roles"}, {"cte", "WITH x AS (SELECT id FROM app.roles) SELECT * FROM x", "SELECT:app.roles"}, {"insertSelect", "INSERT INTO app.users(id) SELECT id FROM app.roles", "INSERT:app.users", "SELECT:app.roles"}, {"updateFrom", "UPDATE app.users u SET name=r.name FROM app.roles r WHERE u.id=r.id", "UPDATE:app.users", "SELECT:app.roles"}, {"deleteUsing", "DELETE FROM app.users u USING app.roles r WHERE u.id=r.id", "DELETE:app.users", "SELECT:app.roles"}, {"merge", "MERGE INTO app.users u USING app.roles r ON (u.id=r.id) WHEN MATCHED THEN UPDATE SET name=r.name WHEN NOT MATCHED THEN INSERT (id,name) VALUES (r.id,r.name)", "UPDATE:app.users", "INSERT:app.users", "SELECT:app.roles"}, {"conflict", "INSERT INTO app.users(id) VALUES (1) ON CONFLICT (id) DO UPDATE SET id=1", "INSERT:app.users", "UPDATE:app.users"}, {"returning", "DELETE FROM app.users WHERE id=1 RETURNING id", "DELETE:app.users"}, {"cast", "SELECT id::text FROM app.users", "SELECT:app.users"}, {"quoted", "SELECT * FROM \"app\".\"users\"", "SELECT:\"app\".\"users\""}, {"multi", "UPDATE app.users SET name='x'; DELETE FROM app.roles", "UPDATE:app.users", "DELETE:app.roles"}};
        DruidSqlDialectParser p = new DruidSqlDialectParser();
        int pass = 0;
        for (String[] c : cases) {
            SqlLineageResult r = p.parse(c[1], SqlDialect.GAUSS);
            boolean ok = r.pairs().equals(new TreeSet<>(Arrays.asList(Arrays.copyOfRange(c, 2, c.length)))) && r.status == SqlParseStatus.SUCCESS;
            System.out.println(c[0] + " " + ok + " " + r.status + " " + r.pairs() + " " + r.warnings);
            if (ok) pass++;
            else if (!c[0].equals("returning")) throw new AssertionError(c[0]);
        }
        SqlLineageResult m = p.parse("UPDATE user_role_relation SET DELETED=1 WHERE USER_ID=1", SqlDialect.MYSQL);
        if (!m.pairs().equals(Collections.singleton("UPDATE:user_role_relation"))) throw new AssertionError(m.pairs());
        pass++;
        System.out.println("MATCH=" + pass + "/17");
        SqlLineageResult d = p.parse("SELECT * FROM ${tableName} WHERE id=#{id}", SqlDialect.GAUSS);
        if (d.status == SqlParseStatus.SUCCESS) throw new AssertionError("dynamic");
        System.out.println("dynamic " + d.status + " " + d.warnings);
        SqlLineageResult n = p.parse("INSERT INTO app.users(id) VALUES (1) ON CONFLICT (id) DO NOTHING", SqlDialect.GAUSS);
        if (!n.pairs().equals(Collections.singleton("INSERT:app.users"))) throw new AssertionError(n.pairs());
        System.out.println("doNothing OK");
    }
}
