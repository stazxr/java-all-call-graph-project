package com.github.adrninistrator.jacgserver.lineage.sql;

import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.charset.StandardCharsets;

public class MapperScannerSmoke {
    static byte[] zip(String[] names, byte[][] data) throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(b)) {
            for (int i = 0; i < names.length; i++) {
                z.putNextEntry(new ZipEntry(names[i]));
                z.write(data[i]);
                z.closeEntry();
            }
        }
        return b.toByteArray();
    }

    public static void main(String[] args) throws Exception {
        byte[] xml = ("<!DOCTYPE mapper SYSTEM 'https://invalid.example/mybatis.dtd'><mapper namespace='demo.Mapper'/>").getBytes(StandardCharsets.UTF_8);
        byte[] inner = zip(new String[]{"mapper/b.xml"}, new byte[][]{xml});
        Path p = Files.createTempFile("mapper-smoke", ".jar");
        try {
            Files.write(p, zip(new String[]{"BOOT-INF/classes/mapper/a.xml", "BOOT-INF/lib/business.jar", "other.xml"}, new byte[][]{xml, inner, "<other/>".getBytes(StandardCharsets.UTF_8)}));
            MapperScanResult r = new MapperXmlScanner((in, path, d) -> Collections.singletonMap("demo.Mapper:update", Collections.singletonList(new DruidSqlDialectParser().parse("UPDATE app.users SET id=1", d))), n -> true).scan(p, SqlDialect.GAUSS);
            if (r.archives != 2 || r.mapperFiles != 2 || r.sqlCount != 2 || r.index.find("demo.Mapper", "update").size() != 2 || r.warnings.size() != 1)
                throw new AssertionError(r.warnings);
            System.out.println("PASS archives=" + r.archives + " mapper=" + r.mapperFiles + " sql=" + r.sqlCount + " duplicate warning=" + r.warnings);
        } finally {
            Files.deleteIfExists(p);
        }
    }
}