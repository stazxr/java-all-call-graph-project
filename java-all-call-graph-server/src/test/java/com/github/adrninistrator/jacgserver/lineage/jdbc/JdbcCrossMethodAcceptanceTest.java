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
-Dlineage.jdbc.cross.result=target/jdbc-cross-method-acceptance.json
*/
public class JdbcCrossMethodAcceptanceTest {
    @Test
    public void acceptance() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        assertNotNull(dir);
        Map<String, Object> report = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        report.put("failures", failures);
        String[][] cases = {{"p09", "executeArg", "SUCCESS", "probe_arg"}, {"p10", "", "SUCCESS", "probe_return"}, {"r01", "", "SUCCESS", "return_const"}, {"r02", "", "SUCCESS", "return_arg"}, {"r03", "", "SUCCESS", "return_const"}, {"r04", "", "SUCCESS", "return_a,return_b"}, {"r05", "relay,sink", "SUCCESS", "return_relay"}, {"r06a", "sink", "SUCCESS", "return_caller_a"}, {"r06b", "sink", "SUCCESS", "return_caller_b"}, {"r07", "", "PARTIAL", "return_recursive"}, {"r08", "runPrepared", "SUCCESS", "return_prepared"}, {"r09", "sink", "UNRESOLVED", ""}};
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir)); MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir)); MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir)); MethodArgReturnHandler rh = new MethodArgReturnHandler(new ConfigureWrapper(false, dir))) {
            JdbcSqlSourceResolver resolver = new JdbcSqlSourceResolver(ch, ih, rh);
            JacgJdbcReader reader = new JacgJdbcReader(ch, ih);
            for (String[] a : cases) {
                try {
                    String cls = "demo.lineage." + (a[0].startsWith("p") ? "JdbcProbeService" : "JdbcReturnProbeService");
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
                    if (!a[3].isEmpty())
                        for (String t : a[3].split(",")) expected.add((a[0].equals("r08") ? "UPDATE:" : "SELECT:") + t);
                    assertEquals(expected, r.pairs, a[0]);
                    assertEquals(a[2], r.getStatus(), a[0]);
                    assertTrue(r.procedures.isEmpty());
                } catch (AssertionError | RuntimeException e) {
                    failures.add(a[0] + ": " + e);
                }
            }
        }
        Path out = Paths.get(System.getProperty("lineage.jdbc.cross.result", "target/jdbc-cross-method-acceptance.json"));
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
    }
}
