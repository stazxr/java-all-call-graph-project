package com.github.adrninistrator.jacgserver.lineage.change;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class ChangeAnalysisTest {
    @TempDir
    Path temp;

    @Test
    public void locate() throws Exception {
        Path source = temp.resolve("source/demo/main"), output = temp.resolve("output/demo");
        Files.createDirectories(source);
        Files.createDirectories(output);
        List<String> lines = Arrays.asList("package demo;", "class A {", "  int field;", "  A() {}", "  void f(int x) {", "    // comment", "    Runnable r = () -> {};", "  }", "  void f(String x) {}", "  class B {", "    void g() {}", "  }", "}");
        Files.write(source.resolve("A.java"), lines, StandardCharsets.UTF_8);
        ObjectMapper mapper = new ObjectMapper();
        ObjectNode root = mapper.createObjectNode();
        ObjectNode a = root.putObject("A.java");
        a.put("modified", true);
        ArrayNode added = a.putArray("added");
        for (int n : new int[]{3, 4, 5, 6, 7, 7, 9, 11})
            added.addObject().put("line", n).put("content", lines.get(n - 1));
        added.addObject().put("line", 99).put("content", "bad");
        added.addObject().put("line", 8).put("content", "wrong");
        a.putArray("deleted");
        root.putObject("Gone.java").putArray("deleted").addObject().put("line", 1).put("content", "old");
        root.putObject("pom.xml").putArray("added");
        mapper.writeValue(output.resolve("main_v1_2026_12_02.log").toFile(), root);
        ChangeAnalysisService service = new ChangeAnalysisService();
        Map<String, Object> result = service.analyze(temp.resolve("source"), temp.resolve("output"), "demo", "main", "v1", LocalDate.of(2026, 12, 2));
        com.fasterxml.jackson.databind.JsonNode j = mapper.valueToTree(result);
        assertEquals(4, j.path("changedMethods").size());
        assertEquals(3, j.path("unresolvedChanges").size());
        assertEquals(3, j.path("skippedChanges").size());
        assertEquals("<init>", j.at("/changedMethods/0/methodName").asText());
        assertEquals(2, j.at("/changedMethods/1/changedLines").size());
        assertEquals("demo.A$B", j.at("/changedMethods/3/className").asText());
        service.write(temp.resolve("changed-methods.json"), result);
    }

    @Test
    public void integration() throws Exception {
        String type = System.getProperty("lineage.change.type");
        org.junit.jupiter.api.Assumptions.assumeTrue(type != null, "Set lineage.change.type for integration");
        ChangeAnalysisService service = new ChangeAnalysisService();
        String date = System.getProperty("lineage.change.date");
        Map<String, Object> result = service.analyze(Paths.get(System.getProperty("lineage.change.sourceRoot", "/home/appuser/source")), Paths.get(System.getProperty("lineage.change.outputRoot", "/home/appuser/output")), type, System.getProperty("lineage.change.branch"), System.getProperty("lineage.change.version"), date == null ? null : LocalDate.parse(date));
        service.write(Paths.get(System.getProperty("lineage.change.result", "target/changed-methods.json")), result);
        System.out.println(result.get("statistics"));
    }
}
