package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.resource.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class ResourceProjectConfigIsolationTest {
    @TempDir
    Path root;

    private Path project(String id, String ruleId) throws Exception {
        Path p = root.resolve(id);
        Files.createDirectories(p.resolve("templates/default_template_4ee"));
        Files.createDirectories(p.resolve("templates/default_template_4er"));
        write(p, ruleId);
        return p;
    }

    private void write(Path p, String id) throws Exception {
        String json = "{\"version\":\"1\",\"rules\":[{\"id\":\"" + id + "\",\"type\":\"TDMQ\",\"owner\":\"demo.Client\",\"method\":\"send\",\"operation\":\"SEND\"}]}";
        Files.write(p.resolve(ResourceRuleConfigLoader.FILE_NAME), json.getBytes(StandardCharsets.UTF_8));
    }

    private String rule(Path p) {
        return new ResourceRuleConfigLoader().load(p.toString()).rules.get(0).id;
    }

    @Test
    void bothTemplatesUseOnlyTheirOwnProject() throws Exception {
        Path a = project("20261204190544621", "a"), b = project("20261204190823021", "b");
        for (Path p : Arrays.asList(a, b)) {
            String expected = p.equals(a) ? "a" : "b";
            assertEquals(expected, rule(p));
            for (String t : Arrays.asList("default_template_4ee", "default_template_4er")) {
                Path dir = p.resolve("templates").resolve(t);
                write(dir, "wrong-template-rule");
                assertEquals(expected, rule(dir));
            }
        }
        Files.delete(a.resolve(ResourceRuleConfigLoader.FILE_NAME));
        assertTrue(new ResourceRuleConfigLoader().load(a.resolve("templates/default_template_4ee").toString()).rules.isEmpty());
        assertEquals("b", rule(b));
    }

    @Test
    void tenProjectsConcurrentAndReload() throws Exception {
        List<Path> projects = new ArrayList<>();
        for (int i = 0; i < 10; i++) projects.add(project("p" + i, "r" + i));
        ExecutorService pool = Executors.newFixedThreadPool(10);
        try {
            List<Future<String>> results = new ArrayList<>();
            for (Path p : projects) results.add(pool.submit(() -> rule(p.resolve("templates/default_template_4er"))));
            for (int i = 0; i < 10; i++) assertEquals("r" + i, results.get(i).get(10, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        write(projects.get(0), "updated");
        assertEquals("updated", rule(projects.get(0)));
        assertEquals("r1", rule(projects.get(1)));
    }

    @Test
    void malformedRulesAreContainedAtIntegrationBoundary() throws Exception {
        Path a = project("a", "a"), b = project("b", "b");
        Files.write(a.resolve(ResourceRuleConfigLoader.FILE_NAME), "{".getBytes(StandardCharsets.UTF_8));
        List<String> diagnostics = new ArrayList<>();
        assertTrue(ResourceLineageIntegration.loadProjectRules(a.resolve("templates/default_template_4er").toString(), diagnostics).rules.isEmpty());
        assertTrue(diagnostics.stream().anyMatch(s -> s.startsWith("RESOURCE_RULE_CONFIG_ERROR:")));
        assertEquals("b", rule(b));
    }
}
