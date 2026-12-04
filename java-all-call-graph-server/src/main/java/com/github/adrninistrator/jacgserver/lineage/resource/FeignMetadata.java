package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

public final class FeignMetadata {
    public final String rawServiceName, url, basePath, contextId;
    public final List<String> httpMethods, paths;
    public final EnterpriseFeignMetadata enterprise;

    public FeignMetadata(String n, String u, String b, String c, Collection<String> m, Collection<String> p) {
        this(n, u, b, c, m, p, null);
    }

    public FeignMetadata(String n, String u, String b, String c, Collection<String> m, Collection<String> p, EnterpriseFeignMetadata enterprise) {
        this.enterprise = enterprise;
        rawServiceName = n;
        url = u;
        basePath = b;
        contextId = c;
        httpMethods = Collections.unmodifiableList(new ArrayList<>(m));
        paths = Collections.unmodifiableList(new ArrayList<>(p));
    }
}
