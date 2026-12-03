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

public class JdbcAcceptanceTest {
    @Test
    public void acceptance() throws Exception {
        run(Paths.get(System.getProperty("lineage.jdbc.result", "target/jdbc-acceptance.json")));
    }

    public void run(Path out) throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        assertNotNull(dir);
        assertTrue(Files.isDirectory(Paths.get(dir)));
        String[] expected = {"SELECT:probe_direct", "SELECT:probe_local", "SELECT:probe_static", "SELECT:probe_fold", "", "", "UPDATE:probe_prepared", "DELETE:probe_alias", "SELECT:probe_arg", "SELECT:probe_return", "UPDATE:probe_batch,DELETE:probe_batch2", "", "SELECT:probe_a,SELECT:probe_b", "UPDATE:probe_first,DELETE:probe_second", ""};
        Map<String, Object> report = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        report.put("failures", failures);
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir)); MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir)); MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir)); MethodArgReturnHandler rh = new MethodArgReturnHandler(new ConfigureWrapper(false, dir))) {
            JacgJdbcReader reader = new JacgJdbcReader(ch, ih);
            JdbcSqlSourceResolver resolver = JdbcAcceptanceSupport.resolver(mh, ch, ih, rh);
            for (int i = 1; i <= 15; i++) {
                String name = String.format(Locale.ROOT, "p%02d", i), actual = name;
                try {
                    List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod("demo.lineage.JdbcProbeService", actual);
                    assertEquals(1, rows.size(), actual);
                    String root = rows.get(0).getMethodHash();
                    List<Integer> path = new ArrayList<>();
                    if (i == 9) {
                        List<WriteDbData4MethodCall> matches = new ArrayList<>();
                        for (WriteDbData4MethodCall c : ch.queryMethodCallByCallerHash(root))
                            if (c.getEnabled() == 1 && c.getCalleeFullMethod().startsWith("demo.lineage.JdbcProbeService:executeArg("))
                                matches.add(c);
                        assertEquals(1, matches.size());
                        path.add(matches.get(0).getCallId());
                    }
                    JdbcExtractor.Result r = resolver.extract(root, path, reader, SqlDialect.MYSQL);
                    report.put(name, r);
                    Set<String> pairs = new TreeSet<>();
                    if (!expected[i - 1].isEmpty()) pairs.addAll(Arrays.asList(expected[i - 1].split(",")));
                    assertEquals(pairs, r.pairs, name);
                    assertEquals(i == 12 ? Collections.singleton("probe_schema.proc_update") : Collections.emptySet(), r.procedures, name);
                    assertEquals(i == 5 || i == 6 ? "UNRESOLVED" : i == 11 ? "PARTIAL" : "SUCCESS", r.getStatus(), name);
                    assertEquals(new int[]{1, 1, 1, 1, 0, 0, 1, 1, 1, 1, 2, 1, 2, 2, 0}[i - 1], r.evidence.size(), name);
                    if (i == 11)
                        assertTrue(r.unresolved.values().stream().anyMatch(w -> w.contains("BATCH_INITIAL_STATE_UNKNOWN")));
                } catch (AssertionError | RuntimeException e) {
                    failures.add(name + ": " + e);
                }
            }
        }
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
        System.out.println("PASS 15 JDBC acceptance cases: " + out.toAbsolutePath());
    }
}
