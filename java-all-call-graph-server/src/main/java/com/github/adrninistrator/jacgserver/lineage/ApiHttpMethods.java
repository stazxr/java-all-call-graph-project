package com.github.adrninistrator.jacgserver.lineage;

import java.util.*;

/**
 * HTTP methods from persisted Spring MVC annotation metadata, not Java method names.
 */
public final class ApiHttpMethods {
    public static final String PREFIX = "org.springframework.web.bind.annotation.";
    private static final Set<String> VALID = new HashSet<>(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "HEAD", "OPTIONS", "TRACE"));

    private ApiHttpMethods() {
    }

    public static Set<String> resolve(Map<String, Map<String, Object>> mappings, Map<String, Object> classMapping) {
        Set<String> methods = new TreeSet<>();
        if (mappings != null) for (Map.Entry<String, Map<String, Object>> entry : mappings.entrySet()) {
            String name = entry.getKey();
            if (!name.startsWith(PREFIX)) continue;
            String simple = name.substring(PREFIX.length());
            if ("RequestMapping".equals(simple)) methods.addAll(read(entry.getValue()));
            else if (Arrays.asList("GetMapping", "PostMapping", "PutMapping", "DeleteMapping", "PatchMapping").contains(simple))
                methods.add(simple.substring(0, simple.length() - 7).toUpperCase(Locale.ROOT));
        }
        if (methods.isEmpty()) return Collections.singleton("UNKNOWN");
        Set<String> parent = read(classMapping);
        // Spring RequestMethodsRequestCondition.combine uses union when both conditions are nonempty.
        if (methods.contains("UNKNOWN") || parent.contains("UNKNOWN")) return Collections.singleton("UNKNOWN");
        methods.remove("ANY");
        parent.remove("ANY");
        methods.addAll(parent);
        if (methods.isEmpty()) methods.add("ANY");
        return methods;
    }

    private static Set<String> read(Map<String, Object> attrs) {
        Set<String> out = new TreeSet<>();
        Object value = attrs == null ? null : attrs.get("method");
        if (value == null || value instanceof Collection && ((Collection<?>) value).isEmpty()) out.add("ANY");
        else {
            Collection<?> values = value instanceof Collection ? (Collection<?>) value : Collections.singleton(value);
            for (Object v : values) out.add(VALID.contains(v) ? (String) v : "UNKNOWN");
        }
        return out;
    }

    public static List<Map<String, Object>> endpoints(Collection<String> uris, Collection<String> methods) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (String uri : new TreeSet<>(uris))
            for (String method : new TreeSet<>(methods)) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("uri", uri);
                row.put("httpMethod", method);
                rows.add(row);
            }
        return rows;
    }
}
