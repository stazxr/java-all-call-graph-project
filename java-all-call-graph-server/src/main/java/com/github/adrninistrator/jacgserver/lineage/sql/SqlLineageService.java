package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.*;

public final class SqlLineageService {
    private final MapperScanResult scan;
    private final SqlDialect dialect;

    public SqlLineageService(MapperScanResult scan) {
        this(scan, SqlDialect.MYSQL);
    }

    public SqlLineageService(MapperScanResult scan, SqlDialect dialect) {
        this.scan = Objects.requireNonNull(scan);
        this.dialect = Objects.requireNonNull(dialect);
    }

    public SqlDialect dialect() {
        return dialect;
    }

    public List<MapperSqlInfo> query(String namespace, String method) {
        return scan.index.find(namespace, method);
    }

    public MapperScanResult scanResult() {
        return scan;
    }
}