package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.sql.*;

import java.util.*;
import java.nio.file.*;
import java.util.zip.*;

import static com.github.adrninistrator.jacgserver.lineage.LineageImpactAssembler.map;

public class LineageImpactSmoke {
    public static void main(String[] args) throws Exception {
        Path jar = Files.createTempFile("impact", ".jar");
        try {
            try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
                z.putNextEntry(new ZipEntry("mapper.xml"));
                z.write("<mapper namespace='demo.Mapper'/>".getBytes("UTF-8"));
                z.closeEntry();
            }
            ServiceLineageContext ctx = ServiceLineageContext.scan("demo", jar, SqlDialect.MYSQL, "up", "down", n -> true, (in, path, d) -> {
                Map<String, List<SqlLineageResult>> m = new LinkedHashMap<>();
                DruidSqlDialectParser p = new DruidSqlDialectParser();
                m.put("demo.Mapper:change", Arrays.asList(p.parse("UPDATE users SET id=1", d), p.parse("DELETE FROM users", d)));
                return m;
            });
            Map<String, Object> a = map("id", "u0", "details", Arrays.asList(map("type", "API", "uris", Arrays.asList("/a", "/a"))));
            Map<String, Object> b = map("id", "d0", "method", "demo.Mapper:change()", "types", Arrays.asList("MYBATIS"), "details", LineageImpactAssembler.sqlDetails(ctx.sqlService, "demo.Mapper:change()"));
            Map<String, Object> c = map("id", "d1", "method", "demo.Mapper:insert(java.lang.Object)", "types", Collections.emptyList(), "details", Collections.emptyList());
            Map<String, Object> e = map("id", "d2", "method", "com.baomidou.mybatisplus.core.mapper.BaseMapper:insert(java.lang.Object)", "types", Collections.emptyList(), "details", Collections.emptyList());
            Map<String, Object> result = map("upstream", map("nodes", Arrays.asList(a)), "downstream", map("nodes", Arrays.asList(b, c, e), "edges", Arrays.asList(map("source", "d1", "target", "d2"))));
            LineageImpactAssembler.assemble(result, ctx);
            Map<?, ?> s = (Map<?, ?>) result.get("impactSummary");
            if (!s.get("apis").toString().equals("[/a]") || !s.get("tables").toString().equals("[{tableName=users, operations=[DELETE, UPDATE]}]") || ((List<?>) s.get("sqlEvidence")).size() != 1 || ((List<?>) s.get("unresolvedResources")).size() != 1)
                throw new AssertionError(s);
            System.out.println("PASS " + s);
            System.out.println(result.get("sqlScan"));
        } finally {
            Files.deleteIfExists(jar);
        }
    }
}
