package com.github.adrninistrator.jacgserver.lineage.change;

import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class ChangeLineageTest {
    private static String required(String key) {
        return Objects.requireNonNull(System.getProperty(key), key);
    }

    @Test
    public void smoke() {
        ChangeLineageBatchSmoke.main(new String[0]);
    }

    @Test
    public void integration() throws Exception {
        String date = System.getProperty("lineage.change.date"), prefix = System.getProperty("lineage.nested.prefix", "");
        Map<String, Object> r = new ChangeLineageService().run(Paths.get(System.getProperty("lineage.change.sourceRoot", "/home/appuser/source")), Paths.get(System.getProperty("lineage.change.outputRoot", "/home/appuser/output")), required("lineage.change.type"), required("lineage.change.branch"), required("lineage.change.version"), date == null ? null : LocalDate.parse(date), required("lineage.serviceName"), Paths.get(required("lineage.jar")), SqlDialect.valueOf(System.getProperty("lineage.sql.dialect", "MYSQL")), required("lineage.upDir"), required("lineage.downDir"), n -> n.substring(n.lastIndexOf('/') + 1).startsWith(prefix), MethodMatcher.Mode.valueOf(System.getProperty("lineage.change.matchMode", "FULL_SIGNATURE")), Integer.parseInt(System.getProperty("lineage.depth", "15")), Paths.get(System.getProperty("lineage.batch.result", "target/change-lineage")));
        System.out.println(r.get("statistics"));
        assertEquals("SUCCESS", r.get("queryStatus"));
        if (Boolean.getBoolean("lineage.batch.expectZblog")) {
            assertEquals("SUCCESS", r.get("status"));
            assertEquals(1, r.get("contextInitializations"));
            Map<String, Object> s = ChangeLineageBatch.object(r.get("impactSummary"));
            assertTrue(ChangeLineageBatch.array(s.get("apis")).containsAll(Arrays.asList("/api/users/addUser", "/api/users/editUser", "/api/users/deleteUser")));
            assertTrue(ChangeLineageBatch.array(s.get("tables")).stream().map(ChangeLineageBatch::object).anyMatch(t -> "user_role_relation".equals(t.get("tableName")) && ChangeLineageBatch.array(t.get("operations")).containsAll(Arrays.asList("DELETE", "UPDATE"))));
        }
    }
}
