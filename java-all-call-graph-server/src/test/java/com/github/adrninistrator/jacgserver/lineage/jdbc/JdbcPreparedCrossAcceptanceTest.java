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

/*
-Dlineage.jdbc.jacgDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.jdbc.prepared.result=target/jdbc-prepared-cross-acceptance.json
*/
public class JdbcPreparedCrossAcceptanceTest {
    @Test
    public void acceptance() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        assertNotNull(dir);
        Map<String, Object> report = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        report.put("failures", failures);
        String[][] cases = {{"r08", "runPrepared", "SUCCESS", "UPDATE:return_prepared"}, {"s02", "relay,run", "SUCCESS", "UPDATE:prepared_relay"}, {"s03", "", "SUCCESS", "DELETE:prepared_return"}, {"s04a", "run", "SUCCESS", "UPDATE:prepared_a"}, {"s04b", "run", "SUCCESS", "DELETE:prepared_b"}, {"s05", "run", "SUCCESS", "UPDATE:prepared_alias"}, {"s06", "run", "UNRESOLVED", ""}, {"s07", "runCall", "SUCCESS", ""}, {"s08", "", "SUCCESS", ""}};
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir)); MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir)); MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir)); MethodArgReturnHandler rh = new MethodArgReturnHandler(new ConfigureWrapper(false, dir))) {
            JdbcSqlSourceResolver resolver = new JdbcSqlSourceResolver(ch, ih, rh);
            JacgJdbcReader reader = new JacgJdbcReader(ch, ih);
            for (String[] a : cases) {
                try {
                    String cls = "demo.lineage." + (a[0].equals("r08") ? "JdbcReturnProbeService" : "JdbcPreparedCrossService");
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
                    assertEquals(a[0].equals("s07") ? Collections.singleton("probe_schema.prepared_proc") : Collections.emptySet(), r.procedures);
                    assertEquals(a[0].equals("s06") || a[0].equals("s08") ? 0 : 1, r.evidence.size());
                    if (!r.evidence.isEmpty()) {
                        assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(0).sqlCallId);
                        assertTrue(r.receiverResolutions.containsKey(r.evidence.get(0).executionCallId));
                    }
                } catch (AssertionError | RuntimeException e) {
                    failures.add(a[0] + ": " + e);
                }
            }
        }
        Path out = Paths.get(System.getProperty("lineage.jdbc.prepared.result", "target/jdbc-prepared-cross-acceptance.json"));
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
    }
}
