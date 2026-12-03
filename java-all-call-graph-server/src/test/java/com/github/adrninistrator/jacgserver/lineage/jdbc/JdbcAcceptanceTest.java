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
-Dlineage.jdbc.result=target/jdbc-acceptance.json
*/
public class JdbcAcceptanceTest {
    @Test
    public void acceptance() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        assertNotNull(dir);
        assertTrue(Files.isDirectory(Paths.get(dir)));
        String[] expected = {"SELECT:probe_direct", "SELECT:probe_local", "SELECT:probe_static", "SELECT:probe_fold", "", "", "UPDATE:probe_prepared", "DELETE:probe_alias", "", "", "UPDATE:probe_batch,DELETE:probe_batch2", "", "SELECT:probe_a,SELECT:probe_b", "UPDATE:probe_first,DELETE:probe_second", ""};
        Map<String, Object> report = new LinkedHashMap<>();
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir)); MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir)); MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir))) {
            JacgJdbcReader reader = new JacgJdbcReader(ch, ih);
            JdbcExtractor extractor = new JdbcExtractor(SqlDialect.MYSQL);
            for (int i = 1; i <= 15; i++) {
                String name = String.format(Locale.ROOT, "p%02d", i), actual = i == 9 ? "executeArg" : name;
                List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod("demo.lineage.JdbcProbeService", actual);
                assertEquals(1, rows.size(), actual);
                JdbcExtractor.Result r = extractor.extract(reader.read(rows.get(0).getMethodHash()));
                report.put(name, r);
                Set<String> pairs = new TreeSet<>();
                if (!expected[i - 1].isEmpty()) pairs.addAll(Arrays.asList(expected[i - 1].split(",")));
                assertEquals(pairs, r.pairs, name);
                assertEquals(i == 12 ? Collections.singleton("probe_schema.proc_update") : Collections.emptySet(), r.procedures, name);
                assertEquals(i == 5 || i == 6 || i == 9 || i == 10 ? "UNRESOLVED" : "SUCCESS", r.getStatus(), name);
            }
        }
        Path out = Paths.get(System.getProperty("lineage.jdbc.result", "target/jdbc-acceptance.json"));
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        System.out.println("PASS 15 JDBC acceptance cases: " + out.toAbsolutePath());
    }
}
