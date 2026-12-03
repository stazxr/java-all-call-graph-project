package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.methodcall.*;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/*
-Dlineage.jdbc.jacgDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.jdbc.boundary.result=target/jdbc-boundary-acceptance.json
*/
public class JdbcBoundaryAcceptanceTest {
    @Test
    public void acceptance() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        assertNotNull(dir);
        assertTrue(Files.isDirectory(Paths.get(dir)));
        String[] expected = {"INSERT:boundary_insert", "INSERT:boundary_overload", "", "UPDATE:boundary_a,DELETE:boundary_b", "", "UPDATE:boundary_old", "UPDATE:boundary_large", "DELETE:boundary_large_batch", "UPDATE:boundary_gauss,SELECT:boundary_source", ""};
        String[] statuses = {"SUCCESS", "SUCCESS", "UNRESOLVED", "SUCCESS", "SUCCESS", "PARTIAL", "SUCCESS", "SUCCESS", "SUCCESS", "PARTIAL"};
        int[] counts = {1, 1, 0, 2, 0, 1, 1, 1, 1, 1};
        Map<String, Object> report = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir)); MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir)); MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir))) {
            JacgJdbcReader reader = new JacgJdbcReader(ch, ih);
            for (int i = 16; i <= 25; i++) {
                String name = "p" + i;
                int k = i - 16;
                List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod("demo.lineage.JdbcBoundaryService", name);
                if (rows.size() != 1) {
                    failures.add(name + ": method count=" + rows.size());
                    continue;
                }
                JdbcExtractor.Result r = new JdbcExtractor(i == 24 ? SqlDialect.GAUSS : SqlDialect.MYSQL).extract(reader.read(rows.get(0).getMethodHash()));
                report.put(name, r);
                try {
                    Set<String> pairs = new TreeSet<>();
                    if (!expected[k].isEmpty()) pairs.addAll(Arrays.asList(expected[k].split(",")));
                    assertEquals(pairs, r.pairs, name);
                    assertEquals(statuses[k], r.getStatus(), name);
                    assertEquals(counts[k], r.evidence.size(), name);
                    assertTrue(r.procedures.isEmpty(), name);
                    if (i == 19) {
                        assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(1).executionCallId);
                        assertTrue(r.evidence.get(0).parsed.pairs().contains("UPDATE:boundary_a"));
                        assertTrue(r.evidence.get(1).parsed.pairs().contains("DELETE:boundary_b"));
                    }
                    if (i == 25) assertEquals("FAILED", r.evidence.get(0).parsed.status.name());
                } catch (AssertionError e) {
                    failures.add(name + ": " + e.getMessage());
                }
            }
        }
        report.put("failures", failures);
        Path out = Paths.get(System.getProperty("lineage.jdbc.boundary.result", "target/jdbc-boundary-acceptance.json"));
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
        System.out.println("PASS 10 JDBC boundary cases: " + out.toAbsolutePath());
    }
}
