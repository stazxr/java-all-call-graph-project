package demo.lineage.service;

import demo.lineage.interfaces.enterprise.RedisBo;
import org.springframework.data.redis.core.*;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class RedisScenarioService {
    private final RedisTemplate<String, Object> redis;
    private final StringRedisTemplate strings;
    private final CrsScenarioService mock;
    private final MybatisScenarioService mybatis;
    private final JdbcScenarioService jdbc;
    private final FeignScenarioService feign;
    private final TdmqScenarioService tdmq;
    private final CacheScenarioService cache;

    public RedisScenarioService(RedisTemplate<String, Object> redis, StringRedisTemplate strings, CrsScenarioService mock, MybatisScenarioService mybatis, JdbcScenarioService jdbc, FeignScenarioService feign, TdmqScenarioService tdmq, CacheScenarioService cache) {
        this.redis = redis;
        this.strings = strings;
        this.mock = mock;
        this.mybatis = mybatis;
        this.jdbc = jdbc;
        this.feign = feign;
        this.tdmq = tdmq;
        this.cache = cache;
    }

    public void valueRead(RedisBo b) {
        redis.opsForValue().get("redis:order");
    }

    public void valueWrite(RedisBo b) {
        redis.opsForValue().set("redis:order", b.getValue());
    }

    public void valueConditional(RedisBo b) {
        redis.opsForValue().setIfAbsent("redis:lock", b.getValue(), 30, TimeUnit.SECONDS);
    }

    public void valueBatch(RedisBo b) {
        redis.opsForValue().multiGet(Arrays.asList("redis:a", "redis:b"));
        redis.opsForValue().multiSet(Collections.<String, Object>singletonMap("redis:a", b.getValue()));
    }

    public void counter(RedisBo b) {
        strings.opsForValue().increment("redis:counter");
        strings.opsForValue().decrement("redis:counter");
    }

    public void hashRead(RedisBo b) {
        redis.opsForHash().get("redis:hash", "field");
    }

    public void hashWrite(RedisBo b) {
        redis.opsForHash().put("redis:hash", "field", b.getValue());
        redis.opsForHash().putAll("redis:hash", Collections.singletonMap("field", b.getValue()));
    }

    public void hashDelete(RedisBo b) {
        redis.opsForHash().delete("redis:hash", "field");
    }

    public void listWrite(RedisBo b) {
        strings.opsForList().leftPush("redis:list", b.getValue());
        strings.opsForList().rightPush("redis:list", b.getValue());
    }

    public void listRead(RedisBo b) {
        strings.opsForList().range("redis:list", 0, -1);
    }

    public void listPop(RedisBo b) {
        strings.opsForList().leftPop("redis:list");
        strings.opsForList().rightPop("redis:list");
    }

    public void setOps(RedisBo b) {
        strings.opsForSet().add("redis:set", b.getValue());
        strings.opsForSet().members("redis:set");
        strings.opsForSet().remove("redis:set", b.getValue());
    }

    public void zsetOps(RedisBo b) {
        strings.opsForZSet().add("redis:zset", b.getValue(), 1.0);
        strings.opsForZSet().range("redis:zset", 0, -1);
        strings.opsForZSet().remove("redis:zset", b.getValue());
    }

    public void keyDelete(RedisBo b) {
        redis.delete("redis:delete");
        strings.unlink("redis:unlink");
    }

    public void keyTtl(RedisBo b) {
        strings.hasKey("redis:ttl");
        strings.expire("redis:ttl", 30, TimeUnit.SECONDS);
        strings.getExpire("redis:ttl");
        strings.persist("redis:ttl");
    }

    public void stringReadWrite(RedisBo b) {
        strings.opsForValue().set("redis:string", b.getValue());
        strings.opsForValue().get("redis:string");
    }

    public void dynamicKey(RedisBo b) {
        strings.opsForValue().get(b.getKey());
    }

    public void concatKey(RedisBo b) {
        strings.opsForValue().get("redis:order:" + b.getId());
    }

    public void parameterKey(RedisBo b) {
        readKey("redis:parameter");
    }

    public void returnKey(RedisBo b) {
        strings.opsForValue().get(fixedKey());
    }

    public void splitChain(RedisBo b) {
        ValueOperations<String, Object> ops = redis.opsForValue();
        ops.set("redis:split", b.getValue());
        ops.get("redis:split");
    }

    public void boundKey(RedisBo b) {
        BoundValueOperations<String, String> ops = strings.boundValueOps("redis:bound");
        ops.set(b.getValue());
        ops.get();
    }

    public void negative(RedisBo b) {
        Map<String, String> map = new HashMap<>();
        map.put("local", b.getValue());
        map.get("local");
    }

    public void mixedClients(RedisBo b) {
        mock.crsWrite("redis:mock", b.getValue());
        redis.opsForValue().set("redis:mixed", b.getValue());
        strings.opsForValue().get("redis:mixed");
    }

    public void mixedAll(RedisBo b) {
        mybatis.mybatisRead(b.getId());
        jdbc.jdbcRead(b.getId());
        feign.feignRead(b.getId());
        tdmq.sendDynamic("redis-order-topic", b.getValue());
        cache.cacheWrite("local-order", b.getValue());
        mixedClients(b);
    }

    private void readKey(String key) {
        strings.opsForValue().get(key);
    }

    private String fixedKey() {
        return "redis:return";
    }
}
