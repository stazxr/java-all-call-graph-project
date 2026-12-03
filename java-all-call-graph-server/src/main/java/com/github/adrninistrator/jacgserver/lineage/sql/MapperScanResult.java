package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.*;

public final class MapperScanResult {
    public final MapperSqlIndex index = new MapperSqlIndex();
    public final List<String> warnings = new ArrayList<>();
    public final List<Map<String, Object>> nestedScanDetails = new ArrayList<>();
    public int archives, xmlFiles, mapperFiles, sqlCount;

    public boolean isComplete() {
        return warnings.isEmpty();
    }
}