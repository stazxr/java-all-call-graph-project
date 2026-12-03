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

public class JdbcBuilderAcceptanceTest {
    @Test
    public void acceptance() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        assertNotNull(dir);
        Map<String, Object> report = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        report.put("failures", failures);
        String[][] cases = {{"b01", "", "SUCCESS", "SELECT:builder_chain"}, {"b02", "", "SUCCESS", "SELECT:builder_local"}, {"b03", "", "SUCCESS", "SELECT:builder_buffer"}, {"b04", "", "SUCCESS", "SELECT:builder_alias"}, {"b05", "", "SUCCESS", "SELECT:builder_a,DELETE:builder_b"}, {"b06", "", "UNRESOLVED", ""}, {"b07", "", "UNRESOLVED", ""}, {"b08", "", "SUCCESS", "SELECT:builder_branch_a,SELECT:builder_branch_b"}, {"b09", "", "UNRESOLVED", ""}, {"b10", "", "SUCCESS", "SELECT:builder_reset"}, {"b11", "", "UNRESOLVED", ""}, {"b12", "", "SUCCESS", "SELECT:builder_return"}, {"b13", "executeSql", "SUCCESS", "SELECT:builder_caller_a"}, {"b14", "executeSql", "SUCCESS", "SELECT:builder_caller_b"}, {"b15", "", "SUCCESS", "SELECT:builder_snapshot,SELECT:builder_later"}, {"b16", "", "UNRESOLVED", ""}, {"b17", "", "SUCCESS", "SELECT:builder_typed"}, {"b18", "", "SUCCESS", ""}, {"p05", "", "UNRESOLVED", ""}, {"p06", "", "UNRESOLVED", ""}};
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir)); MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir)); MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir)); MethodArgReturnHandler rh = new MethodArgReturnHandler(new ConfigureWrapper(false, dir))) {
            JdbcSqlSourceResolver resolver = new JdbcSqlSourceResolver(ch, ih, rh, new JdbcBuilderResolver(new JdbcBytecodeReader(Paths.get(System.getProperty("lineage.jdbc.demoJar")), mh, ch, ih)));
            JacgJdbcReader reader = new JacgJdbcReader(ch, ih);
            for (String[] a : cases) {
                try {
                    String cls = a[0].startsWith("p") ? "demo.lineage.JdbcProbeService" : "demo.lineage.JdbcBuilderProbeService";
                    List<WriteDbData4MethodInfo> ms = mh.queryMethodInfoByClassMethod(cls, a[0]);
                    assertEquals(1, ms.size());
                    String root = ms.get(0).getMethodHash(), hash = root;
                    List<Integer> path = new ArrayList<>();
                    if (!a[1].isEmpty()) for (String name : a[1].split(",")) {
                        List<WriteDbData4MethodCall> matches = new ArrayList<>();
                        for (WriteDbData4MethodCall c : ch.queryMethodCallByCallerHash(hash))
                            if (c.getEnabled() == 1 && c.getCalleeFullMethod().startsWith(cls + ":" + name + "("))
                                matches.add(c);
                        assertEquals(1, matches.size(), name);
                        WriteDbData4MethodCall c = matches.get(0);
                        path.add(c.getCallId());
                        hash = c.getCalleeMethodHash();
                    }
                    JdbcExtractor.Result r = resolver.extract(root, path, reader, SqlDialect.MYSQL);
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("rootHash", root);
                    row.put("path", path);
                    row.put("result", r);
                    report.put(a[0], row);
                    Set<String> expected = new TreeSet<>();
                    if (!a[3].isEmpty()) for (String t : a[3].split(",")) expected.add(t);
                    assertEquals(expected, r.pairs, a[0]);
                    assertEquals(a[2], r.getStatus(), a[0]);
                    assertTrue(r.procedures.isEmpty());
                    assertEquals(a[2].equals("UNRESOLVED") || a[0].equals("b18") ? 0 : a[0].equals("b05") || a[0].equals("b15") || a[0].equals("b08") ? 2 : 1, r.evidence.size());
                    if (a[0].equals("b08")) {
                        Set<String> sql = new TreeSet<>();
                        r.evidence.forEach(e -> sql.add(e.parsed.originalSql));
                        assertEquals(new TreeSet<>(Arrays.asList("SELECT * FROM builder_branch_a", "SELECT * FROM builder_branch_b")), sql);
                    }
                    if (a[0].equals("b15")) {
                        assertEquals("SELECT * FROM builder_snapshot", r.evidence.get(0).parsed.originalSql);
                        assertEquals("SELECT * FROM builder_snapshot UNION SELECT * FROM builder_later", r.evidence.get(1).parsed.originalSql);
                    }
                } catch (AssertionError | RuntimeException e) {
                    failures.add(a[0] + ": " + e);
                }
            }
        }
        Path out = Paths.get(System.getProperty("lineage.jdbc.builder.acceptance.result", "target/jdbc-builder-acceptance.json"));
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
    }
}
