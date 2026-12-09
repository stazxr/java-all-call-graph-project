package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.conf.enums.ConfigKeyEnum;
import com.adrninistrator.jacg.conf.enums.OtherConfigFileUseSetEnum;
import com.adrninistrator.jacg.runner.RunnerGenAllGraph4Caller;
import com.adrninistrator.jacg.runner.RunnerGenAllGraph4Callee;
import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;

import java.util.*;

public class LineageEngineAdapter {
    public ConfigureWrapper configuration(String directory) {
        return new ConfigureWrapper(false, directory);
    }

    public Map<String, ? extends List<? extends MethodCallLineData>> run(String directory, String signature, boolean up, int depth) {
        return runBatch(directory, Collections.singleton(signature), up, depth);
    }

    public Map<String, ? extends List<? extends MethodCallLineData>> runBatch(String directory, Set<String> signatures, boolean up, int depth) {
        if (signatures.isEmpty()) return Collections.emptyMap();
        ConfigureWrapper w = configuration(directory);
        w.setMainConfig(ConfigKeyEnum.CKE_CALL_GRAPH_WRITE_TO_FILE, "false");
        w.setMainConfig(ConfigKeyEnum.CKE_CALL_GRAPH_RETURN_IN_MEMORY, "true");
        w.setMainConfig(ConfigKeyEnum.CKE_CALL_GRAPH_GEN_JSON_CALLER, "false");
        w.setMainConfig(ConfigKeyEnum.CKE_GEN_CALL_GRAPH_DEPTH_LIMIT, String.valueOf(depth));
        w.setMainConfig(ConfigKeyEnum.CKE_GEN_CALL_GRAPH_NUM_LIMIT, "10000");
        w.setOtherConfigSet(up ? OtherConfigFileUseSetEnum.OCFUSE_METHOD_CLASS_4CALLEE : OtherConfigFileUseSetEnum.OCFUSE_METHOD_CLASS_4CALLER, new LinkedHashSet<>(signatures));
        if (up) {
            RunnerGenAllGraph4Callee r = new RunnerGenAllGraph4Callee(w);
            if (!r.run()) throw new IllegalStateException("向上 Runner 执行失败，请查看日志");
            return r.getAllMethodCallLineData4EeMap();
        }
        RunnerGenAllGraph4Caller r = new RunnerGenAllGraph4Caller(w);
        if (!r.run()) throw new IllegalStateException("向下 Runner 执行失败，请查看日志");
        return r.getAllMethodCallLineData4ErMap();
    }
}
