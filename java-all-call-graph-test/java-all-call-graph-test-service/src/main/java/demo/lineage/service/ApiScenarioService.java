package demo.lineage.service;

import org.springframework.stereotype.Service;

@Service
public class ApiScenarioService {
    private final MybatisScenarioService mybatis;
    private final JdbcScenarioService jdbc;
    private final FeignScenarioService feign;
    private final TdmqScenarioService tdmq;
    private final CacheScenarioService cache;
    private final CrsScenarioService crs;

    public ApiScenarioService(MybatisScenarioService mybatis, JdbcScenarioService jdbc,
                              FeignScenarioService feign, TdmqScenarioService tdmq,
                              CacheScenarioService cache, CrsScenarioService crs) {
        this.mybatis = mybatis;
        this.jdbc = jdbc;
        this.feign = feign;
        this.tdmq = tdmq;
        this.cache = cache;
        this.crs = crs;
    }

    public String apiOnly(Long id) {
        return "api:" + id;
    }

    public void apiToMybatis(Long id) {
        mybatis.mybatisRead(id);
    }

    public void apiToJdbc(Long id) {
        jdbc.jdbcRead(id);
    }

    public void apiToFeign(Long id) {
        feign.feignRead(id);
    }

    public void apiToTdmq(String topic, String payload) {
        tdmq.sendDynamic(topic, payload);
    }

    public void apiToCache(String key, String value) {
        cache.cacheWrite(key, value);
    }

    public void apiToCrs(String key, String value) {
        crs.crsWrite(key, value);
    }

    public void allMixed(Long id, String topic, String key, String value) {
        mybatis.mybatisRead(id);
        jdbc.jdbcRead(id);
        feign.feignRead(id);
        tdmq.sendDynamic(topic, value);
        cache.cacheWrite(key, value);
        crs.crsWrite(key, value);
    }
}
