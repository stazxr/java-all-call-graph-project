package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallInfoHandler;
import com.adrninistrator.jacg.handler.method.MethodArgReturnHandler;
import com.adrninistrator.jacg.handler.spring.SpringHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCallInfo;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodReturnFieldInfo;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4SpringBean;
import com.adrninistrator.jacg.dto.annotation.BaseAnnotationAttribute;
import com.adrninistrator.jacg.dto.annotation.StringAnnotationAttribute;
import com.adrninistrator.jacg.dto.annotation.ListStringAnnotationAttribute;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.github.adrninistrator.jacgserver.lineage.resource.*;

import java.util.*;

import com.github.adrninistrator.jacgserver.lineage.config.StaticPropertyResolver;

import static com.github.adrninistrator.jacgserver.lineage.LineageService.map;

/**
 * Downstream only; no additional graph traversal outside the returned graph.
 */
final class ResourceLineageIntegration {
    private static final String CACHE_PREFIX = "org.springframework.cache.annotation.";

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
        Map<Object, NativeResourceContext> paths = new HashMap<>();
        Map<ResourceCall, String> roots = new IdentityHashMap<>();
        Map<ResourceCall, Map<String, Object>> endpoints = new IdentityHashMap<>();
        List<ResourceCall> calls = new ArrayList<>();
        boolean complete = !nodes.isEmpty();
        try (AnnotationHandler a = new AnnotationHandler(engine.configuration(dir)); MethodCallHandler c = new MethodCallHandler(engine.configuration(dir));
             MethodCallInfoHandler ci = new MethodCallInfoHandler(engine.configuration(dir));
             MethodArgReturnHandler ar = new MethodArgReturnHandler(engine.configuration(dir)); SpringHandler sh = new SpringHandler(engine.configuration(dir))) {
            for (Map<String, Object> n : nodes) byId.put(n.get("id"), n);
            for (Map<String, Object> e : edges)
                if (incoming.put(e.get("target"), e) != null)
                    throw new IllegalStateException("Multiple incoming edges");
            QueryLookupCache<Integer, WriteDbData4MethodCall> cache = new QueryLookupCache<>();
            QueryLookupCache<String, List<WriteDbData4MethodCall>> outgoingCache = new QueryLookupCache<>();
            QueryLookupCache<Integer, List<WriteDbData4MethodCallInfo>> callInfoCache = new QueryLookupCache<>();
            Map<Object, Set<Integer>> seenCalls = new HashMap<>();
            Object depthValue = result.get("maxDepth");
            if (!(depthValue instanceof Integer) || (Integer) depthValue < 1)
                throw new IllegalStateException("Missing or invalid maxDepth");
            int maxDepth = (Integer) depthValue;
            for (Map<String, Object> n : nodes) {
                Object id = n.get("id");
                Map<String, Object> edge = incoming.get(id);
                if (edge == null) {
                    if (!Objects.equals(n.get("level"), 0)) {
                        complete = false;
                        diagnostics.add("MISSING_PARENT:" + id);
                    } else if (n.get("methodHash") instanceof String)
                        paths.put(id, NativeResourceContext.root((String) n.get("methodHash")));
                    else {
                        complete = false;
                        diagnostics.add("MISSING_ROOT_HASH:" + id);
                    }
                    continue;
                }
                Object parent = edge.get("source");
                NativeResourceContext prefix = paths.get(parent);
                try {
                    NativeResourceContext context = NativeResourceContext.advance(prefix, edge, n, maxDepth);
                    if (NativeResourceContext.isBoundary(edge)) {
                        paths.put(id, context);
                        continue;
                    }
                    int callId = ((Number) edge.get("callId")).intValue();
                    WriteDbData4MethodCall nativeCall = cache.get(callId, c::queryMethodCallByCallId);
                    Map<String, Object> caller = byId.get(parent);
                    if (nativeCall == null || nativeCall.getCallId() != callId || nativeCall.getEnabled() != 1 || caller == null || !Objects.equals(caller.get("methodHash"), nativeCall.getCallerMethodHash()) || !Objects.equals(n.get("methodHash"), nativeCall.getCalleeMethodHash()) || !Objects.equals(caller.get("method"), nativeCall.getCallerFullMethod()) || !Objects.equals(n.get("method"), nativeCall.getCalleeFullMethod()))
                        throw new IllegalStateException("Native call mismatch");
                    List<Integer> path = context.callPath;
                    ResourceCall call = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, nativeCall.getCallerFullMethod(), nativeCall.getCalleeFullMethod(), callId, nativeCall.getCallerLineNumber(), path);
                    paths.put(id, context);
                    // _ITF rows are synthetic interface-dispatch links, not bytecode
                    // invocations. Keep them in the verified graph path for descendants,
                    // but never treat the implementation hop as a second resource call.
                    if (!isSyntheticInterfaceDispatch(nativeCall) && seenCalls.computeIfAbsent(parent, k -> new HashSet<>()).add(callId)) {
                        calls.add(call);
                        endpoints.put(call, n);
                        roots.put(call, context.rootHash);
                    }
                } catch (RuntimeException ex) {
                    complete = false;
                    diagnostics.add("CALL_UNVERIFIED:" + id + ":" + edge.get("callId") + ":" + ex.getClass().getSimpleName());
                }
            }
            // Resource APIs are frequently library methods and are intentionally omitted
            // from the rendered business call graph. Query the native outgoing call rows
            // for returned business nodes strictly inside maxDepth so detection is not limited to
            // graph edges that have a visible callee node.
            for (Map<String, Object> n : nodes) {
                NativeResourceContext prefix = paths.get(n.get("id"));
                if (prefix == null) {
                    complete = false;
                    diagnostics.add("DIRECT_CALL_PATH_UNVERIFIED:" + n.get("id"));
                    continue;
                }
                if (!prefix.canAppend(maxDepth)) continue;
                Object hashValue = n.get("methodHash");
                Object methodValue = n.get("method");
                if (!(hashValue instanceof String) || !(methodValue instanceof String)) {
                    complete = false;
                    diagnostics.add("DIRECT_CALL_QUERY_SKIPPED:" + n.get("id") + ":MISSING_METHOD_IDENTITY");
                    continue;
                }
                try {
                    List<WriteDbData4MethodCall> outgoing = outgoingCache.get((String) hashValue, c::queryMethodCallByCallerHash);
                    if (outgoing == null) {
                        complete = false;
                        diagnostics.add("DIRECT_CALL_QUERY_NULL:" + n.get("id"));
                        continue;
                    }
                    for (WriteDbData4MethodCall nativeCall : outgoing) {
                        if (nativeCall == null || nativeCall.getEnabled() != 1 || nativeCall.getCallId() <= 0 ||
                                isSyntheticInterfaceDispatch(nativeCall)) {
                            continue;
                        }
                        if (!Objects.equals(hashValue, nativeCall.getCallerMethodHash()) ||
                                !Objects.equals(methodValue, nativeCall.getCallerFullMethod())) {
                            complete = false;
                            diagnostics.add("DIRECT_CALL_IDENTITY_MISMATCH:" + n.get("id") + ":" + nativeCall.getCallId());
                            continue;
                        }
                        ResourceCall call = createDirectResourceCall(nativeCall, prefix.callPath);
                        if (!seenCalls.computeIfAbsent(n.get("id"), k -> new HashSet<>()).add(call.callId)) continue;
                        roots.put(call, prefix.rootHash);
                        calls.add(call);
                        // A library API may not have a rendered graph node. Anchor its
                        // resource evidence to the business method that made the call.
                        endpoints.put(call, n);
                    }
                } catch (RuntimeException ex) {
                    complete = false;
                    diagnostics.add("DIRECT_CALL_QUERY_FAILED:" + n.get("id") + ":" + ex.getClass().getSimpleName());
                }
            }
            JvmCacheCallInfoProvider cacheInfo = callId -> {
                List<JvmCacheCallInfoProvider.ObjectInfo> resultInfo = new ArrayList<>();
                List<WriteDbData4MethodCallInfo> raw = callInfoCache.get(callId, ci::queryMethodCallInfo);
                if (raw == null) return resultInfo;
                for (WriteDbData4MethodCallInfo info : raw) {
                    if ("nsf".equals(info.getType()) || "sf".equals(info.getType())) {
                        resultInfo.add(new JvmCacheCallInfoProvider.ObjectInfo(info.getType(), info.getTheValue(), info.getValueType()));
                    } else if ("mcrci".equals(info.getType())) {
                        try {
                            int getterCallId = Integer.parseInt(info.getTheValue());
                            WriteDbData4MethodCall getter = cache.get(getterCallId, c::queryMethodCallByCallId);
                            if (getter != null) {
                                List<WriteDbData4MethodReturnFieldInfo> fields = ar.queryMethodReturnFieldInfo(getter.getCalleeFullMethod(), getter.getRawReturnType());
                                if (fields != null) for (WriteDbData4MethodReturnFieldInfo field : fields) {
                                    String type = field.getStaticField() == 1 ? "sf" : field.getFieldOfThis() == 1 ? "nsf" : null;
                                    if (type != null) resultInfo.add(new JvmCacheCallInfoProvider.ObjectInfo(type,
                                            field.getFieldInClassName() + ":" + field.getFieldName(), field.getFieldTypeNad()));
                                }
                            }
                        } catch (RuntimeException ignored) {
                            // Missing return-field evidence remains unresolved; do not guess.
                        }
                    }
                }
                return resultInfo;
            };
            JvmCacheCallInfoProvider cacheProvider = new JvmCacheCallInfoProvider() {
                @Override
                public List<ObjectInfo> queryObjectInfo(int callId) {
                    return cacheInfo.queryObjectInfo(callId);
                }


            };
            ResourceArgumentResolver resourceArguments = new ResourceArgumentResolver(c, ci, ar);
            ResourceRuleConfig ruleConfig = loadProjectRules(dir, diagnostics);
            RuleResourceDetector.NameResolver nameResolver = (call, position) -> {
                String rootHash = roots.get(call);
                if (rootHash == null) {
                    ResourceArgumentResolver.Resolution unresolved = new ResourceArgumentResolver.Resolution();
                    unresolved.warnings.add("RESOURCE_ROOT_UNRESOLVED");
                    return unresolved;
                }
                return resourceArguments.resolve(rootHash, call.callPath, position);
            };
            List<ResourceDetector> configuredDetectors = new ArrayList<>(Arrays.asList(
                    new FeignDetector(new FeignAnnotationReader(a, c), properties),
                    new JvmCacheDetector(JvmCacheOptions.defaults(), cacheProvider, Collections.emptyList(), nameResolver)));
            for (ResourceType type : Arrays.asList(ResourceType.TDMQ, ResourceType.CRS)) {
                List<ResourceRule> rules = ruleConfig.rules(type);
                if (!rules.isEmpty()) configuredDetectors.add(new RuleResourceDetector(type, rules, nameResolver));
            }
            ResourceDetectorRegistry registry = new ResourceDetectorRegistry(configuredDetectors);
            ResourceDetectorRegistry.Result detected = registry.detect(calls, complete);
            states.putAll(detected.involvement);
            diagnostics.addAll(detected.diagnostics);
            JvmCacheOptions cacheOptions = JvmCacheOptions.defaults();
            if (cacheOptions.enabled && cacheOptions.springCache) {
                QueryLookupCache<String, Map<String, Map<String, BaseAnnotationAttribute>>> methodAnnotations = new QueryLookupCache<>();
                QueryLookupCache<String, Map<String, BaseAnnotationAttribute>> classDefaults = new QueryLookupCache<>();
                for (Map<String, Object> n : nodes) {
                    if (!paths.containsKey(n.get("id")) || paths.get(n.get("id")).rootHash == null) continue;
                    String full = (String) n.get("method"), ret = (String) n.get("returnType");
                    if (full == null || ret == null || full.indexOf(':') <= 0) continue;
                    try {
                        Map<String, Map<String, BaseAnnotationAttribute>> anns = methodAnnotations.get(full + "\n" + ret,
                                k -> a.queryAnnotationMap4MethodWithReturnType(full, ret));
                        if (anns == null || !hasCacheAnnotation(anns)) continue;
                        String owner = full.substring(0, full.indexOf(':'));
                        Map<String, BaseAnnotationAttribute> defaults = classDefaults.get(owner,
                                k -> a.queryAnnotationAttributes4Class(owner, CACHE_PREFIX + "CacheConfig"));
                        for (Map<String, Object> ev : springCacheEvidence(full, anns, defaults, paths.get(n.get("id")).callPath)) {
                            Object id = n.get("id");
                            List<Object> details = new ArrayList<>((List<Object>) n.get("details"));
                            details.add(map("type", "JVM_CACHE", "method", full, "resourceEvidence", ev));
                            n.put("details", details);
                            List<String> types = new ArrayList<>((List<String>) n.get("types"));
                            if (!types.contains("JVM_CACHE")) types.add("JVM_CACHE");
                            n.put("types", types);
                            List<Object> ids = new ArrayList<>();
                            Object cursor = id;
                            while (cursor != null) {
                                ids.add(cursor);
                                Map<String, Object> edge = incoming.get(cursor);
                                cursor = edge == null ? null : edge.get("source");
                            }
                            Collections.reverse(ids);
                            List<Map<String, Object>> graphPaths = LineageImpactAssembler.rows(down, "paths");
                            if (graphPaths.stream().noneMatch(x -> Objects.equals(x.get("endpointId"), id) && ((List<?>) x.get("types")).contains("JVM_CACHE")))
                                graphPaths.add(map("nodeIds", ids, "endpointId", id, "types", types));
                            evidence.add(map("nodeId", id, "detail", ev));
                            states.put(ResourceType.JVM_CACHE, ResourceDetectorRegistry.Involvement.INVOLVED);
                        }
                    } catch (RuntimeException ex) {
                        complete = false;
                        diagnostics.add("SPRING_CACHE_ANNOTATION_QUERY_FAILED:" + full + ":" + ex.getClass().getSimpleName());
                        if (states.get(ResourceType.JVM_CACHE) != ResourceDetectorRegistry.Involvement.INVOLVED)
                            states.put(ResourceType.JVM_CACHE, ResourceDetectorRegistry.Involvement.UNKNOWN);
                    }
                }
            }
            for (ResourceEvidence ev : detected.evidence) {
                Map<String, Object> n = endpoints.get(ev.evidence);
                if (n == null) {
                    complete = false;
                    diagnostics.add("RESOURCE_EVIDENCE_WITHOUT_GRAPH_ANCHOR:" + ev.evidence.callId);
                    continue;
                }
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

    // Invalid custom rules must not disable the existing built-in detectors.
    static ResourceRuleConfig loadProjectRules(String dir, List<String> diagnostics) {
        try {
            java.nio.file.Path file = ResourceRuleConfigPath.resolve(dir);
            diagnostics.add("RESOURCE_RULE_CONFIG_PATH:" + file);
            ResourceRuleConfig config = new ResourceRuleConfigLoader().load(dir);
            diagnostics.add("RESOURCE_RULE_CONFIG_COUNT:" + config.rules.size());
            if (java.nio.file.Files.notExists(file)) diagnostics.add("RESOURCE_RULE_CONFIG_MISSING:" + file);
            return config;
        } catch (RuntimeException ex) {
            diagnostics.add("RESOURCE_RULE_CONFIG_ERROR:" + ex.getClass().getSimpleName() + ":" + ex.getMessage());
            return new ResourceRuleConfig("1", Collections.emptyList());
        }
    }

    private static boolean isSyntheticInterfaceDispatch(WriteDbData4MethodCall call) {
        return call != null && "_ITF".equals(call.getCallType());
    }

    static boolean canAppendDirectCall(List<Integer> prefix, int maxDepth) {
        return prefix != null && prefix.size() < maxDepth;
    }

    static ResourceCall createDirectResourceCall(WriteDbData4MethodCall nativeCall, List<Integer> prefix) {
        if (nativeCall == null || prefix == null) throw new IllegalArgumentException("Missing direct call data");
        List<Integer> path = new ArrayList<>(prefix);
        path.add(nativeCall.getCallId());
        return new ResourceCall(ResourceCall.Direction.DOWNSTREAM,
                nativeCall.getCallerFullMethod(), nativeCall.getCalleeFullMethod(),
                nativeCall.getCallId(), nativeCall.getCallerLineNumber(), path);
    }

    private static boolean hasCacheAnnotation(Map<String, Map<String, BaseAnnotationAttribute>> anns) {
        return Arrays.asList("Cacheable", "CachePut", "CacheEvict").stream().anyMatch(x -> anns.containsKey(CACHE_PREFIX + x));
    }

    private static String attr(Map<String, BaseAnnotationAttribute> attrs, String key) {
        BaseAnnotationAttribute v = attrs == null ? null : attrs.get(key);
        return v instanceof StringAnnotationAttribute ? ((StringAnnotationAttribute) v).getAttributeString() : "";
    }

    private static List<String> names(Map<String, BaseAnnotationAttribute> attrs) {
        Set<String> names = new LinkedHashSet<>();
        if (attrs != null) for (String key : Arrays.asList("cacheNames", "value")) {
            BaseAnnotationAttribute v = attrs.get(key);
            if (v instanceof ListStringAnnotationAttribute)
                names.addAll(((ListStringAnnotationAttribute) v).getAttributeList());
            else if (v instanceof StringAnnotationAttribute)
                names.add(((StringAnnotationAttribute) v).getAttributeString());
        }
        names.removeIf(x -> x == null || x.trim().isEmpty());
        return new ArrayList<>(names);
    }

    static List<Map<String, Object>> springCacheEvidence(String method, Map<String, Map<String, BaseAnnotationAttribute>> anns,
                                                         Map<String, BaseAnnotationAttribute> defaults, List<Integer> path) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (String annotation : Arrays.asList("Cacheable", "CachePut", "CacheEvict")) {
            Map<String, BaseAnnotationAttribute> attrs = anns.get(CACHE_PREFIX + annotation);
            if (attrs == null) continue;
            String op = "Cacheable".equals(annotation) ? "READ_OR_LOAD" : "CachePut".equals(annotation) ? "WRITE" :
                    "true".equalsIgnoreCase(attr(attrs, "allEntries")) ? "CLEAR" : "DELETE";
            List<String> names = names(attrs);
            if (names.isEmpty()) names = names(defaults);
            if (names.isEmpty()) names = Collections.singletonList(null);
            for (String name : names) {
                List<String> warnings = new ArrayList<>();
                warnings.add("SPRING_CACHE_BACKEND_UNDETERMINED");
                if (name == null) warnings.add("SPRING_CACHE_NAME_UNRESOLVED");
                result.add(map("resourceType", "JVM_CACHE", "resourceName", name, "operation", op,
                        "originalOperation", annotation, "ruleId", "SPRING_CACHE_ANNOTATION_" + annotation,
                        "resourceResolveStatus", name == null ? "PARTIAL" : "RESOLVED", "warnings", warnings,
                        "involvementStatus", "INVOLVED", "evidence", map("direction", "DOWNSTREAM", "calleeMethod", method,
                                "callPath", path, "source", "METHOD_ANNOTATION", "annotation", CACHE_PREFIX + annotation,
                                "keyExpression", attr(attrs, "key"), "cacheManager", attr(attrs, "cacheManager").isEmpty() ? attr(defaults, "cacheManager") : attr(attrs, "cacheManager"))));
            }
        }
        return result;
    }
}
