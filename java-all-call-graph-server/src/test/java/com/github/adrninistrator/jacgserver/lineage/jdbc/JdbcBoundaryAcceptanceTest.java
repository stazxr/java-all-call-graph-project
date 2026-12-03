package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.method.*;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.adrninistrator.jacg.handler.methodcall.*;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcBoundaryAcceptanceTest {
    @Test
    public void acceptance() throws Exception {
        run(Paths.get(System.getProperty("lineage.jdbc.boundary.result", "target/jdbc-boundary-acceptance.json")));
    }

    public void run(Path out) throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        assertNotNull(dir);
        assertTrue(Files.isDirectory(Paths.get(dir)));
        String[] expected = {"INSERT:boundary_insert", "INSERT:boundary_overload", "", "", "", "UPDATE:boundary_old,DELETE:boundary_new", "UPDATE:boundary_large", "DELETE:boundary_large_batch", "UPDATE:boundary_gauss,SELECT:boundary_source", ""};
        String[] statuses = {"SUCCESS", "SUCCESS", "SUCCESS", "UNRESOLVED", "SUCCESS", "PARTIAL", "SUCCESS", "PARTIAL", "SUCCESS", "PARTIAL"};
        int[] counts = {1, 1, 0, 0, 0, 2, 1, 1, 1, 1};
        Map<String, Object> report = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir)); MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir)); MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir)); MethodArgReturnHandler rh = new MethodArgReturnHandler(new ConfigureWrapper(false, dir))) {
            JacgJdbcReader reader = new JacgJdbcReader(ch, ih);
            JdbcSqlSourceResolver resolver = JdbcAcceptanceSupport.resolver(mh, ch, ih, rh);
            for (int i = 16; i <= 25; i++) {
                String name = "p" + i;
                int k = i - 16;
                try {
                    List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod("demo.lineage.JdbcBoundaryService", name);
                    if (rows.size() != 1) {
                        failures.add(name + ": method count=" + rows.size());
                        continue;
                    }
                    JdbcExtractor.Result r = resolver.extract(rows.get(0).getMethodHash(), Collections.emptyList(), reader, i == 24 ? SqlDialect.GAUSS : SqlDialect.MYSQL);
                    report.put(name, r);
                    Set<String> pairs = new TreeSet<>();
                    if (!expected[k].isEmpty()) pairs.addAll(Arrays.asList(expected[k].split(",")));
                    assertEquals(pairs, r.pairs, name);
                    assertEquals(statuses[k], r.getStatus(), name);
                    assertEquals(counts[k], r.evidence.size(), name);
                    assertTrue(r.procedures.isEmpty(), name);
                    if (i == 21) {
                        assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(1).executionCallId);
                        assertTrue(r.unresolved.containsKey(r.evidence.get(0).executionCallId));
                        assertFalse(r.unresolved.containsKey(r.evidence.get(1).executionCallId));
                    }
                    if (i == 25) assertEquals("FAILED", r.evidence.get(0).parsed.status.name());
                } catch (AssertionError | RuntimeException e) {
                    failures.add(name + ": " + e.getMessage());
                }
            }
        }
        report.put("failures", failures);
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
        System.out.println("PASS 10 JDBC boundary cases: " + out.toAbsolutePath());
    }
}
