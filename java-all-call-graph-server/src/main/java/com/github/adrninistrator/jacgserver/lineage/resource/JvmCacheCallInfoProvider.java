package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.List;

/**
 * Supplies JACG call-object records without leaking JACG DTOs into detector rules.
 */
public interface JvmCacheCallInfoProvider {
    List<ObjectInfo> queryObjectInfo(int callId);

    /**
     * True only when annotation metadata and an explicit local CacheManager bean prove local storage.
     */
    default boolean isSpringLocalCache(ResourceCall call) {
        return false;
    }

    final class ObjectInfo {
        public final String type;
        public final String value;
        public final String valueType;

        public ObjectInfo(String type, String value, String valueType) {
            this.type = type;
            this.value = value;
            this.valueType = valueType;
        }
    }
}
