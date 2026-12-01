package com.github.adrninistrator.jacgserver.lineage.sql;

import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

//-Dlineage.jar="D:\jacg\zblog.jar"
//-Dlineage.sql.dialect=MYSQL
//-Dlineage.mapper=com.github.stazxr.zblog.base.mapper.UserRoleMapper
//-Dlineage.mapper.method=deleteByUserIdSoft
//-Dlineage.nested.prefix=zblog-
public class MapperSqlIndexTest {
    @Test
    public void scanJar() throws Exception {
        String jar = System.getProperty("lineage.jar");
        org.junit.jupiter.api.Assumptions.assumeTrue(jar != null, "Set lineage.jar");
        String ns = Objects.requireNonNull(System.getProperty("lineage.mapper"), "lineage.mapper");
        String method = Objects.requireNonNull(System.getProperty("lineage.mapper.method"), "lineage.mapper.method");
        String prefix = System.getProperty("lineage.nested.prefix", "");
        MapperScanResult scan = new MapperXmlScanner(new MybatisXmlParserAdapter()::parse, n -> prefix.isEmpty() || n.substring(n.lastIndexOf('/') + 1).startsWith(prefix)).scan(Paths.get(jar), SqlDialect.valueOf(System.getProperty("lineage.sql.dialect", "MYSQL").toUpperCase(Locale.ROOT)));
        System.out.println("archives=" + scan.archives + " xml=" + scan.xmlFiles + " mapper=" + scan.mapperFiles + " sql=" + scan.sqlCount);
        scan.warnings.forEach(System.out::println);
        System.out.println("keys=" + scan.index.keys());
        List<MapperSqlInfo> hits = new SqlLineageService(scan).query(ns, method);
        assertFalse(hits.isEmpty(), "Mapper SQL not found; inspect keys/warnings");
        for (MapperSqlInfo hit : hits) {
            System.out.println(hit.xmlPath + " " + hit.namespace + ":" + hit.sqlId + " #" + hit.sequence + " " + hit.lineage.status + " " + hit.lineage.pairs() + " " + hit.lineage.warnings + " SQL=" + hit.lineage.sql);
        }
    }
}