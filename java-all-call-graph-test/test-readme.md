# 全场景测试手册（test-readme）

## 1. 测试目标与约束

本 Demo 是为静态字节码血缘分析准备的 Spring Boot 多模块工程。测试时扫描编译后的 `bootstrap/target` 可执行 JAR，或 Maven
reactor 中各模块生成的 JAR（按当前分析器的 JAR 输入能力选择）。建议先使用 `bootstrap/target/java-all-call-graph-test.jar`

本项目的资源规则文件只用于当前 Demo 中自定义 CRS mock 方法和 Pulsar SDK 方法的规则匹配。规则命中不等于运行时真实资源投递。

**不要为了产生调用图而通过 HTTP 执行所有测试接口。** 静态扫描器应分析编译字节码。部分接口会访问数据库、Feign 目标服务或
Pulsar Broker；这些外部服务并非默认启动。

## 2. 工程模块和职责

| 模块                                    | 职责                                           |
|---------------------------------------|----------------------------------------------|
| `java-all-call-graph-test-bootstrap`  | Spring Boot 启动类、配置、H2 初始化、Feign 启用、Mapper 扫描 |
| `java-all-call-graph-test-controller` | REST API 入口，形成 Controller → Service 链路       |
| `java-all-call-graph-test-service`    | 单一资源、混合资源及参数传递场景                             |
| `java-all-call-graph-test-mapper`     | MyBatis Mapper 接口、Provider、POJO              |
| `java-all-call-graph-test-interfaces` | Feign 客户端接口声明，模拟下游服务 API                     |

依赖方向：`bootstrap → controller → service → mapper/interfaces`；`mapper → xml`。

## 3. 构建与启动

环境：JDK 8+（建议 JDK 8 或 11）、Maven 3.8+。

在项目根目录：

```bash
mvn clean package -DskipTests
```

只构建启动模块：

```bash
mvn -pl java-all-call-graph-test-bootstrap -am clean package -DskipTests
```

启动：

```bash
java -jar java-all-call-graph-test-bootstrap/target/java-all-call-graph-test.jar
```

默认端口：`18080`。健康检查：

```text
GET http://127.0.0.1:18080/actuator/health
```

注意：Pulsar 默认关闭（`demo.pulsar.enabled=false`），且服务中的客户端注入为可选，避免没有 Broker 时影响 Spring Boot
启动。只有启用真实 Pulsar 连接时才设置 `demo.pulsar.enabled=true`。Feign 的 URL 指向本地占位地址，扫描不要求真实下游服务在线。

## 4. 配置规则

将 `config/lineage-resource-rules.json` 复制到血缘工具当前项目配置目录：

```text
project_conf/<项目ID>/lineage-resource-rules.json
```

本文件包含：

- CRS：`MockCrsClient.get/put/delete` 精确签名规则。
- TDMQ：Pulsar `ProducerBuilder.topic`、`ConsumerBuilder.topic`、`ConsumerBuilder.subscriptionName` 精确签名规则。

`resourceArg` 使用 1-based 参数位置：`1` 表示第一个方法参数。

`lineage-resource-rules-class-method.example.json` 演示不填 `signature` 的 CLASS_METHOD 模式，按 owner + method
覆盖全部重载。正式使用前，应确认你当前规则加载器对无 signature 规则的匹配语义与此一致。

## 5. 测试案例总表

测试方法表达式统一格式：

```text
完整类名:方法名
```

重载方法必须从候选签名中选择完整签名。

### A. API 单一场景

| ID     | Controller 方法                                           | 预期                                                         |
|--------|---------------------------------------------------------|------------------------------------------------------------|
| API-01 | `demo.lineage.controller.ScenarioController:apiOnly`    | Controller/API 节点，无下游资源                                    |
| API-02 | `demo.lineage.controller.ScenarioController:apiMybatis` | API → ApiScenarioService → MybatisScenarioService → Mapper |
| API-03 | `demo.lineage.controller.ScenarioController:apiJdbc`    | API → JDBC                                                 |
| API-04 | `demo.lineage.controller.ScenarioController:apiFeign`   | API → Feign Client                                         |
| API-05 | `demo.lineage.controller.ScenarioController:apiTdmq`    | API → TDMQ Topic 规则命中                                      |
| API-06 | `demo.lineage.controller.ScenarioController:apiCache`   | API → JVM Cache 写操作                                        |
| API-07 | `demo.lineage.controller.ScenarioController:apiCrs`     | API → CRS WRITE                                            |

### B. MyBatis 单一场景

| ID    | 查询方法                                                         | 预期                            |
|-------|--------------------------------------------------------------|-------------------------------|
| MB-01 | `demo.lineage.service.MybatisScenarioService:mybatisRead`    | Mapper 注解、XML SELECT          |
| MB-02 | `demo.lineage.service.MybatisScenarioService:mybatisWrite`   | INSERT / UPDATE               |
| MB-03 | `demo.lineage.service.MybatisScenarioService:mybatisDelete`  | DELETE                        |
| MB-04 | `demo.lineage.service.MybatisScenarioService:mybatisBatch`   | XML batchInsert / batchUpdate |
| MB-05 | `demo.lineage.service.MybatisScenarioService:mybatisDynamic` | 动态 where/if SQL               |
| MB-06 | `demo.lineage.mapper.UserMapper:selectByProvider`            | SelectProvider SQL            |
| MB-07 | `demo.lineage.mapper.UserMapper:selectAnnotation`            | 注解 SQL                        |
| MB-08 | `demo.lineage.mapper.OrderMapper:findByCondition`            | OrderMapper XML 动态 SQL        |

