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
-Dlineage.feign.enterprise.result=target/feign-enterprise-acceptance.json
 */
public class EnterpriseFeignAcceptanceTest {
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
        ctx = ServiceLineageContext.scanWithResources("demo", jar, SqlDialect.MYSQL, up, down, n -> false, resources);
        String[] clients = {"DirectClient", "GatewayClient", "DefaultClient", "UnresolvedClient", "OrdinaryFeignClient", "OrdinaryFeignClient", "NonFeignClient", "AliasClient", "GatewayClient"};
        for (int i = 1; i <= 9; i++) {
            ObjectNode row = cases.addObject().put("case", "E0" + i);
            try {
                JsonNode r = json.valueToTree(svc.query(ctx, E + ":e0" + i + "(" + E + "$" + clients[i - 1] + ")", 15));
                row.set("result", r);
                JsonNode mid = r.at("/impactSummary/middleware");
                assertEquals(i == 7 ? "NOT_DETECTED" : "INVOLVED", mid.at("/involvement/FEIGN").asText());
                if (i != 7) {
                    assertEquals(1, mid.path("evidence").size());
                    JsonNode d = mid.at("/evidence/0/detail"), m = d.at("/feignMetadata/enterprise");
                    assertTrue(m.path("callerEnterprise").asBoolean());
                    if (i == 1) {
                        assertEquals("SAME_COMPONENT", m.path("componentRelation").asText());
                        assertEquals("QUERY_USER", m.path("targetApiCode").asText());
                    }
                    if (i == 2 || i == 9) {
                        assertEquals("GWG", m.path("gatewayMarker").asText());
                        assertEquals("CROSS_COMPONENT", m.path("componentRelation").asText());
                        assertEquals("/gateway/user-ctx/v1/user/query", m.at("/resolvedPaths/0").asText());
                    }
                    if (i == 3) {
                        assertEquals("GW", m.path("gatewayMarker").asText());
                        assertEquals("DEFAULT_USED", m.at("/propertyResolutions/name/status").asText());
                        assertEquals("/default-ctx/v1/user/update", m.at("/resolvedPaths/0").asText());
                    }
                    if (i == 4) {
                        assertTrue(m.path("resolvedServiceName").isNull());
                        assertEquals("PING", m.path("targetApiCode").asText());
                    }
                    if (i == 5 || i == 6) assertEquals("NONE", m.path("enterpriseMatchStatus").asText());
                    if (i == 8) {
                        assertEquals(2, m.path("resolvedPaths").size());
                        assertEquals(2, d.at("/feignMetadata/httpMethods").size());
                    }
                    if (i == 9) assertEquals(2, d.at("/evidence/callPath").size());
                }
                row.put("status", "PASS");
            } catch (Exception | AssertionError e) {
                row.put("status", "FAIL");
                failures.add("E0" + i + ": " + e);
            }
        }
        ObjectNode mixed = cases.addObject().put("case", "A18");
        try {
            JsonNode r = json.valueToTree(svc.query(ctx, MIX, 15));
            mixed.set("result", r);
            check(r, 8);
            mixed.put("status", "PASS");
        } catch (Exception | AssertionError e) {
            mixed.put("status", "FAIL");
            failures.add("A18: " + e);
        }
        ObjectNode boundaries = cases.addObject().put("case", "A12-A17");
        try {
            assertTrue(com.github.adrninistrator.jacgserver.lineage.resource.EnterpriseFeignMetadata.valid("exX901aBc001"));
            assertNull(com.github.adrninistrator.jacgserver.lineage.resource.EnterpriseFeignMetadata.marker("EXX9011GW001"));
            Path empty = Files.createTempDirectory("empty-config-");
            for (int j = 0; j < 4; j++) {
                if (j == 1)
                    Files.write(empty.resolve("application.yml"), Arrays.asList("spring:", "  application:", "    name: ordinary-service"), StandardCharsets.UTF_8);
                if (j == 3) {
                    Files.write(empty.resolve("a.properties"), Arrays.asList("enterprise.probe.gateway.name=EXX902GWG001"), StandardCharsets.UTF_8);
                    Files.write(empty.resolve("b.properties"), Arrays.asList("enterprise.probe.gateway.name=EXX903GWG001"), StandardCharsets.UTF_8);
                }
                ServiceLineageContext other = ServiceLineageContext.scanWithResources("demo", jar, SqlDialect.MYSQL, up, down, n -> false, j == 2 ? null : empty);
                JsonNode r = json.valueToTree(svc.query(other, E + ":e02(" + E + "$GatewayClient)", 15));
                JsonNode m = r.at("/impactSummary/middleware/evidence/0/detail/feignMetadata/enterprise");
                assertFalse(m.path("callerEnterprise").asBoolean());
                assertEquals("UNKNOWN", m.path("componentRelation").asText());
                assertEquals(j == 2 ? "INCOMPLETE" : j == 3 ? "CONFLICT" : "UNRESOLVED", m.at("/propertyResolutions/name/status").asText());
            }
            boundaries.put("status", "PASS");
        } catch (Exception | AssertionError e) {
            boundaries.put("status", "FAIL");
            failures.add("A12-A17: " + e);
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
                JsonNode r = json.valueToTree(new ChangeLineageService().runWithResources(work.resolve("source"), work.resolve("output"), "demo", "main", "v1", LocalDate.of(2026, 12, 3), "demo", jar, SqlDialect.MYSQL, up, down, n -> false, mode, 15, work.resolve("result"), resources));
                row.set("result", r);
                assertEquals("SUCCESS", r.path("status").asText());
                assertEquals(1, r.path("methodResults").size());
                check(r.at("/methodResults/0/lineage"), 8);
                assertTrue(r.at("/methodResults/0/lineage/impactSummary/middleware/evidence/0/detail/feignMetadata/enterprise/callerEnterprise").asBoolean());
                assertEquals(1, r.at("/impactSummary/middlewareResults").size());
                assertEquals(MIX, r.at("/impactSummary/middlewareResults/0/queryTarget").asText());
                row.put("status", "PASS");
            } catch (Exception | AssertionError e) {
                row.put("status", "FAIL");
                failures.add("I09-" + mode + ": " + e);
            }
        }
        Path out = Paths.get(System.getProperty("lineage.feign.enterprise.result", "target/feign-enterprise-acceptance.json")).toAbsolutePath();
        Files.createDirectories(out.getParent());
        json.writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
    }

    private void check(JsonNode r, int i) {
        JsonNode m = r.at("/impactSummary/middleware"), e = m.path("evidence");
        boolean hit = i != 5 && i != 7;
        assertEquals(hit ? "INVOLVED" : "NOT_DETECTED", m.at("/involvement/FEIGN").asText(), m.toString());
        assertEquals(hit ? 1 : 0, e.size());
        assertEquals("UNKNOWN", m.at("/involvement/TDMQ").asText());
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
