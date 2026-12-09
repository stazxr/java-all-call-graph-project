package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.classes.ClassInfoHandler;
import com.adrninistrator.jacg.handler.extendsimpl.JACGExtendsImplHandler;
import com.adrninistrator.jacg.handler.method.*;
import com.adrninistrator.jacg.handler.methodcall.*;
import com.github.adrninistrator.jacgserver.lineage.LineageEngineAdapter;
import com.github.adrninistrator.jacgserver.lineage.resource.ResourceArgumentResolver;
import org.junit.jupiter.api.Test;

import java.nio.file.Paths;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/*
-Dlineage.liteflowIndexDemo=true
-Dlineage.downDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4er
-Dlineage.jar=D:\jacg\java-all-call-graph-test.jar
 */
class LiteFlowIndexDemoTest {
    @Test
    void realDemo() throws Exception {
        assumeTrue(Boolean.getBoolean("lineage.liteflowIndexDemo"));
        String dir = Objects.requireNonNull(System.getProperty("lineage.downDir"), "lineage.downDir");
        String jar = Objects.requireNonNull(System.getProperty("lineage.jar"), "lineage.jar");
        LiteFlowXmlScanner.Result scan = new LiteFlowXmlScanner().scan(Paths.get(jar), n -> false);
        assertEquals(6, scan.chains.size());
        String base = "demo.lineage.controller.flow.BaseFlowController", controller = "demo.lineage.controller.flow.FlowScenarioController";
        try (MethodInfoHandler m = new MethodInfoHandler(new LineageEngineAdapter().configuration(dir))) {
            MethodCallHandler c = new MethodCallHandler(m.getDbOperWrapper());
            ResourceArgumentResolver a = new ResourceArgumentResolver(c, new MethodCallInfoHandler(m.getDbOperWrapper()), new MethodArgReturnHandler(m.getDbOperWrapper()));
            LiteFlowIndex i = new LiteFlowJacgIndexCollector(c, m, new ClassInfoHandler(m.getDbOperWrapper()), new AnnotationHandler(m.getDbOperWrapper()), new JACGExtendsImplHandler(m.getDbOperWrapper()), a).collect(scan, Collections.singletonList(new LiteFlowEntryResolver.Rule(base, "execute", null, 1)), Collections.singletonList(new LiteFlowComponentResolver.Rule("demo.lineage.service.flow.AbstractBusinessAction", "execute()")));
            for (LiteFlowIndex.Row r : i.rows)
                System.out.println("LF-03 " + r.kind + " " + r.from + " -> " + r.to + " | " + r.evidence);
            assertEquals(1, i.forward("component:lfRead").size());
            assertEquals(1, i.forward("component:lfWrite").size());
            assertEquals(1, i.forward("component:lfChoice").size());
            assertEquals(1, i.forward("component:lfAll").size());
            assertEquals(1, i.forward("component:lfCache").size());
            assertEquals(1, i.forward("component:lfProcedure").size());
            String[][] expected = {{"direct", "lfDirect"}, {"nested", "lfNested"}, {"parallel", "lfParallel"}, {"conditional", "lfConditional"}, {"lifecycle", "lfLifecycle"}, {"all", "lfAllResources"}, {"forwarded", "lfDirect"}};
            for (String[] e : expected) {
                List<com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo> found = m.queryMethodInfoByClassMethod(controller, e[0]);
                assertEquals(1, found.size(), e[0]);
                Set<String> chains = new HashSet<>();
                for (LiteFlowIndex.Row r : i.forward("methodHash:" + found.get(0).getMethodHash()))
                    if (r.kind == LiteFlowIndex.Kind.ENTRY) chains.add(r.to);
                assertEquals(Collections.singleton("chain:" + e[1]), chains, e[0]);
            }
            for (String name : Arrays.asList("dynamic", "missing")) {
                String hash = m.queryMethodInfoByClassMethod(controller, name).get(0).getMethodHash();
                assertTrue(i.forward("methodHash:" + hash).isEmpty(), name);
            }
            System.out.println("LF-03 DEMO PASS rows=" + i.rows.size());
        }
    }
}