### C. JDBC 单一场景

| ID      | 查询方法                                                     | 预期                        |
|---------|----------------------------------------------------------|---------------------------|
| JDBC-01 | `demo.lineage.service.JdbcScenarioService:jdbcRead`      | JdbcTemplate 常量/参数化 SQL   |
| JDBC-02 | `demo.lineage.service.JdbcScenarioService:jdbcStatement` | Statement SELECT / UPDATE |
| JDBC-03 | `demo.lineage.service.JdbcScenarioService:jdbcPrepared`  | PreparedStatement + 参数绑定  |
| JDBC-04 | `demo.lineage.service.JdbcScenarioService:jdbcCallable`  | CallableStatement 存储过程    |
| JDBC-05 | `demo.lineage.service.JdbcScenarioService:jdbcBatch`     | addBatch / executeBatch   |
| JDBC-06 | `demo.lineage.service.JdbcScenarioService:jdbcDynamic`   | 动态表名和 SQL，L2 不应伪造动态真实值    |

### D. Feign 单一场景

| ID       | 查询方法                                                    | 预期                                 |
|----------|---------------------------------------------------------|------------------------------------|
| FEIGN-01 | `demo.lineage.service.FeignScenarioService:feignRead`   | E00301GW0001 GET、E00301ORDER1 POST |
| FEIGN-02 | `demo.lineage.service.FeignScenarioService:feignWrite`  | POST 调用                            |
| FEIGN-03 | `demo.lineage.service.FeignScenarioService:feignUpdate` | PUT 调用                             |
| FEIGN-04 | `demo.lineage.service.FeignScenarioService:feignDelete` | DELETE 调用                          |
| FEIGN-05 | `demo.lineage.service.FeignScenarioService:feignHealth` | inventory-service GET（非企业编码边界）     |

Feign 接口声明位于 `interfaces` 模块，验证接口方法注解是否能被扫描器读取。

### E. TDMQ / Pulsar 单一场景

| ID    | 查询方法                                                      | 预期                                |
|-------|-----------------------------------------------------------|-----------------------------------|
| MQ-01 | `demo.lineage.service.TdmqScenarioService:sendStatic`     | ProducerBuilder.topic 常量 Topic    |
| MQ-02 | `demo.lineage.service.TdmqScenarioService:sendDynamic`    | L1 TDMQ 命中；动态 Topic 允许 L2 未解析     |
| MQ-03 | `demo.lineage.service.TdmqScenarioService:sendAsync`      | 异步 sendAsync 调用链                  |
| MQ-04 | `demo.lineage.service.TdmqScenarioService:consumeStatic`  | Consumer topic + subscriptionName |
| MQ-05 | `demo.lineage.service.TdmqScenarioService:consumeDynamic` | 动态 topic/subscription，不能伪造常量      |

### F. JVM Cache 单一场景

| ID       | 查询方法                                                         | 预期                                          |
|----------|--------------------------------------------------------------|---------------------------------------------|
| CACHE-01 | `demo.lineage.service.CacheScenarioService:cacheWrite`       | Caffeine、Guava、Hutool、ConcurrentHashMap PUT |
| CACHE-02 | `demo.lineage.service.CacheScenarioService:cacheRead`        | 多种缓存 GET                                    |
| CACHE-03 | `demo.lineage.service.CacheScenarioService:cacheDelete`      | invalidate/remove                           |
| CACHE-04 | `demo.lineage.service.CacheScenarioService:cacheClear`       | invalidateAll/clear                         |
| CACHE-05 | `demo.lineage.service.CacheScenarioService:springCacheRead`  | @Cacheable                                  |
| CACHE-06 | `demo.lineage.service.CacheScenarioService:springCacheClear` | @CacheEvict                                 |

### G. CRS 单一场景

| ID     | 查询方法                                                | 预期                    |
|--------|-----------------------------------------------------|-----------------------|
| CRS-01 | `demo.lineage.service.CrsScenarioService:crsRead`   | CRS READ              |
| CRS-02 | `demo.lineage.service.CrsScenarioService:crsWrite`  | CRS WRITE             |
| CRS-03 | `demo.lineage.service.CrsScenarioService:crsDelete` | CRS DELETE            |
| CRS-04 | `demo.lineage.service.CrsScenarioService:crsMixed`  | READ → WRITE → DELETE |

### H. 混合场景

| ID     | 查询方法                                                   | 预期                                                                                         |
|--------|--------------------------------------------------------|--------------------------------------------------------------------------------------------|
| MIX-01 | `demo.lineage.service.ApiScenarioService:allMixed`     | 单一业务方法关联 MyBatis/JDBC/Feign/TDMQ/Cache/CRS                                                 |
| MIX-02 | `demo.lineage.service.MixedScenarioService:mixedRead`  | MyBatis + JDB`demo.lineage.controller.ComprehensiveScenarioController:Feign` + Cache + CRS |
| MIX-03 | `demo.lineage.service.MixedScenarioService:mixedWrite` | MyBatis 写 + Cache 写 + CRS 写 + Feign POST                                                   |
| MIX-04 | `demo.lineage.service.MixedScenarioService:mixedAsync` | TDMQ 动态 Topic + Cache                                                                      |
| MIX-05 | `demo.lineage.service.MixedScenarioService:mixedAll`   | 多层方法调用，覆盖全部资源类别                                                                            |

