package com.github.adrninistrator.jacgserver.lineage;

import java.util.*;

/**
 * Unified projection; legacy table and procedure summaries remain unchanged.
 */
public final class DatabaseResources {
    private DatabaseResources() {
    }

    public static List<Map<String, Object>> from(List<Map<String, Object>> tables, Collection<String> procedures) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> table : tables) {
            result.add(row("TABLE", String.valueOf(table.get("tableName")), table.get("operations")));
        }
        for (String procedure : procedures) {
            result.add(row("PROCEDURE", procedure, Collections.singletonList("CALL")));
        }
        return result;
    }

    private static Map<String, Object> row(String subtype, String name, Object operations) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("resourceType", "DATABASE");
        row.put("resourceSubtype", subtype);
        row.put("resourceName", name);
        row.put("operations", operations);
        return row;
    }
}
