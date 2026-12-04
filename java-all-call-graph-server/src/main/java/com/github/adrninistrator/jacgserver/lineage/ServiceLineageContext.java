package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.sql.*;

import java.nio.file.Path;

import com.github.adrninistrator.jacgserver.lineage.config.StaticPropertyResolver;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * One context per service artifact and matching JACG analysis.
 */
public final class ServiceLineageContext {
    public final String serviceName, upDir, downDir;
    public final Path jarPath;
    public final SqlDialect dialect;
    public final SqlLineageService sqlService;
    public final StaticPropertyResolver properties;

    public ServiceLineageContext(String name, Path jar, SqlDialect dialect, String up, String down, MapperScanResult scan) {
        this(name, jar, dialect, up, down, scan, null);
    }

    public ServiceLineageContext(String name, Path jar, SqlDialect dialect, String up, String down, MapperScanResult scan, Path resources) {
        this.properties = new StaticPropertyResolver(resources);
        this.serviceName = Objects.requireNonNull(name);
        this.jarPath = Objects.requireNonNull(jar);
        this.dialect = Objects.requireNonNull(dialect);
        this.upDir = Objects.requireNonNull(up);
        this.downDir = Objects.requireNonNull(down);
        this.sqlService = new SqlLineageService(scan, dialect);
    }

    public static ServiceLineageContext scan(String name, Path jar, SqlDialect dialect, String up, String down, Predicate<String> filter) throws java.io.IOException {
        return new ServiceLineageContext(name, jar, dialect, up, down, new MapperXmlScanner(filter).scan(jar, dialect));
    }

    public static ServiceLineageContext scanWithResources(String name, Path jar, SqlDialect dialect, String up, String down, Predicate<String> filter, Path resources) throws java.io.IOException {
        return new ServiceLineageContext(name, jar, dialect, up, down, new MapperXmlScanner(filter).scan(jar, dialect), resources);
    }

    public static ServiceLineageContext scan(String name, Path jar, SqlDialect dialect, String up, String down, Predicate<String> filter, MapperXmlScanner.XmlReader reader) throws java.io.IOException {
        return new ServiceLineageContext(name, jar, dialect, up, down, new MapperXmlScanner(reader, filter).scan(jar, dialect));
    }
}
