package com.github.adrninistrator.jacgserver.lineage;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import com.github.adrninistrator.jacgserver.lineage.change.*;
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
-Dlineage.overload.demoRoot="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/lineage-test-demo"
-Dlineage.feign.integration.result=target/feign-integration-acceptance.json
 */
public class FeignIntegrationAcceptanceTest {
    private static final String OWNER = "demo.lineage.FeignProbeService", MIX = "demo.lineage.FeignMixedService:mixed(demo.lineage.MysqlMapper,demo.lineage.AnnotationMapper,java.sql.Statement,demo.lineage.FeignProbeService$UserClient)";
    private final ObjectMapper json = new ObjectMapper();

    private static String prop(String k) {
        return Objects.requireNonNull(System.getProperty(k), k);
    }

    @Test
    public void acceptance() throws Exception {
        String up = prop("lineage.upDir"), down = prop("lineage.downDir");
        Path jar = Paths.get(prop("lineage.jdbc.demoJar"));
        ServiceLineageContext ctx = ServiceLineageContext.scan("demo", jar, SqlDialect.MYSQL, up, down, n -> false);
        LineageService svc = new LineageService(null, null, null);
        ObjectNode report = json.createObjectNode();
        ArrayNode cases = report.putArray("cases"), failures = report.putArray("failures");
        for (int i = 1; i <= 8; i++) {
            final int k = i;
            ObjectNode row = cases.addObject().put("case", "I0" + i);
            try {
                String name = i == 8 ? MIX : OWNER + ":f0" + (i == 7 ? 6 : i) + "(" + OWNER + "$" + (i == 4 ? "ConfigClient" : i == 5 ? "OrdinaryClient" : "UserClient") + ")";
                JsonNode r = json.valueToTree(svc.query(ctx, name, i == 7 ? 1 : 15));
                row.set("result", r);
                check(r, k);
                row.put("status", "PASS");
            } catch (Exception | AssertionError e) {
                row.put("status", "FAIL");
                failures.add("I0" + i + ": " + e);
            }
        }
        for (MethodMatcher.Mode mode : MethodMatcher.Mode.values()) {
            ObjectNode row = cases.addObject().put("case", "I09-" + mode);
            try {
                Path work = Files.createTempDirectory("feign-change-");
                String file = "src/main/java/demo/lineage/FeignMixedService.java";
                Path source = work.resolve("source/demo/main").resolve(file);
                Files.createDirectories(source.getParent());
                Files.copy(Paths.get(prop("lineage.overload.demoRoot")).resolve(file), source);
                List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
                ObjectNode change = json.createObjectNode(), f = change.putObject(file);
                f.put("modified", true);
                f.putArray("deleted");
                ArrayNode added = f.putArray("added");
                for (int j = 0; j < lines.size(); j++)
                    if (lines.get(j).contains("client.get(1L)"))
                        added.addObject().put("line", j + 1).put("content", lines.get(j));
                assertEquals(1, added.size());
                Path changes = work.resolve("output/demo");
                Files.createDirectories(changes);
                json.writeValue(changes.resolve("main_v1_2026_12_03.log").toFile(), change);
                JsonNode r = json.valueToTree(new ChangeLineageService().run(work.resolve("source"), work.resolve("output"), "demo", "main", "v1", LocalDate.of(2026, 12, 3), "demo", jar, SqlDialect.MYSQL, up, down, n -> false, mode, 15, work.resolve("result")));
                row.set("result", r);
                assertEquals("SUCCESS", r.path("status").asText());
                assertEquals(1, r.path("methodResults").size());
                check(r.at("/methodResults/0/lineage"), 8);
                assertEquals(1, r.at("/impactSummary/middlewareResults").size());
                assertEquals(MIX, r.at("/impactSummary/middlewareResults/0/queryTarget").asText());
                row.put("status", "PASS");
            } catch (Exception | AssertionError e) {
                row.put("status", "FAIL");
                failures.add("I09-" + mode + ": " + e);
            }
        }
        Path out = Paths.get(System.getProperty("lineage.feign.integration.result", "target/feign-integration-acceptance.json")).toAbsolutePath();
        Files.createDirectories(out.getParent());
        json.writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
    }

    private void check(JsonNode r, int i) {
        JsonNode m = r.at("/impactSummary/middleware"), e = m.path("evidence");
        boolean hit = i != 5 && i != 7;
        assertEquals(hit ? "INVOLVED" : "NOT_DETECTED", m.at("/involvement/FEIGN").asText(), m.toString());
        assertEquals(hit ? 1 : 0, e.size());
        // Integration mode supplies project A's resource-rule configuration.
        // TDMQ detector is therefore configured; no TDMQ call in these cases means NOT_DETECTED.
        assertEquals("NOT_DETECTED", m.at("/involvement/TDMQ").asText());
        if (hit) {
            JsonNode d = e.get(0).path("detail");
            assertEquals(i == 4 ? "UNRESOLVED" : "RESOLVED", d.path("resourceResolveStatus").asText());
            if (i != 4) assertEquals("user-service", d.path("resourceName").asText());
            assertEquals(i == 6 ? 2 : 1, d.at("/evidence/callPath").size());
            assertEquals(i == 2 ? 2 : 1, d.at("/feignMetadata/paths").size());
            assertEquals(i == 3 ? 2 : 1, d.at("/feignMetadata/httpMethods").size());
        }
        if (i == 8) {
            int jdbc = 0, mb = 0;
            for (JsonNode x : r.at("/impactSummary/sqlEvidence")) {
                String t = x.at("/detail/type").asText();
                if (t.equals("JDBC")) jdbc++;
                if (t.equals("MYBATIS")) mb++;
            }
            assertEquals(2, jdbc);
            assertEquals(2, mb);
            assertEquals(2, r.at("/impactSummary/tables").size());
        }
    }
}
