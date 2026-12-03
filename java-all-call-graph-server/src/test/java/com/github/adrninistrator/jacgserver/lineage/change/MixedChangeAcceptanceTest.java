package com.github.adrninistrator.jacgserver.lineage.change;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/*
-Dlineage.upDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.downDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4er"
-Dlineage.jdbc.demoJar="D:/jacg/lineage-test-demo-1.0.0.jar"
-Dlineage.overload.demoRoot="D:\ProjectCode\workspace\thomas\java-all-call-graph-project\lineage-test-demo"
-Dlineage.mixed.change.result=target/mixed-change-acceptance
*/
public class MixedChangeAcceptanceTest {
    private static final String FILE = "src/main/java/demo/lineage/MixedLineageService.java";
    private static final String OWNER = "demo.lineage.MixedLineageService:";
    private static final String MIX = OWNER + "mixed(demo.lineage.MysqlMapper,demo.lineage.AnnotationMapper,java.sql.Statement)", CTX = OWNER + "contexts(java.sql.Statement)", PROC = OWNER + "procedure(java.sql.Connection)", PART = OWNER + "partial(java.sql.Statement,java.lang.String)", BATCH = OWNER + "batch(java.sql.Connection)";
    private final ObjectMapper json = new ObjectMapper();

    private static String required(String k) {
        return Objects.requireNonNull(System.getProperty(k), k);
    }

    private static Set<String> set(String... s) {
        return new TreeSet<>(Arrays.asList(s));
    }

    private static Set<String> strings(JsonNode n) {
        assertTrue(n.isArray(), n.toString());
        Set<String> s = set();
        n.forEach(v -> s.add(v.asText()));
        return s;
    }

