package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.*;

public class DynamicV042Smoke {
    static void check(boolean b, String m) {
        if (!b) throw new AssertionError(m);
    }

    public static void main(String[] args) {
        StringBuilder s = new StringBuilder("<script>SELECT * FROM users <where>");
        for (int i = 0; i < 20; i++) s.append("<if test=\"p" + i + " != null\">AND c" + i + "=#{p" + i + "}</if>");
        s.append("</where></script>");
        List<SqlLineageResult> r = DynamicSqlExtractor.script(s.toString(), SqlDialect.MYSQL);
        check(r.size() == 1 && r.get(0).status == SqlParseStatus.SUCCESS && r.get(0).sql.contains("c19") && r.get(0).originalSql.contains("<if"), "20 if");
        System.out.println("PASS 20 if -> 1 variant");
        r = DynamicSqlExtractor.script("<script>SELECT * FROM <choose><when test=\"a\">a_user</when><otherwise>b_user</otherwise></choose></script>", SqlDialect.MYSQL);
        Map<String, Object> m = StatementEvidence.build("demo.Mapper", "find", r);
        check(r.size() == 2 && m.get("statementId").equals("demo.Mapper.find") && ((Map<?, ?>) m.get("tables")).size() == 2, "choose");
        System.out.println("PASS choose + statement aggregation");
        r = DynamicSqlExtractor.script("<script>INSERT INTO users(id) VALUES <foreach collection=\"ids\" item=\"id\" separator=\",\">(#{id})</foreach></script>", SqlDialect.MYSQL);
        check(r.size() == 1 && r.get(0).status == SqlParseStatus.SUCCESS && r.get(0).originalSql.contains("<foreach"), "foreach");
        System.out.println("PASS foreach originalSql");
        r = DynamicSqlExtractor.script("<script>SELECT * FROM users <where><if test=\"a\">name=#{a}</if><if test=\"b\">id=#{b}</if></where></script>", SqlDialect.MYSQL);
        check(r.stream().anyMatch(x -> x.status == SqlParseStatus.FAILED) && r.stream().anyMatch(x -> x.status == SqlParseStatus.SUCCESS), "fallback");
        System.out.println("PASS invalid max + fallback");
    }
}
