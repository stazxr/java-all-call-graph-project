package demo.lineage.service;

import cn.hutool.cache.Cache;
import cn.hutool.cache.CacheUtil;
import cn.hutool.cache.impl.*;
import demo.lineage.interfaces.enterprise.CacheBo;
import demo.lineage.interfaces.enterprise.RedisBo;
import org.springframework.stereotype.Service;

@Service
public class HutoolCacheScenarioService {
    private final TimedCache<String, String> timed = CacheUtil.newTimedCache(60000L);
    private final FIFOCache<String, String> fifo = CacheUtil.newFIFOCache(100);
    private final LFUCache<String, String> lfu = CacheUtil.newLFUCache(100);
    private final LRUCache<String, String> lru = CacheUtil.newLRUCache(100);
    private final WeakCache<String, String> weak = CacheUtil.newWeakCache(60000L);
    private final RedisScenarioService redis;
    private final MixedScenarioService mixed;

    public HutoolCacheScenarioService(RedisScenarioService redis, MixedScenarioService mixed) {
        this.redis = redis;
        this.mixed = mixed;
    }

    private void writeKey(String key, String value) {
        timed.put(key, value);
    }

    private String fixedKey() {
        return "hutool:return";
    }

    public void timedPut(CacheBo b) {
        timed.put("hutool:timed", b.getValue());
    }

    public void timedGet(CacheBo b) {
        timed.get("hutool:timed");
    }

    public void timedTtl(CacheBo b) {
        timed.put("hutool:ttl", b.getValue(), 5000L);
    }

    public void timedRefresh(CacheBo b) {
        timed.get("hutool:refresh", true);
    }

    public void timedRemove(CacheBo b) {
        timed.remove("hutool:remove");
    }

    public void timedContains(CacheBo b) {
        timed.containsKey("hutool:contains");
    }

    public void timedClear(CacheBo b) {
        timed.clear();
    }

    public void timedPrune(CacheBo b) {
        timed.prune();
    }

    public void timedSchedule(CacheBo b) {
        timed.schedulePrune(1000L);
        timed.cancelPruneSchedule();
    }

    public void fifo(CacheBo b) {
        fifo.put("hutool:fifo", b.getValue());
        fifo.get("hutool:fifo");
        fifo.remove("hutool:fifo");
    }

    public void lfu(CacheBo b) {
        lfu.put("hutool:lfu", b.getValue());
        lfu.get("hutool:lfu");
        lfu.remove("hutool:lfu");
    }

    public void lru(CacheBo b) {
        lru.put("hutool:lru", b.getValue());
        lru.get("hutool:lru");
        lru.remove("hutool:lru");
    }

    public void weak(CacheBo b) {
        weak.put("hutool:weak", b.getValue());
        weak.get("hutool:weak");
        weak.remove("hutool:weak");
    }

    public void interfaceRef(CacheBo b) {
        Cache<String, String> c = timed;
        c.put("hutool:interface", b.getValue());
        c.get("hutool:interface");
    }

    public void directConstructor(CacheBo b) {
        TimedCache<String, String> c = new TimedCache<>(60000L);
        c.put("hutool:new", b.getValue());
        c.get("hutool:new");
    }

    public void dynamicKey(CacheBo b) {
        timed.get(b.getKey());
    }

    public void concatKey(CacheBo b) {
        timed.put("hutool:order:" + b.getId(), b.getValue());
    }

    public void parameterKey(CacheBo b) {
        writeKey("hutool:parameter", b.getValue());
    }

    public void returnKey(CacheBo b) {
        timed.get(fixedKey());
    }

    public void supplierLoad(CacheBo b) {
        timed.get("hutool:loader", () -> b.getValue());
    }

    public void negative(CacheBo b) {
        java.util.Map<String, String> local = new java.util.HashMap<>();
        local.put("not-cache", b.getValue());
        local.get("not-cache");
    }

    public void mixedRedis(CacheBo b) {
        timed.put("hutool:mixed", b.getValue());
        RedisBo r = new RedisBo();
        r.setKey(b.getKey());
        r.setValue(b.getValue());
        redis.valueRead(r);
    }

    public void mixedAll(CacheBo b) {
        timed.get("hutool:all");
        mixed.mixedAll(b.getId(), "hutool-demo-topic", b.getKey(), b.getValue());
    }
}
