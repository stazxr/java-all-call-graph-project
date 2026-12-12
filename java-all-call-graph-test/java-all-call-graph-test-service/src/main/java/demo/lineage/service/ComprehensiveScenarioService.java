package demo.lineage.service;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.mapper.UserRecord;

import java.util.*;

import org.springframework.stereotype.Service;

@Service
public class ComprehensiveScenarioService {
    private final MybatisScenarioService mb;
    private final JdbcScenarioService jdbc;
    private final EnterpriseOrderService order;
    private final FeignScenarioService feign;
    private final EnterpriseTdmqService mq;
    private final TdmqScenarioService pulsar;
    private final CacheScenarioService cache;
    private final HutoolCacheScenarioService hutool;
    private final RedisScenarioService redis;
    private final CrsScenarioService crs;

    public ComprehensiveScenarioService(MybatisScenarioService mb, JdbcScenarioService jdbc, EnterpriseOrderService order, FeignScenarioService feign, EnterpriseTdmqService mq, TdmqScenarioService pulsar, CacheScenarioService cache, HutoolCacheScenarioService hutool, RedisScenarioService redis, CrsScenarioService crs) {
        this.mb = mb;
        this.jdbc = jdbc;
        this.order = order;
        this.feign = feign;
        this.mq = mq;
        this.pulsar = pulsar;
        this.cache = cache;
        this.hutool = hutool;
        this.redis = redis;
        this.crs = crs;
    }

    public void query(Request<OrderBo> r) {
        mb.mybatisRead(r.getBody().getId());
        jdbc.jdbcRead(r.getBody().getId());
        order.queryOrder(r);
        cache.cacheRead("mix:order");
        hutool.timedGet(cacheBo(r));
        redis.valueRead(redisBo(r));
        crs.crsRead("mix:order");
    }

    public void create(Request<OrderBo> r) throws Exception {
        mb.mybatisWrite(r.getBody().getId());
        jdbc.jdbcStatement();
        order.getOrder(r);
        mq.send01(mqBo(r));
        mq.send19(mqBo(r));
        cache.cacheWrite("mix:order", r.getBody().getPayload());
        hutool.timedPut(cacheBo(r));
        redis.mixedClients(redisBo(r));
    }

    public void batch(Request<List<OrderBo>> r) throws Exception {
        List<UserRecord> users = new ArrayList<>();
        List<String> names = new ArrayList<>();
        for (OrderBo b : r.getBody()) {
            UserRecord u = new UserRecord();
            u.setId(b.getId());
            u.setUserName(b.getPayload());
            users.add(u);
            names.add(b.getPayload());
            Request<OrderBo> one = new Request<>();
            one.setBody(b);
            one.setRequestHeader(r.getRequestHeader());
            mb.mybatisRead(b.getId());
            mq.send07(mqBo(one));
            hutool.timedPut(cacheBo(one));
            redis.valueWrite(redisBo(one));
        }
        mb.mybatisBatch(users);
        jdbc.jdbcBatch(names);
        order.batchResponse(r);
    }

    public void gateway(Request<OrderBo> r) {
        order.gateway(r);
        order.configured(r);
        feign.fixedUrl();
        feign.configured();
        mb.mybatisRead(r.getBody().getId());
        redis.stringReadWrite(redisBo(r));
    }

    public void consume(Request<OrderBo> r) {
        mb.mybatisRead(r.getBody().getId());
        jdbc.jdbcRead(r.getBody().getId());
        order.gateway(r);
        mq.send13(mqBo(r));
        hutool.timedPut(cacheBo(r));
        redis.mixedClients(redisBo(r));
    }

    public void branches(Request<OrderBo> r) {
        if (r.getBody().getId() > 0) {
            mb.mybatisRead(r.getBody().getId());
            order.getOrder(r);
            redis.valueRead(redisBo(r));
        } else {
            mb.mybatisDelete(r.getBody().getId());
            order.gateway(r);
            redis.keyDelete(redisBo(r));
        }
        mb.mybatisRead(r.getBody().getId());
        order.getOrder(r);
        order.getOrder(r);
        hutool.timedGet(cacheBo(r));
        mq.dynamic(mqBo(r));
        Map<String, String> local = new HashMap<>();
        local.put("not-cache", "x");
    }

    public void deep(Request<OrderBo> r) {
        level1(r);
    }

    private void level1(Request<OrderBo> r) {
        level2(r);
    }

    private void level2(Request<OrderBo> r) {
        level3(r);
    }

    private void level3(Request<OrderBo> r) {
        query(r);
        order.forward(r);
        mq.relay(mqBo(r));
    }

    public void all(Request<OrderBo> r) throws Exception {
        query(r);
        create(r);
        gateway(r);
        deep(r);
        jdbc.jdbcPrepared(r.getBody().getId(), r.getBody().getPayload());
        pulsar.sendStatic(r.getBody().getPayload());
        pulsar.sendAsync(r.getBody().getPayload());
        mq.send04(mqBo(r));
        mq.send07(mqBo(r));
        mq.send13(mqBo(r));
        mq.dynamic(mqBo(r));
        hutool.fifo(cacheBo(r));
        hutool.lfu(cacheBo(r));
        hutool.lru(cacheBo(r));
        hutool.weak(cacheBo(r));
        hutool.interfaceRef(cacheBo(r));
        cache.cacheDelete("mix:order");
        redis.hashWrite(redisBo(r));
        redis.listWrite(redisBo(r));
        redis.setOps(redisBo(r));
        redis.zsetOps(redisBo(r));
        redis.boundKey(redisBo(r));
        crs.crsDelete("mix:order");
        new DemoFtpClient().upload("/demo/orders.csv");
    }

    private CacheBo cacheBo(Request<OrderBo> r) {
        CacheBo b = new CacheBo();
        b.setId(r.getBody().getId());
        b.setKey("mix:order");
        b.setValue(r.getBody().getPayload());
        return b;
    }

    private RedisBo redisBo(Request<OrderBo> r) {
        RedisBo b = new RedisBo();
        b.setId(r.getBody().getId());
        b.setKey("mix:order");
        b.setValue(r.getBody().getPayload());
        return b;
    }

    private TdmqBo mqBo(Request<OrderBo> r) {
        TdmqBo b = new TdmqBo();
        b.id = r.getBody().getId();
        b.payload = r.getBody().getPayload();
        b.topic = r.getBody().getPayload();
        return b;
    }
}
