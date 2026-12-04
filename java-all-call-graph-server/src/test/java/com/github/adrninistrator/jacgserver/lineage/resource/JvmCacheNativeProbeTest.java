package com.github.adrninistrator.jacgserver.lineage.resource;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.field.FieldInfoHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallClassFieldHandler;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.method.MethodArgReturnHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodReturnFieldInfo;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallInfoHandler;
import com.adrninistrator.jacg.handler.spring.SpringHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.adrninistrator.jacg.dto.annotation.BaseAnnotationAttribute;
import com.adrninistrator.jacg.dto.annotation.EmptyAnnotationAttribute;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

/*
-Dlineage.cache.jacgDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.cache.probe.result=target/jvm-cache-native-probe.json
 */
public class JvmCacheNativeProbeTest {
    private static final String OWNER = "demo.lineage.JvmCacheProbeService";

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    @Test
    public void probe() throws Exception {
        String dir = System.getProperty("lineage.cache.jacgDir");
        if (dir == null || !Files.isDirectory(Paths.get(dir)))
            throw new IllegalArgumentException("Set lineage.cache.jacgDir");
        Path out = Paths.get(System.getProperty("lineage.cache.probe.result", "target/jvm-cache-native-probe.json"));
        List<String> failures = new ArrayList<>();
        List<Object> methods = new ArrayList<>();
        Map<String, Object> report = map("jacgDirectory", dir, "methods", methods, "failures", failures);
        String[] expected = {"getIfPresent", "put", "invalidate", "invalidateAll", "invalidateAll", "get", "get", "refresh", "getIfPresent", "put", "refresh", "getIfPresent", "getCache", null, null, null, null, "get", "lookup", "relay", "get", "put", "get", "remove", "clear", "get", "get", "put", "get", "remove", "computeIfAbsent", "add", "contains", "clear", "get", "get", "get", "add", "get", "get"};
        try (AnnotationHandler ah = new AnnotationHandler(new ConfigureWrapper(false, dir));
             MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir));
             MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir));
             MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir));
             SpringHandler sh = new SpringHandler(new ConfigureWrapper(false, dir));
             FieldInfoHandler fh = new FieldInfoHandler(new ConfigureWrapper(false, dir));
             MethodCallClassFieldHandler cf = new MethodCallClassFieldHandler(new ConfigureWrapper(false, dir))) {
            report.put("probeRevision", "V0.7.2.0-expanded-return-field");
            report.put("declaredFields", fh.queryFieldInfoByClassName(OWNER));
            report.put("staticFieldCalls", cf.queryMethodCallClassField4Class(true, OWNER));
            report.put("instanceFieldCalls", cf.queryMethodCallClassField4Class(false, OWNER));
            report.put("staticFieldReturnCalls", cf.queryMethodCallStaticFieldMCR4Class(OWNER));
            report.put("classAnnotations", typed(ah.queryAnnotationMap4Class(OWNER)));
            report.put("configAnnotations", typed(ah.queryAnnotationMap4Class(OWNER + "$LocalConfig")));
            report.put("springBeans", sh.querySpringBeanByBeanName("probeLocalManager"));
            List<String> names = new ArrayList<>();
            for (int i = 1; i <= 40; i++) names.add(String.format(Locale.ROOT, "j%02d", i));
            names.addAll(Arrays.asList("relay", "unknownBackend", "<init>", "probeLocalManager", "<clinit>", "getMemberMap"));
            for (int i = 0; i < names.size(); i++) {
                String name = names.get(i), cls = name.equals("probeLocalManager") ? OWNER + "$LocalConfig" : OWNER;
                Map<String, Object> row = map("case", i < 40 ? String.format(Locale.ROOT, "J%02d", i + 1) : name, "className", cls, "methodName", name);
                methods.add(row);
                try {
                    List<WriteDbData4MethodInfo> infos = mh.queryMethodInfoByClassMethod(cls, name);
                    if (infos == null || infos.size() != 1) throw new IllegalStateException("Missing/ambiguous method");
                    WriteDbData4MethodInfo m = infos.get(0);
                    row.put("method", m);
                    row.put("annotations", typed(ah.queryAnnotationMap4MethodWithReturnType(m.getFullMethod(), m.getReturnType())));
                    List<Object> calls = new ArrayList<>();
                    row.put("outgoing", calls);
                    List<WriteDbData4MethodCall> outgoing = ch.queryMethodCallByCallerHash(m.getMethodHash());
                    String target = i < 40 ? expected[i] : name.equals("relay") ? "getIfPresent" : null;
                    boolean found = target == null;
                    if (outgoing != null) for (WriteDbData4MethodCall c : outgoing) {
                        calls.add(map("call", c, "rawCalleeClassName", ch.queryRawCalleeClassName(c.getCallId()), "rawInfo", ih.queryMethodCallInfo(c.getCallId())));
                        if (c.getEnabled() == 1 && target != null && c.getCalleeFullMethod().contains(":" + target + "("))
                            found = true;
                    }
                    if (name.equals("getMemberMap")) {
                        Map<String, Object> extra = map("fullMethod", m.getFullMethod(), "returnType", m.getReturnType());
                        report.put("getterReturnFieldProbe", extra);
                        try (MethodArgReturnHandler rh = new MethodArgReturnHandler(new ConfigureWrapper(false, dir))) {
                            List<WriteDbData4MethodReturnFieldInfo> fields = rh.queryMethodReturnFieldInfo(m.getFullMethod(), m.getReturnType());
                            extra.put("returnFields", fields);
                            extra.put("status", fields == null ? "NULL_RESULT" : fields.isEmpty() ? "NO_RECORD" : "COLLECTED");
                        } catch (Exception | LinkageError e) {
                            extra.put("status", "ERROR");
                            extra.put("error", e.toString());
                            failures.add("getterReturnFieldProbe: " + e);
                        }
                    }
                    row.put("expectedCallName", target);
                    row.put("expectedCallObserved", found);
                    // Native evidence gaps are recorded, not treated as detector failures.
                    row.put("status", "COLLECTED");
                } catch (Exception | LinkageError e) {
                    row.put("status", "ERROR");
                    row.put("error", e.toString());
                    failures.add(name + ": " + e);
                }
            }
        } catch (Exception | LinkageError e) {
            failures.add(e.toString());
        }
        report.put("methodCount", methods.size());
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        System.out.println("JVM CACHE NATIVE PROBE: " + out.toAbsolutePath() + ", failures=" + failures);
        if (methods.size() != 46 || !failures.isEmpty()) throw new AssertionError("Probe incomplete: " + failures);
    }

    private Map<String, Object> typed(Map<String, Map<String, BaseAnnotationAttribute>> annotations) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (annotations != null) annotations.forEach((name, attrs) -> {
            Map<String, Object> values = new LinkedHashMap<>();
            result.put(name, values);
            if (attrs != null) attrs.forEach((key, value) -> {
                Map<String, Object> v = new LinkedHashMap<>();
                values.put(key, v);
                v.put("attributeType", value == null ? null : value.getClass().getSimpleName());
                v.put("value", value instanceof EmptyAnnotationAttribute ? null : value);
            });
        });
        return result;
    }
}
