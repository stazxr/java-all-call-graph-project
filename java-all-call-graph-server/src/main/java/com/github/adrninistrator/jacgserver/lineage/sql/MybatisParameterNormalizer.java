package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.regex.Pattern;

/**
 * Analysis only: MyBatis bound parameters are not SQL identifiers or fragments.
 */
final class MybatisParameterNormalizer {
    private static final Pattern BOUND = Pattern.compile("(?<!\\\\)#\\{[^{}]+\\}");

    private MybatisParameterNormalizer() {
    }

    static String normalize(String sql) {
        return BOUND.matcher(sql).replaceAll("?");
    }
}
