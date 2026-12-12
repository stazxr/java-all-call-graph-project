package com.github.adrninistrator.jacgserver.lineage.sql;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MapperNamespaceIndexTest {
    @Test
    void exactNamespaceAndIncrementalAdd() {
        MapperSqlIndex index = new MapperSqlIndex();
        assertFalse(index.hasNamespace("demo.Mapper"));
        MapperSqlInfo row = new MapperSqlInfo("demo.Mapper", "read", "mapper.xml", 1, new SqlLineageResult("select 1", SqlDialect.MYSQL));
        index.add(row);
        index.add(row);
        assertTrue(index.hasNamespace("demo.Mapper"));
        assertFalse(index.hasNamespace("demo"));
        assertFalse(index.hasNamespace("demo.Mapper2"));
        assertEquals(2, index.find("demo.Mapper", "read").size());
        assertTrue(index.find("demo.Mapper", "missing").isEmpty());
    }
}
