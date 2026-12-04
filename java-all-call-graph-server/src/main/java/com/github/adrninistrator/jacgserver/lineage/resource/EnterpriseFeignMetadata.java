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
        int i = 0;
        for (String path : paths) {
            String v = resolve(resolver, r, "path[" + (i++) + "]", path);
            if (b != null && v != null) {
                String x = b.replaceAll("^/+|/+$", ""), y = v.replaceAll("^/+", "");
                String joined = x.isEmpty() ? (y.isEmpty() ? "" : "/" + y) : "/" + x + (y.isEmpty() ? "" : "/" + y);
                if (!result.contains(joined)) result.add(joined);
            }
        }
        resolvedPaths = Collections.unmodifiableList(result);
        propertyResolutions = Collections.unmodifiableMap(r);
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