    @Test
    public void acceptance() throws Exception {
        Path demo = Paths.get(required("lineage.overload.demoRoot")).toRealPath();
        Path out = Paths.get(System.getProperty("lineage.mixed.change.result", "target/mixed-change-acceptance")).toAbsolutePath();
        Files.createDirectories(out);
        Path run = Files.createTempDirectory(out, "run-");
        Path work = Files.createTempDirectory(run, "input-");
        Path source = work.resolve("source/demo/main").resolve(FILE);
        Files.createDirectories(source.getParent());
        Files.copy(demo.resolve(FILE), source);
        Path changes = work.resolve("output/demo");
        Files.createDirectories(changes);
        List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        ObjectNode report = json.createObjectNode();
        report.put("runDirectory", run.toString());
        ArrayNode cases = report.putArray("cases"), failures = report.putArray("failures");
        for (MethodMatcher.Mode mode : MethodMatcher.Mode.values()) {
            check("C01", mode, new String[]{"xml.t12(", "s.executeQuery(\"SELECT count(*) FROM x_user\")"}, set(MIX), lines, work, changes, run, cases, failures);
            check("C02", mode, new String[]{"xml.t12(", "execute(s, \"DELETE FROM mixed_a\")", "execute(s, \"DELETE FROM mixed_b\")", "c.prepareCall(", "s.executeUpdate(\"DELETE FROM mixed_known\")", "s.addBatch(\"UPDATE mixed_batch SET x=1\")"}, set(MIX, CTX, PROC, PART, BATCH), lines, work, changes, run, cases, failures);
        }
        report.put("total", cases.size());
        report.put("passed", cases.size() - failures.size());
        report.put("status", failures.isEmpty() ? "PASS" : "FAIL");
        json.writerWithDefaultPrettyPrinter().writeValue(out.resolve("report.json").toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
    }

    private void check(String id, MethodMatcher.Mode mode, String[] markers, Set<String> expected, List<String> lines, Path work, Path changes, Path run, ArrayNode cases, ArrayNode failures) {
        ObjectNode row = cases.addObject().put("case", id).put("mode", mode.name());
        try {
            ObjectNode root = json.createObjectNode(), file = root.putObject(FILE);
            file.put("modified", true);
            file.putArray("deleted");
            ArrayNode added = file.putArray("added");
            for (String marker : markers) {
                int found = 0;
                for (int i = 0; i < lines.size(); i++)
                    if (lines.get(i).contains(marker)) {
                        added.addObject().put("line", i + 1).put("content", lines.get(i));
                        found++;
                    }
                assertEquals(1, found, marker);
            }
            json.writeValue(changes.resolve("main_v1_2026_12_03.log").toFile(), root);
            Path dir = run.resolve(id + "-" + mode.name());
            Map<String, Object> result = new ChangeLineageService().run(work.resolve("source"), work.resolve("output"), "demo", "main", "v1", LocalDate.of(2026, 12, 3), "demo", Paths.get(required("lineage.jdbc.demoJar")), SqlDialect.MYSQL, required("lineage.upDir"), required("lineage.downDir"), n -> false, mode, 15, dir);
            JsonNode r = json.valueToTree(result);
            row.set("result", r);
            assertEquals("SUCCESS", r.path("status").asText());
            assertEquals("SUCCESS", r.path("queryStatus").asText());
            assertEquals(1, r.path("contextInitializations").asInt());
            assertEquals(expected.size(), r.at("/resolvedChanges/changedMethods").size());
            assertEquals(expected.size(), r.at("/statistics/uniqueQueryTargets").asInt());
            assertEquals(expected.size(), r.at("/statistics/successfulQueries").asInt());
            assertEquals(0, r.at("/statistics/failedQueries").asInt());
            Set<String> actual = set();
            int jdbc = 0, mybatis = 0;
            for (JsonNode m : r.path("methodResults")) {
                String sig = m.at("/target/fullMethod").asText();
                assertTrue(actual.add(sig));
                assertEquals("SUCCESS", m.path("queryStatus").asText());
                assertEquals(sig, m.at("/lineage/target").asText());
                List<JsonNode> j = new ArrayList<>();
                int mb = 0;
                JsonNode s = m.at("/lineage/impactSummary");
                for (JsonNode e : s.path("sqlEvidence")) {
                    JsonNode d = e.path("detail");
                    if ("JDBC".equals(d.path("type").asText())) j.add(d);
                    if ("MYBATIS".equals(d.path("type").asText())) mb++;
                }
                assertEquals(sig.equals(MIX) || sig.equals(CTX) ? 2 : 1, j.size(), sig);
                assertEquals(sig.equals(MIX) ? 2 : 0, mb, sig);
                jdbc += j.size();
                mybatis += mb;
                if (sig.equals(CTX)) {
                    assertEquals(j.get(0).path("executionCallId"), j.get(1).path("executionCallId"));
                    assertEquals(1, j.get(0).path("callPath").size());
                    assertEquals(1, j.get(1).path("callPath").size());
                    assertNotEquals(j.get(0).path("callPath"), j.get(1).path("callPath"));
                }
            }
            assertEquals(expected, actual);
            boolean all = expected.contains(CTX);
            assertEquals(all ? 7 : 2, jdbc);
            assertEquals(2, mybatis);
            JsonNode summary = r.path("impactSummary");
            Map<String, Set<String>> ops = new TreeMap<>();
            ops.put("SELECT:x_user", set(MIX));
            ops.put("SELECT:a_user", set(MIX));
            ops.put("DELETE:a_user", set(MIX));
            if (all) {
                ops.put("DELETE:mixed_a", set(CTX));
                ops.put("DELETE:mixed_b", set(CTX));
                ops.put("DELETE:mixed_known", set(PART));
                ops.put("UPDATE:mixed_batch", set(BATCH));
            }
            Map<String, Set<String>> got = new TreeMap<>();
            Set<String> tables = set();
            for (JsonNode t : summary.path("tables")) {
                String name = t.path("tableName").asText();
                assertTrue(tables.add(name));
                Set<String> refs = set();
                for (String op : strings(t.path("operations"))) {
                    Set<String> targets = strings(t.path("operationTargets").path(op));
                    refs.addAll(targets);
                    got.put(op + ":" + name, targets);
                }
                assertEquals(refs, strings(t.path("queryTargets")));
            }
            assertEquals(ops, got);
            assertEquals(all ? set("mixed_schema.sync_data") : set(), strings(summary.path("procedures")));
            if (all) assertEquals(set(PROC), strings(summary.path("procedureTargets").path("mixed_schema.sync_data")));
            Set<String> diagnosticTargets = set();
            for (JsonNode d : summary.path("unresolvedResources"))
                if ("JDBC".equals(d.at("/resource/type").asText()))
                    diagnosticTargets.add(d.path("queryTarget").asText());
            assertEquals(all ? set(PART) : set(), diagnosticTargets);
            assertEquals(all ? 1 : 0, r.at("/statistics/queriesWithUnresolvedResources").asInt());
            assertEquals(r, json.readTree(dir.resolve("change-lineage.json").toFile()));
            row.put("status", "PASS");
        } catch (Exception | AssertionError | LinkageError e) {
            row.put("status", "FAIL");
            failures.add(id + "/" + mode + ": " + e);
        }
    }
}
