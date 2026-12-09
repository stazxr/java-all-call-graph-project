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
-Dlineage.liteflowRegressionDemo=true
-Dlineage.upDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4ee
-Dlineage.downDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4er
-Dlineage.jar=D:\jacg\java-all-call-graph-test.jar
-Dlineage.resourcesDir="D:\ProjectCode\workspace\thomas\java-all-call-graph-project\java-all-call-graph-test\java-all-call-graph-test-bootstrap\src\main\resources"
 */
class LiteFlowRegressionDemoTest {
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
        assumeTrue(Boolean.getBoolean("lineage.liteflowRegressionDemo"));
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
        Map<String, Set<String>> expected = new LinkedHashMap<>();
        expected.put("direct", set("lfDirect", "lfRead", "lfCache"));
        expected.put("forwarded", expected.get("direct"));
        expected.put("nested", set("lfNested", "lfDirect", "lfRead", "lfCache", "lfWrite"));
        expected.put("parallel", set("lfParallel", "lfRead", "lfWrite"));
        expected.put("conditional", set("lfConditional", "lfChoice", "lfRead", "lfWrite"));
        expected.put("lifecycle", set("lfLifecycle", "lfCache", "lfRead", "lfProcedure"));
        expected.put("all", set("lfAllResources", "lfAll", "lfProcedure"));
        for (Map.Entry<String, Set<String>> scenario : expected.entrySet()) {
            String sig = controller + scenario.getKey() + args;
            Map<String, Object> result = service.query(context, sig, depth, index);
            assertTrue(hasBoundary(result, "downstream"), sig);
            Set<String> actual = new TreeSet<>();
            for (Map<String, Object> n : nodes(result, "downstream")) {
                if (Boolean.TRUE.equals(n.get("frameworkNode")))
                    actual.add(n.get("method").toString().split(":", 2)[1]);
            }
            assertEquals(scenario.getValue(), actual, sig);
            validate(mapper.valueToTree(result), depth);
            System.out.println("LF-04-03C forward " + scenario.getKey() + " " + actual);
        }
        String direct = controller + "direct" + args;
        String ordinary = "demo.lineage.service.ComprehensiveScenarioService:all(demo.lineage.interfaces.enterprise.Request)";
        for (String sig : Arrays.asList(direct, ordinary)) {
            Map<String, Object> plain = service.query(context, sig, depth);
            Map<String, Object> disabled = service.query(context, sig, depth, null);
            assertEquals(stable(mapper.valueToTree(plain)), stable(mapper.valueToTree(disabled)), sig);
            assertFalse(hasBoundary(plain, "downstream"));
        }
        Map<String, Object> nativeResult = service.query(context, ordinary, depth);
        Map<String, Object> mixed = service.query(context, ordinary, depth, index);
        assertFalse(hasBoundary(mixed, "downstream"));
        assertEquals(mapper.valueToTree(nativeResult.get("downstream")), mapper.valueToTree(mixed.get("downstream")), "native downstream changed");
        Map<String, Object> reverse = service.query(context, "demo.lineage.service.flow.FlowReadNode:process()", depth, index);
        assertTrue(hasBoundary(reverse, "upstream"));
        Set<String> apis = new TreeSet<>();
        for (Map<String, Object> n : nodes(reverse, "upstream")) {
            String method = n.get("method").toString();
            if (method.startsWith(controller) && ((List<?>) n.get("types")).contains("API"))
                apis.add(method.substring(controller.length()).split("\\(", 2)[0]);
        }
        assertEquals(set("direct", "forwarded", "nested", "parallel", "conditional", "lifecycle"), apis);
        validate(mapper.valueToTree(reverse), depth);
        for (String name : Arrays.asList("missing", "dynamic")) {
            String sig = controller + name + (name.equals("dynamic") ? "(java.lang.String,java.lang.Long,javax.servlet.http.HttpServletRequest)" : args);
            Map<String, Object> plain = service.query(context, sig, depth);
            Map<String, Object> enabled = service.query(context, sig, depth, index);
            assertFalse(hasBoundary(enabled, "downstream"));
            assertEquals(mapper.valueToTree(plain.get("downstream")), mapper.valueToTree(enabled.get("downstream")), name);
        }
        for (int limit : Arrays.asList(1, 3, 5))
            validate(mapper.valueToTree(service.query(context, direct, limit, index)), limit);
        assertThrows(IllegalArgumentException.class, () -> service.query(context, direct, 0, index));
        assertThrows(IllegalArgumentException.class, () -> service.query(context, direct, 51, index));
        System.out.println("LF-04-03C DEMO PASS");
    }
}
