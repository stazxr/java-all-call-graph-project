package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.conf.enums.ConfigKeyEnum;
import com.adrninistrator.jacg.conf.enums.OtherConfigFileUseSetEnum;
import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import com.adrninistrator.jacg.runner.RunnerGenAllGraph4Caller;
import com.adrninistrator.jacg.runner.RunnerGenAllGraph4Callee;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/*
-Dlineage.batchPoc=true
-Dlineage.upDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4ee
-Dlineage.downDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4er
 */
/**
 * Opt-in integration probe; requires an already analyzed Demo database.
 */
public class LiteFlowRunnerBatchPocTest {
    @Test
    void compareBatchAndSingle() {
        assumeTrue(Boolean.getBoolean("lineage.batchPoc"));
        for (boolean up : new boolean[]{false, true}) {
            String dir = Objects.requireNonNull(System.getProperty(up ? "lineage.upDir" : "lineage.downDir"));
            List<String> roots = Arrays.asList(
                    "demo.lineage.service.ApiScenarioService:apiToMybatis(java.lang.Long)",
                    "demo.lineage.service.ApiScenarioService:apiToJdbc(java.lang.Long)");
            for (int depth : new int[]{1, 5, 15}) {
                for (int round = 0; round < 4; round++) {
                    Map<String, List<List<Object>>> singles = new TreeMap<>(), batch = null;
                    long singleNs = 0, batchNs = 0;
                    for (int phase = 0; phase < 2; phase++) {
                        boolean doBatch = (phase == 0) == (round % 2 == 0);
                        long start = System.nanoTime();
                        if (doBatch) {
                            batch = run(dir, roots, up, depth);
                            batchNs = System.nanoTime() - start;
                        } else {
                            for (String root : roots) {
                                Map<String, List<List<Object>>> one = run(dir, Collections.singletonList(root), up, depth);
                                assertEquals(1, one.size(), root);
                                assertTrue(one.values().iterator().next().size() > 1, "No non-root calls: " + root);
                                for (String key : one.keySet()) assertFalse(singles.containsKey(key), key);
                                singles.putAll(one);
                            }
                            singleNs = System.nanoTime() - start;
                        }
                    }
                    assertEquals(singles, batch, "up=" + up + ", depth=" + depth);
                    System.out.printf(Locale.ROOT, "LF-POC up=%s depth=%d round=%d roots=%d singleMs=%.3f batchMs=%.3f%n",
                            up, depth, round, singles.size(), singleNs / 1e6, batchNs / 1e6);
                }
            }
        }
    }

    private Map<String, List<List<Object>>> run(String dir, List<String> roots, boolean up, int depth) {
        ConfigureWrapper w = new ConfigureWrapper(false, dir);
        w.setMainConfig(ConfigKeyEnum.CKE_CALL_GRAPH_WRITE_TO_FILE, "false");
        w.setMainConfig(ConfigKeyEnum.CKE_CALL_GRAPH_RETURN_IN_MEMORY, "true");
        w.setMainConfig(ConfigKeyEnum.CKE_CALL_GRAPH_GEN_JSON_CALLER, "false");
        w.setMainConfig(ConfigKeyEnum.CKE_GEN_CALL_GRAPH_DEPTH_LIMIT, String.valueOf(depth));
        w.setMainConfig(ConfigKeyEnum.CKE_GEN_CALL_GRAPH_NUM_LIMIT, "10000");
        w.setOtherConfigSet(up ? OtherConfigFileUseSetEnum.OCFUSE_METHOD_CLASS_4CALLEE : OtherConfigFileUseSetEnum.OCFUSE_METHOD_CLASS_4CALLER, new LinkedHashSet<>(roots));
        Map<String, ? extends List<? extends MethodCallLineData>> graphs;
        if (up) {
            RunnerGenAllGraph4Callee r = new RunnerGenAllGraph4Callee(w);
            assertTrue(r.run(), "up Runner failed");
            graphs = r.getAllMethodCallLineData4EeMap();
        } else {
            RunnerGenAllGraph4Caller r = new RunnerGenAllGraph4Caller(w);
            assertTrue(r.run(), "down Runner failed");
            graphs = r.getAllMethodCallLineData4ErMap();
        }
        Map<String, List<List<Object>>> result = new TreeMap<>();
        for (Map.Entry<String, ? extends List<? extends MethodCallLineData>> e : graphs.entrySet()) {
            List<List<Object>> rows = new ArrayList<>();
            for (MethodCallLineData row : e.getValue()) {
                rows.add(Arrays.asList(row.getMethodCallLevel(), row.getActualFullMethod(), row.getMethodReturnType(),
                        row.getRawMethodHash(), row.getActualMethodHash(), row.getMethodCallId(), row.getCallerLineNumber(),
                        row.getCallType(), row.getCallFlags(), row.getCycleCallLevel()));
            }
            result.put(e.getKey(), rows);
        }
        return result;
    }
}
