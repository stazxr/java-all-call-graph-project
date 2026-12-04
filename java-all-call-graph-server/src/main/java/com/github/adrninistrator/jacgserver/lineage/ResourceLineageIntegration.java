package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.github.adrninistrator.jacgserver.lineage.resource.*;

import java.util.*;

import com.github.adrninistrator.jacgserver.lineage.config.StaticPropertyResolver;

import static com.github.adrninistrator.jacgserver.lineage.LineageService.map;

/**
 * Downstream only; no additional graph traversal outside the returned graph.
 */
final class ResourceLineageIntegration {
    @SuppressWarnings("unchecked")
    static void attach(Map<String, Object> result, String dir, LineageEngineAdapter engine) {
        attach(result, dir, engine, null);
    }

    @SuppressWarnings("unchecked")
    static void attach(Map<String, Object> result, String dir, LineageEngineAdapter engine, StaticPropertyResolver properties) {
        Map<String, Object> down = (Map<String, Object>) result.get("downstream");
        List<Map<String, Object>> nodes = LineageImpactAssembler.rows(down, "nodes"), edges = LineageImpactAssembler.rows(down, "edges");
        List<String> diagnostics = new ArrayList<>();
        List<Map<String, Object>> evidence = new ArrayList<>();
        Map<ResourceType, ResourceDetectorRegistry.Involvement> states = new EnumMap<>(ResourceType.class);
        for (ResourceType t : Arrays.asList(ResourceType.FEIGN, ResourceType.JVM_CACHE, ResourceType.TDMQ, ResourceType.CRS))
            states.put(t, ResourceDetectorRegistry.Involvement.UNKNOWN);
        Map<Object, Map<String, Object>> byId = new HashMap<>(), incoming = new HashMap<>();
        Map<Object, List<Integer>> paths = new HashMap<>();
        Map<ResourceCall, Map<String, Object>> endpoints = new IdentityHashMap<>();
        List<ResourceCall> calls = new ArrayList<>();
        boolean complete = !nodes.isEmpty();
        try (AnnotationHandler a = new AnnotationHandler(engine.configuration(dir)); MethodCallHandler c = new MethodCallHandler(engine.configuration(dir))) {
            for (Map<String, Object> n : nodes) byId.put(n.get("id"), n);
            for (Map<String, Object> e : edges)
                if (incoming.put(e.get("target"), e) != null)
                    throw new IllegalStateException("Multiple incoming edges");
            Map<Integer, WriteDbData4MethodCall> cache = new HashMap<>();
            for (Map<String, Object> n : nodes) {
                Object id = n.get("id");
                Map<String, Object> edge = incoming.get(id);
                if (edge == null) {
                    if (!Objects.equals(n.get("level"), 0)) {
                        complete = false;
                        diagnostics.add("MISSING_PARENT:" + id);
                    } else paths.put(id, Collections.emptyList());
                    continue;
                }
                Object parent = edge.get("source");
                List<Integer> prefix = paths.get(parent);
                try {
                    if (prefix == null) throw new IllegalStateException("Unverified parent path");
                    int callId = ((Number) edge.get("callId")).intValue();
                    WriteDbData4MethodCall nativeCall = cache.computeIfAbsent(callId, c::queryMethodCallByCallId);
                    Map<String, Object> caller = byId.get(parent);
                    if (nativeCall == null || nativeCall.getEnabled() != 1 || caller == null || !Objects.equals(caller.get("methodHash"), nativeCall.getCallerMethodHash()) || !Objects.equals(n.get("methodHash"), nativeCall.getCalleeMethodHash()) || !Objects.equals(caller.get("method"), nativeCall.getCallerFullMethod()) || !Objects.equals(n.get("method"), nativeCall.getCalleeFullMethod()))
                        throw new IllegalStateException("Native call mismatch");
                    List<Integer> path = new ArrayList<>(prefix);
                    path.add(callId);
                    ResourceCall call = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, nativeCall.getCallerFullMethod(), nativeCall.getCalleeFullMethod(), callId, nativeCall.getCallerLineNumber(), path);
                    paths.put(id, path);
                    calls.add(call);
                    endpoints.put(call, n);
                } catch (RuntimeException ex) {
                    complete = false;
                    diagnostics.add("CALL_UNVERIFIED:" + id + ":" + edge.get("callId") + ":" + ex.getClass().getSimpleName());
                }
            }
            ResourceDetectorRegistry registry = new ResourceDetectorRegistry(Collections.singletonList(new FeignDetector(new FeignAnnotationReader(a, c), properties)));
            ResourceDetectorRegistry.Result detected = registry.detect(calls, complete);
            states.putAll(detected.involvement);
            diagnostics.addAll(detected.diagnostics);
            for (ResourceEvidence ev : detected.evidence) {
                Map<String, Object> n = endpoints.get(ev.evidence);
                Object id = n.get("id");
                Map<String, Object> detail = map("type", ev.resourceType.name(), "method", ev.evidence.calleeMethod, "resourceEvidence", ev);
                List<Object> details = new ArrayList<>((List<Object>) n.get("details"));
                details.add(detail);
                n.put("details", details);
                List<String> types = new ArrayList<>((List<String>) n.get("types"));
                if (!types.contains(ev.resourceType.name())) types.add(ev.resourceType.name());
                n.put("types", types);
                List<Object> ids = new ArrayList<>();
                Object cursor = id;
                while (cursor != null) {
                    ids.add(cursor);
                    Map<String, Object> e = incoming.get(cursor);
                    cursor = e == null ? null : e.get("source");
                }
                Collections.reverse(ids);
                List<Map<String, Object>> graphPaths = LineageImpactAssembler.rows(down, "paths");
                if (graphPaths.stream().noneMatch(x -> Objects.equals(x.get("endpointId"), id) && ((List<?>) x.get("types")).contains(ev.resourceType.name())))
                    graphPaths.add(map("nodeIds", ids, "endpointId", id, "types", types));
                evidence.add(map("nodeId", id, "detail", ev));
            }
        } catch (RuntimeException ex) {
            diagnostics.add("RESOURCE_INTEGRATION_FAILED:" + ex.getClass().getSimpleName());
            states.replaceAll((k, v) -> v == ResourceDetectorRegistry.Involvement.INVOLVED ? v : ResourceDetectorRegistry.Involvement.UNKNOWN);
            complete = false;
        }
        Map<String, Object> resources = map("involvement", states, "evidence", evidence, "diagnostics", diagnostics, "scope", "RETURNED_DOWNSTREAM_GRAPH", "callValidationComplete", complete);
        result.put("middleware", resources);
        Object summary = result.get("impactSummary");
        if (summary instanceof Map) ((Map<String, Object>) summary).put("middleware", resources);
    }
}