### I. Controller 全链路

从以下入口逐一查询，确认 Controller → Service → Mapper/Feign/SDK/Cache/CRS：

- `demo.lineage.controller.ScenarioController:apiMybatis`
- `demo.lineage.controller.ScenarioController:apiJdbc`
- `demo.lineage.controller.ScenarioController:apiFeign`
- `demo.lineage.controller.ScenarioController:apiTdmq`
- `demo.lineage.controller.ScenarioController:apiCache`
- `demo.lineage.controller.ScenarioController:apiCrs`
- `demo.lineage.controller.ScenarioController:mixedAll`

### J. 重载、参数传递和边界

当前基线工程包含动态参数与常量两种情况；如需专门验证重载，可在 `CrsScenarioService` 或 `TdmqScenarioService` 增加同名不同参数
Probe，并分别用 FULL_SIGNATURE 与 CLASS_METHOD 规则验收。

必须检查：

1. 静态常量能否提取资源名称。
2. 方法参数传递是否能追踪。
3. 方法返回值传递是否能追踪。
4. 多个资源是否错误合并。
5. 动态变量是否只保留 L1 而将 L2 标记未解析。
6. 项目 A 的 JSON 规则是否会污染项目 B。
7. 同一方法是否被重复计数。
8. CSV/JSON 与图中证据是否一致。

## 6. 推荐执行顺序

1. 先扫描 `demo.lineage.controller.ScenarioController:apiOnly`，验证 API 入口识别。
2. 扫描 MB-01、JDBC-02，确认 SQL 基础链路。
3. 扫描 FEIGN-01，确认 interface 模块 Feign 注解解析。
4. 扫描 CACHE-01、CACHE-05，确认缓存识别。
5. 放入规则 JSON 后扫描 CRS-01、MQ-01。
6. 扫描 MIX-01 到 MIX-05。
7. 最后从 Controller 入口验证全链路和页面汇总/导出。

深度建议先设为 15；出现超大链路时先缩小到 8～10 定位问题。

## 7. 结果记录模板

每个案例都记录：

| 字段      | 内容                                        |
|---------|-------------------------------------------|
| Case ID | 例如 MQ-01                                  |
| 目标方法    | 完整类名:方法名                                  |
| 预期资源类型  | TDMQ                                      |
| 预期资源名称  | persistent://public/default/order-created |
| 预期操作    | PRODUCER_TOPIC / SEND                     |
| 实际结果    | 填写扫描结果                                    |
| L1      | 命中/未命中                                    |
| L2      | 已解析/未解析                                   |
| 误报/漏报   | 描述                                        |
| 原始 JSON | 保存文件名                                     |
| 备注      | 规则、深度、项目 ID                               |

## 8. 已知边界

- 本 Demo 的 TDMQ 调用是 Pulsar Java Client API 静态调用样本；默认不连接 Broker。
- CRS 是自定义 Mock Client，用于验证项目规则匹配，不代表某个云厂商 CRS SDK 的真实 API。
- Feign 下游服务不需要启动；实际 HTTP 调用不是静态扫描验收前提。
- JDBC / MyBatis 接口的部分测试端点可能修改 H2 内存库；测试时应注意初始化和数据状态。
- `jdbcDynamic` 的动态 SQL 不应期望静态分析恢复运行时最终 SQL。
- Cache Key 来自参数时只能按静态数据流能力提取，不能声称获得运行时真实 Key。
- 本 Demo 用于调用图和资源识别验收，不是生产业务应用。

## 9. 企业 Feign 专项验收（新增）

静态扫描即可，不要求启动。`application.yml` 为配置解析输入；如果工具不支持配置解析，应保留原始占位符并标记未解析，不得伪造值。以下为目标验收值，不代表当前工具已实现。服务编码与
API 应用编码独立提取；前六位组件、后六位服务，后六位 GW 开头为网关。缺失 contextId 表示未显式声明，不推断运行时 Bean ID。

查询前缀 `demo.lineage.service.FeignScenarioService:`，每行方法也有 Controller 入口 `feignCase` + 首字母大写的方法名。

