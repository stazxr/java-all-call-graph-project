package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.method.MethodArgReturnHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallInfoHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

/*
-Dlineage.jdbc.jacgDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.jdbc.builder.result=target/jdbc-builder-probe.json
 */
public class JdbcBuilderProbeTest {
    @Test
    public void probe() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        if (dir == null || !Files.isDirectory(Paths.get(dir)))
            throw new IllegalArgumentException("Set lineage.jdbc.jacgDir");
        Path out = Paths.get(System.getProperty("lineage.jdbc.builder.result", "target/jdbc-builder-probe.json"));
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("jacgDirectory", dir);
        List<Object> methods = new ArrayList<>();
        report.put("methods", methods);
        List<String> missing = new ArrayList<>();
        report.put("missingMethods", missing);
        int count = 0;
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir));
             MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir));
             MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir));
             MethodArgReturnHandler rh = new MethodArgReturnHandler(new ConfigureWrapper(false, dir))) {
            String cls = "demo.lineage.JdbcBuilderProbeService";
            for (String name : Arrays.asList("b01", "b02", "b03", "b04", "b05", "b06", "b07", "b08", "b09", "b10", "b11", "b12", "b13", "b14", "b15", "b16", "b17", "b18", "appendSuffix", "build", "executeSql")) {
                List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod(cls, name);
                if (rows == null || rows.size() != 1) {
                    missing.add(cls + ":" + name);
                    continue;
                }
                WriteDbData4MethodInfo row = rows.get(0);
                Map<String, Object> m = new LinkedHashMap<>();
                methods.add(m);
                m.put("method", row);
                String hash = row.getMethodHash();
                m.put("returnConstants", rh.queryMethodReturnConstValue(hash));
                m.put("returnArgs", rh.queryMethodReturnArgSeq(row.getFullMethod(), row.getReturnType()));
                m.put("returnCalls", rh.queryMethodReturnCallId(hash));
                m.put("returnFields", rh.queryMethodReturnFieldInfo(row.getFullMethod(), row.getReturnType()));
                m.put("outgoing", calls(ch.queryMethodCallByCallerHash(hash), ih));
                m.put("incoming", calls(ch.queryMethodCallByCalleeHash(hash), ih));
                Map<Integer, Object> uses = new LinkedHashMap<>();
                for (WriteDbData4MethodCall call : ch.queryMethodCallByCallerHash(hash)) {
                    uses.put(call.getCallId(), ih.queryMethodCallInfo4CallerByMethodCallOrArg(hash, true, call.getCallId()));
                }
                m.put("usesByCallId", uses);
                count++;
            }
            for (String name : Arrays.asList("p05", "p06")) {
                List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod("demo.lineage.JdbcProbeService", name);
                if (rows == null || rows.size() != 1) {
                    missing.add("JdbcProbeService:" + name);
                    continue;
                }
                WriteDbData4MethodInfo row = rows.get(0);
                Map<String, Object> m = new LinkedHashMap<>();
                methods.add(m);
                m.put("method", row);
                m.put("outgoing", calls(ch.queryMethodCallByCallerHash(row.getMethodHash()), ih));
                count++;
            }
        }
        report.put("matchedMethodCount", count);
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        System.out.println("JDBC BUILDER PROBE: matched=" + count + ", missing=" + missing + ", output=" + out.toAbsolutePath());
        if (!missing.isEmpty()) throw new AssertionError("Missing or ambiguous methods: " + missing);
    }

    private List<Object> calls(List<WriteDbData4MethodCall> rows, MethodCallInfoHandler ih) {
        List<Object> result = new ArrayList<>();
        if (rows == null) return result;
        rows = new ArrayList<>(rows);
        rows.sort(Comparator.comparingInt(WriteDbData4MethodCall::getCallId));
        for (WriteDbData4MethodCall row : rows) {
            Map<String, Object> c = new LinkedHashMap<>();
            result.add(c);
            c.put("call", row);
            c.put("rawInfo", ih.queryMethodCallInfo(row.getCallId()));
        }
        return result;
    }
}
