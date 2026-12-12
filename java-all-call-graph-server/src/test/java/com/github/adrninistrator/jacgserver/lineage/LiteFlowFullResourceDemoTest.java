package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.classes.ClassInfoHandler;
import com.adrninistrator.jacg.handler.extendsimpl.JACGExtendsImplHandler;
import com.adrninistrator.jacg.handler.method.*;
import com.adrninistrator.jacg.handler.methodcall.*;
import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;
import com.github.adrninistrator.jacgserver.lineage.resource.ResourceArgumentResolver;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/*
-Dlineage.liteflowFullResourceDemo=true
-Dlineage.upDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4ee
-Dlineage.downDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4er
-Dlineage.jar=D:\jacg\java-all-call-graph-test.jar
-Dlineage.liteflow.result=target/liteflow-full-resource-demo.json
 */
class LiteFlowFullResourceDemoTest {
    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> nodes(Map<String, Object> result, String direction) {
        return (List<Map<String, Object>>) ((Map<?, ?>) result.get(direction)).get("nodes");
    }

    private static boolean hasBoundary(Map<String, Object> result, String direction) {
        for (Object obj : (List<?>) ((Map<?, ?>) result.get(direction)).get("edges")) {
            Map<?, ?> edge = (Map<?, ?>) obj;
            if (Boolean.TRUE.equals(edge.get("frameworkBoundary"))) {
                assertNull(edge.get("callId"));
                return true;
            }
        }
        return false;
    }

    private static boolean hasAnchoredSql(com.fasterxml.jackson.databind.JsonNode summary, Set<String> anchored, boolean procedure) {
        for (com.fasterxml.jackson.databind.JsonNode e : summary.path("sqlEvidence")) {
            if (anchored.contains(e.path("nodeId").asText()) && (!procedure || e.path("detail").path("procedures").size() > 0))
                return true;
        }
        return false;
    }

