package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class SpringJdbcExtractorTest {
    private static final String CORE = "org.springframework.jdbc.core.";
    private static final String NAMED = CORE + "namedparam.";
    private JdbcExtractor.Result extract(String method, String sql) {
        JdbcExtractor.Source empty = new JdbcExtractor.Source(null, null, null);
        JdbcExtractor.Source arg = new JdbcExtractor.Source(sql == null ? null : Collections.singletonList(sql), null, null);
        return new JdbcExtractor(SqlDialect.MYSQL).extract(Collections.singletonList(new JdbcExtractor.Call(1, 27, method, empty, arg)));
    }
    @Test void join() {
        String method = CORE + "JdbcTemplate:queryForList(java.lang.String,java.lang.Object[])";
        assertTrue(JdbcExtractor.isJdbcCall(method));
        JdbcExtractor.Result r = extract(method, "SELECT u.id FROM demo_user u JOIN demo_order o ON o.user_id=u.id WHERE u.id=?");
        assertEquals(new TreeSet<>(Arrays.asList("SELECT:demo_user", "SELECT:demo_order")), r.pairs);
        assertEquals(1, r.evidence.size());
        assertEquals("SUCCESS", r.getStatus());
    }
    @Test void ownersAndOperations() {
        for (String owner : Arrays.asList(CORE+"JdbcTemplate", CORE+"JdbcOperations", NAMED+"NamedParameterJdbcTemplate", NAMED+"NamedParameterJdbcOperations")) {
            for (String name : Arrays.asList("query", "queryForList", "queryForObject", "queryForMap", "queryForRowSet", "queryForStream", "update", "batchUpdate", "execute")) {
                String method = owner + ":" + name + "(java.lang.String,java.util.Map)";
                assertTrue(JdbcExtractor.isJdbcCall(method));
            }
            assertEquals(Collections.singleton("DELETE:demo_user"), extract(owner+":update(java.lang.String,java.util.Map)", "DELETE FROM demo_user WHERE id=:id").pairs);
        }
    }
    @Test void unsupportedAndNegative() {
        JdbcExtractor.Result r = extract(CORE+"JdbcTemplate:batchUpdate(java.lang.String[])", "DELETE FROM demo_user");
        assertTrue(r.evidence.isEmpty());
        assertTrue(r.unresolved.get(1).contains("SPRING_JDBC_OVERLOAD_UNSUPPORTED"));
        assertTrue(extract(CORE+"JdbcTemplate:query(java.lang.String)", null).unresolved.containsKey(1));
        assertFalse(JdbcExtractor.isJdbcCall("demo.JdbcTemplate:query(java.lang.String)"));
        assertFalse(JdbcExtractor.isJdbcCall(CORE+"JdbcTemplate:setDataSource(javax.sql.DataSource)"));
        assertTrue(extract("demo.JdbcTemplate:query(java.lang.String)", "SELECT * FROM demo_user").evidence.isEmpty());
    }
    @Test void existingResolverReused() {
        JdbcExtractor.Source empty = new JdbcExtractor.Source(null, null, null);
        JdbcExtractor.Call call = new JdbcExtractor.Call(7, 27, CORE+"JdbcOperations:update(java.lang.String)", empty, empty);
        JdbcExtractor.Result r = new JdbcExtractor(SqlDialect.MYSQL).extract(Collections.singletonList(call), id -> {
            assertEquals(7, id);
            JdbcSqlSourceResolver.Resolution resolution = new JdbcSqlSourceResolver.Resolution();
            resolution.sql.add("INSERT INTO demo_user(id) VALUES(1)");
            return resolution;
        });
        assertEquals(Collections.singleton("INSERT:demo_user"), r.pairs);
        assertEquals(7, r.evidence.get(0).sqlCallId);
    }
}
