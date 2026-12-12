package com.github.adrninistrator.jacgserver.lineage.sql;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MybatisParameterNormalizationTest {
    @Test
    void boundParameters() {
        for (String p : Arrays.asList("#{id}", "#{id,jdbcType=BIGINT}",
                "#{name, jdbcType=VARCHAR}", "#{name, jdbcType = VARCHAR}",
                "#{user.name, javaType=String,jdbcType=VARCHAR,typeHandler=demo.Handler}",
                "#{name,\n jdbcType=VARCHAR}")) {
            assertEquals("a=? AND b=?", MybatisParameterNormalizer.normalize("a=" + p + " AND b=" + p));
            for (SqlDialect d : SqlDialect.values()) {
                String sql = "SELECT * FROM demo_user WHERE name=" + p;
                SqlLineageResult r = new DruidSqlDialectParser().parseMapper(sql, d);
                assertEquals(SqlParseStatus.SUCCESS, r.status, r.warnings.toString());
                assertTrue(r.pairs().contains("SELECT:demo_user"));
                assertEquals(sql, r.sql);
                assertEquals(sql, r.originalSql);
            }
        }
    }

    @Test
    void substitutionAndIncompleteTokensRemain() {
        String sql = "SELECT * FROM ${table} WHERE a=#{id, jdbcType=VARCHAR} AND b=#{unfinished";
        assertEquals("SELECT * FROM ${table} WHERE a=? AND b=#{unfinished", MybatisParameterNormalizer.normalize(sql));
        assertEquals("\\#{escaped}", MybatisParameterNormalizer.normalize("\\#{escaped}"));
    }

    @Test
    void mapperXmlAndAnnotations() throws Exception {
        String sql = "SELECT * FROM demo_user WHERE name=#{name, jdbcType=VARCHAR}";
        for (SqlDialect d : SqlDialect.values()) {
            for (String text : Arrays.asList(sql, "<script>" + sql + "</script>")) {
                List<SqlLineageResult> results = MybatisAnnotationSqlExtractor.extract("org.apache.ibatis.annotations.Select", text, d);
                assertFalse(results.isEmpty());
                for (SqlLineageResult r : results) {
                    assertEquals(SqlParseStatus.SUCCESS, r.status, r.warnings.toString());
                    assertTrue(r.pairs().contains("SELECT:demo_user"));
                    assertTrue(r.originalSql.contains("#{name, jdbcType=VARCHAR}"));
                }
            }
            String xml = "<mapper namespace='demo.Mapper'><select id='find'>" + sql + "</select></mapper>";
            java.nio.file.Path jar = java.nio.file.Files.createTempFile("mapper-params", ".jar");
            try {
                try (java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(java.nio.file.Files.newOutputStream(jar))) {
                    out.putNextEntry(new java.util.zip.ZipEntry("mapper.xml"));
                    out.write(xml.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    out.closeEntry();
                }
                List<MapperSqlInfo> hits = new MapperXmlScanner(n -> false).scan(jar, d).index.find("demo.Mapper", "find");
                assertFalse(hits.isEmpty());
                for (MapperSqlInfo hit : hits) {
                    assertEquals(SqlParseStatus.SUCCESS, hit.lineage.status, hit.lineage.warnings.toString());
                    assertTrue(hit.lineage.pairs().contains("SELECT:demo_user"));
                    assertTrue(hit.lineage.originalSql.contains("#{name, jdbcType=VARCHAR}"));
                }
            } finally {
                java.nio.file.Files.deleteIfExists(jar);
            }
        }
    }
}