| ID       | Service 方法                                                  | 服务编码         | API Name                                   | HTTP           | URI                 | contextId           | URL                    |
|----------|-------------------------------------------------------------|--------------|--------------------------------------------|----------------|---------------------|---------------------|------------------------|
| FEIGN-06 | `demo.lineage.service.FeignScenarioService:direct`          | E00301PAY000 | E00301PAY000.query                         | GET            | /pay/query          | —                   | —                      |
| FEIGN-07 | `demo.lineage.service.FeignScenarioService:fixedUrl`        | E00302INV000 | E00302INV000.reserve                       | POST           | /reserve            | —                   | http://127.0.0.1:19094 |
| FEIGN-08 | `demo.lineage.service.FeignScenarioService:configured`      | E00303GW0002 | E00303STOCK0.adjust                        | PATCH          | /stock/v2/adjust    | CustomFeignClient   | http://127.0.0.1:19096 |
| FEIGN-09 | `demo.lineage.service.FeignScenarioService:requestMapping`  | E00303GW0002 | E00303STOCK0.query                         | GET            | /query              | CustomFeignClient   | http://127.0.0.1:19096 |
| FEIGN-10 | `demo.lineage.service.FeignScenarioService:valueAlias`      | E00303GW0002 | E00303STOCK0.alias                         | GET            | /alias              | CustomFeignClient   | http://127.0.0.1:19096 |
| FEIGN-11 | `demo.lineage.service.FeignScenarioService:unresolved`      | 未解析          | E00301PAY000.unknown                       | GET            | 未解析                 | BoundaryFeignClient | —                      |
| FEIGN-12 | `demo.lineage.service.FeignScenarioService:defaultValue`    | E00301PAY000 | E00301PAY000.defaultQuery                  | GET            | /default            | DefaultFeignClient  | —                      |
| FEIGN-13 | `demo.lineage.service.FeignScenarioService:missingApi`      | E00301PAY000 | 缺失                                         | GET            | /no-api-name        | DefaultFeignClient  | —                      |
| FEIGN-14 | `demo.lineage.service.FeignScenarioService:orderConfigured` | E00301ORDER1 | E00301ORDER0.getOrder                      | POST           | /order/v1/getOrders | OrderFeignClient    | —                      |
| FEIGN-15 | `demo.lineage.service.FeignScenarioService:gatewayUser`     | E00301GW0001 | E00302USER00.getUser                       | GET            | /user/{id}          | UserFeignClient     | —                      |
| FEIGN-16 | `demo.lineage.service.FeignScenarioService:multiClient`     | 三个目标         | gatewayUser + orderConfigured + configured | GET/POST/PATCH | 分别保留                | 分别保留                | 分别保留                   |

FEIGN-17：`demo.lineage.service.MixedScenarioService:feignAllResources`（Controller
`demo.lineage.controller.ScenarioController:feignCaseAllResources`），预期 FEIGN + MyBatis + JDB
`demo.lineage.controller.ComprehensiveScenarioController:TDMQ` + JVM_CACHE + CRS。原有 FEIGN-01～05 继续执行；FEIGN-02 的
order createOrder 为 POST /getOrders，FEIGN-03/04 为网关 PUT/DELETE。FEIGN-05 保留普通非12位服务名与无 API Name 的负向编码样本。

配置对照：删除 order.name 后预期 E00301ORDER0；删除 order.urlPrefix 后预期 /v1/getOrders；删除 custom.url
后预期 http://127.0.0.1:19095。每次修改后重新扫描，恢复配置再执行下一组。missing 配置故意不存在；禁止将占位符当作已解析服务编码。默认值用例与覆盖用例分别验收。所有
API Name 按第一个点分割应用编码与 API Code；网关目标不能替代 API 应用编码。

## 10. DEMO-FEIGN-02 企架报文专项

新增模拟报文位于 interfaces.enterprise，非真实企架 SDK。旧案例不变。所有入口完整类名
`demo.lineage.controller.EnterpriseOrderController`，POST `/enterprise/v1/<方法名>`，API Name `E00301JACGDE.<方法名>`。

| ID     | 方法                                                                | 请求泛型                     | 响应泛型                      | 预期下游                                                                                                           |
|--------|-------------------------------------------------------------------|--------------------------|---------------------------|----------------------------------------------------------------------------------------------------------------|
| ENT-01 | `demo.lineage.controller.EnterpriseOrderController:local`         | `Request<OrderBo>`       | `Response<VoidVo>`        | 无 FEIGN                                                                                                        |
| ENT-02 | `demo.lineage.controller.EnterpriseOrderController:getOrder`      | `Request<OrderBo>`       | `Response<VoidVo>`        | order.getOrder                                                                                                 |
| ENT-03 | `demo.lineage.controller.EnterpriseOrderController:voidResponse`  | `Request<OrderBo>`       | `Response<VoidVo>`        | order.getOrder                                                                                                 |
| ENT-04 | `demo.lineage.controller.EnterpriseOrderController:queryOrder`    | `Request<OrderBo>`       | `Response<OrderVo>`       | order.queryOrder                                                                                               |
| ENT-05 | `demo.lineage.controller.EnterpriseOrderController:repack`        | `Request<OrderBo>`       | `Response<VoidVo>`        | order.getOrder                                                                                                 |
| ENT-06 | `demo.lineage.controller.EnterpriseOrderController:header`        | `Request<OrderBo>`       | `Response<VoidVo>`        | order.getOrder                                                                                                 |
| ENT-07 | `demo.lineage.controller.EnterpriseOrderController:param`         | `Request<OrderBo>`       | `Response<VoidVo>`        | order.getOrder                                                                                                 |
| ENT-08 | `demo.lineage.controller.EnterpriseOrderController:batchRequest`  | `Request<List<OrderBo>>` | `Response<VoidVo>`        | order.batchOrder                                                                                               |
| ENT-09 | `demo.lineage.controller.EnterpriseOrderController:batchResponse` | `Request<List<OrderBo>>` | `Response<List<OrderVo>>` | order.batchOrder                                                                                               |
| ENT-10 | `demo.lineage.controller.EnterpriseOrderController:forward`       | `Request<OrderBo>`       | `Response<VoidVo>`        | relay.forward → order.getOrder                                                                                 |
| ENT-11 | `demo.lineage.controller.EnterpriseOrderController:overload`      | `Request<OrderBo>`       | `Response<VoidVo>`        | dispatch(Request,String) → order.getOrder；不应命中 gateway                                                         |
| ENT-12 | `demo.lineage.controller.EnterpriseOrderController:gateway`       | `Request<OrderBo>`       | `Response<VoidVo>`        | gateway.getOrder                                                                                               |
| ENT-13 | `demo.lineage.controller.EnterpriseOrderController:configured`    | `Request<OrderBo>`       | `Response<VoidVo>`        | order.getOrder                                                                                                 |
| ENT-14 | `demo.lineage.controller.EnterpriseOrderController:multi`         | `Request<OrderBo>`       | `Response<VoidVo>`        | order.queryOrder + gateway.getOrder                                                                            |
| ENT-15 | `demo.lineage.controller.EnterpriseOrderController:withMybatis`   | `Request<OrderBo>`       | `Response<VoidVo>`        | MyBatis + order.getOrder                                                                                       |
| ENT-16 | `demo.lineage.controller.EnterpriseOrderController:withCacheCrs`  | `Request<OrderBo>`       | `Response<VoidVo>`        | JVM_CACHE + CRS + order.getOrder                                                                               |
| ENT-17 | `demo.lineage.controller.EnterpriseOrderController:allResources`  | `Request<OrderBo>`       | `Response<VoidVo>`        | MyBatis + JDB`demo.lineage.controller.ComprehensiveScenarioController:TDMQ` + JVM_CACHE + CRS + order.getOrder |
| ENT-18 | `demo.lineage.controller.EnterpriseOrderController:implicitBody`  | `Request<OrderBo>`       | `Response<VoidVo>`        | order.implicitBody；无 RequestBody                                                                               |

