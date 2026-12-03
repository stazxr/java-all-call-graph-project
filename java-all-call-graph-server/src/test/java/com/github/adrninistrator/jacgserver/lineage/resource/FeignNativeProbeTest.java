package com.github.adrninistrator.jacgserver.lineage.resource;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.adrninistrator.jacg.dto.annotation.BaseAnnotationAttribute;
import com.adrninistrator.jacg.dto.annotation.EmptyAnnotationAttribute;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

/*
-Dlineage.feign.jacgDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.feign.probe.result=target/feign-native-probe.json
*/
public class FeignNativeProbeTest {
    private static final String OWNER = "demo.lineage.FeignProbeService";
    private static final String FEIGN = "org.springframework.cloud.openfeign.FeignClient";

    @Test
    public void probe() throws Exception {
        String dir = System.getProperty("lineage.feign.jacgDir");
        if (dir == null || !Files.isDirectory(Paths.get(dir)))
            throw new IllegalArgumentException("Set lineage.feign.jacgDir");
        Path out = Paths.get(System.getProperty("lineage.feign.probe.result", "target/feign-native-probe.json"));
        Map<String, Object> report = new LinkedHashMap<>();
        List<String> missing = new ArrayList<>();
        List<Object> clients = new ArrayList<>(), methods = new ArrayList<>();
        report.put("jacgDirectory", dir);
        report.put("clients", clients);
        report.put("methods", methods);
        report.put("missingMethods", missing);
        try (AnnotationHandler ah = new AnnotationHandler(new ConfigureWrapper(false, dir));
             MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir));
             MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir))) {
            report.put("annotatedClasses", ah.queryClassesWithAnnotation(false, FEIGN));
            for (String name : Arrays.asList("UserClient", "ConfigClient", "OrdinaryClient")) {
                String cls = OWNER + "$" + name;
                Map<String, Object> c = new LinkedHashMap<>();
                clients.add(c);
                c.put("className", cls);
                c.put("annotations", typed(ah.queryAnnotationMap4Class(cls)));
                List<Object> rows = new ArrayList<>();
                c.put("methods", rows);
                List<WriteDbData4MethodInfo> infos = mh.queryMethodInfoByClass(cls);
                if (infos != null) for (WriteDbData4MethodInfo m : infos) {
                    Map<String, Object> r = new LinkedHashMap<>();
                    rows.add(r);
                    r.put("method", m);
                    r.put("annotations", typed(ah.queryAnnotationMap4MethodWithReturnType(m.getFullMethod(), m.getReturnType())));
                }
            }
            for (String name : Arrays.asList("f01", "f02", "f03", "f04", "f05", "f06", "relay")) {
                List<WriteDbData4MethodInfo> infos = mh.queryMethodInfoByClassMethod(OWNER, name);
                if (infos == null || infos.size() != 1) {
                    missing.add(name);
                    continue;
                }
                WriteDbData4MethodInfo m = infos.get(0);
                Map<String, Object> r = new LinkedHashMap<>();
                methods.add(r);
                r.put("method", m);
                List<Object> calls = new ArrayList<>();
                r.put("outgoing", calls);
                List<WriteDbData4MethodCall> outgoing = ch.queryMethodCallByCallerHash(m.getMethodHash());
                if (outgoing != null) for (WriteDbData4MethodCall call : outgoing) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    calls.add(item);
                    item.put("call", call);
                    item.put("rawCalleeClassName", ch.queryRawCalleeClassName(call.getCallId()));
                    item.put("rawReturnAnnotations", typed(ah.queryAnnotationMap4MethodWithReturnType(call.getCalleeFullMethod(), call.getRawReturnType())));
                }
            }
        }
        report.put("matchedMethodCount", methods.size());
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        System.out.println("FEIGN NATIVE PROBE: matched=" + methods.size() + ", missing=" + missing + ", output=" + out.toAbsolutePath());
        if (!missing.isEmpty()) throw new AssertionError("Missing or ambiguous methods: " + missing);
    }

    private Map<String, Object> typed(
            Map<String, Map<String, BaseAnnotationAttribute>> annotations) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (annotations != null) {
            annotations.forEach((name, attrs) -> {
                Map<String, Object> values = new LinkedHashMap<>();
                result.put(name, values);
                if (attrs != null) {
                    attrs.forEach((key, value) -> {
                        Map<String, Object> v = new LinkedHashMap<>();
                        values.put(key, v);
                        v.put("attributeType", value == null
                                ? null : value.getClass().getSimpleName());
                        v.put("value", value instanceof EmptyAnnotationAttribute
                                ? null : value);
                    });
                }
            });
        }
        return result;
    }
}
