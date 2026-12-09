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

class LiteFlowServiceDemoTest {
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

    @Test
    void serviceQuery() throws Exception {
        assumeTrue(Boolean.getBoolean("lineage.liteflowServiceDemo"));
        String up = Objects.requireNonNull(System.getProperty("lineage.upDir"), "lineage.upDir");
        String down = Objects.requireNonNull(System.getProperty("lineage.downDir"), "lineage.downDir");
        Path jar = Paths.get(Objects.requireNonNull(System.getProperty("lineage.jar"), "lineage.jar"));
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
        ServiceLineageContext context = ServiceLineageContext.scan("demo", jar, SqlDialect.MYSQL, up, down, n -> false);
        LineageService service = new LineageService(null, null, null);
        String controller = "demo.lineage.controller.flow.FlowScenarioController:";
        String direct = controller + "direct(java.lang.Long,javax.servlet.http.HttpServletRequest)";
        Map<String, Object> plain = service.query(context, direct, 15);
        assertFalse(hasBoundary(plain, "downstream"));
        Map<String, Object> forward = service.query(context, direct, 15, index);
        assertTrue(hasBoundary(forward, "downstream"));
        assertTrue(nodes(forward, "downstream").stream().anyMatch(n -> "chain:lfDirect".equals(n.get("method"))));
        Map<String, Object> reverse = service.query(context, "demo.lineage.service.flow.FlowReadNode:process()", 15, index);
        assertTrue(hasBoundary(reverse, "upstream"));
        assertTrue(nodes(reverse, "upstream").stream().anyMatch(n -> direct.equals(n.get("method")) && ((List<?>) n.get("types")).contains("API")));
        for (String name : Arrays.asList("missing", "dynamic")) {
            String sig = (String) service.searchDirectory(up, controller + name).get(0).get("signature");
            assertFalse(hasBoundary(service.query(context, sig, 15, index), "downstream"), name);
        }
        System.out.println("LF-04-03B-05 DEMO PASS");
    }
}
