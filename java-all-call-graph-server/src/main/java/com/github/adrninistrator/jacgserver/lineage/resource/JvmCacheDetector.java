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
        add("cn.hutool.cache.Cache", "containsKey", "READ");
    }

    private final JvmCacheOptions options;
    private final JvmCacheCallInfoProvider callInfo;
    private final List<ResourceRule> customRules;
    private final RuleResourceDetector.NameResolver resolver;
    public JvmCacheDetector(JvmCacheOptions options, JvmCacheCallInfoProvider callInfo) {
        this(options, callInfo, Collections.emptyList());
    }

    public JvmCacheDetector(JvmCacheOptions options, JvmCacheCallInfoProvider callInfo, List<ResourceRule> customRules) {
        this(options, callInfo, customRules, null);
    }

    public JvmCacheDetector(JvmCacheOptions options, JvmCacheCallInfoProvider callInfo, List<ResourceRule> customRules, RuleResourceDetector.NameResolver resolver) {
        this.resolver = resolver;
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
        if (owner.startsWith("cn.hutool.cache.")) {
            if ("schedulePrune".equals(method) && "(long)".equals(signatureTail)) return "SCHEDULE_CLEANUP";
            if ("cancelPruneSchedule".equals(method) && "()".equals(signatureTail)) return "CANCEL_CLEANUP";
            return API.get("cn.hutool.cache.Cache:" + method);
        }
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
        ResourceRule rule = customRules.stream().filter(r -> r.id.equals(c.ruleId) && r.matches(call)).findFirst().orElse(null);
        String name = null;
        ResourceEvidence.ResolveStatus status = ResourceEvidence.ResolveStatus.UNRESOLVED;
        Integer position = rule == null ? null : rule.resourceArg;
        if ("FRAMEWORK_API".equals(c.source)) {
            String tail = call.calleeMethod.substring(call.calleeMethod.indexOf('('));
            if (Arrays.asList("clear", "prune", "schedulePrune", "cancelPruneSchedule").contains(c.method)
                    || ("invalidateAll".equals(c.method) && "()".equals(tail))) {
                warnings.add("CACHE_WIDE_OPERATION");
                status = ResourceEvidence.ResolveStatus.PARTIAL;
            } else if ("invalidateAll".equals(c.method)) {
                warnings.add("BATCH_KEY_NOT_EXPANDED:" + call.calleeMethod);
                status = ResourceEvidence.ResolveStatus.PARTIAL;
            } else if (Arrays.asList("get", "getIfPresent", "put", "remove", "containsKey", "invalidate", "refresh").contains(c.method)
                    && (tail.startsWith("(java.lang.Object,") || tail.equals("(java.lang.Object)"))) {
                position = 1;
            }
        }
        if (position != null && status == ResourceEvidence.ResolveStatus.UNRESOLVED) {
            if (resolver == null) warnings.add("RESOURCE_RESOLVER_NOT_CONFIGURED");
            else try {
                ResourceArgumentResolver.Resolution r = resolver.resolve(call, position);
                if (r == null) warnings.add("RESOURCE_RESOLUTION_RETURNED_NULL");
                else {
                    warnings.addAll(r.warnings);
                    if (r.values.size() == 1 && warnings.isEmpty()) {
                        name = r.values.iterator().next();
                        status = ResourceEvidence.ResolveStatus.RESOLVED;
                    } else if (r.values.isEmpty() && !warnings.isEmpty() && warnings.stream().allMatch(w -> w.startsWith("ROOT_ARG_UNRESOLVED:") || w.startsWith("DYNAMIC_KEY_SOURCE:") || w.startsWith("STRING_BUILDER_KEY_SOURCE:"))) {
                        status = ResourceEvidence.ResolveStatus.PARTIAL;
                    } else if (r.values.size() > 1) warnings.add("MULTIPLE_RESOURCE_NAME_CANDIDATES");
                }
            } catch (RuntimeException ex) {
                warnings.add("RESOURCE_RESOLUTION_FAILED:" + ex.getClass().getSimpleName());
            }
        }
        if (status == ResourceEvidence.ResolveStatus.UNRESOLVED && warnings.isEmpty()) warnings.add("CACHE_RESOURCE_NAME_UNRESOLVED");
        // Recognition basis is encoded by ruleId, not a failure warning.
        return Collections.singletonList(new ResourceEvidence(ResourceType.JVM_CACHE, name,
                c.operation, c.method, c.ruleId, status, call, warnings, null, rule));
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
