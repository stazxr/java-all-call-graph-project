package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.*;

public final class MapperSqlIndex {
    private final Map<String, List<MapperSqlInfo>> entries = new LinkedHashMap<>();

    void add(MapperSqlInfo info) {
        entries.computeIfAbsent(info.namespace + ":" + info.sqlId, k -> new ArrayList<>()).add(info);
    }

    public List<MapperSqlInfo> find(String namespace, String method) {
        return Collections.unmodifiableList(entries.getOrDefault(namespace + ":" + method, Collections.emptyList()));
    }

    public Set<String> keys() {
        return Collections.unmodifiableSet(entries.keySet());
    }
}