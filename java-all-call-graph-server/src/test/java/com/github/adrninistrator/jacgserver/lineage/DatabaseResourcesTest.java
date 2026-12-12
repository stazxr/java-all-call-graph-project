package com.github.adrninistrator.jacgserver.lineage;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseResourcesTest {
    @Test
    void preservesSameNameAndOperations() {
        Map<String, Object> table = new LinkedHashMap<>();
        table.put("tableName", "schema.same");
        table.put("operations", Arrays.asList("SELECT", "UPDATE"));
        List<Map<String, Object>> rows = DatabaseResources.from(Collections.singletonList(table), Collections.singleton("schema.same"));
        assertEquals(2, rows.size());
        assertEquals("DATABASE", rows.get(0).get("resourceType"));
        assertEquals("TABLE", rows.get(0).get("resourceSubtype"));
        assertEquals("PROCEDURE", rows.get(1).get("resourceSubtype"));
        assertEquals("schema.same", rows.get(1).get("resourceName"));
        assertEquals(Arrays.asList("SELECT", "UPDATE"), rows.get(0).get("operations"));
        assertEquals(Collections.singletonList("CALL"), rows.get(1).get("operations"));
        assertEquals(2, table.size());
    }

    @Test
    void empty() {
        assertTrue(DatabaseResources.from(Collections.emptyList(), Collections.emptyList()).isEmpty());
    }
}
