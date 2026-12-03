package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.*;

public final class MapperSqlInfo {
    public final String namespace, sqlId, xmlPath, statementId;
    public final int sequence;
    public final SqlLineageResult lineage;

    public MapperSqlInfo(String namespace, String sqlId, String xmlPath, int sequence, SqlLineageResult lineage) {
        this.namespace = namespace;
        this.statementId = namespace + "." + sqlId;
        this.sqlId = sqlId;
        this.xmlPath = xmlPath;
        this.sequence = sequence;
        this.lineage = Objects.requireNonNull(lineage);
    }
}