package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

/**
 * Exact-signature JVM cache detector. It only classifies static API evidence or
 * explicitly enabled member-container evidence; it never treats arbitrary Map parameters
 * or method-local containers as caches.
 */
public final class JvmCacheDetector implements ResourceDetector {
    private static final Map<String, String> API = new HashMap<>();

    static {
        // Caffeine and Guava cache interfaces / implementations.
        add("com.github.benmanes.caffeine.cache.Cache", "getIfPresent", "READ");
        add("com.github.benmanes.caffeine.cache.Cache", "get", "LOAD");
        add("com.github.benmanes.caffeine.cache.Cache", "put", "WRITE");
        add("com.github.benmanes.caffeine.cache.Cache", "invalidate", "DELETE");
        add("com.github.benmanes.caffeine.cache.Cache", "invalidateAll", "CLEAR_OR_DELETE");
        add("com.github.benmanes.caffeine.cache.LoadingCache", "get", "LOAD");
        add("com.github.benmanes.caffeine.cache.LoadingCache", "refresh", "REFRESH");
        add("com.google.common.cache.Cache", "getIfPresent", "READ");
        add("com.google.common.cache.Cache", "get", "LOAD");
        add("com.google.common.cache.Cache", "put", "WRITE");
        add("com.google.common.cache.Cache", "invalidate", "DELETE");
        add("com.google.common.cache.Cache", "invalidateAll", "CLEAR_OR_DELETE");
        add("com.google.common.cache.LoadingCache", "get", "LOAD");
        add("com.google.common.cache.LoadingCache", "refresh", "REFRESH");
        // Hutool Cache API.
        add("cn.hutool.cache.Cache", "get", "READ_OR_LOAD");
        add("cn.hutool.cache.Cache", "put", "WRITE");
        add("cn.hutool.cache.Cache", "remove", "DELETE");
        add("cn.hutool.cache.Cache", "clear", "CLEAR");
        add("cn.hutool.cache.Cache", "prune", "EXPIRE_CLEANUP");
    }

    private final JvmCacheOptions options;
    private final JvmCacheCallInfoProvider callInfo;
    private final List<ResourceRule> customRules;
    public JvmCacheDetector(JvmCacheOptions options, JvmCacheCallInfoProvider callInfo) {
        this(options, callInfo, Collections.emptyList());
    }

    public JvmCacheDetector(JvmCacheOptions options, JvmCacheCallInfoProvider callInfo, List<ResourceRule> customRules) {
        this.options = Objects.requireNonNull(options);
        this.callInfo = Objects.requireNonNull(callInfo);
        List<ResourceRule> copy = new ArrayList<>(Objects.requireNonNull(customRules));
        for (ResourceRule rule : copy)
            if (rule.type != ResourceType.JVM_CACHE)
                throw new IllegalArgumentException("Custom cache rule must use JVM_CACHE type");
        this.customRules = Collections.unmodifiableList(copy);
    }

    private static void add(String owner, String method, String op) {
        API.put(owner + ":" + method, op);
    }

    private static String frameworkOperation(String owner, String method, String signatureTail) {
        String direct = API.get(owner + ":" + method);
        if (direct != null) {
            if ("CLEAR_OR_DELETE".equals(direct)) return signatureTail.startsWith("()") ? "CLEAR" : "DELETE";
            return direct;
        }
        // Concrete implementations inherit these APIs; keep owner package and method constrained.
        if (owner.startsWith("com.github.benmanes.caffeine.cache.")) {
            if ("getIfPresent".equals(method)) return "READ";
            if ("get".equals(method)) return "LOAD";
            if ("put".equals(method)) return "WRITE";
            if ("invalidate".equals(method)) return "DELETE";
            if ("invalidateAll".equals(method)) return signatureTail.startsWith("()") ? "CLEAR" : "DELETE";
            if ("refresh".equals(method)) return "REFRESH";
        }
        if (owner.startsWith("com.google.common.cache.")) {
            if ("getIfPresent".equals(method)) return "READ";
            if ("get".equals(method)) return "LOAD";
            if ("put".equals(method)) return "WRITE";
            if ("invalidate".equals(method)) return "DELETE";
            if ("invalidateAll".equals(method)) return signatureTail.startsWith("()") ? "CLEAR" : "DELETE";
            if ("refresh".equals(method)) return "REFRESH";
        }
        if (owner.startsWith("cn.hutool.cache.") && ("get".equals(method) || "put".equals(method) || "remove".equals(method) || "clear".equals(method) || "prune".equals(method)))
            return "get".equals(method) ? "READ_OR_LOAD" : API.get("cn.hutool.cache.Cache:" + method);
        return null;
    }

