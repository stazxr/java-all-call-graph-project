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

class LiteFlowResourceParityDemoTest {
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

    private static void add(Map<String, Set<String>> out, String type, String key) {
        out.computeIfAbsent(type, k -> new TreeSet<>()).add(key);
    }

    private static Map<String, Set<String>> evidence(com.fasterxml.jackson.databind.JsonNode result, Set<String> ids) {
        Map<String, Set<String>> out = new TreeMap<>();
        com.fasterxml.jackson.databind.JsonNode summary = result.path("impactSummary");
        for (com.fasterxml.jackson.databind.JsonNode e : summary.path("sqlEvidence")) {
            if (!ids.contains(e.path("nodeId").asText())) continue;
            com.fasterxml.jackson.databind.JsonNode d = e.path("detail");
            if (!"SUCCESS".equals(d.path("parseStatus").asText()) && !"PARTIAL".equals(d.path("parseStatus").asText()))
                continue;
            Iterable<com.fasterxml.jackson.databind.JsonNode> variants = d.path("sqlVariants").isArray() ? d.path("sqlVariants") : Collections.singletonList(d);
            for (com.fasterxml.jackson.databind.JsonNode v : variants) {
                if (!"SUCCESS".equals(v.path("parseStatus").asText()) && !"PARTIAL".equals(v.path("parseStatus").asText()))
                    continue;
                if (!v.path("sql").asText().isEmpty())
                    add(out, "SQL", d.path("method").asText() + "|" + v.path("sql").asText());
                v.path("tables").fields().forEachRemaining(t -> {
                    for (com.fasterxml.jackson.databind.JsonNode op : t.getValue())
                        add(out, "TABLE", t.getKey() + "|" + op.asText());
                });
                for (com.fasterxml.jackson.databind.JsonNode p : v.path("procedures"))
                    add(out, "PROCEDURE", p.asText());
            }
        }
        for (com.fasterxml.jackson.databind.JsonNode e : summary.path("middleware").path("evidence")) {
            if (!ids.contains(e.path("nodeId").asText())) continue;
            com.fasterxml.jackson.databind.JsonNode d = e.path("detail");
            if (!"RESOLVED".equals(d.path("resourceResolveStatus").asText())) continue;
            add(out, d.path("resourceType").asText(), d.path("resourceName").asText() + "|" + d.path("operation").asText() + "|" + d.path("evidence").path("calleeMethod").asText());
        }
        return out;
    }

    private static Set<String> set(String... values) {
        return new TreeSet<>(Arrays.asList(values));
    }

    private static com.fasterxml.jackson.databind.JsonNode stable(com.fasterxml.jackson.databind.JsonNode json) {
        ((com.fasterxml.jackson.databind.node.ObjectNode) json).remove("serviceTiming");
        return json;
    }

    private static void validate(com.fasterxml.jackson.databind.JsonNode result, int depth) {
        for (String direction : Arrays.asList("upstream", "downstream")) {
            com.fasterxml.jackson.databind.JsonNode graph = result.path(direction);
            Map<String, Integer> levels = new HashMap<>();
            Set<String> links = new HashSet<>();
            for (com.fasterxml.jackson.databind.JsonNode n : graph.path("nodes")) {
                int level = n.path("level").asInt(-1);
                assertTrue(level >= 0 && level <= depth, direction + " depth " + level);
                assertNull(levels.put(n.path("id").asText(), level));
            }
            for (com.fasterxml.jackson.databind.JsonNode e : graph.path("edges")) {
                String from = e.path("source").asText(), to = e.path("target").asText();
                assertTrue(levels.containsKey(from) && levels.containsKey(to));
                assertEquals(1, direction.equals("upstream") ? levels.get(from) - levels.get(to) : levels.get(to) - levels.get(from));
                links.add(from + "|" + to);
                if (e.path("frameworkBoundary").asBoolean())
                    assertTrue(e.path("callId").isMissingNode() || e.path("callId").isNull());
            }
            for (com.fasterxml.jackson.databind.JsonNode p : graph.path("paths")) {
                String previous = null;
                for (com.fasterxml.jackson.databind.JsonNode id : p.path("nodeIds")) {
                    String current = id.asText();
                    assertTrue(levels.containsKey(current));
                    if (previous != null) assertTrue(links.contains(previous + "|" + current), "broken path");
                    previous = current;
                }
            }
        }
    }

    @Test
    void regression() throws Exception {
        assumeTrue(Boolean.getBoolean("lineage.liteflowResourceParityDemo"));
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
        int depth = 25;
        String args = "(java.lang.Long,javax.servlet.http.HttpServletRequest)";
        com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
        com.fasterxml.jackson.databind.JsonNode fused = mapper.valueToTree(service.query(context, controller + "all" + args, depth, index));
        validate(fused, depth);
        Map<String, Set<String>> expected = new TreeMap<>();
        Map<String, Set<String>> actual = new TreeMap<>();
        for (String action : Arrays.asList("demo.lineage.service.flow.FlowAllAction:execute()", "demo.lineage.service.flow.FlowProcedureNode:process()")) {
            com.fasterxml.jackson.databind.JsonNode graph = fused.path("downstream");
            String rootId = null;
            int level = -1;
            for (com.fasterxml.jackson.databind.JsonNode n : graph.path("nodes")) {
                if (action.equals(n.path("method").asText())) {
                    assertNull(rootId, "duplicate action root " + action);
                    rootId = n.path("id").asText();
                    level = n.path("level").asInt();
                }
            }
            assertNotNull(rootId, action);
            assertTrue(level > 0 && level < depth);
            Set<String> subtree = new HashSet<>();
            subtree.add(rootId);
            boolean changed;
            do {
                changed = false;
                for (com.fasterxml.jackson.databind.JsonNode e : graph.path("edges"))
                    if (subtree.contains(e.path("source").asText())) changed |= subtree.add(e.path("target").asText());
            } while (changed);
            com.fasterxml.jackson.databind.JsonNode nativeResult = mapper.valueToTree(service.query(context, action, depth - level));
            Set<String> nativeIds = new HashSet<>();
            for (com.fasterxml.jackson.databind.JsonNode n : nativeResult.path("downstream").path("nodes"))
                nativeIds.add(n.path("id").asText());
            Map<String, Set<String>> a = evidence(fused, subtree), b = evidence(nativeResult, nativeIds);
            assertEquals(b, a, "resource parity: " + action);
            a.forEach((k, v) -> actual.computeIfAbsent(k, x -> new TreeSet<>()).addAll(v));
            b.forEach((k, v) -> expected.computeIfAbsent(k, x -> new TreeSet<>()).addAll(v));
        }
        assertEquals(expected, actual);
        for (String type : Arrays.asList("TABLE", "PROCEDURE", "SQL", "FEIGN", "MQ", "JVM_CACHE", "REDIS")) {
            assertFalse(actual.getOrDefault(type, Collections.emptySet()).isEmpty(), type);
            System.out.println("LF-04-03C-02 " + type + " unique=" + actual.get(type).size());
        }
        com.fasterxml.jackson.databind.JsonNode plain = mapper.valueToTree(service.query(context, controller + "all" + args, depth));
        assertTrue(fused.path("impactSummary").path("apis").size() > 0);
        assertEquals(plain.path("impactSummary").path("apis"), fused.path("impactSummary").path("apis"));
        System.out.println("LF-04-03C-02 DEMO PASS");
    }
}
