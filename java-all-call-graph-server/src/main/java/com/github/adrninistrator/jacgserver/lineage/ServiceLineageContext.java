package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.sql.*;

import java.nio.file.Path;

import com.github.adrninistrator.jacgserver.lineage.config.StaticPropertyResolver;

import java.util.Objects;

import com.github.adrninistrator.jacgserver.lineage.config.ServiceResourcesLocator;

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
    public final ServiceResourcesLocator.Result resourcesLocation;

    public ServiceLineageContext(String name, Path jar, SqlDialect dialect, String up, String down, MapperScanResult scan) {
        this(name, jar, dialect, up, down, scan, (Path) null);
    }

    public ServiceLineageContext(String name, Path jar, SqlDialect dialect, String up, String down, MapperScanResult scan, Path resources) {
        this(name, jar, dialect, up, down, scan, ServiceResourcesLocator.explicit(resources));
    }

    ServiceLineageContext(String name, Path jar, SqlDialect dialect, String up, String down, MapperScanResult scan, ServiceResourcesLocator.Result location) {
        this(name, jar, dialect, up, down, scan, location, SqlVariantLimit.DEFAULT);
    }

    ServiceLineageContext(String name, Path jar, SqlDialect dialect, String up, String down, MapperScanResult scan, ServiceResourcesLocator.Result location, int limit) {
        this.resourcesLocation = Objects.requireNonNull(location);
        this.properties = new StaticPropertyResolver(location.path());
        this.serviceName = Objects.requireNonNull(name);
        this.jarPath = Objects.requireNonNull(jar);
        this.dialect = Objects.requireNonNull(dialect);
        this.upDir = Objects.requireNonNull(up);
        this.downDir = Objects.requireNonNull(down);
        this.sqlService = new SqlLineageService(scan, dialect, limit);
    }

    private java.util.Map<String, Object> report;
    synchronized java.util.Map<String, Object> sqlScanReport() {
        if (report == null) report = LineageImpactAssembler.scanReport(sqlService);
        return report;
    }
    void reuseReport(java.util.Map<String, Object> value) { report = value; }

    public static ServiceLineageContext scan(String name, Path jar, SqlDialect dialect, String up, String down, Predicate<String> filter) throws java.io.IOException {
        return new ServiceLineageContext(name, jar, dialect, up, down, new MapperXmlScanner(filter).scan(jar, dialect));
    }

    public static ServiceLineageContext scanWithResources(String name, Path jar, SqlDialect dialect, String up, String down, Predicate<String> filter, Path resources) throws java.io.IOException {
        return new ServiceLineageContext(name, jar, dialect, up, down, new MapperXmlScanner(filter).scan(jar, dialect), resources);
    }

    public static ServiceLineageContext scanLocated(String name, Path jar, SqlDialect dialect, String up, String down, Predicate<String> filter, ServiceResourcesLocator.Result location) throws java.io.IOException {
        return new ServiceLineageContext(name, jar, dialect, up, down, new MapperXmlScanner(filter).scan(jar, dialect), location);
    }

    public static ServiceLineageContext scanLocated(String name, Path jar, SqlDialect dialect, String up, String down, Predicate<String> filter, ServiceResourcesLocator.Result location, int limit) throws java.io.IOException {
        return new ServiceLineageContext(name, jar, dialect, up, down, new MapperXmlScanner(filter, limit).scan(jar, dialect), location, limit);
    }

    public static ServiceLineageContext scan(String name, Path jar, SqlDialect dialect, String up, String down, Predicate<String> filter, MapperXmlScanner.XmlReader reader) throws java.io.IOException {
        return new ServiceLineageContext(name, jar, dialect, up, down, new MapperXmlScanner(reader, filter).scan(jar, dialect));
    }
}
