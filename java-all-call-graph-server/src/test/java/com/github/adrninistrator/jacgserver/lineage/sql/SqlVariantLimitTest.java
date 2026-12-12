package com.github.adrninistrator.jacgserver.lineage.sql;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

import static org.junit.jupiter.api.Assertions.*;

class SqlVariantLimitTest {
    @TempDir
    Path dir;

    private String body() {
        StringBuilder s = new StringBuilder("SELECT * FROM demo_user WHERE 1=1 ");
        for (int i = 0; i < 7; i++)
            s.append("<choose><when test=\"x\"> AND c").append(i).append("=1 </when><otherwise> AND c").append(i).append("=2 </otherwise></choose>");
        return s.toString();
    }

    private void check(List<SqlLineageResult> rows, int limit) {
        assertEquals(limit, rows.size());
        for (SqlLineageResult r : rows) {
            assertTrue(r.pairs().contains("SELECT:demo_user"));
            assertEquals(limit < 128, r.warnings.contains("DYNAMIC_VARIANT_LIMIT: " + limit));
            assertEquals(limit == 128, r.coverageComplete);
        }
    }

    @Test
    void annotationLimits() {
        String script = "<script>" + body() + "</script>";
        check(MybatisAnnotationSqlExtractor.extract("org.apache.ibatis.annotations.Select", script, SqlDialect.MYSQL), 64);
        check(MybatisAnnotationSqlExtractor.extract("org.apache.ibatis.annotations.Select", script, SqlDialect.MYSQL, 128), 128);
        check(MybatisAnnotationSqlExtractor.extract("org.apache.ibatis.annotations.Select", script, SqlDialect.MYSQL, 32), 32);
    }

    @Test
    void mapperLimits() throws Exception {
        Path jar = dir.resolve("mapper.jar");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("Mapper.xml"));
            z.write(("<mapper namespace=\"demo.Mapper\"><select id=\"find\">" + body() + "</select></mapper>").getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
        for (int limit : new int[]{64, 128, 32}) {
            List<SqlLineageResult> rows = new ArrayList<>();
            for (MapperSqlInfo i : new MapperXmlScanner(n -> true, limit).scan(jar, SqlDialect.MYSQL).index.find("demo.Mapper", "find"))
                rows.add(i.lineage);
            check(rows, limit);
        }
    }
}
