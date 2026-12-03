package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.method.*;
import com.adrninistrator.jacg.handler.methodcall.*;
import com.adrninistrator.jacg.dto.writedb.*;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcBatchAcceptanceTest {
    @Test
    public void acceptance() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        assertNotNull(dir);
        String[][] cases = {
                {"q01", "SUCCESS", "UPDATE:batch_first,DELETE:batch_second", "2"},
                {"q02", "SUCCESS", "UPDATE:batch_new", "1"}, {"q03", "SUCCESS", "", "0"},
                {"q04", "SUCCESS", "DELETE:batch_alias", "1"}, {"q05", "SUCCESS", "DELETE:batch_a,UPDATE:batch_b", "2"},
                {"q06", "SUCCESS", "INSERT:batch_prepared", "1"}, {"q07", "SUCCESS", "DELETE:batch_round1,DELETE:batch_round2", "2"},
                {"q08", "SUCCESS", "DELETE:batch_branch_a,DELETE:batch_branch_b", "2"},
                {"q09", "UNRESOLVED", "", "0"}, {"q10", "UNRESOLVED", "", "0"}, {"q11", "UNRESOLVED", "", "0"}, {"q12", "UNRESOLVED", "", "0"},
                {"q13", "SUCCESS", "", "0"}, {"q14", "UNRESOLVED", "", "0"},
                {"p16", "SUCCESS", "INSERT:boundary_insert", "1"}, {"p18", "SUCCESS", "", "0"}, {"p19", "UNRESOLVED", "", "0"}, {"p20", "SUCCESS", "", "0"},
                {"p21", "PARTIAL", "UPDATE:boundary_old,DELETE:boundary_new", "2"}, {"p23", "PARTIAL", "DELETE:boundary_large_batch", "1"}};
        Map<String, Object> report = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        report.put("failures", failures);
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir)); MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir)); MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir)); MethodArgReturnHandler rh = new MethodArgReturnHandler(new ConfigureWrapper(false, dir))) {
            JdbcBytecodeReader bytecode = new JdbcBytecodeReader(Paths.get(System.getProperty("lineage.jdbc.demoJar")), mh, ch, ih);
            JdbcSqlSourceResolver resolver = new JdbcSqlSourceResolver(ch, ih, rh, new JdbcBuilderResolver(bytecode), new JdbcBatchResolver(bytecode, ch, ih));
            JacgJdbcReader reader = new JacgJdbcReader(ch, ih);
            for (String[] a : cases) {
                try {
                    String cls = a[0].startsWith("q") ? "demo.lineage.JdbcBatchProbeService" : "demo.lineage.JdbcBoundaryService";
                    List<WriteDbData4MethodInfo> ms = mh.queryMethodInfoByClassMethod(cls, a[0]);
                    assertEquals(1, ms.size());
                    String root = ms.get(0).getMethodHash();
                    JdbcExtractor.Result r = resolver.extract(root, Collections.emptyList(), reader, SqlDialect.MYSQL);
                    report.put(a[0], r);
                    Set<String> expected = new TreeSet<>();
                    if (!a[2].isEmpty()) expected.addAll(Arrays.asList(a[2].split(",")));
                    assertEquals(expected, r.pairs, a[0]);
                    assertEquals(a[1], r.getStatus(), a[0]);
                    assertEquals(Integer.parseInt(a[3]), r.evidence.size(), a[0]);
                    assertTrue(r.procedures.isEmpty());
                    for (JdbcExtractor.Evidence e : r.evidence) assertEquals("SUCCESS", e.parsed.status.name());
                    if (Arrays.asList("q05", "q07", "p21").contains(a[0])) {
                        assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(1).executionCallId);
                        assertEquals(a[2].split(",")[0], r.evidence.get(0).parsed.pairs().iterator().next());
                        assertEquals(a[2].split(",")[1], r.evidence.get(1).parsed.pairs().iterator().next());
                    }
                    if (a[0].equals("q08")) {
                        assertEquals(r.evidence.get(0).executionCallId, r.evidence.get(1).executionCallId);
                        assertNotEquals(r.evidence.get(0).sqlCallId, r.evidence.get(1).sqlCallId);
                    }
                    if (a[0].equals("p21")) {
                        assertTrue(r.unresolved.containsKey(r.evidence.get(0).executionCallId));
                        assertFalse(r.unresolved.containsKey(r.evidence.get(1).executionCallId));
                    }
                } catch (AssertionError | RuntimeException e) {
                    failures.add(a[0] + ": " + e);
                }
            }
        }
        Path out = Paths.get(System.getProperty("lineage.jdbc.batch.acceptance.result", "target/jdbc-batch-acceptance.json"));
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
    }
}
