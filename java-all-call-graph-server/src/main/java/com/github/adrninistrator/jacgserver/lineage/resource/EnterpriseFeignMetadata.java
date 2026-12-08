package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

import com.github.adrninistrator.jacgserver.lineage.config.StaticPropertyResolver;

/**
 * Additive static semantics; no assertion of runtime routing or authentication.
 */
public final class EnterpriseFeignMetadata {
    public final String callerServiceName, callerComponentCode, rawServiceName, resolvedServiceName, entryType, entryServiceCode, entryComponentCode, gatewayMarker, mappingName, targetServiceCode, targetComponentCode, targetApiCode, componentRelation, enterpriseMatchStatus, resolvedUrl, resolvedContextId;
    public final boolean callerEnterprise;
    public final List<String> resolvedPaths;
    public final List<RequestPath> requestPaths;
    public static final class RequestPath {
        public final String requestContext, apiPath, fullRequestPath;
        RequestPath(String context, String api, String full) {
            requestContext = context; apiPath = api; fullRequestPath = full;
        }
    }
    public final Map<String, StaticPropertyResolver.Result> propertyResolutions;

    public EnterpriseFeignMetadata(StaticPropertyResolver resolver, String name, String mapping, String base, List<String> paths, String url, String context) {
        Map<String, StaticPropertyResolver.Result> r = new LinkedHashMap<>();
        r.put("caller", resolver.property("spring.application.name"));
        callerServiceName = r.get("caller").value;
        callerEnterprise = valid(callerServiceName);
        callerComponentCode = component(callerServiceName);
        rawServiceName = name;
        resolvedServiceName = resolve(resolver, r, "name", name);
        entryServiceCode = valid(resolvedServiceName) ? resolvedServiceName : null;
        entryComponentCode = component(entryServiceCode);
        gatewayMarker = marker(entryServiceCode);
        entryType = entryServiceCode == null ? "UNKNOWN" : gatewayMarker == null ? "MICROSERVICE" : "GATEWAY";
        mappingName = mapping;
        String m = resolve(resolver, r, "mappingName", mapping);
        int dot = m == null ? -1 : m.indexOf('.');
        boolean target = dot == 12 && valid(m.substring(0, dot)) && !m.substring(dot + 1).trim().isEmpty() && m.indexOf('.', dot + 1) < 0;
        targetServiceCode = target ? m.substring(0, dot) : null;
        targetApiCode = target ? m.substring(dot + 1) : null;
        targetComponentCode = component(targetServiceCode);
        String effective = targetComponentCode != null ? targetComponentCode : ("MICROSERVICE".equals(entryType) && (url == null || url.isEmpty()) ? entryComponentCode : null);
        componentRelation = callerComponentCode == null || effective == null ? "UNKNOWN" : callerComponentCode.equals(effective) ? "SAME_COMPONENT" : "CROSS_COMPONENT";
        enterpriseMatchStatus = entryServiceCode != null && target ? "FULL" : entryServiceCode != null || target ? "PARTIAL" : "NONE";
        resolvedUrl = resolve(resolver, r, "url", url);
        resolvedContextId = resolve(resolver, r, "contextId", context);
        String b = resolve(resolver, r, "basePath", base);
        List<String> result = new ArrayList<>();
        List<RequestPath> requests = new ArrayList<>();
        int i = 0;
        for (String path : paths) {
            String v = resolve(resolver, r, "path[" + (i++) + "]", path);
            if (b != null && v != null) {
                String x = b.replaceAll("^/+|/+$", ""), y = v.replaceAll("^/+", "");
                String joined = x.isEmpty() ? (y.isEmpty() ? "" : "/" + y) : "/" + x + (y.isEmpty() ? "" : "/" + y);
                if (!result.contains(joined)) result.add(joined);
                // A leading placeholder is the enterprise request-context convention.
                String raw = path.replaceFirst("^/+", "");
                int end = leadingPlaceholderEnd(raw);
                if (end >= 0 && (end == raw.length() || raw.charAt(end) != '/')) end = -1;
                String prefix = end < 0 ? "" : resolver.resolve(raw.substring(0, end)).value;
                String api = end < 0 ? v : resolver.resolve(raw.substring(end)).value;
                if (prefix != null && api != null) {
                    String requestContext = joinPath(b, prefix);
                    String apiPath = joinPath(api);
                    if ("UNKNOWN".equals(entryType)) { requestContext = ""; apiPath = joined; }
                    String full = null;
                    if (resolvedUrl != null && !resolvedUrl.trim().isEmpty()) {
                        full = resolvedUrl.trim().replaceAll("/+$", "") + joined;
                    } else if (resolvedUrl != null && resolvedServiceName != null && !resolvedServiceName.trim().isEmpty()) {
                        if ("GATEWAY".equals(entryType)) {
                            // Gateway routing is already encoded in the configured request context.
                            full = "http://" + resolvedServiceName + joinPath(requestContext, apiPath);
                        } else full = "http://" + resolvedServiceName + apiPath;
                    }
                    requests.add(new RequestPath(requestContext, apiPath, full));
                }
            }
        }
        resolvedPaths = Collections.unmodifiableList(result);
        requestPaths = Collections.unmodifiableList(requests);
        propertyResolutions = Collections.unmodifiableMap(r);
    }

    private static int leadingPlaceholderEnd(String raw) {
        if (!raw.startsWith("${")) return -1;
        int depth = 1;
        for (int i = 2; i < raw.length(); i++) {
            if (raw.startsWith("${", i)) { depth++; i++; }
            else if (raw.charAt(i) == '}' && --depth == 0) return i + 1;
        }
        return -1;
    }

    private static String joinPath(String... parts) {
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            String v = part.replaceAll("^/+|/+$", "");
            if (!v.isEmpty()) out.append('/').append(v);
        }
        return out.toString();
    }

    private static String resolve(StaticPropertyResolver p, Map<String, StaticPropertyResolver.Result> r, String key, String value) {
        StaticPropertyResolver.Result v = p.resolve(value);
        r.put(key, v);
        return v.value;
    }

    public static boolean valid(String s) {
        return s != null && s.matches("[A-Za-z0-9]{12}");
    }

    private static String component(String s) {
        return valid(s) ? s.substring(0, 6) : null;
    }

    public static String marker(String s) {
        if (!valid(s)) return null;
        String suffix = s.substring(6).toUpperCase(Locale.ROOT);
        return suffix.startsWith("GWG") ? "GWG" : suffix.startsWith("GW") ? "GW" : null;
    }
}
