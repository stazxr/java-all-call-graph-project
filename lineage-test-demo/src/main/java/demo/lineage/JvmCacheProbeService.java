package demo.lineage;

import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.LoadingCache;
import org.springframework.cache.annotation.*;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.*;

@CacheConfig(cacheNames = "defaultUsers", cacheManager = "probeLocalManager")
public class JvmCacheProbeService {
    private static final Map<String, String> STATIC_MAP = new HashMap<>();
    private final Cache<String, String> local = Caffeine.newBuilder().build();
    private final Map<String, String> memberMap = new HashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<String, String> concurrentMap = new java.util.concurrent.ConcurrentHashMap<>();
    private final List<String> memberList = new ArrayList<>();
    private final Set<String> memberSet = new HashSet<>();
    private final Collection<String> memberCollection = new ArrayList<>();
    private final Map<String, String> handlers = new HashMap<>();

    public String j01(Cache<String, String> c) {
        return c.getIfPresent("user:1");
    }

    public void j02(Cache<String, String> c) {
        c.put("user:2", "value");
    }

    public void j03(Cache<String, String> c) {
        c.invalidate("user:3");
    }

    public void j04(Cache<String, String> c) {
        c.invalidateAll();
    }

    public void j05(Cache<String, String> c, Iterable<String> keys) {
        c.invalidateAll(keys);
    }

    public String j06(Cache<String, String> c) {
        return c.get("user:6", k -> k);
    }

    public String j07(LoadingCache<String, String> c, String key) {
        return c.get(key);
    }

    public void j08(LoadingCache<String, String> c) {
        c.refresh("user:8");
    }

    public String j09(com.google.common.cache.Cache<String, String> c) {
        return c.getIfPresent("guava:9");
    }

    public void j10(com.google.common.cache.Cache<String, String> c) {
        c.put("guava:10", "value");
        c.invalidate("guava:10");
    }

    public void j11(com.google.common.cache.LoadingCache<String, String> c) {
        c.refresh("guava:11");
    }

    public String j12(String key) {
        return local.getIfPresent(key);
    }

    public org.springframework.cache.Cache.ValueWrapper j13(ConcurrentMapCacheManager manager) {
        return manager.getCache("users").get("user:13");
    }

    @Cacheable(cacheNames = "users", key = "#id")
    public String j14(String id) {
        return id;
    }

    @CachePut(cacheNames = "users", key = "#id")
    public String j15(String id) {
        return id;
    }

    @CacheEvict(cacheNames = "users", allEntries = true)
    public void j16() {
    }

    @Caching(cacheable = @Cacheable(key = "#id"), evict = @CacheEvict(cacheNames = "other", key = "#id"))
    public String j17(String id) {
        return id;
    }

    public String j18(Map<String, String> map) {
        return map.get("ordinary");
    }

    public String j19(CustomerCache c) {
        return c.lookup("customer:19");
    }

    public String j20(Cache<String, String> c) {
        return relay(c);
    }

    public String relay(Cache<String, String> c) {
        return c.getIfPresent("relay:20");
    }

    @Cacheable(cacheNames = "unknownUsers", cacheManager = "unknownManager", key = "#id")
    public String unknownBackend(String id) {
        return id;
    }

    public String j21(cn.hutool.cache.Cache<String, String> c) {
        return c.get("hutool:21");
    }

    public void j22(cn.hutool.cache.impl.LRUCache<String, String> c) {
        c.put("hutool:22", "value");
    }

    public String j23(cn.hutool.cache.impl.TimedCache<String, String> c) {
        return c.get("hutool:23");
    }

    public void j24(cn.hutool.cache.Cache<String, String> c) {
        c.remove("hutool:24");
    }

    public void j25(cn.hutool.cache.Cache<String, String> c) {
        c.clear();
    }

    public String j26(cn.hutool.cache.Cache<String, String> c) {
        return c.get("hutool:26", () -> "value");
    }

    public String j27() {
        return STATIC_MAP.get("static:27");
    }

    public void j28() {
        STATIC_MAP.put("static:28", "value");
    }

    public String j29(String key) {
        return memberMap.get(key);
    }

    public String j30() {
        return memberMap.remove("member:30");
    }

    public String j31(String key) {
        return concurrentMap.computeIfAbsent(key, k -> k);
    }

    public boolean j32() {
        return memberList.add("list:32");
    }

    public boolean j33(String key) {
        return memberSet.contains(key);
    }

    public void j34() {
        memberCollection.clear();
    }

    public String j35() {
        Map<String, String> alias = memberMap;
        return alias.get("alias:35");
    }

    public Map<String, String> getMemberMap() {
        return memberMap;
    }

    public String j36() {
        return getMemberMap().get("getter:36");
    }

    public String j37() {
        Map<String, String> temp = new HashMap<>();
        return temp.get("temp:37");
    }

    public boolean j38() {
        Collection<String> temp = new ArrayList<>();
        return temp.add("temp:38");
    }

    public String j39(Map<String, String> input) {
        return input.get("input:39");
    }

    public String j40() {
        return handlers.get("handler:40");
    }

    public interface CustomerCache {
        String lookup(String key);
    }

    @Configuration
    public static class LocalConfig {
        @Bean("probeLocalManager")
        public ConcurrentMapCacheManager probeLocalManager() {
            return new ConcurrentMapCacheManager("users", "defaultUsers", "other");
        }
    }
}
