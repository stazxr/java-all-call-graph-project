package com.github.adrninistrator.jacgserver.lineage.sql;

public final class SqlVariantLimit {
    public static final int DEFAULT = 64, MAX = 512;

    private SqlVariantLimit() {
    }

    public static int validate(int value) {
        if (value < 1 || value > MAX) throw new IllegalArgumentException("maxSqlVariants 必须为 1-" + MAX + " 的整数");
        return value;
    }
}