目标 order 服务 E00301ORDER1（配置覆盖），默认 E00301ORDER0；contextId EnterpriseOrderFeignClient；getOrder API
E00301ORDER0.getOrder，POST /order/v1/getOrders；其他方法 API 后缀与方法同名，URI /v1/方法名。gateway 服务
E00301GW0001，contextId EnterpriseGatewayFeignClient，API E00302ORDER0.gatewayOrder，POST /v1/gatewayOrder。均无 url。删除
order.name / order.urlPrefix 后分别验证默认服务和空前缀。

方法签名使用擦除类型 `demo.lineage.interfaces.enterprise.Request`，例如
`demo.lineage.controller.EnterpriseOrderController:getOrder(demo.lineage.interfaces.enterprise.Request)`
。泛型展示单独验收，不应作为调用匹配必要条件。ENT-11 反向查询 dispatch(Request) 应仅关联 gateway，不应归入 overload
入口。ENT-17 TDMQ 是否能提取常量取决于跨方法追踪；不可伪造运行时值。所有案例仅静态扫描，无需启动。

## 11. DEMO-CRS-03 原生 Redis 专项

所有入口：`demo.lineage.controller.EnterpriseRedisController:<方法>`；Service：
`demo.lineage.service.RedisScenarioService:<方法>`。POST `/enterprise/redis/v1/<方法>`，参数 `Request<RedisBo>`，返回
`Response<VoidVo>`。仅静态扫描。

| ID       | 方法                                                                   | 预期资源/操作                               |
|----------|----------------------------------------------------------------------|---------------------------------------|
| REDIS-01 | `demo.lineage.controller.EnterpriseRedisController:valueRead`        | READ redis:order                      |
| REDIS-02 | `demo.lineage.controller.EnterpriseRedisController:valueWrite`       | WRITE redis:order                     |
| REDIS-03 | `demo.lineage.controller.EnterpriseRedisController:valueConditional` | WRITE redis:lock                      |
| REDIS-04 | `demo.lineage.controller.EnterpriseRedisController:valueBatch`       | READ/WRITE 集合或 Map 参数；不得伪造单一 Key      |
| REDIS-05 | `demo.lineage.controller.EnterpriseRedisController:counter`          | WRITE redis:counter                   |
| REDIS-06 | `demo.lineage.controller.EnterpriseRedisController:hashRead`         | READ redis:hash，field 不是主 Key         |
| REDIS-07 | `demo.lineage.controller.EnterpriseRedisController:hashWrite`        | WRITE redis:hash                      |
| REDIS-08 | `demo.lineage.controller.EnterpriseRedisController:hashDelete`       | DELETE redis:hash 的字段                 |
| REDIS-09 | `demo.lineage.controller.EnterpriseRedisController:listWrite`        | WRITE redis:list                      |
| REDIS-10 | `demo.lineage.controller.EnterpriseRedisController:listRead`         | READ redis:list                       |
| REDIS-11 | `demo.lineage.controller.EnterpriseRedisController:listPop`          | WRITE redis:list（取出并删除）               |
| REDIS-12 | `demo.lineage.controller.EnterpriseRedisController:setOps`           | WRITE/READ/DELETE redis:set           |
| REDIS-13 | `demo.lineage.controller.EnterpriseRedisController:zsetOps`          | WRITE/READ/DELETE redis:zset          |
| REDIS-14 | `demo.lineage.controller.EnterpriseRedisController:keyDelete`        | DELETE 两个 Key；继承方法                    |
| REDIS-15 | `demo.lineage.controller.EnterpriseRedisController:keyTtl`           | READ/WRITE redis:ttl                  |
| REDIS-16 | `demo.lineage.controller.EnterpriseRedisController:stringReadWrite`  | WRITE/READ redis:string               |
| REDIS-17 | `demo.lineage.controller.EnterpriseRedisController:dynamicKey`       | READ，运行时 Key 未知                       |
| REDIS-18 | `demo.lineage.controller.EnterpriseRedisController:concatKey`        | READ，前缀已知，完整 Key 未知                   |
| REDIS-19 | `demo.lineage.controller.EnterpriseRedisController:parameterKey`     | READ redis:parameter，跨方法              |
| REDIS-20 | `demo.lineage.controller.EnterpriseRedisController:returnKey`        | READ redis:return，返回值追踪               |
| REDIS-21 | `demo.lineage.controller.EnterpriseRedisController:splitChain`       | WRITE/READ redis:split                |
| REDIS-22 | `demo.lineage.controller.EnterpriseRedisController:boundKey`         | WRITE/READ redis:bound，Key 在绑定调用，需关联  |
| REDIS-23 | `demo.lineage.controller.EnterpriseRedisController:negative`         | 不得识别 CRS                              |
| REDIS-24 | `demo.lineage.controller.EnterpriseRedisController:mixedClients`     | Mock + 两种 Redis 客户端                   |
| REDIS-25 | `demo.lineage.controller.EnterpriseRedisController:mixedAll`         | MyBatis/JDBC/Feign/TDMQ/JVM_CACHE/CRS |

