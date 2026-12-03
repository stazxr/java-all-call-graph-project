package com.github.adrninistrator.jacgserver.lineage.change;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/*
-Dlineage.overload.demoRoot="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/lineage-test-demo"
-Dlineage.change.jacgDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.overload.result=target/overload-acceptance
*/
public class OverloadAcceptanceTest {
    private static final String FILE = "src/main/java/demo/lineage/OverloadDemo.java";
    private static final String OWNER = "demo.lineage.OverloadDemo:";

    private static Set<String> sigs(String... suffixes) {
        Set<String> s = new TreeSet<>();
        for (String suffix : suffixes) s.add(OWNER + suffix);
        return s;
    }

    private static void run(String id, String[] markers, int count, Set<String> full, Set<String> broad, List<String> lines, Path work, Path changes, Path out, String jacg, ObjectMapper json, ArrayNode cases) throws Exception {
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
        json.writeValue(changes.resolve("main_v1_2026_12_02.log").toFile(), root);
        ChangeAnalysisService locator = new ChangeAnalysisService();
        Path input = out.resolve(id + "-changed.json");
        locator.write(input, locator.analyze(work.resolve("source"), work.resolve("output"), "demo", "main", "v1", LocalDate.of(2026, 12, 2)));
        JsonNode located = json.readTree(input.toFile());
        assertEquals("SUCCESS", located.path("status").asText());
        assertEquals(count, located.path("changedMethods").size());
        if (id.equals("multiLine")) assertEquals(2, located.at("/changedMethods/0/changedLines").size());
        for (MethodMatcher.Mode mode : MethodMatcher.Mode.values()) {
            Set<String> expected = mode == MethodMatcher.Mode.FULL_SIGNATURE ? full : broad;
            JacgMethodResolver resolver = new JacgMethodResolver();
            ObjectNode result = resolver.resolve(input, jacg, mode);
            resolver.write(out.resolve(id + "-" + mode.name() + ".json"), result);
            Set<String> actual = new TreeSet<>();
            for (JsonNode target : result.path("queryTargets")) {
                assertFalse(target.path("methodHash").asText().isEmpty());
                actual.add(target.path("fullMethod").asText());
            }
            assertEquals(expected, actual, id + " " + mode);
            assertEquals(expected.size(), result.path("queryTargets").size());
            assertEquals(expected.isEmpty() ? "PARTIAL" : "SUCCESS", result.path("resolutionStatus").asText());
            for (JsonNode m : result.path("changedMethods")) {
                assertEquals(expected.isEmpty() ? "UNRESOLVED" : "SUCCESS", m.path("resolveStatus").asText());
                assertEquals(mode == MethodMatcher.Mode.CLASS_METHOD ? broad.size() : expected.isEmpty() ? 0 : 1, m.path("matchedMethods").size());
            }
            cases.addObject().put("case", id).put("mode", mode.name()).put("targets", actual.size()).put("status", "PASS");
        }
    }

    @Test
    public void acceptance() throws Exception {
        Path demo = Paths.get(Objects.requireNonNull(System.getProperty("lineage.overload.demoRoot"), "Set lineage.overload.demoRoot")).toRealPath();
        String jacg = Objects.requireNonNull(System.getProperty("lineage.change.jacgDir"), "Set lineage.change.jacgDir");
        Path out = Paths.get(System.getProperty("lineage.overload.result", "target/overload-acceptance")).toAbsolutePath();
        Files.createDirectories(out);
        Path work = Files.createTempDirectory("lineage-overload-");
        Path source = work.resolve("source/demo/main").resolve(FILE);
        Files.createDirectories(source.getParent());
        Files.copy(demo.resolve(FILE), source);
        List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        Path changes = work.resolve("output/demo");
        Files.createDirectories(changes);
        ObjectMapper json = new ObjectMapper();
        ObjectNode report = json.createObjectNode();
        ArrayNode cases = report.putArray("cases");
        Set<String> all = sigs("change(java.lang.Long)", "change(java.lang.String)", "change(java.util.List)");
        run("one", new String[]{"CASE_LONG_1"}, 1, sigs("change(java.lang.Long)"), all, lines, work, changes, out, jacg, json, cases);
        run("two", new String[]{"CASE_LONG_1", "CASE_STRING"}, 2, sigs("change(java.lang.Long)", "change(java.lang.String)"), all, lines, work, changes, out, jacg, json, cases);
        run("multiLine", new String[]{"CASE_LIST_1", "CASE_LIST_2"}, 1, sigs("change(java.util.List)"), all, lines, work, changes, out, jacg, json, cases);
        run("unknown", new String[]{"CASE_UNKNOWN"}, 1, Collections.emptySet(), sigs("unknown(java.lang.Object)", "unknown(java.lang.String)"), lines, work, changes, out, jacg, json, cases);
        report.put("status", "PASS");
        report.put("checks", 8);
        json.writerWithDefaultPrettyPrinter().writeValue(out.resolve("report.json").toFile(), report);
        System.out.println("PASS 8 real JACG overload checks: " + out);
    }
}
