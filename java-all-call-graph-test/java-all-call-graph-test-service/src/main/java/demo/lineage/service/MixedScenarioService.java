package demo.lineage.service;

import org.springframework.stereotype.Service;

@Service
public class MixedScenarioService {
    private final MybatisScenarioService mybatis;
    private final JdbcScenarioService jdbc;
    private final FeignScenarioService feign;
    private final TdmqScenarioService tdmq;
    private final CacheScenarioService cache;
    private final CrsScenarioService crs;

    public MixedScenarioService(MybatisScenarioService mybatis, JdbcScenarioService jdbc,
                                FeignScenarioService feign, TdmqScenarioService tdmq,
                                CacheScenarioService cache, CrsScenarioService crs) {
        this.mybatis = mybatis;
        this.jdbc = jdbc;
        this.feign = feign;
        this.tdmq = tdmq;
        this.cache = cache;
        this.crs = crs;
    }

    public void mixedRead(Long id, String key) {
        mybatis.mybatisRead(id);
        jdbc.jdbcRead(id);
        feign.feignRead(id);
        cache.cacheRead(key);
        crs.crsRead(key);
    }

    public void mixedWrite(Long id, String key, String value) {
        mybatis.mybatisWrite(id);
        cache.cacheWrite(key, value);
        crs.crsWrite(key, value);
        feign.feignWrite(value);
    }

    public void mixedAsync(String topic, String payload) {
        tdmq.sendDynamic(topic, payload);
        cache.cacheWrite(topic, payload);
    }

    public void mixedAll(Long id, String topic, String key, String payload) {
        mixedRead(id, key);
        mixedWrite(id, key, payload);
        mixedAsync(topic, payload);
    }

    public void feignAllResources(Long id, String topic, String key, String payload) {
        feign.multiClient(id);
        mybatis.mybatisRead(id);
        jdbc.jdbcRead(id);
        tdmq.sendDynamic(topic, payload);
        cache.cacheWrite(key, payload);
        crs.crsWrite(key, payload);
    }
}
