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
public class ServiceResourcesIntegrationAcceptanceTest {
    private static final String E = "demo.lineage.FeignEnterpriseProbeService";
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
        Path resources = Files.createTempDirectory("enterprise-config-");
        Files.write(resources.resolve("application.yml"), Arrays.asList("spring:", "  application:", "    name: EXX901ABC001", "enterprise:", "  probe:", "    gateway:", "      name: EXX902GWG001", "    direct:", "      name: EXX901ABC004", "    base: /gateway", "    urlprefix: /user-ctx"), StandardCharsets.UTF_8);
        JsonNode degraded = json.valueToTree(svc.query(ctx, MIX, 15));
        check(degraded, 8);
        assertEquals("INVALID", degraded.at("/resourcesLocation/status").asText()); // R14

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
                Path bootstrap = Files.createDirectories(work.resolve("source/demo/main/demo-bootstrap/src/main/resources"));
                Files.copy(resources.resolve("application.yml"), bootstrap.resolve("application.yml"));
                String extra = "src/main/java/demo/lineage/FeignEnterpriseProbeService.java";
                Path extraSource = work.resolve("source/demo/main").resolve(extra);
                Files.copy(Paths.get(prop("lineage.overload.demoRoot")).resolve(extra), extraSource);
                List<String> extraLines = Files.readAllLines(extraSource, StandardCharsets.UTF_8);
                ObjectNode ef = change.putObject(extra);
                ef.put("modified", true);
                ef.putArray("deleted");
                ArrayNode ea = ef.putArray("added");
                for (int k = 0; k < extraLines.size(); k++)
                    if (extraLines.get(k).contains("return c.get(1L)")) {
                        ea.addObject().put("line", k + 1).put("content", extraLines.get(k));
                        break;
                    }
                assertEquals(1, ea.size());
                Path changes = work.resolve("output/demo");
                Files.createDirectories(changes);
                json.writeValue(changes.resolve("main_v1_2026_12_03.log").toFile(), change);
                JsonNode r = json.valueToTree(new ChangeLineageService().run(work.resolve("source"), work.resolve("output"), "demo", "main", "v1", LocalDate.of(2026, 12, 3), "demo", jar, SqlDialect.MYSQL, up, down, n -> false, mode, 15, work.resolve("result")));
                row.set("result", r);
                assertEquals("SUCCESS", r.path("status").asText());
                assertEquals(2, r.path("methodResults").size());
                assertEquals(1, r.path("propertyResolverInitializations").asInt());
                assertEquals("BOOTSTRAP", r.at("/resourcesLocation/locationMode").asText());
                for (JsonNode mr : r.path("methodResults")) {
                    JsonNode lineage = mr.path("lineage");
                    assertEquals("RESOLVED", lineage.at("/resourcesLocation/status").asText());
                    assertTrue(lineage.at("/impactSummary/middleware/evidence/0/detail/feignMetadata/enterprise/callerEnterprise").asBoolean());
                }
                row.put("status", "PASS");
            } catch (Exception | AssertionError e) {
                row.put("status", "FAIL");
                failures.add("I09-" + mode + ": " + e);
            }
        }
        Path out = Paths.get(System.getProperty("lineage.resources.result", "target/service-resources-acceptance.json")).toAbsolutePath();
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
