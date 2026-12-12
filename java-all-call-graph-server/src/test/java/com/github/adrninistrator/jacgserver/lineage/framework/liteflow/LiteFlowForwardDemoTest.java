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
-Dlineage.liteflowForwardDemo=true
-Dlineage.downDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4er
-Dlineage.jar=D:\jacg\java-all-call-graph-test.jar
 */
class LiteFlowForwardDemoTest {
    @Test
    void realDemo() throws Exception {
        assumeTrue(Boolean.getBoolean("lineage.liteflowForwardDemo"));
        String dir = Objects.requireNonNull(System.getProperty("lineage.downDir"), "lineage.downDir");
        String jar = Objects.requireNonNull(System.getProperty("lineage.jar"), "lineage.jar");
        LiteFlowXmlScanner.Result scan = new LiteFlowXmlScanner().scan(Paths.get(jar), n -> false);
        assertEquals(15, scan.chains.size());
        assertEquals(new TreeSet<>(Arrays.asList("lfDirect", "lfNested", "lfParallel", "lfConditional", "lfLifecycle", "lfAllResources", "lfSwitch", "lfFixedLoop", "lfDynamicLoop", "lfWhileLoop", "lfIteratorLoop", "lfMixed", "lfTagged", "lfBreakLoop", "lfExtendedCheck")),
                scan.chains.stream().map(chain -> chain.id).collect(java.util.stream.Collectors.toCollection(TreeSet::new)));
        String base = "demo.lineage.controller.flow.BaseFlowController", controller = "demo.lineage.controller.flow.FlowScenarioController";
        try (MethodInfoHandler m = new MethodInfoHandler(new LineageEngineAdapter().configuration(dir))) {
            MethodCallHandler c = new MethodCallHandler(m.getDbOperWrapper());
            ResourceArgumentResolver a = new ResourceArgumentResolver(c, new MethodCallInfoHandler(m.getDbOperWrapper()), new MethodArgReturnHandler(m.getDbOperWrapper()));
            LiteFlowIndex i = new LiteFlowJacgIndexCollector(c, m, new ClassInfoHandler(m.getDbOperWrapper()), new AnnotationHandler(m.getDbOperWrapper()), new JACGExtendsImplHandler(m.getDbOperWrapper()), a).collect(scan, Collections.singletonList(new LiteFlowEntryResolver.Rule(base, "execute", null, 1)), Collections.singletonList(new LiteFlowComponentResolver.Rule("demo.lineage.service.flow.AbstractBusinessAction", "execute()")));
            LiteFlowForwardTraversal traversal = new LiteFlowForwardTraversal(i, (roots, depth) -> new LineageEngineAdapter().runBatch(dir, roots, false, depth));
            String[][] expected = {{"direct", "lfDirect", "FlowReadNode:process()"}, {"nested", "lfNested", "FlowWriteAction:execute()"}, {"forwarded", "lfDirect", "FlowReadNode:process()"}, {"all", "lfAllResources", "FlowAllAction:execute()"}};
            for (String[] e : expected) {
                String root = m.queryMethodInfoByClassMethod(controller, e[0]).get(0).getFullMethod();
                LiteFlowForwardTraversal.Result result = traversal.query(root, 15);
                assertTrue(result.paths.stream().anyMatch(path -> path.stream().anyMatch(step -> step.id.equals("chain:" + e[1])) && path.get(path.size() - 1).id.endsWith(e[2])), e[0] + " " + result.diagnostics);
                assertTrue(result.paths.stream().allMatch(path -> path.size() <= 16));
                for (List<LiteFlowForwardTraversal.Step> path : result.paths) {
                    for (int j = 0; j < path.size(); j++) {
                        LiteFlowForwardTraversal.Step step = path.get(j);
                        if (step.frameworkEdge == null || step.frameworkEdge.kind != LiteFlowIndex.Kind.ENTRY) continue;
                        List<com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall> evidence = LiteFlowPathNormalizer.verifyEntry(step.frameworkEdge, c::queryMethodCallByCallId);
                        assertTrue(j >= evidence.size() + 1);
                        for (int k = 0; k < evidence.size(); k++) {
                            LiteFlowForwardTraversal.Step nativeStep = path.get(j - evidence.size() + k);
                            assertNotNull(nativeStep.nativeRow);
                            assertEquals(evidence.get(k).getCallId(), nativeStep.nativeRow.getMethodCallId());
                        }
                    }
                }
                assertTrue(result.paths.stream().anyMatch(path -> path.stream().anyMatch(step -> step.frameworkEdge != null) && path.get(path.size() - 1).id.contains("ScenarioService:")), e[0]);
                if (e[0].equals("direct"))
                    assertFalse(result.paths.stream().anyMatch(path -> path.stream().anyMatch(step -> step.id.equals("chain:lfNested"))));
                System.out.println("LF-04-01 " + e[0] + " paths=" + result.paths.size() + " runnerRuns=" + result.runnerRuns + " diagnostics=" + result.diagnostics);
            }
            for (String name : Arrays.asList("dynamic", "missing")) {
                String root = m.queryMethodInfoByClassMethod(controller, name).get(0).getFullMethod();
                assertFalse(traversal.query(root, 15).paths.stream().anyMatch(path -> path.stream().anyMatch(step -> step.frameworkEdge != null)), name);
            }
            System.out.println("LF-04-01 DEMO PASS");
        }
    }
}