    @Test
    void fullResources() throws Exception {
        assumeTrue(Boolean.getBoolean("lineage.liteflowFullResourceDemo"));
        String up = Objects.requireNonNull(System.getProperty("lineage.upDir"), "lineage.upDir");
        String down = Objects.requireNonNull(System.getProperty("lineage.downDir"), "lineage.downDir");
        Path jar = Paths.get(Objects.requireNonNull(System.getProperty("lineage.jar"), "lineage.jar"));
        String resourcesArg = System.getProperty("lineage.resourcesDir");
        assertNotNull(resourcesArg, "Set -Dlineage.resourcesDir to the Demo bootstrap src/main/resources directory");
        assertFalse(resourcesArg.trim().isEmpty(), "lineage.resourcesDir must not be empty");
        Path resources = Paths.get(resourcesArg).toRealPath();
        assertTrue(Files.isDirectory(resources), "Invalid resources directory: " + resources);
        LiteFlowXmlScanner.Result scan = new LiteFlowXmlScanner().scan(jar, n -> false);
        assertEquals(6, scan.chains.size());
        LiteFlowIndex index;
        try (MethodInfoHandler m = new MethodInfoHandler(new LineageEngineAdapter().configuration(down))) {
            MethodCallHandler c = new MethodCallHandler(m.getDbOperWrapper());
            ResourceArgumentResolver a = new ResourceArgumentResolver(c, new MethodCallInfoHandler(m.getDbOperWrapper()), new MethodArgReturnHandler(m.getDbOperWrapper()));
            index = new LiteFlowJacgIndexCollector(c, m, new ClassInfoHandler(m.getDbOperWrapper()), new AnnotationHandler(m.getDbOperWrapper()), new JACGExtendsImplHandler(m.getDbOperWrapper()), a).collect(scan,
                    Collections.singletonList(new LiteFlowEntryResolver.Rule("demo.lineage.controller.flow.BaseFlowController", "execute", null, 1)),
                    Collections.singletonList(new LiteFlowComponentResolver.Rule("demo.lineage.service.flow.AbstractBusinessAction", "execute()")));
        }
        ServiceLineageContext context = ServiceLineageContext.scanWithResources("demo", jar, SqlDialect.MYSQL, up, down, n -> false, resources);
        assertEquals("RESOLVED", context.resourcesLocation.status.name());
        assertTrue(context.properties.getLoadedFileCount() > 0, "No configuration files loaded");
        assertTrue(context.properties.getDiagnostics().isEmpty(), context.properties.getDiagnostics().toString());
        assertNotNull(context.properties.property("spring.application.name").value, "Missing application name");
        String expectedOrderName = context.properties.property("lineage.feignClient.order.name").value;
        assertNotNull(expectedOrderName, "Missing Demo Feign order name");
        LineageService service = new LineageService(null, null, null);
        String controller = "demo.lineage.controller.flow.FlowScenarioController:";
        String all = controller + "all(java.lang.Long,javax.servlet.http.HttpServletRequest)";
        int depth = 25;
        Map<String, Object> result = service.query(context, all, depth, index);
        Path output = Paths.get(System.getProperty("lineage.liteflow.result", "target/liteflow-full-resource-demo.json")).toAbsolutePath();
        Files.createDirectories(output.getParent());
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        mapper.writerWithDefaultPrettyPrinter().writeValue(output.toFile(), result);
        com.fasterxml.jackson.databind.JsonNode json = mapper.valueToTree(result);
        com.fasterxml.jackson.databind.JsonNode summary = json.path("impactSummary");
        assertTrue(hasBoundary(result, "downstream"));
        assertEquals(1L, nodes(result, "downstream").stream().filter(n -> "chain:lfAllResources".equals(n.get("method"))).count(), "duplicate framework entry");
        assertTrue(summary.path("apis").size() > 0, "API");
        assertTrue(summary.path("tables").size() > 0, "TABLE");
        assertTrue(summary.path("procedures").size() > 0, "PROCEDURE");
        assertTrue(summary.path("sqlEvidence").size() > 0, "SQL");
        for (String type : Arrays.asList("FEIGN", "MQ", "JVM_CACHE", "REDIS", "FTP")) {
            assertEquals("INVOLVED", summary.path("middleware").path("involvement").path(type).asText(), type);
        }
        com.fasterxml.jackson.databind.JsonNode graph = json.path("downstream");
        Set<String> ids = new HashSet<>();
        Set<String> boundaries = new HashSet<>();
        Set<String> links = new HashSet<>();
        for (com.fasterxml.jackson.databind.JsonNode node : graph.path("nodes")) {
            assertTrue(ids.add(node.path("id").asText()), "duplicate node id");
            assertTrue(node.path("level").asInt(-1) >= 0 && node.path("level").asInt() <= depth);
        }
        for (com.fasterxml.jackson.databind.JsonNode edge : graph.path("edges")) {
            String from = edge.path("source").asText(), to = edge.path("target").asText();
            assertTrue(ids.contains(from) && ids.contains(to), "dangling edge");
            links.add(from + "|" + to);
            if (edge.path("frameworkBoundary").asBoolean()) {
                assertTrue(edge.path("callId").isMissingNode() || edge.path("callId").isNull());
                boundaries.add(from + "|" + to);
            }
        }
        Set<String> anchored = new HashSet<>();
        for (com.fasterxml.jackson.databind.JsonNode path : graph.path("paths")) {
            String previous = null;
            boolean crossed = false;
            for (com.fasterxml.jackson.databind.JsonNode id : path.path("nodeIds")) {
                String current = id.asText();
                assertTrue(ids.contains(current));
                if (previous != null) {
                    String link = previous + "|" + current;
                    assertTrue(links.contains(link), "broken resource path: " + link);
                    crossed |= boundaries.contains(link);
                }
                previous = current;
            }
            assertEquals(path.path("endpointId").asText(), previous);
            if (crossed) anchored.add(previous);
        }
        for (String type : Arrays.asList("FEIGN", "MQ", "JVM_CACHE", "REDIS", "FTP")) {
            boolean found = false;
            for (com.fasterxml.jackson.databind.JsonNode e : summary.path("middleware").path("evidence")) {
                if (type.equals(e.path("detail").path("resourceType").asText()) && anchored.contains(e.path("nodeId").asText()))
                    found = true;
            }
            assertTrue(found, "missing framework-connected evidence: " + type);
        }
        assertEquals("RESOLVED", json.path("resourcesLocation").path("status").asText());
        Map<String, Integer> counts = new TreeMap<>();
        boolean resolvedOrder = false;
        for (com.fasterxml.jackson.databind.JsonNode e : summary.path("middleware").path("evidence")) {
            com.fasterxml.jackson.databind.JsonNode detail = e.path("detail");
            String type = detail.path("resourceType").asText();
            String status = detail.path("resourceResolveStatus").asText();
            counts.merge(type + ":" + status, 1, Integer::sum);
            if ("FEIGN".equals(type)) {
                assertFalse(detail.toString().contains("CONFIG_INDEX_INCOMPLETE"), "Incomplete Feign configuration index");
                if (anchored.contains(e.path("nodeId").asText()) && "RESOLVED".equals(status)
                        && expectedOrderName.equals(detail.path("resourceName").asText())) resolvedOrder = true;
            }
        }
        System.out.println("LF-04-03B-06-FIX-01 resources files=" + context.properties.getLoadedFileCount() + " counts=" + counts);
        assertTrue(resolvedOrder, "Missing resolved framework-connected Feign order resource");
        assertTrue(hasAnchoredSql(summary, anchored, false), "missing framework-connected SQL");
        assertTrue(hasAnchoredSql(summary, anchored, true), "missing framework-connected procedure");
        System.out.println("LF-04-03B-06 DEMO PASS report=" + output);
    }
}
