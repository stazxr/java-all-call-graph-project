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
-Dlineage.overload.demoRoot="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/lineage-test-demo"
-Dlineage.jar="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/lineage-test-demo/target/lineage-test-demo-1.0.0.jar"
-Dlineage.upDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.downDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4er"
-Dlineage.batch.result=target/batch-impact-acceptance
*/
public class BatchImpactAcceptanceTest {
    private static final String FILE = "src/main/java/demo/lineage/BatchImpactService.java";
    private static final String OWNER = "demo.lineage.BatchImpactService:";
    private static final String READ = OWNER + "change(java.lang.Long)", UPDATE = OWNER + "change(java.lang.String)", DELETE = OWNER + "change(java.util.List)", UNKNOWN = OWNER + "unknown(java.lang.Object)";

    private static String required(String key) {
        return Objects.requireNonNull(System.getProperty(key), key);
    }

    private static Set<String> set(String... values) {
        return new TreeSet<>(Arrays.asList(values));
    }

    private static Set<String> strings(JsonNode n) {
        assertTrue(n.isArray(), n.toString());
        Set<String> s = new TreeSet<>();
        for (JsonNode v : n) s.add(v.asText());
        return s;
    }

    @Test
    public void acceptance() throws Exception {
        Path demo = Paths.get(required("lineage.overload.demoRoot")).toRealPath();
        Path out = Paths.get(System.getProperty("lineage.batch.result", "target/batch-impact-acceptance")).toAbsolutePath();
        Files.createDirectories(out);
        if (Files.exists(out.resolve("report.json")))
            throw new IllegalStateException("Use fresh output directory: " + out);
        Path work = Files.createTempDirectory("batch-impact-");
        Path source = work.resolve("source/demo/main").resolve(FILE);
        Files.createDirectories(source.getParent());
        Files.copy(demo.resolve(FILE), source);
        Path changes = work.resolve("output/demo");
        Files.createDirectories(changes);
        List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        ObjectMapper json = new ObjectMapper();
        ObjectNode report = json.createObjectNode();
        ArrayNode cases = report.putArray("cases");
        for (MethodMatcher.Mode mode : MethodMatcher.Mode.values()) {
            boolean full = mode == MethodMatcher.Mode.FULL_SIGNATURE;
            run("one", new String[]{"CASE_READ"}, 1, full ? set(READ) : set(READ, UPDATE, DELETE), false, mode, lines, work, changes, out, json, cases);
            run("two", new String[]{"CASE_READ", "CASE_UPDATE"}, 2, full ? set(READ, UPDATE) : set(READ, UPDATE, DELETE), false, mode, lines, work, changes, out, json, cases);
            run("partial", new String[]{"CASE_READ", "CASE_UNKNOWN"}, 2, full ? set(READ) : set(READ, UPDATE, DELETE, UNKNOWN), full, mode, lines, work, changes, out, json, cases);
        }
        report.put("status", "PASS");
        report.put("checks", 6);
        json.writerWithDefaultPrettyPrinter().writeValue(out.resolve("report.json").toFile(), report);
        System.out.println("PASS 6 real batch lineage cases: " + out);
    }

    private void run(String id, String[] markers, int changed, Set<String> expected, boolean partial, MethodMatcher.Mode mode, List<String> lines, Path work, Path changes, Path out, ObjectMapper json, ArrayNode cases) throws Exception {
        ObjectNode root = json.createObjectNode(), file = root.putObject(FILE);
        file.put("modified", true);
        file.putArray("deleted");
        ArrayNode added = file.putArray("added");
        for (String marker : markers) {
            int found = 0;
            for (int i = 0; i < lines.size(); i++)
                if (lines.get(i).contains("// " + marker)) {
                    added.addObject().put("line", i + 1).put("content", lines.get(i));
                    found++;
                }
            assertEquals(1, found, marker);
        }
        json.writeValue(changes.resolve("main_v1_2026_12_03.log").toFile(), root);
        Path dir = out.resolve(id + "-" + mode.name());
        Map<String, Object> result = new ChangeLineageService().run(work.resolve("source"), work.resolve("output"), "demo", "main", "v1", LocalDate.of(2026, 12, 3), "demo", Paths.get(required("lineage.jar")), SqlDialect.MYSQL, required("lineage.upDir"), required("lineage.downDir"), n -> true, mode, 15, dir);
        JsonNode r = json.valueToTree(result), resolved = r.path("resolvedChanges"), stats = r.path("statistics"), summary = r.path("impactSummary");
        assertEquals(partial ? "PARTIAL" : "SUCCESS", r.path("status").asText());
        assertEquals("SUCCESS", r.path("queryStatus").asText());
        assertEquals(1, r.path("contextInitializations").asInt());
        assertEquals(changed, resolved.path("changedMethods").size());
        assertEquals(partial ? 1 : 0, resolved.at("/resolutionStatistics/unresolvedMethods").asInt());
        assertEquals(expected.size(), stats.path("uniqueQueryTargets").asInt());
        assertEquals(expected.size(), stats.path("successfulQueries").asInt());
        assertEquals(0, stats.path("failedQueries").asInt());
        Set<String> actual = new TreeSet<>();
        for (JsonNode row : r.path("methodResults")) {
            String sig = row.at("/target/fullMethod").asText();
            assertTrue(actual.add(sig));
            assertEquals("SUCCESS", row.path("queryStatus").asText());
            assertFalse(row.at("/target/methodHash").asText().isEmpty());
            assertEquals(sig, row.at("/lineage/target").asText());
            assertTrue(row.at("/lineage/impactSummary/tables").isArray());
        }
        assertEquals(expected, actual);
        Set<String> shared = new TreeSet<>(expected);
        shared.remove(UNKNOWN);
        Set<String> apis = set("/batch-accept/shared");
        if (expected.contains(UNKNOWN)) apis.add("/batch-accept/unknown");
        assertEquals(apis, strings(summary.path("apis")));
        assertEquals(shared, strings(summary.at("/apiTargets/~1batch-accept~1shared")));
        if (expected.contains(UNKNOWN))
            assertEquals(set(UNKNOWN), strings(summary.at("/apiTargets/~1batch-accept~1unknown")));
        assertEquals(1, summary.path("tables").size());
        JsonNode table = summary.at("/tables/0");
        assertEquals("batch_impact_user", table.path("tableName").asText());
        assertEquals(expected, strings(table.path("queryTargets")));
        Map<String, Set<String>> ops = new TreeMap<>();
        for (String sig : expected) {
            String op = sig.equals(READ) ? "SELECT" : sig.equals(UPDATE) ? "UPDATE" : "DELETE";
            ops.computeIfAbsent(op, k -> new TreeSet<>()).add(sig);
        }
        assertEquals(ops.keySet(), strings(table.path("operations")));
        assertEquals(ops.size(), table.path("operationTargets").size());
        for (Map.Entry<String, Set<String>> e : ops.entrySet())
            assertEquals(e.getValue(), strings(table.path("operationTargets").path(e.getKey())));
        assertEquals(0, summary.path("unresolvedResources").size());
        assertEquals(resolved, json.readTree(dir.resolve("resolved-methods.json").toFile()));
        cases.addObject().put("case", id).put("mode", mode.name()).put("targets", expected.size()).put("status", "PASS");
    }
}
