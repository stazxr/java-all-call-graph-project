package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

import com.github.adrninistrator.jacgserver.lineage.config.StaticPropertyResolver;
import com.adrninistrator.jacg.dto.annotation.*;

/**
 * Task-scoped detector; direct annotated interface calls only.
 */
public final class FeignDetector implements ResourceDetector {
    public static final String FEIGN = "org.springframework.cloud.openfeign.FeignClient";
    private static final String WEB = "org.springframework.web.bind.annotation.";
    private final FeignAnnotationReader reader;
    private final StaticPropertyResolver properties;

    public FeignDetector(FeignAnnotationReader reader) {
        this(reader, null);
    }

    public FeignDetector(FeignAnnotationReader reader, StaticPropertyResolver properties) {
        this.reader = Objects.requireNonNull(reader);
        this.properties = properties == null ? new StaticPropertyResolver(null) : properties;
    }

    private static boolean dynamic(String s) {
        return s.contains("${") || s.contains("#{");
    }

    private static String join(String a, String b) {
        String x = a.replaceAll("^/+|/+$", ""), y = b.replaceAll("^/+", "");
        return x.isEmpty() ? (y.isEmpty() ? "" : "/" + y) : "/" + x + (y.isEmpty() ? "" : "/" + y);
    }

    private static String alias(Map<String, BaseAnnotationAttribute> a, String k, String l, List<String> w) {
        String x = scalar(a, k), y = scalar(a, l);
        if (!x.isEmpty() && !y.isEmpty() && !x.equals(y)) {
            w.add("SERVICE_ALIAS_CONFLICT");
            return "";
        }
        return x.isEmpty() ? y : x;
    }

    private static String scalar(Map<String, BaseAnnotationAttribute> a, String k) {
        List<String> v = values(a, k);
        if (v.size() > 1) throw new IllegalStateException("Expected scalar: " + k);
        return v.isEmpty() ? "" : v.get(0);
    }

    private static List<String> values(Map<String, BaseAnnotationAttribute> a, String k) {
        BaseAnnotationAttribute v = a.get(k);
        if (v == null || v instanceof EmptyAnnotationAttribute) return Collections.emptyList();
        if (v instanceof StringAnnotationAttribute)
            return Collections.singletonList(((StringAnnotationAttribute) v).getAttributeString());
        if (v instanceof ListStringAnnotationAttribute) return ((ListStringAnnotationAttribute) v).getAttributeList();
        throw new IllegalStateException("Unsupported attribute: " + k);
    }

    public ResourceType getType() {
        return ResourceType.FEIGN;
    }

    public boolean matches(ResourceCall c) {
        // JACG may attribute Object.getClass() to the Feign receiver type
        // for a bound Java method reference. It is not a remote invocation.
        return c.direction == ResourceCall.Direction.DOWNSTREAM
                && !isObjectGetClass(c.calleeMethod)
                && reader.client(c).containsKey(FEIGN);
    }

    private static boolean isObjectGetClass(String fullMethod) {
        int separator = fullMethod.indexOf(':');
        return separator >= 0 && "getClass()".equals(fullMethod.substring(separator + 1));
    }

    public List<ResourceEvidence> detect(ResourceCall c) {
        if (!matches(c)) return Collections.emptyList();
        Map<String, BaseAnnotationAttribute> a = reader.client(c).get(FEIGN);
        List<String> warnings = new ArrayList<>();
        String name = alias(a, "name", "value", warnings), url = scalar(a, "url"), base = scalar(a, "path"), context = scalar(a, "contextId");
        
        Set<String> verbs = new LinkedHashSet<>(), paths = new LinkedHashSet<>();
        Map<String, Map<String, BaseAnnotationAttribute>> annotations = reader.method(c);
        int count = 0;
        String mappingName = "";
        List<String> methodPaths = new ArrayList<>();
        for (String mapping : Arrays.asList("Get", "Post", "Put", "Delete", "Patch", "Request")) {
            String key = WEB + mapping + "Mapping";
            if (!annotations.containsKey(key)) continue;
            count++;
            Map<String, BaseAnnotationAttribute> m = annotations.get(key);
            mappingName = scalar(m, "name");
            if (mapping.equals("Request")) verbs.addAll(values(m, "method"));
            else verbs.add(mapping.toUpperCase(Locale.ROOT));
            List<String> p = values(m, "path"), v = values(m, "value");
            if (!p.isEmpty() && !v.isEmpty() && !new HashSet<>(p).equals(new HashSet<>(v))) {
                warnings.add("MAPPING_ALIAS_CONFLICT");
                continue;
            }
            List<String> selected = p.isEmpty() ? v : p;
            if (selected.isEmpty()) selected = Collections.singletonList("");
            methodPaths.addAll(selected);
            for (String x : selected) paths.add(join(base, x));
        }
        if (count == 0) warnings.add("MAPPING_NOT_FOUND");
        if (count > 1) {
            warnings.add("MULTIPLE_MAPPING_ANNOTATIONS");
            verbs.clear();
            paths.clear();
            mappingName = "";
            methodPaths.clear();
        }
        if (warnings.contains("MAPPING_ALIAS_CONFLICT")) {
            paths.clear();
            methodPaths.clear();
        }
        if (verbs.isEmpty()) warnings.add("HTTP_METHOD_UNRESOLVED");
        EnterpriseFeignMetadata enterprise = new EnterpriseFeignMetadata(properties, name, mappingName, base, methodPaths, url, context);
        String resolved = enterprise.resolvedServiceName;
        if (resolved == null || resolved.trim().isEmpty() || dynamic(resolved)) {
            resolved = null;
            warnings.add("SERVICE_NAME_UNRESOLVED");
        }
        if (enterprise.resolvedUrl == null) warnings.add("URL_UNRESOLVED");
        if (!url.isEmpty()) warnings.add("EXPLICIT_URL_TARGET");
        if (enterprise.propertyResolutions.entrySet().stream().anyMatch(e ->
                (e.getKey().equals("basePath") || e.getKey().startsWith("path[")) && e.getValue().value == null))
            warnings.add("PATH_UNRESOLVED");
        if ("GATEWAY".equals(enterprise.entryType) && enterprise.targetServiceCode == null && (enterprise.resolvedUrl == null || enterprise.resolvedUrl.trim().isEmpty()))
            warnings.add("GATEWAY_TARGET_UNRESOLVED");
        return Collections.singletonList(new ResourceEvidence(ResourceType.FEIGN, resolved, "HTTP_CALL", c.calleeMethod, "feign-client-annotation", resolved == null ? ResourceEvidence.ResolveStatus.UNRESOLVED : ResourceEvidence.ResolveStatus.RESOLVED, c, warnings, new FeignMetadata(name, url, base, context, verbs, paths, enterprise)));
    }
}
