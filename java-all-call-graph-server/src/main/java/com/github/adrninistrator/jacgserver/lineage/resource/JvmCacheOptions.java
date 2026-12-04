package com.github.adrninistrator.jacgserver.lineage.resource;

/**
 * Task-scoped JVM cache scan switches. Defaults intentionally exclude generic containers.
 */
public final class JvmCacheOptions {
    public final boolean enabled;
    public final boolean caffeine, guava, hutool, springCache;
    public final boolean memberMap, memberCollection;

    public JvmCacheOptions(boolean enabled, boolean caffeine, boolean guava, boolean hutool,
                           boolean springCache, boolean memberMap, boolean memberCollection) {
        this.enabled = enabled;
        this.caffeine = caffeine;
        this.guava = guava;
        this.hutool = hutool;
        this.springCache = springCache;
        this.memberMap = memberMap;
        this.memberCollection = memberCollection;
    }

    private static boolean bool(String key, boolean defaultValue) {
        String value = System.getProperty("lineage.jvm-cache." + key);
        return value == null ? defaultValue : Boolean.parseBoolean(value);
    }

    public static JvmCacheOptions defaults() {
        return new JvmCacheOptions(bool("enabled", true), bool("frameworks.caffeine", true),
                bool("frameworks.guava", true), bool("frameworks.hutool", true),
                bool("frameworks.spring-cache", true),
                bool("member-container.map-enabled", false),
                bool("member-container.collection-enabled", false));
    }
}
