package com.github.adrninistrator.jacgserver.lineage.resource;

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
import java.util.concurrent.*;

/*
-Dlineage.tdmq.probe.dirA="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261204190544621/templates/default_template_4ee"
-Dlineage.tdmq.probe.dirB="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261204190823021/templates/default_template_4ee"
-Dlineage.tdmq.probe.result=target/tdmq-native-probe.json
 */
public class TdmqNativeProbeTest {
    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private static Path dir(String key) throws Exception {
        String v = System.getProperty(key);
        if (v == null) throw new IllegalArgumentException("Set " + key);
        Path p = Paths.get(v).toRealPath();
        if (!Files.isRegularFile(p.resolve("_jacg_config/config.properties")))
            throw new IllegalArgumentException("Missing config: " + p);
        return p;
    }

    @Test
    public void probe() throws Exception {
        Path a = dir("lineage.tdmq.probe.dirA"), b = dir("lineage.tdmq.probe.dirB");
        if (a.equals(b) || a.getParent().getParent().equals(b.getParent().getParent()))
            throw new IllegalArgumentException("Use two distinct project roots");
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Map<String, Object> report;
        try {
            Future<Map<String, Object>> fa = pool.submit(() -> collect(a, "a"));
            Future<Map<String, Object>> fb = pool.submit(() -> collect(b, "b"));
            report = map("revision", "V0.7.3.0.1", "projectA", fa.get(), "projectB", fb.get());
        } finally {
            pool.shutdownNow();
        }
        Path out = Paths.get(System.getProperty("lineage.tdmq.probe.result", "target/tdmq-native-probe.json"));
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        System.out.println("TDMQ native probe: " + out.toAbsolutePath());
        for (String k : Arrays.asList("projectA", "projectB")) {
            Map<?, ?> r = (Map<?, ?>) report.get(k);
            if (!((List<?>) r.get("failures")).isEmpty()) throw new AssertionError(k + ": " + r.get("failures"));
        }
    }

    private Map<String, Object> collect(Path dir, String side) {
        String owner = "demo.lineage.tdmq." + side + ".ProbeService";
        List<Object> rows = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        Map<String, Object> result = map("directory", dir.toString(), "owner", owner, "methods", rows, "failures", failures);
        try (MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir.toString()));
             MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir.toString()));
             MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir.toString()))) {
            for (String name : Arrays.asList("j01", "j02", "j03", "j04", "j05", "j06", "j07", "j08", "j09", "relay", "topic", "consume", "handle")) {
                Map<String, Object> row = map("name", name);
                rows.add(row);
                try {
                    List<WriteDbData4MethodInfo> ms = mh.queryMethodInfoByClassMethod(owner, name);
                    if (ms == null || ms.size() != 1) throw new IllegalStateException("Missing/ambiguous method");
                    WriteDbData4MethodInfo m = ms.get(0);
                    row.put("method", m);
                    List<Object> calls = new ArrayList<>();
                    row.put("outgoing", calls);
                    List<WriteDbData4MethodCall> nativeCalls = ch.queryMethodCallByCallerHash(m.getMethodHash());
                    if (nativeCalls != null) for (WriteDbData4MethodCall c : nativeCalls) {
                        calls.add(map("call", c, "rawCalleeClassName", ch.queryRawCalleeClassName(c.getCallId()),
                                "rawInfo", ih.queryMethodCallInfo(c.getCallId()),
                                "arg1", ih.queryMethodCallObjArgValueAndSource(c.getCallId(), 1)));
                    }
                    if (!name.equals("topic") && !name.equals("handle") && calls.isEmpty())
                        failures.add(name + ": no outgoing records");
                    row.put("incoming", ch.queryCallers(owner, name));
                } catch (Exception | LinkageError e) {
                    row.put("error", e.toString());
                    failures.add(name + ": " + e);
                }
            }
            String other = "demo.lineage.tdmq." + (side.equals("a") ? "b" : "a") + ".ProbeService";
            result.put("otherProjectMethods", mh.queryMethodInfoByClassMethod(other, "j01"));
        } catch (Exception | LinkageError e) {
            failures.add(e.toString());
        }
        return result;
    }
}
