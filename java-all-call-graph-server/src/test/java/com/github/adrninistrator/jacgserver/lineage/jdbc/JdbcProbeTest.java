package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallInfoHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

public class JdbcProbeTest {
    @Test
    public void probe() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        if (dir == null || !Files.isDirectory(Paths.get(dir)))
            throw new IllegalArgumentException("Set lineage.jdbc.jacgDir to the actual template directory");
        Path out = Paths.get(System.getProperty("lineage.jdbc.result", "target/jdbc-probe.json"));
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("jacgDirectory", dir);
        List<Object> methods = new ArrayList<>();
        report.put("methods", methods);
        int calls = 0, withInfo = 0, missing = 0;
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir));
             MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir));
             MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir))) {
            List<String> names = new ArrayList<>();
            for (int i = 1; i <= 15; i++) names.add(String.format(Locale.ROOT, "p%02d", i));
            names.add("executeArg");
            names.add("buildSql");
            for (String name : names) {
                Map<String, Object> method = new LinkedHashMap<>();
                methods.add(method);
                method.put("name", name);
                List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod("demo.lineage.JdbcProbeService", name);
                List<Object> details = new ArrayList<>();
                method.put("matches", details);
                if (rows == null || rows.isEmpty()) {
                    missing++;
                    continue;
                }
                for (WriteDbData4MethodInfo row : rows) {
                    Map<String, Object> detail = new LinkedHashMap<>();
                    details.add(detail);
                    detail.put("method", row.getFullMethod());
                    detail.put("hash", row.getMethodHash());
                    List<Object> entries = new ArrayList<>();
                    detail.put("calls", entries);
                    List<WriteDbData4MethodCall> cr = ch.queryMethodCallByCallerHash(row.getMethodHash());
                    if (cr == null) continue;
                    cr.sort(Comparator.comparingInt(WriteDbData4MethodCall::getCallId));
                    for (WriteDbData4MethodCall c : cr) {
                        Map<String, Object> entry = new LinkedHashMap<>();
                        entries.add(entry);
                        entry.put("call", c);
                        int id = c.getCallId();
                        calls++;
                        List<?> raw = ih.queryMethodCallInfo(id);
                        entry.put("rawInfo", raw);
                        if (raw != null && !raw.isEmpty()) withInfo++;
                        entry.put("receiver", ih.queryMethodCallObjArgValueAndSource(id, 0));
                        entry.put("arg1", ih.queryMethodCallObjArgValueAndSource(id, 1));
                    }
                }
            }
        }
        report.put("callCount", calls);
        report.put("callsWithRawInfo", withInfo);
        report.put("missingMethods", missing);
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        System.out.println("JDBC PROBE: calls=" + calls + ", withInfo=" + withInfo + ", missingMethods=" + missing + ", output=" + out.toAbsolutePath());
        if (missing != 0 || calls == 0)
            throw new AssertionError("Probe methods or calls missing; inspect report and JACG scan configuration");
    }
}
