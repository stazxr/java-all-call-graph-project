package demo.lineage.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.google.common.cache.CacheBuilder;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import cn.hutool.cache.impl.LRUCache;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class CacheScenarioService {
    private final Cache<String, String> caffeine = Caffeine.newBuilder().maximumSize(100).build();
    private final com.google.common.cache.Cache<String, String> guava =
            CacheBuilder.newBuilder().maximumSize(100).build();
    private final LRUCache<String, String> hutool = new LRUCache<String, String>(100);
    private final ConcurrentHashMap<String, String> map = new ConcurrentHashMap<String, String>();

    public void cacheWrite(String key, String value) {
        caffeine.put(key, value);
        guava.put(key, value);
        hutool.put(key, value);
        map.put(key, value);
    }

    public String cacheRead(String key) {
        String a = caffeine.getIfPresent(key);
        String b = guava.getIfPresent(key);
        String c = hutool.get(key);
        String d = map.get(key);
        return a == null ? (b == null ? (c == null ? d : c) : b) : a;
    }

    public void cacheDelete(String key) {
        caffeine.invalidate(key);
        guava.invalidate(key);
        hutool.remove(key);
        map.remove(key);
    }

    public void cacheClear() {
        caffeine.invalidateAll();
        guava.invalidateAll();
        hutool.clear();
        map.clear();
    }

    @Cacheable(cacheNames = "lineage-users", key = "#id")
    public String springCacheRead(Long id) {
        return "user-" + id;
    }

    @CacheEvict(cacheNames = "lineage-users", allEntries = true)
    public void springCacheClear() {
    }
}
