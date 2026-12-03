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

public class JdbcReturnProbeTest {
    @Test
    public void probe() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        if (dir == null || !Files.isDirectory(Paths.get(dir)))
            throw new IllegalArgumentException("Set lineage.jdbc.jacgDir");
        Path out = Paths.get(System.getProperty("lineage.jdbc.return.result", "target/jdbc-return-probe.json"));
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
            String cls = "demo.lineage.JdbcReturnProbeService";
            for (String name : Arrays.asList("r01", "constSql", "r02", "identity", "r03", "forward", "r04", "choose", "r05", "relay", "sink", "r06a", "r06b", "r07", "recursive", "r08", "runPrepared", "r09")) {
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
                count++;
            }
            List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod("demo.lineage.JdbcProbeService", "buildSql");
            if (rows == null || rows.size() != 1) missing.add("JdbcProbeService:buildSql");
            else {
                WriteDbData4MethodInfo row = rows.get(0);
                Map<String, Object> m = new LinkedHashMap<>();
                methods.add(m);
                m.put("method", row);
                m.put("returnConstants", rh.queryMethodReturnConstValue(row.getMethodHash()));
                m.put("returnArgs", rh.queryMethodReturnArgSeq(row.getFullMethod(), row.getReturnType()));
                m.put("returnCalls", rh.queryMethodReturnCallId(row.getMethodHash()));
                m.put("incoming", calls(ch.queryMethodCallByCalleeHash(row.getMethodHash()), ih));
                count++;
            }
        }
        report.put("matchedMethodCount", count);
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        System.out.println("JDBC RETURN PROBE: matched=" + count + ", missing=" + missing + ", output=" + out.toAbsolutePath());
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