规则验收：先使用原有规则作为对照，再复制新增完整签名规则到项目配置目录，重新查询；另用 class-method 示例替换正式文件（不要同时加载）。L1
目标为 CRS，不能误归 JVM_CACHE。L2 常量应尽可能解析；动态、集合、Map、bound 操作关联是边界能力，未解析不得伪造。完整签名采用泛型擦除类型，继承方法
owner 和 varargs 表示需以实际 JACG 输出校准。class-method 对 delete/unlink 不指定 resourceArg，避免集合重载被当成单一
Key。规则配置只用于测试现有规则引擎，不代表 Server 已具备原生 Redis 自动识别能力。

## 企业 TDMQ 专项（DEMO-TDMQ-04）

模拟参数顺序：payload, header/traceId, topic, tag；废弃重载为 payload, topic,
tag。截图未提供参数名及完整回调签名，均为模拟。异步方法仅模拟调用形态，不保证真实异步行为。CLASS_METHOD 规则故意不设置
resourceArg，避免不同重载位置误取；只验 L1。精确规则按模拟位置取 Topic。消费者没有真实订阅注册信息，不能推断入站
Topic；onMesage 保留用户拼写。消费者入口识别是待验收能力，现有调用规则不能保证自动发现框架回调。

| 案例       | Controller 方法（demo.lineage.controller.EnterpriseTdmqController） | 发送方法                        | 重载                | 预期 Topic     |
|----------|-----------------------------------------------------------------|-----------------------------|-------------------|--------------|
| TDMQ-E01 | `demo.lineage.controller.EnterpriseTdmqController:send01`       | syncSendMsg                 | String / consumer | demo-tdmq-01 |
| TDMQ-E02 | `demo.lineage.controller.EnterpriseTdmqController:send02`       | syncSendMsg                 | String / strings  | demo-tdmq-02 |
| TDMQ-E03 | `demo.lineage.controller.EnterpriseTdmqController:send03`       | syncSendMsg                 | String / legacy   | demo-tdmq-03 |
| TDMQ-E04 | `demo.lineage.controller.EnterpriseTdmqController:send04`       | syncSendMsg                 | byte[] / consumer | demo-tdmq-04 |
| TDMQ-E05 | `demo.lineage.controller.EnterpriseTdmqController:send05`       | syncSendMsg                 | byte[] / strings  | demo-tdmq-05 |
| TDMQ-E06 | `demo.lineage.controller.EnterpriseTdmqController:send06`       | syncSendMsg                 | byte[] / legacy   | demo-tdmq-06 |
| TDMQ-E07 | `demo.lineage.controller.EnterpriseTdmqController:send07`       | asyncSendMsg                | String / consumer | demo-tdmq-07 |
| TDMQ-E08 | `demo.lineage.controller.EnterpriseTdmqController:send08`       | asyncSendMsg                | String / strings  | demo-tdmq-08 |
| TDMQ-E09 | `demo.lineage.controller.EnterpriseTdmqController:send09`       | asyncSendMsg                | String / legacy   | demo-tdmq-09 |
| TDMQ-E10 | `demo.lineage.controller.EnterpriseTdmqController:send10`       | asyncSendMsg                | byte[] / consumer | demo-tdmq-10 |
| TDMQ-E11 | `demo.lineage.controller.EnterpriseTdmqController:send11`       | asyncSendMsg                | byte[] / strings  | demo-tdmq-11 |
| TDMQ-E12 | `demo.lineage.controller.EnterpriseTdmqController:send12`       | asyncSendMsg                | byte[] / legacy   | demo-tdmq-12 |
| TDMQ-E13 | `demo.lineage.controller.EnterpriseTdmqController:send13`       | asyncSendMsgWithLogCallback | String / consumer | demo-tdmq-13 |
| TDMQ-E14 | `demo.lineage.controller.EnterpriseTdmqController:send14`       | asyncSendMsgWithLogCallback | String / strings  | demo-tdmq-14 |
| TDMQ-E15 | `demo.lineage.controller.EnterpriseTdmqController:send15`       | asyncSendMsgWithLogCallback | String / legacy   | demo-tdmq-15 |
| TDMQ-E16 | `demo.lineage.controller.EnterpriseTdmqController:send16`       | asyncSendMsgWithLogCallback | byte[] / consumer | demo-tdmq-16 |
| TDMQ-E17 | `demo.lineage.controller.EnterpriseTdmqController:send17`       | asyncSendMsgWithLogCallback | byte[] / strings  | demo-tdmq-17 |
| TDMQ-E18 | `demo.lineage.controller.EnterpriseTdmqController:send18`       | asyncSendMsgWithLogCallback | byte[] / legacy   | demo-tdmq-18 |
| TDMQ-E19 | `demo.lineage.controller.EnterpriseTdmqController:send19`       | asyncSendMsgWithDbCallback  | String / consumer | demo-tdmq-19 |
| TDMQ-E20 | `demo.lineage.controller.EnterpriseTdmqController:send20`       | asyncSendMsgWithDbCallback  | String / strings  | demo-tdmq-20 |
| TDMQ-E21 | `demo.lineage.controller.EnterpriseTdmqController:send21`       | asyncSendMsgWithDbCallback  | String / legacy   | demo-tdmq-21 |
| TDMQ-E22 | `demo.lineage.controller.EnterpriseTdmqController:send22`       | asyncSendMsgWithDbCallback  | byte[] / consumer | demo-tdmq-22 |
| TDMQ-E23 | `demo.lineage.controller.EnterpriseTdmqController:send23`       | asyncSendMsgWithDbCallback  | byte[] / strings  | demo-tdmq-23 |
| TDMQ-E24 | `demo.lineage.controller.EnterpriseTdmqController:send24`       | asyncSendMsgWithDbCallback  | byte[] / legacy   | demo-tdmq-24 |

