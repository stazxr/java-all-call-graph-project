package com.github.adrninistrator.jacgserver.lineage.sql;

import java.util.*;

public final class MybatisAnnotationSqlExtractor {
    public static List<SqlLineageResult> extract(String annotation, Object value, SqlDialect dialect) {
        return extract(annotation, value, dialect, SqlVariantLimit.DEFAULT);
    }

    public static List<SqlLineageResult> extract(String annotation, Object value, SqlDialect dialect, int limit) {
        SqlVariantLimit.validate(limit);
        String prefix = "org.apache.ibatis.annotations.";
        if (!annotation.startsWith(prefix)) return Collections.emptyList();
        String kind = annotation.substring(prefix.length());
        if (!Arrays.asList("Select", "Insert", "Update", "Delete", "SelectProvider", "InsertProvider", "UpdateProvider", "DeleteProvider").contains(kind))
            return Collections.emptyList();
        String sql = null;
        if (value instanceof String) sql = (String) value;
        else if (value instanceof List) {
            List<String> parts = new ArrayList<>();
            for (Object item : (List<?>) value) {
                if (!(item instanceof String)) {
                    parts.clear();
                    break;
                }
                parts.add((String) item);
            }
            if (!parts.isEmpty()) sql = String.join(" ", parts);
        }
        if (!kind.endsWith("Provider") && sql != null && sql.trim().startsWith("<script"))
            return DynamicSqlExtractor.script(sql, dialect, limit);
        if (kind.endsWith("Provider") || sql == null || sql.trim().isEmpty() || sql.trim().startsWith("<script")) {
            SqlLineageResult r = new SqlLineageResult(sql, dialect);
            r.status = SqlParseStatus.PARTIAL;
            r.warnings.add(kind.endsWith("Provider") ? "PROVIDER_SQL_UNRESOLVED" : sql == null || sql.trim().isEmpty() ? "ANNOTATION_VALUE_UNRESOLVED" : "ANNOTATION_SCRIPT_UNRESOLVED");
            return Collections.singletonList(r);
        }
        return Collections.singletonList(new DruidSqlDialectParser().parseMapper(sql, dialect));
    }
}
