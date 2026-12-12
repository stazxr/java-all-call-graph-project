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
-Dlineage.liteflowReverseDemo=true
-Dlineage.upDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4ee
-Dlineage.jar=D:\jacg\java-all-call-graph-test.jar
 */
class LiteFlowReverseDemoTest {
    @Test
    void realDemo() throws Exception {
        assumeTrue(Boolean.getBoolean("lineage.liteflowReverseDemo"));
        String dir = Objects.requireNonNull(System.getProperty("lineage.upDir"), "lineage.upDir");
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
            LiteFlowReverseTraversal traversal = new LiteFlowReverseTraversal(i, (roots, depth) -> new LineageEngineAdapter().runBatch(dir, roots, true, depth), hash -> m.queryMethodInfoByMethodHash(hash) == null ? null : m.queryMethodInfoByMethodHash(hash).getFullMethod(), c::queryMethodCallByCallId);
            LiteFlowForwardTraversal.Result result = traversal.query("demo.lineage.service.flow.FlowReadNode:process()", 15);
            Set<String> apiHashes = new HashSet<>(new AnnotationHandler(m.getDbOperWrapper())
                    .queryMethodHashWithAnnotation("org.springframework.web.bind.annotation.PostMapping"));
            Set<String> controllers = new TreeSet<>();
            boolean multi = false;
            boolean relayForwarded = false;
            for (List<LiteFlowForwardTraversal.Step> path : result.paths) {
                assertTrue(path.size() <= 16);
                for (int j = 0; j < path.size(); j++) {
                    LiteFlowForwardTraversal.Step step = path.get(j);
                    if (step.frameworkEdge == null || step.frameworkEdge.kind != LiteFlowIndex.Kind.ENTRY) continue;
                    List<com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall> ev = LiteFlowPathNormalizer.verifyEntry(step.frameworkEdge, c::queryMethodCallByCallId);
                    assertEquals(ev.get(ev.size() - 1).getCalleeFullMethod(), step.nativeRow.getActualFullMethod());
                    for (int k = 0; k < ev.size() && j + 1 + k < path.size(); k++) {
                        com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall call = ev.get(ev.size() - 1 - k);
                        assertEquals(call.getCallId(), path.get(j + 1 + k).nativeRow.getMethodCallId());
                        assertEquals(call.getCallerMethodHash(), path.get(j + 1 + k).nativeRow.getActualMethodHash());
                    }
                    if (ev.size() > 1 && j + ev.size() < path.size()) multi = true;
                }
                if (path.stream().anyMatch(step -> step.frameworkEdge != null)) {
                    boolean relaySeen = false;
                    for (LiteFlowForwardTraversal.Step step : path) {
                        if (step.nativeRow == null || !step.id.startsWith("method:" + controller + ":")) continue;
                        String name = step.id.substring(step.id.indexOf(":", 7) + 1, step.id.indexOf('('));
                        if ("relay".equals(name)) {
                            relaySeen = true;
                            assertFalse(apiHashes.contains(step.nativeRow.getActualMethodHash()), "relay must not be an API");
                        }
                        if (apiHashes.contains(step.nativeRow.getActualMethodHash())) {
                            controllers.add(name);
                            if (relaySeen && "forwarded".equals(name)) relayForwarded = true;
                        }
                    }
                }
            }
            assertTrue(multi, "multi-hop ENTRY evidence missing");
            assertTrue(relayForwarded, "relay must precede forwarded in a reverse path");
            assertEquals(new TreeSet<>(Arrays.asList("direct", "nested", "parallel", "conditional", "lifecycle", "forwarded", "switch1", "fixedLoop", "dynamicLoop", "whileLoop", "iteratorLoop", "mixed", "tagged", "breakLoop", "extendedCheck")), controllers);
            assertTrue(result.paths.stream().anyMatch(path -> path.stream().anyMatch(step -> step.id.equals("chain:lfNested"))));
            System.out.println("LF-04-02 read controllers=" + controllers + " paths=" + result.paths.size() + " runnerRuns=" + result.runnerRuns + " diagnostics=" + result.diagnostics);
            System.out.println("LF-04-02 DEMO PASS");
        }
    }
}
