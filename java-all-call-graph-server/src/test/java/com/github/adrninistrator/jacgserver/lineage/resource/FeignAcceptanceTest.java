package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.dto.writedb.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/*
-Dlineage.feign.jacgDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
*/
public class FeignAcceptanceTest {
    private static final String OWNER = "demo.lineage.FeignProbeService";

    @Test
    public void acceptance() throws Exception {
        String dir = Objects.requireNonNull(System.getProperty("lineage.feign.jacgDir"));
        try (AnnotationHandler a = new AnnotationHandler(new ConfigureWrapper(false, dir)); MethodCallHandler c = new MethodCallHandler(new ConfigureWrapper(false, dir)); MethodInfoHandler m = new MethodInfoHandler(new ConfigureWrapper(false, dir))) {
            ResourceDetectorRegistry registry = new ResourceDetectorRegistry(Collections.singletonList(new FeignDetector(new FeignAnnotationReader(a, c))));
            for (int i = 1; i <= 6; i++) {
                String name = "f0" + i;
                List<ResourceCall> rows = new ArrayList<>();
                collect(m, c, name, Collections.emptyList(), rows);
                ResourceDetectorRegistry.Result r = registry.detect(rows, true);
                assertEquals(i == 5 ? ResourceDetectorRegistry.Involvement.NOT_DETECTED : ResourceDetectorRegistry.Involvement.INVOLVED, r.involvement.get(ResourceType.FEIGN), name);
                assertEquals(i == 5 ? 0 : 1, r.evidence.size(), name);
                if (i != 5) {
                    ResourceEvidence e = r.evidence.get(0);
                    FeignMetadata f = e.feignMetadata;
                    assertEquals(i == 4 ? null : "user-service", e.resourceName, name);
                    assertEquals(i == 4 ? ResourceEvidence.ResolveStatus.UNRESOLVED : ResourceEvidence.ResolveStatus.RESOLVED, e.resourceResolveStatus, name);
                    assertEquals(i == 2 ? Arrays.asList("POST") : i == 3 ? Arrays.asList("GET", "POST") : Arrays.asList("GET"), f.httpMethods, name);
                    assertEquals(new HashSet<>(i == 2 ? Arrays.asList("/user/create", "/user/new") : i == 3 ? Arrays.asList("/user/search") : i == 4 ? Arrays.asList("") : Arrays.asList("/user/{id}")), new HashSet<>(f.paths), name);
                    assertEquals(i == 6 ? 2 : 1, e.evidence.callPath.size(), name);
                    if (i == 4) {
                        assertEquals("${probe.service.name}", f.rawServiceName);
                        assertEquals("${probe.service.url}", f.url);
                    }
                }
                System.out.println(name + " PASS");
            }
        }
    }

    private void collect(MethodInfoHandler m, MethodCallHandler c, String name, List<Integer> prefix, List<ResourceCall> rows) {
        List<WriteDbData4MethodInfo> infos = m.queryMethodInfoByClassMethod(OWNER, name);
        assertEquals(1, infos.size());
        for (WriteDbData4MethodCall n : c.queryMethodCallByCallerHash(infos.get(0).getMethodHash())) {
            if (n.getEnabled() != 1) continue;
            List<Integer> path = new ArrayList<>(prefix);
            path.add(n.getCallId());
            rows.add(new ResourceCall(ResourceCall.Direction.DOWNSTREAM, n.getCallerFullMethod(), n.getCalleeFullMethod(), n.getCallId(), n.getCallerLineNumber(), path));
            if (n.getCalleeFullMethod().startsWith(OWNER + ":relay(")) {
                assertTrue(prefix.isEmpty());
                collect(m, c, "relay", path, rows);
            }
        }
    }
}