TDMQ-E25 `demo.lineage.controller.EnterpriseTdmqController:dynamic`：动态 Topic 不伪造；E26
`demo.lineage.controller.EnterpriseTdmqController:relay`：demo-relay；E27
`demo.lineage.controller.EnterpriseTdmqController:returned`：demo-return；E28
`demo.lineage.controller.EnterpriseTdmqController:mixed`：全部资源混合（沿用 MixedScenarioService）；E29
`demo.lineage.service.tdmq.OrderConsumer:onMessage`：无 Controller，MyBatis demo_user SELECT + 出站 demo-tdmq-01；E30
`demo.lineage.service.tdmq.OrderBatchConsumer:onMesage`：循环、Map 返回、同样下游资源。DB 回调场景额外期望
demo_tdmq_send_fail INSERT（异常分支），日志回调不应产生该表。重复封装层不应重复计数。

扫描不要求启动，失败表仅静态 SQL 样本。

## 13. DEMO-JVM-CACHE-05 Hutool 专项

沿用 Hutool 5.8.25。入口 `demo.lineage.controller.EnterpriseHutoolCacheController:<方法>`，下游
`demo.lineage.service.HutoolCacheScenarioService:<方法>`。所有入口 POST `/enterprise/hutool-cache/v1/<方法>`
。以下为期望语义而非已验证的工具输出；操作名称按实际工具枚举对照。

| ID        | 方法                                                                          | 预期资源/操作                                                   |
|-----------|-----------------------------------------------------------------------------|-----------------------------------------------------------|
| HUTOOL-01 | `demo.lineage.controller.EnterpriseHutoolCacheController:timedPut`          | TimedCache WRITE; hutool:timed                            |
| HUTOOL-02 | `demo.lineage.controller.EnterpriseHutoolCacheController:timedGet`          | TimedCache READ; hutool:timed                             |
| HUTOOL-03 | `demo.lineage.controller.EnterpriseHutoolCacheController:timedTtl`          | WRITE; hutool:ttl; TTL 5000ms                             |
| HUTOOL-04 | `demo.lineage.controller.EnterpriseHutoolCacheController:timedRefresh`      | READ; hutool:refresh; refresh access time                 |
| HUTOOL-05 | `demo.lineage.controller.EnterpriseHutoolCacheController:timedRemove`       | DELETE; hutool:remove                                     |
| HUTOOL-06 | `demo.lineage.controller.EnterpriseHutoolCacheController:timedContains`     | READ; hutool:contains                                     |
| HUTOOL-07 | `demo.lineage.controller.EnterpriseHutoolCacheController:timedClear`        | CLEAR; no key                                             |
| HUTOOL-08 | `demo.lineage.controller.EnterpriseHutoolCacheController:timedPrune`        | maintenance; no key                                       |
| HUTOOL-09 | `demo.lineage.controller.EnterpriseHutoolCacheController:timedSchedule`     | maintenance; no key; not business read/write              |
| HUTOOL-10 | `demo.lineage.controller.EnterpriseHutoolCacheController:fifo`              | FIFO WRITE/READ/DELETE                                    |
| HUTOOL-11 | `demo.lineage.controller.EnterpriseHutoolCacheController:lfu`               | LFU WRITE/READ/DELETE                                     |
| HUTOOL-12 | `demo.lineage.controller.EnterpriseHutoolCacheController:lru`               | LRU WRITE/READ/DELETE                                     |
| HUTOOL-13 | `demo.lineage.controller.EnterpriseHutoolCacheController:weak`              | WeakCache WRITE/READ/DELETE                               |
| HUTOOL-14 | `demo.lineage.controller.EnterpriseHutoolCacheController:interfaceRef`      | Cache interface; TimedCache receiver; WRITE/READ          |
| HUTOOL-15 | `demo.lineage.controller.EnterpriseHutoolCacheController:directConstructor` | direct constructor; WRITE/READ                            |
| HUTOOL-16 | `demo.lineage.controller.EnterpriseHutoolCacheController:dynamicKey`        | READ; unresolved key                                      |
| HUTOOL-17 | `demo.lineage.controller.EnterpriseHutoolCacheController:concatKey`         | WRITE; dynamic suffix                                     |
| HUTOOL-18 | `demo.lineage.controller.EnterpriseHutoolCacheController:parameterKey`      | WRITE; hutool:parameter via helper                        |
| HUTOOL-19 | `demo.lineage.controller.EnterpriseHutoolCacheController:returnKey`         | READ; hutool:return via return value                      |
| HUTOOL-20 | `demo.lineage.controller.EnterpriseHutoolCacheController:supplierLoad`      | READ/load on miss; not unconditional WRITE                |
| HUTOOL-21 | `demo.lineage.controller.EnterpriseHutoolCacheController:negative`          | ordinary local HashMap; no cache resource                 |
| HUTOOL-22 | `demo.lineage.controller.EnterpriseHutoolCacheController:mixedRedis`        | JVM_CACHE WRITE + CRS READ; separate types                |
| HUTOOL-23 | `demo.lineage.controller.EnterpriseHutoolCacheController:mixedAll`          | JVM_CACHE plus existing MyBatis/JDBC/Feign/TDMQ/CRS chain |

