package demo.lineage.controller;

import demo.lineage.service.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/scenarios")
public class ScenarioController {
    private final ApiScenarioService api;
    private final MybatisScenarioService mybatis;
    private final JdbcScenarioService jdbc;
    private final FeignScenarioService feign;
    private final TdmqScenarioService tdmq;
    private final CacheScenarioService cache;
    private final CrsScenarioService crs;
    private final MixedScenarioService mixed;

    public ScenarioController(ApiScenarioService api, MybatisScenarioService mybatis,
                              JdbcScenarioService jdbc, FeignScenarioService feign, TdmqScenarioService tdmq,
                              CacheScenarioService cache, CrsScenarioService crs, MixedScenarioService mixed) {
        this.api = api;
        this.mybatis = mybatis;
        this.jdbc = jdbc;
        this.feign = feign;
        this.tdmq = tdmq;
        this.cache = cache;
        this.crs = crs;
        this.mixed = mixed;
    }

    @GetMapping("/api-only/{id}")
    public String apiOnly(@PathVariable Long id) {
        return api.apiOnly(id);
    }

    @GetMapping("/api-mybatis/{id}")
    public void apiMybatis(@PathVariable Long id) {
        api.apiToMybatis(id);
    }

    @GetMapping("/api-jdbc/{id}")
    public void apiJdbc(@PathVariable Long id) {
        api.apiToJdbc(id);
    }

    @GetMapping("/api-feign/{id}")
    public void apiFeign(@PathVariable Long id) {
        api.apiToFeign(id);
    }

    @PostMapping("/api-tdmq")
    public void apiTdmq(@RequestParam String topic, @RequestBody String payload) {
        api.apiToTdmq(topic, payload);
    }

    @PostMapping("/api-cache")
    public void apiCache(@RequestParam String key, @RequestBody String value) {
        api.apiToCache(key, value);
    }

    @PostMapping("/api-crs")
    public void apiCrs(@RequestParam String key, @RequestBody String value) {
        api.apiToCrs(key, value);
    }

    @GetMapping("/mybatis/read/{id}")
    public void mybatisRead(@PathVariable Long id) {
        mybatis.mybatisRead(id);
    }

    @PostMapping("/mybatis/write/{id}")
    public void mybatisWrite(@PathVariable Long id) {
        mybatis.mybatisWrite(id);
    }

    @DeleteMapping("/mybatis/{id}")
    public void mybatisDelete(@PathVariable Long id) {
        mybatis.mybatisDelete(id);
    }

    @PostMapping("/mybatis/batch")
    public void mybatisBatch() {
        mybatis.mybatisBatch(java.util.Collections.emptyList());
    }

    @GetMapping("/jdbc/read/{id}")
    public void jdbcRead(@PathVariable Long id) {
        jdbc.jdbcRead(id);
    }

    @PostMapping("/jdbc/statement")
    public void jdbcStatement() throws Exception {
        jdbc.jdbcStatement();
    }

    @PostMapping("/jdbc/prepared")
    public void jdbcPrepared(@RequestParam Long id, @RequestParam String name) throws Exception {
        jdbc.jdbcPrepared(id, name);
    }

    @PostMapping("/jdbc/batch")
    public void jdbcBatch() throws Exception {
        jdbc.jdbcBatch(java.util.Collections.singletonList("demo"));
    }

    @GetMapping("/feign/read/{id}")
    public void feignRead(@PathVariable Long id) {
        feign.feignRead(id);
    }

    @PostMapping("/feign/write")
    public void feignWrite(@RequestBody String body) {
        feign.feignWrite(body);
    }

    @PostMapping("/tdmq/send-static")
    public void tdmqStatic(@RequestBody String payload) throws Exception {
        tdmq.sendStatic(payload);
    }

    @PostMapping("/tdmq/send-dynamic")
    public void tdmqDynamic(@RequestParam String topic, @RequestBody String payload) {
        tdmq.sendDynamic(topic, payload);
    }

    @PostMapping("/tdmq/send-async")
    public void tdmqAsync(@RequestBody String payload) throws Exception {
        tdmq.sendAsync(payload);
    }

    @GetMapping("/tdmq/consume-static")
    public void tdmqConsume() throws Exception {
        tdmq.consumeStatic();
    }

    @PostMapping("/cache/write")
    public void cacheWrite(@RequestParam String key, @RequestBody String value) {
        cache.cacheWrite(key, value);
    }

    @GetMapping("/cache/read")
    public String cacheRead(@RequestParam String key) {
        return cache.cacheRead(key);
    }

    @DeleteMapping("/cache")
    public void cacheDelete(@RequestParam String key) {
        cache.cacheDelete(key);
    }

    @GetMapping("/crs/read")
    public void crsRead(@RequestParam String key) {
        crs.crsRead(key);
    }

    @PostMapping("/crs/write")
    public void crsWrite(@RequestParam String key, @RequestBody String value) {
        crs.crsWrite(key, value);
    }

    @DeleteMapping("/crs/delete")
    public void crsDelete(@RequestParam String key) {
        crs.crsDelete(key);
    }

    @GetMapping("/mixed/read/{id}")
    public void mixedRead(@PathVariable Long id, @RequestParam String key) {
        mixed.mixedRead(id, key);
    }

    @PostMapping("/mixed/write/{id}")
    public void mixedWrite(@PathVariable Long id, @RequestParam String key, @RequestBody String value) {
        mixed.mixedWrite(id, key, value);
    }

    @PostMapping("/mixed/all/{id}")
    public void mixedAll(@PathVariable Long id, @RequestParam String topic, @RequestParam String key, @RequestBody String payload) {
        mixed.mixedAll(id, topic, key, payload);
    }

    @GetMapping("/feign/cases/direct")
    public String feignCaseDirect() {
        return feign.direct();
    }

    @GetMapping("/feign/cases/fixedUrl")
    public String feignCaseFixedUrl() {
        return feign.fixedUrl();
    }

    @GetMapping("/feign/cases/configured")
    public String feignCaseConfigured() {
        return feign.configured();
    }

    @GetMapping("/feign/cases/requestMapping")
    public String feignCaseRequestMapping() {
        return feign.requestMapping();
    }

    @GetMapping("/feign/cases/valueAlias")
    public String feignCaseValueAlias() {
        return feign.valueAlias();
    }

    @GetMapping("/feign/cases/unresolved")
    public String feignCaseUnresolved() {
        return feign.unresolved();
    }

    @GetMapping("/feign/cases/defaultValue")
    public String feignCaseDefaultValue() {
        return feign.defaultValue();
    }

    @GetMapping("/feign/cases/missingApi")
    public String feignCaseMissingApi() {
        return feign.missingApi();
    }

    @GetMapping("/feign/cases/order-configured")
    public String feignCaseOrderConfigured() {
        return feign.orderConfigured("1");
    }

    @GetMapping("/feign/cases/gateway-user")
    public String feignCaseGatewayUser() {
        return feign.gatewayUser(1L);
    }

    @GetMapping("/feign/cases/multi-client")
    public void feignCaseMultiClient() {
        feign.multiClient(1L);
    }

    @PostMapping("/feign/cases/all-resources")
    public void feignCaseAllResources(@RequestParam Long id, @RequestParam String topic,
                                      @RequestParam String key, @RequestBody String payload) {
        mixed.feignAllResources(id, topic, key, payload);
    }
}