    private static boolean isMapOwner(String owner) {
        return owner.equals("java.util.Map") || owner.equals("java.util.HashMap") || owner.equals("java.util.LinkedHashMap") ||
                owner.equals("java.util.concurrent.ConcurrentMap") || owner.equals("java.util.concurrent.ConcurrentHashMap") || owner.equals("java.util.Hashtable");
    }

    private static boolean isContainerOwner(String owner, String method) {
        return isMapOwner(owner) || ((owner.equals("java.util.Collection") || owner.equals("java.util.List") || owner.equals("java.util.Set") ||
                owner.equals("java.util.ArrayList") || owner.equals("java.util.LinkedList") || owner.equals("java.util.HashSet") ||
                owner.equals("java.util.LinkedHashSet") || owner.equals("java.util.concurrent.CopyOnWriteArrayList") ||
                owner.equals("java.util.concurrent.CopyOnWriteArraySet")) && containerOperation(method) != null);
    }

    private static String containerOperation(String method) {
        if (Arrays.asList("get", "containsKey", "contains", "containsValue", "isEmpty", "size").contains(method))
            return "READ";
        if (Arrays.asList("put", "putIfAbsent", "putAll", "add", "addAll", "compute", "computeIfAbsent", "computeIfPresent", "merge", "replace").contains(method))
            return "WRITE";
        if (Arrays.asList("remove", "removeAll", "retainAll", "removeIf").contains(method)) return "DELETE";
        if ("clear".equals(method)) return "CLEAR";
        return null;
    }

    private static String safe(String s) {
        return s.replace('.', '_').replace('$', '_');
    }

    @Override
    public ResourceType getType() {
        return ResourceType.JVM_CACHE;
    }

    @Override
    public boolean matches(ResourceCall call) {
        return options.enabled && classify(call) != null;
    }

    @Override
    public List<ResourceEvidence> detect(ResourceCall call) {
        Classification c = classify(call);
        if (!options.enabled || c == null) return Collections.emptyList();
        List<String> warnings = new ArrayList<>();
        warnings.add(c.source);
        if (c.unresolved) warnings.add("CACHE_RESOURCE_NAME_UNRESOLVED");
        return Collections.singletonList(new ResourceEvidence(ResourceType.JVM_CACHE, null,
                c.operation, c.method, c.ruleId, ResourceEvidence.ResolveStatus.UNRESOLVED,
                call, warnings, null, customRules.stream().filter(r -> r.id.equals(c.ruleId) && r.matches(call)).findFirst().orElse(null)));
    }

    private Classification classify(ResourceCall call) {
        String full = call.calleeMethod;
        int colon = full.indexOf(':');
        int paren = full.indexOf('(');
        if (colon <= 0 || paren <= colon) return null;
        String owner = full.substring(0, colon), method = full.substring(colon + 1, paren);
        for (ResourceRule rule : customRules)
            if (rule.matches(call))
                return new Classification(rule.operation, "CUSTOM_RULE", rule.id, method, true);
        String api = frameworkOperation(owner, method, full.substring(paren));
        if (api == null && options.springCache && callInfo.isSpringLocalCache(call)) {
            return new Classification("CACHE_ANNOTATION", "SPRING_CACHE_LOCAL_MANAGER", "SPRING_CACHE_ANNOTATION", method, false);
        }
        if (api != null) {
            if (owner.startsWith("com.github.benmanes") && !options.caffeine) return null;
            if (owner.startsWith("com.google.common") && !options.guava) return null;
            if (owner.startsWith("cn.hutool.cache") && !options.hutool) return null;
            return new Classification(api, "FRAMEWORK_API", "JVM_CACHE_API_" + safe(owner) + "_" + method, method, false);
        }
        if (!options.memberMap && !options.memberCollection) return null;
        if (!isContainerOwner(owner, method)) return null;
        List<JvmCacheCallInfoProvider.ObjectInfo> infos = callInfo.queryObjectInfo(call.callId);
        if (infos == null) return null;
        boolean member = false;
        for (JvmCacheCallInfoProvider.ObjectInfo i : infos) {
            if (i == null || i.type == null) continue;
            // JACG's nsf means a non-static field of this; sf means a static field.
            if ("nsf".equals(i.type) || "sf".equals(i.type)) {
                member = true;
                break;
            }
        }
        if (!member) return null;
        boolean map = isMapOwner(owner);
        if (map && !options.memberMap) return null;
        if (!map && !options.memberCollection) return null;
        String op = containerOperation(method);
        if (op == null) return null;
        return new Classification(op, "MEMBER_CONTAINER", "JVM_CACHE_MEMBER_" + (map ? "MAP" : "COLLECTION") + "_" + method, method, false);
    }

    private static final class Classification {
        final String operation, source, ruleId, method;
        final boolean unresolved;

        Classification(String o, String s, String r, String m, boolean u) {
            operation = o;
            source = s;
            ruleId = r;
            method = m;
            unresolved = u;
        }
    }
}