L1：识别 Hutool 本地缓存；L2：常量 Key 尽量解析，动态 Key 不伪造。维护操作不得虚构 Key 或业务读写。接口调用与继承方法 owner
可能不同，不能重复计数。普通局部 HashMap 是负向样本；Redis 必须归 CRS。无需启动应用或执行定时任务。两份资源规则 JSON 不变。

## 14. 综合页面验收（DEMO-MIXED-06）

以下查询入口均使用完整类名:方法名，为源码预期，不是已通过的扫描结果。

| ID       | 查询入口                                                               | 预期资源与页面检查                                                                                                             |
|----------|--------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------|
| MIX-E01  | `demo.lineage.controller.ComprehensiveScenarioController:query`    | API、MyBatis/JDBC SELECT demo_user/demo_order、Feign queryOrder、JVM_CACHE READ、CRS READ；无业务发送或写入                        |
| MIX-E02  | `demo.lineage.controller.ComprehensiveScenarioController:create`   | MyBatis INSERT/UPDATE、JDBC SELECT/UPDATE、Feign getOrder、TDMQ demo-tdmq-01/19、失败回调潜在 INSERT、JVM_CACHE WRITE、三种 CRS 客户端 |
| MIX-E03  | `demo.lineage.controller.ComprehensiveScenarioController:batch`    | MyBatis batchInsert/batchUpdate、JDBC executeBatch、Feign batchOrder、循环中的 demo-tdmq-07、Hutool/Redis WRITE；不按运行时循环次数计数   |
| MIX-E04  | `demo.lineage.controller.ComprehensiveScenarioController:gateway`  | 企业网关 E00301GW0001 与目标应用 E00302ORDER0 分离、配置覆盖、固定 URL、MyBatis、CRS                                                       |
| MIX-E05a | demo.lineage.service.tdmq.ComprehensiveConsumer:onMessage          | 无 Controller；消费者入口、MyBatis/JDBC、Feign、demo-tdmq-13、JVM_CACHE、CRS                                                      |
| MIX-E05b | demo.lineage.service.tdmq.ComprehensiveBatchConsumer:onMesage      | 批量消费者入口，同上；不虚构入站 Topic                                                                                                |
| MIX-E06  | `demo.lineage.controller.ComprehensiveScenarioController:branches` | 两分支资源并集；重复 getOrder 与 mybatisRead 保留证据但不重复计算同一资源；动态 Topic 未解析；普通 HashMap 不归缓存                                         |
| MIX-E07  | `demo.lineage.controller.ComprehensiveScenarioController:deep`     | level1/2/3、query、relay 多层调用；demo-relay；调整深度观察截断                                                                       |
| MIX-E08  | `demo.lineage.controller.ComprehensiveScenarioController:all`      | API、MyBatis、JDBC、Feign、原生 Pulsar 与企业 TDMQ、Caffeine/Guava/Hutool/Map、Mock CRS/RedisTemplate/StringRedisTemplate；全部资源分类 |

验收顺序：先 E01/E02，再 E03/E04/E05，最后 E06/E07/E08。深度先 15，再比较 5、25；记录截断提示。逐项核对资源卡片、图节点、边、资源汇总、证据与导出
JSON/CSV；同一资源的多个调用点不能丢失，资源数与调用证据数不可混淆。反向查询
`demo.lineage.service.ComprehensiveScenarioService:consume` 应能追溯两种消费者；反向查询
`demo.lineage.mapper.UserMapper:selectById` 应包含相关 API 与消费者候选。L1/L2 分开记录，动态 Topic（此处来自
payload）不伪造。回调、分支、循环仅代表静态候选。无需启动。
