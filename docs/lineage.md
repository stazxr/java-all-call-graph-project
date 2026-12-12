# 全链路血缘工具：源码设计与维护手册（lineage.md）

> 更新基线：`V0.8.0-release-source.zip`。本次核对 lineage 包内 90 个生产 Java 文件、102 个测试目录 Java 文件。原章节保留为历史参考，新增章节及当前源码清单优先；不代表本地部署版本或测试执行结果。

> 基线：本次上传 java-all-call-graph-server.zip。

本文覆盖 57 个生产 Java 文件、57 个测试 Java 文件及 1 个 HTML。仅静态源码审阅，未编译、未执行测试。没有原作者基线，以下是扩展层相对于原生调用图的功能分工，不是逐行 Git diff。

## 1. 架构与调用流程

原生 JACG 提供方法索引、调用关系、注解、调用参数/返回值、MyBatis 原生数据和上下游 Runner；扩展层复用这些能力，不替换字节码扫描引擎。

```text
lineage-visual.html → LineageVisualController → ServiceLineageContext
 → LineageService → LineageEngineAdapter → JACG Runner / Handler
 → Mapper XML / 注解 SQL → JDBC 扩展 → LineageImpactAssembler
 → ResourceLineageIntegration → Feign / JVM_CACHE / TDMQ / CRS
 → middleware + impactSummary + upstream/downstream → 页面及导出
```

变更分析另有 change 包：已有变更日志 → JavaParser 定位 → JACG 签名匹配 → 批量血缘 → JSON。不是页面自动执行 Git diff。

## 2. 当前能力与验收边界

|领域|源码实现|待验收或限制|
|---|---|---|
|API|原生 Spring API 分类、上游 URI 汇总|企架泛型报文展示、TDMQ 消费者入口、Dubbo 不可视为已支持|
|MyBatis|XML、注解、动态候选、表操作|Provider 未解析；MyBatis Plus 生成 SQL 未支持|
|JDBC|调用点、参数/返回值、builder、batch、执行证据|动态 SQL、歧义及路径限制；逐项用 Demo 验证|
|Feign|注解、企业编码、配置解析|不跨服务执行；实际配置与运行时路由不保证一致|
|TDMQ/CRS|项目规则 + 参数追踪|原生 Redis 通过规则覆盖，不等于自动识别；bound key、消费者订阅需专项验证|
|JVM_CACHE|框架识别、可选成员容器|Hutool 维护方法未全部映射；普通 Map 默认关闭|
|变更影响|已有日志定位、签名匹配、批量聚合|未证明 CI/MR 自动接入|

L1：INVOLVED/NOT_DETECTED/UNKNOWN；L2：RESOLVED/UNRESOLVED/NOT_APPLICABLE。L3 运行时真实值不在静态分析保证范围。

## 3. 生产文件逐一说明

根路径：`src/main/java/com/github/adrninistrator/jacgserver/lineage/`。每个条目给出职责、维护注意事项和源码方法索引。

### `JdbcLineageIntegration.java`

**职责：** 将 JDBC 调用证据挂到下游节点，连接原生调用记录、SQL 来源解析和字节码辅助分析。

**注意事项：** 检查路径、执行调用 ID、JAR 一致性；不要将 prepare 当作已执行 SQL。

**方法索引：** jdbc

### `LineageController.java`

**职责：** 旧版 REST 查询入口，提供 methods/query。

**注意事项：** 旧入口与可视化入口能力不同，不能用它验证完整 JDBC 链路。

**方法索引：** methods、query、error

### `LineageEngineAdapter.java`

**职责：** 封装原作者 RunnerGenAllGraph4Caller/Callee，配置内存返回、深度和 10000 图数量限制。

**注意事项：** 方向和模板必须对应；Runner 失败抛错，图受深度和数量限制。

**方法索引：** configuration、run

### `LineageImpactAssembler.java`

**职责：** 聚合 API、表及 CRUD、过程、SQL 证据、未解析资源与扫描统计。

**注意事项：** 表去重与证据保留是不同维度；MyBatis Plus 生成 SQL 未支持。

**方法索引：** sqlDetails、xmlDetail、assemble

### `LineageService.java`

**职责：** 方法搜索、上下游图构建、节点分类及扩展集成。

**注意事项：** 完整签名唯一；旧 queryDirectories 无 JDBC 扩展，context 版本才执行 JDBC、汇总、资源挂载。

**方法索引：** map、directory、search、searchDirectory、query、queryDirectories、queryInternal、direction、classify、attributes

### `LineageVisualController.java`

**职责：** 工作台项目、配置、方法候选、源码定位、查询及分析快照校验。

**注意事项：** 单业务 JAR；最近分析成功、JAR 未更新、execId 一致、上下游模板一致；深度 1–50。

**方法索引：** scanMode、resourcesMode、resources、project、directory、settings、settingsRead、snapshot、verify、expected、list、configuration、save、methods、locate、query、error

### `ResourceLineageIntegration.java`

**职责：** 从已验证下游路径和原生出边收集资源调用，注册检测器并挂载 middleware。

**注意事项：** 库调用可能不在可见图中；_ITF 是合成边不能重复当调用；路径与 callId 一起核对；配置异常隔离。

**方法索引：** queryObjectInfo、isSpringLocalCache、isSyntheticInterfaceDispatch、annotationString

### `ServiceLineageContext.java`

**职责：** 绑定单服务 JAR、方言、上下游模板、Mapper 索引、配置解析器。

**注意事项：** 每次上下文必须与分析产物一致，不跨项目复用。

**方法索引：** scan、scanWithResources、scanLocated

### `change/ChangeAnalysisService.java`

**职责：** 读取变更 JSON，JavaParser 按源码变更位置定位声明及方法，输出未解析/跳过信息。

**注意事项：** 输入为已有变更日志，不是 Git diff 执行器；局部/匿名类和同一行多个声明须保守处理。

**方法索引：** validArray、segment、ancestor、contains、hasCode、owner、issue、map、analyze、analyzeChanges、write

### `change/ChangeLineageBatch.java`

**职责：** 批量查询已解析方法并汇总影响。

**注意事项：** 先校验并暂存再聚合，失败不能污染全局结果。

**方法索引：** execute、strings

### `change/ChangeLineageService.java`

**职责：** 串联变更定位、JACG 方法匹配、批量血缘及结果落盘。

**注意事项：** 要求新结果目录，避免失败后残留旧最终结果；输出 changed-methods.json、resolved-methods.json、change-lineage.json。

**方法索引：** verify、run、runWithResources、runLocated

### `change/JacgMethodResolver.java`

**职责：** 源码声明与 JACG 方法索引对齐，处理显式导入、嵌套类型、成员类型及候选。

**注意事项：** 不凭简单类名或通配导入猜测；泛型变量及歧义保留未解析。

**方法索引：** declaredMember、collectOwner、resolve、write

### `change/MethodMatcher.java`

**职责：** FULL_SIGNATURE 与 CLASS_METHOD 候选匹配、类型擦除。

**注意事项：** 类方法模式可能命中多个重载；不要任选一个。

**方法索引：** erase、select

### `config/ServiceResourcesLocator.java`

**职责：** 定位 bootstrap 或根模块 resources，支持显式目录。

**注意事项：** 多候选返回 AMBIGUOUS，需人工 CUSTOM；不要误用其他服务配置。

**方法索引：** result、explicit、locate、path

### `config/StaticPropertyResolver.java`

**职责：** 读取 YAML/properties，静态解析占位符、默认值及来源。

**注意事项：** 不是 Spring Environment；冲突、缺失、循环等不能伪造结果；排除指定 dev/unit YAML。

**方法索引：** included、load、getLoadedFileCount、getDiagnostics、property、resolve、expand

### `jdbc/JacgJdbcReader.java`

**职责：** 读取 JACG 方法调用和调用信息并转换为 JDBC Call/Source。

**注意事项：** 依赖原生调用记录完整性；参数和接收者来源不可混用。

**方法索引：** source、read

### `jdbc/JdbcBatchResolver.java`

**职责：** 按字节码路径重放 JDBC batch 状态。

**注意事项：** 不同路径隔离；未知 JDBC 对象传递保守拒绝；只将已执行批次作为证据。

**方法索引：** reject、receiver、replay

### `jdbc/JdbcBuilderResolver.java`

**职责：** 重放 StringBuilder 等 SQL 构造路径。

**注意事项：** 可变对象不能跨分支混合；无法确定路径时保留未解析。

**方法索引：** builder、pop、fail、resolve

### `jdbc/JdbcBytecodeReader.java`

**职责：** 从 JAR 读取方法字节码并与 JACG 调用点关联。

**注意事项：** 方法 hash、偏移、调用证据不一致时不得猜测；关闭 Body 资源。

**方法索引：** map、signature、md5、load、close

### `jdbc/JdbcCallSiteMatcher.java`

**职责：** 将字节码调用位置匹配到原生 callId。

**注意事项：** 无正向证据或多候选保留歧义，尤其同一行多个调用。

**方法索引：** match

### `jdbc/JdbcExtractor.java`

**职责：** 识别 Statement/PreparedStatement 等调用并解析 SQL，形成执行证据。

**注意事项：** 区分准备、执行、接收者及 SQL 参数；未解析不能当成功。

**方法索引：** statement、prepare、name、stringArg、prepared、extract、copy、getStatus

### `jdbc/JdbcSqlSourceResolver.java`

**职责：** 跨方法追踪 SQL 参数、返回值和 JDBC 对象来源，接入 builder/batch。

**注意事项：** 依赖已验证路径；不同创建上下文不能提前合并，有限追踪不等于运行时数据流。

**方法索引：** frame、call、resolve、limit、add、arg、ret、objectArg、objectReturn、extract

### `resource/EnterpriseFeignMetadata.java`

**职责：** 解析企业编码、入口/目标应用、组件关系、网关标记及客户化配置。

**注意事项：** 12 位字母数字；GWG/GW 标记；Mapping name 需单点分隔；入口服务与目标应用独立。

**方法索引：** resolve、valid、component、marker

### `resource/FeignAnnotationReader.java`

**职责：** 从原生注解记录读取 Feign 客户端及方法注解。

**注意事项：** 必须使用实际调用目标及注解数据；缺失不能凭接口名推断。

**方法索引：** nativeCall、client、method

### `resource/FeignDetector.java`

**职责：** 识别 Feign 调用、Mapping HTTP 方法、路径别名并构建证据。

**注意事项：** 配置解析失败仍需保留原始声明；不等于跨服务运行时调用图。

**方法索引：** dynamic、join、alias、scalar、values、getType、matches、detect

### `resource/FeignMetadata.java`

**职责：** 保存原始 Feign 服务名、URL、basePath、contextId、HTTP 方法、路径及企业元数据。

**注意事项：** 原始值和解析值分别保留，前端不要覆盖原始证据。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `resource/JvmCacheCallInfoProvider.java`

**职责：** 抽象原生接收者对象信息供缓存检测。

**注意事项：** 成员字段证据与局部对象不同；测试可替换 provider。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `resource/JvmCacheDetector.java`

**职责：** 识别 Caffeine、Guava、Hutool 及可选成员容器操作。

**注意事项：** Hutool 当前 get/put/remove/clear/prune；containsKey、schedulePrune、cancelPruneSchedule 无专项映射；普通 Map 默认不识别。

**方法索引：** add、frameworkOperation、isMapOwner、isContainerOwner、containerOperation、safe、getType、matches、detect、classify

### `resource/JvmCacheOptions.java`

**职责：** 控制框架及成员容器识别开关。

**注意事项：** 系统属性 lineage.jvm-cache.*；框架默认开，member map/collection 默认关。

**方法索引：** bool、defaults

### `resource/ResourceArgumentResolver.java`

**职责：** 沿已验证调用路径追踪资源参数及返回值。

**注意事项：** 参数从 1 开始；合成 _ITF 边回溯真实调用点；多候选不能认定唯一值。

**方法索引：** resolve、verifiedCall、limit、arg、add、ret

### `resource/ResourceCall.java`

**职责：** 统一调用证据模型，包含方向、调用方、被调用方、callId、行号、路径。

**注意事项：** 同 callId 不同路径不能简单去重。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `resource/ResourceDetector.java`

**职责：** 资源检测器接口，定义类型、匹配、检测。

**注意事项：** 匹配后必须产生合法证据；新增检测器需注册。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `resource/ResourceDetectorRegistry.java`

**职责：** 按类型独立执行检测并汇总 INVOLVED/NOT_DETECTED/UNKNOWN。

**注意事项：** 检测失败或遍历不完整不能直接当未命中；重复类型拒绝；同调用可有多类型证据。

**方法索引：** detect

### `resource/ResourceEvidence.java`

**职责：** 统一资源名称、操作、规则 ID、解析状态、调用证据及 Feign 元数据。

**注意事项：** L1 与 L2 独立；UNRESOLVED 不代表没有资源。

**方法索引：** getInvolvementStatus

### `resource/ResourceRule.java`

**职责：** 精确 owner/method 或完整签名匹配。

**注意事项：** 不支持通配；resourceArg 正整数；泛型擦除后签名以 JACG 为准。

**方法索引：** matches

### `resource/ResourceRuleConfig.java`

**职责：** 保存版本及规则集合，按资源类型取规则。

**注意事项：** 项目间不可共享可变规则；检查重复 ID。

**方法索引：** rules

### `resource/ResourceRuleConfigLoader.java`

**职责：** 读取项目 JSON 并校验字段。

**注意事项：** 仅允许 TDMQ/CRS；缺文件为空规则，非法配置报错；拒绝符号链接规则文件。

**方法索引：** text、load

### `resource/ResourceRuleConfigPath.java`

**职责：** 从项目目录或默认上下游模板定位规则文件。

**注意事项：** 只读当前项目正式文件，示例文件不会自动加载。

**方法索引：** resolve

### `resource/ResourceType.java`

**职责：** 资源类型枚举 HTTP_API、DB_TABLE、DB_PROCEDURE、FEIGN、JVM_CACHE、TDMQ、CRS。

**注意事项：** 枚举存在不等于每种类型都有独立检测器；API/SQL 走其他集成路径。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `resource/RuleResourceDetector.java`

**职责：** 执行 TDMQ/CRS 规则匹配并尽力解析资源名。

**注意事项：** L2 异常不抹除 L1；仅唯一名称且无警告才 RESOLVED；多规则可产生多证据。

**方法索引：** getType、matches、detect

### `sql/DruidSqlDialectParser.java`

**职责：** 使用 Druid AST 解析 SQL、表及 CRUD、CALL。

**注意事项：** 方言必须正确；CALL 只识别过程名，不解析过程体。

**方法索引：** parse、visit

### `sql/DynamicSqlExtractor.java`

**职责：** 展开 MyBatis 动态 SQL 候选并解析。

**注意事项：** 候选上限 64、文本上限 1MiB；分支候选不是运行时实际 SQL。

**方法索引：** escape、script、single、add、combine、append、body、expand、original、risky、collect

### `sql/GaussAstEnhancer.java`

**职责：** 补充 GAUSS 方言 AST 处理。

**注意事项：** 方言特有语法需回归，不能把 MYSQL 规则直接套用。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `sql/MapperScanResult.java`

**职责：** 保存 Mapper 索引、扫描统计、警告及嵌套 JAR 明细。

**注意事项：** 扫描不完整时不能宣称没有 SQL。

**方法索引：** isComplete

### `sql/MapperSqlIndex.java`

**职责：** 按 namespace 与方法索引 SQL 记录。

**注意事项：** 同一 statement 多候选保留；不要只按方法名跨 Mapper 匹配。

**方法索引：** find、keys

### `sql/MapperSqlInfo.java`

**职责：** 单条 Mapper SQL 记录，包含 namespace、sqlId、XML 路径、序号及解析结果。

**注意事项：** 序号区分候选，保留来源。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `sql/MapperXmlScanner.java`

**职责：** 扫描 JAR 内 Mapper XML 及筛选后的嵌套 JAR。

**注意事项：** XML 8MiB、嵌套 JAR 128MiB、深度 3、条目 200000 限制；检查过滤和警告。

**方法索引：** mapperNamespace、read、warn、scan、wanted、entry、parseAll

### `sql/MybatisAnnotationSqlExtractor.java`

**职责：** 识别 CRUD 注解 SQL 和 script。

**注意事项：** Provider 仅 PARTIAL/PROVIDER_SQL_UNRESOLVED，不执行 Provider 方法。

**方法索引：** extract

### `sql/MybatisXmlParserAdapter.java`

**职责：** 连接 Mapper XML 与 SQL 解析结果。

**注意事项：** 保留 XML 来源及动态候选，解析异常不能静默丢失。

**方法索引：** parse

### `sql/MysqlAstEnhancer.java`

**职责：** 补充 MYSQL 方言 AST 处理。

**注意事项：** 新增 SQL 语法应与 GAUSS 分别回归。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `sql/SqlDialect.java`

**职责：** MYSQL、GAUSS 方言枚举。

**注意事项：** 不宣称支持所有数据库。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `sql/SqlDialectParser.java`

**职责：** SQL 方言解析接口。

**注意事项：** 实现须保留状态及警告。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `sql/SqlLineageResult.java`

**职责：** 保存原始/解析 SQL、表操作、过程、警告及状态。

**注意事项：** 表操作集合不是执行次数；保留部分解析证据。

**方法索引：** pairs

### `sql/SqlLineageService.java`

**职责：** 封装 Mapper 扫描索引与方言查询。

**注意事项：** 依赖正确的扫描上下文，不能跨服务混用。

**方法索引：** dialect、query、scanResult

### `sql/SqlOperation.java`

**职责：** SELECT、INSERT、UPDATE、DELETE 枚举。

**注意事项：** 过程 CALL 单独表达；不假定 DDL 已支持。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `sql/SqlParseStatus.java`

**职责：** SUCCESS、PARTIAL、FAILED 状态。

**注意事项：** PARTIAL 不等于无资源，也不等于完全成功。

**方法索引：** 数据模型、枚举或接口；见字段/构造器及接口定义。

### `sql/StatementEvidence.java`

**职责：** 汇总同一 statement 的 SQL 候选证据。

**注意事项：** 保留候选和状态，避免把变体数当 statement 数。

**方法索引：** map、build

## 4. 页面文件 `src/main/resources/static/lineage-visual.html`

单页 HTML/CSS/JavaScript，调用相对路径 `api/v1/lineage-visual/`。项目和分析批次选择、配置、方法搜索/源码定位、图形、详情、汇总及导出均在此文件。

|函数/区域|职责及维护注意事项|
|---|---|
|req/work/clear/invalidate|请求、异常展示、查询状态清理；切换项目或输入后旧候选不能继续使用|
|loadProjects/loadConfig/scanHelp/resourcesHelp|项目及配置、嵌套 JAR 筛选和 resources 路径；检查 AUTO/CUSTOM/ALL 与配置目录模式|
|options/candidatePreview/query|候选签名选择及查询；重载必须唯一|
|render/draw/prune/resize|合并上下游根节点、生成 SVG、挂载资源节点、方向及有效路径过滤；显示过滤不应改变后端证据|
|detail/highlight|节点详情和路径高亮；核对 resourceEvidence、Feign enterprise、SQL 原始证据|
|metrics/resources/scanStats|统计卡片、资源汇总、扫描明细；当前中间件计数基于 evidence 条目，不能直接视为唯一资源数|
|picture/download/exportState|导出 SVG/PNG 及按钮状态|
|csv/prefixRow/jsonExport|资源 CSV、证据 CSV、完整 JSON；保留项目、批次、目标方法、深度、时间|

接口契约：`upstream/downstream` 图、`impactSummary.apis/tables/procedures/sqlEvidence/unresolvedResources`、`middleware.involvement/evidence/diagnostics/scope/callValidationComplete`、`sqlScan`、`nestedScanDetails`。中间件证据同时挂在顶层与 impactSummary；不能重复合并。图节点 ID 与证据 nodeId 必须一致。当前中间件节点按证据构造，不保证同名资源只有一个图节点。

## 5. 测试文件逐一索引

根路径：`src/test/java/com/github/adrninistrator/jacgserver/lineage/`。Acceptance/Integration 通常验证契约或真实分析数据，Probe/Smoke 用于观察或快速验证；不能把存在测试类等同于通过。以下列出实际测试方法及定位用途。

### `EnterpriseFeignAcceptanceTest.java`

**用途：** EnterpriseFeign 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.downDir`, `lineage.feign.enterprise.result`, `lineage.jdbc.demoJar`, `lineage.overload.demoRoot`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertEquals(i == 7 ? "NOT_DETECTED" : "INVOLVED", mid.at("/involvement/FEIGN").asText());

assertEquals(1, mid.path("evidence").size());

assertTrue(m.path("callerEnterprise").asBoolean());

```

### `FeignIntegrationAcceptanceTest.java`

**用途：** FeignIntegration 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.downDir`, `lineage.feign.integration.result`, `lineage.jdbc.demoJar`, `lineage.overload.demoRoot`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertEquals(1, added.size());

assertEquals("SUCCESS", r.path("status").asText());

assertEquals(1, r.path("methodResults").size());

```

### `LineageAcceptanceTest.java`

**用途：** Lineage 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.case`, `lineage.cases`, `lineage.downDir`, `lineage.jar`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertFalse(report.isEmpty(), "No matching cases");

assertEquals(0, failures, "See " + out.resolve("report.json"));

```

### `LineageEngineTest.java`

**用途：** LineageEngine 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** demo

**注意事项：** 依赖参数 `lineage.downDir`, `lineage.method`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertTrue(Files.isDirectory(Paths.get(up)));

assertTrue(Files.isDirectory(Paths.get(down)));

assertEquals(1, candidates.size(), "请选择完整方法签名");

```

### `LineageImpactSmoke.java`

**用途：** LineageImpact 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** main（独立运行）

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

### `LineageIntegrationTest.java`

**用途：** Lineage 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** integration

**注意事项：** 依赖参数 `lineage.downDir`, `lineage.jar`, `lineage.method`, `lineage.nested.prefix`, `lineage.sql.dialect`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertTrue(((Collection<?>) summary.get("apis")).containsAll(Arrays.asList("/api/users/addUser", "/api/users/editUser", "/api/users/deleteUser")));

assertTrue(((List<?>) summary.get("tables")).stream().anyMatch(t -> "user_role_relation".equals(((Map<?, ?>) t).get("tableName")) && ((Collection<?>) ((Map<?, ?>) t).get("operations")).containsAll(Arrays.asList("UPDATE", "DELETE"))));

assertTrue(((List<?>) summary.get("unresolvedResources")).stream().anyMatch(t -> "MYBATIS_PLUS".equals(((Map<?, ?>) t).get("type"))));

```

### `MixedLineageAcceptanceTest.java`

**用途：** MixedLineage 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.downDir`, `lineage.jdbc.demoJar`, `lineage.mixed.result`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertTrue(tables.add(name), "duplicate table " + name);

assertEquals(new TreeSet<>(Arrays.asList(expected)), actual);

assertFalse(hasJdbcDiagnostic(s), s.toString());

```

### `MybatisXmlParserTest.java`

**用途：** MybatisXmlParser 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** testParseXml

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertNotNull(in, resource);

assertNotNull(info, resource);

assertNotNull(info.getStatementMap());

```

### `ResourceDirectCallIntegrationTest.java`

**用途：** ResourceDirectCall 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** directLibraryCallKeepsBusinessCallerAndExtendsVerifiedPath、nestedDirectLibraryCallPreservesBusinessPathPrefix、directCallRespectsDepthBoundary、sameCallIdOnDifferentPathsIsNotDuplicate

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertEquals(ResourceCall.Direction.DOWNSTREAM, call.direction);

assertEquals(row.getCallerFullMethod(), call.callerMethod);

assertEquals(row.getCalleeFullMethod(), call.calleeMethod);

```

### `ResourceProjectConfigIsolationTest.java`

**用途：** ResourceProjectConfigIsolation 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** bothTemplatesUseOnlyTheirOwnProject、tenProjectsConcurrentAndReload、malformedRulesAreContainedAtIntegrationBoundary

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertEquals(expected, rule(p));

assertEquals(expected, rule(dir));

assertTrue(new ResourceRuleConfigLoader().load(a.resolve("templates/default_template_4ee").toString()).rules.isEmpty());

```

### `ResourceRuleConfigFailureIsolationTest.java`

**用途：** ResourceRuleConfigFailureIsolation 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** malformedCustomRulesDoNotDisableBuiltinDetectors

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertTrue(config.rules.isEmpty());

assertTrue(diagnostics.stream().anyMatch(x -> x.startsWith("RESOURCE_RULE_CONFIG_ERROR:")));

assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, result.involvement.get(ResourceType.FEIGN));

```

### `ResourceRuleIntegrationAcceptanceTest.java`

**用途：** ResourceRuleIntegration 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.jdbc.demoJar`, `lineage.rules.projectA`, `lineage.rules.projectB`, `lineage.rules.result`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertEquals(hit ? "INVOLVED" : "NOT_DETECTED",m.path("involvement").path(type).asText(),m.toString());

assertEquals(root.resolve("lineage-resource-rules.json").toRealPath(),Paths.get(d.asText().substring("RESOURCE_RULE_CONFIG_PATH:".length())).toRealPath()); loaded = true;

assertTrue(loaded,"Missing config path diagnostic");

```

### `ServiceResourcesIntegrationAcceptanceTest.java`

**用途：** ServiceResourcesIntegration 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.downDir`, `lineage.jdbc.demoJar`, `lineage.overload.demoRoot`, `lineage.resources.result`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertEquals("INVALID", degraded.at("/resourcesLocation/status").asText()); // R14

assertEquals(1, added.size());

assertEquals(1, ea.size());

```

### `SqlDialectParseTest.java`

**用途：** SqlDialectParse 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** testDialect

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertNotNull(in, name);

assertNotNull(info, name);

```

### `SqlV04Smoke.java`

**用途：** SqlV04 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** main（独立运行）

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

### `change/BatchImpactAcceptanceTest.java`

**用途：** BatchImpact 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.batch.result`, `lineage.downDir`, `lineage.jar`, `lineage.overload.demoRoot`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertTrue(n.isArray(), n.toString());

assertEquals(1, found, marker);

assertEquals(partial ? "PARTIAL" : "SUCCESS", r.path("status").asText());

```

### `change/ChangeAnalysisTest.java`

**用途：** ChangeAnalysis 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** locate、integration

**注意事项：** 依赖参数 `lineage.change.branch`, `lineage.change.date`, `lineage.change.outputRoot`, `lineage.change.result`, `lineage.change.sourceRoot`, `lineage.change.type`, `lineage.change.version`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertEquals(4, j.path("changedMethods").size());

assertEquals(3, j.path("unresolvedChanges").size());

assertEquals(3, j.path("skippedChanges").size());

```

### `change/ChangeLineageBatchSmoke.java`

**用途：** ChangeLineageBatch 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** main（独立运行）

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

### `change/ChangeLineageTest.java`

**用途：** ChangeLineage 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** smoke、integration

**注意事项：** 依赖参数 `lineage.batch.expectZblog`, `lineage.batch.result`, `lineage.change.branch`, `lineage.change.date`, `lineage.change.matchMode`, `lineage.change.outputRoot`, `lineage.change.sourceRoot`, `lineage.change.type`, `lineage.change.version`, `lineage.depth`, `lineage.downDir`, `lineage.jar`, `lineage.nested.prefix`, `lineage.serviceName`, `lineage.sql.dialect`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertEquals("SUCCESS", r.get("queryStatus"));

assertEquals("SUCCESS", r.get("status"));

assertEquals(1, r.get("contextInitializations"));

```

### `change/DeclaredMemberTypeResolverTest.java`

**用途：** DeclaredMemberTypeResolver 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** n01Interface、n02Class、n03Array、n04Varargs、n05Scope、n06Overload、n07MissingIndex、n08ExplicitImport

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertEquals("demo.Service$Client", q("Client"));

assertEquals("demo.Service$Data", q("Data"));

assertEquals("demo.Service$Data[][]", q("Data[][]"));

```

### `change/JacgMethodResolverTest.java`

**用途：** JacgMethodResolver 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** smoke、integration

**注意事项：** 依赖参数 `lineage.change.input`, `lineage.change.jacgDir`, `lineage.change.matchMode`, `lineage.change.resolved`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertNotNull(dir, "Specify lineage.change.jacgDir");

assertEquals("SUCCESS", result.path("resolutionStatus").asText(), result.toPrettyString());

assertTrue(result.path("queryTargets").size() > 0);

```

### `change/MethodMatcherSmoke.java`

**用途：** MethodMatcher 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** main（独立运行）

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

### `change/MixedChangeAcceptanceTest.java`

**用途：** MixedChange 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.downDir`, `lineage.jdbc.demoJar`, `lineage.mixed.change.result`, `lineage.overload.demoRoot`, `lineage.upDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertTrue(n.isArray(), n.toString());

assertTrue(failures.isEmpty(), failures.toString());

assertEquals(1, found, marker);

```

### `change/OverloadAcceptanceTest.java`

**用途：** Overload 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.change.jacgDir`, `lineage.overload.demoRoot`, `lineage.overload.result`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertEquals(1, found, marker);

assertEquals("SUCCESS", located.path("status").asText());

assertEquals(count, located.path("changedMethods").size());

```

### `change/WildcardMethodResolverTest.java`

**用途：** WildcardMethodResolver 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** importsAndModes、nestedExplicitImport

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertEquals("demo.entity.Config", JacgMethodResolver.qualify("Config", cu, index::contains));

assertEquals("java.lang.Long", JacgMethodResolver.qualify("Long", cu, index::contains));

assertEquals("demo.entity.Config[]", JacgMethodResolver.qualify("Config...", cu, index::contains));

```

### `config/ServiceResourcesLocatorAcceptanceTest.java`

**用途：** ServiceResourcesLocator 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertEquals(status, r.status);

assertEquals(path, r.path());

assertEquals("one", one.property("key").value); // R10

```

### `config/StaticPropertyResolverAcceptanceTest.java`

**用途：** StaticPropertyResolver 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertTrue(r.getDiagnostics().isEmpty());

assertEquals(3, r.getLoadedFileCount());

assertEquals("hello", r.property("plain").value); // P01/P03

```

### `jdbc/JdbcAcceptanceSupport.java`

**用途：** JdbcAcceptanceSupport 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** 辅助类，无独立 @Test 入口。

**注意事项：** 依赖参数 `lineage.jdbc.demoJar`；需使用匹配的分析数据。

### `jdbc/JdbcAcceptanceTest.java`

**用途：** Jdbc 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.jdbc.jacgDir`, `lineage.jdbc.result`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertNotNull(dir);

assertTrue(Files.isDirectory(Paths.get(dir)));

assertEquals(1, rows.size(), actual);

```

### `jdbc/JdbcBatchAcceptanceTest.java`

**用途：** JdbcBatch 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.jdbc.batch.acceptance.result`, `lineage.jdbc.demoJar`, `lineage.jdbc.jacgDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertNotNull(dir);

assertEquals(1, ms.size());

assertEquals(expected, r.pairs, a[0]);

```

### `jdbc/JdbcBatchProbeTest.java`

**用途：** JdbcBatch 专项原生数据探针，观察证据，不应当作完整验收。

**测试入口：** probe

**注意事项：** 依赖参数 `lineage.jdbc.batch.probe.result`, `lineage.jdbc.demoJar`, `lineage.jdbc.jacgDir`；需使用匹配的分析数据。

### `jdbc/JdbcBoundaryAcceptanceTest.java`

**用途：** JdbcBoundary 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.jdbc.boundary.result`, `lineage.jdbc.jacgDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertNotNull(dir);

assertTrue(Files.isDirectory(Paths.get(dir)));

assertEquals(pairs, r.pairs, name);

```

### `jdbc/JdbcBuilderAcceptanceTest.java`

**用途：** JdbcBuilder 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.jdbc.builder.acceptance.result`, `lineage.jdbc.jacgDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertNotNull(dir);

assertEquals(1, ms.size());

assertEquals(1, matches.size(), name);

```

### `jdbc/JdbcBuilderProbeTest.java`

**用途：** JdbcBuilder 专项原生数据探针，观察证据，不应当作完整验收。

**测试入口：** probe

**注意事项：** 依赖参数 `lineage.jdbc.builder.result`, `lineage.jdbc.jacgDir`；需使用匹配的分析数据。

### `jdbc/JdbcBytecodeProbeTest.java`

**用途：** JdbcBytecode 专项原生数据探针，观察证据，不应当作完整验收。

**测试入口：** probe

**注意事项：** 依赖参数 `lineage.jdbc.bytecode.result`, `lineage.jdbc.demoJar`, `lineage.jdbc.jacgDir`；需使用匹配的分析数据。

### `jdbc/JdbcCallSiteAcceptanceTest.java`

**用途：** JdbcCallSite 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.jdbc.callsite.result`, `lineage.jdbc.demoJar`, `lineage.jdbc.jacgDir`；需使用匹配的分析数据。

### `jdbc/JdbcCrossMethodAcceptanceTest.java`

**用途：** JdbcCrossMethod 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.jdbc.cross.result`, `lineage.jdbc.jacgDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertNotNull(dir);

assertEquals(1, ms.size());

assertEquals(1, matches.size(), name);

```

### `jdbc/JdbcFullAcceptanceTest.java`

**用途：** JdbcFull 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.jdbc.full.result`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertTrue(failures.isEmpty() && passed == 86, failures.toString());

```

### `jdbc/JdbcPreparedCrossAcceptanceTest.java`

**用途：** JdbcPreparedCross 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.jdbc.jacgDir`, `lineage.jdbc.prepared.result`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertNotNull(dir);

assertEquals(1, ms.size());

assertEquals(1, matches.size(), name);

```

### `jdbc/JdbcProbeTest.java`

**用途：** Jdbc 专项原生数据探针，观察证据，不应当作完整验收。

**测试入口：** probe

**注意事项：** 依赖参数 `lineage.jdbc.jacgDir`, `lineage.jdbc.result`；需使用匹配的分析数据。

### `jdbc/JdbcReturnProbeTest.java`

**用途：** JdbcReturn 专项原生数据探针，观察证据，不应当作完整验收。

**测试入口：** probe

**注意事项：** 依赖参数 `lineage.jdbc.jacgDir`, `lineage.jdbc.return.result`；需使用匹配的分析数据。

### `resource/FeignAcceptanceTest.java`

**用途：** Feign 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 依赖参数 `lineage.feign.jacgDir`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertEquals(i == 5 ? ResourceDetectorRegistry.Involvement.NOT_DETECTED : ResourceDetectorRegistry.Involvement.INVOLVED, r.involvement.get(ResourceType.FEIGN), name);

assertEquals(i == 5 ? 0 : 1, r.evidence.size(), name);

assertEquals(i == 4 ? null : "user-service", e.resourceName, name);

```

### `resource/FeignEnterpriseNativeProbeTest.java`

**用途：** FeignEnterpriseNative 专项原生数据探针，观察证据，不应当作完整验收。

**测试入口：** probe

**注意事项：** 依赖参数 `lineage.feign.enterprise.probe.result`, `lineage.feign.jacgDir`；需使用匹配的分析数据。

### `resource/FeignNativeProbeTest.java`

**用途：** FeignNative 专项原生数据探针，观察证据，不应当作完整验收。

**测试入口：** probe

**注意事项：** 依赖参数 `lineage.feign.jacgDir`, `lineage.feign.probe.result`；需使用匹配的分析数据。

### `resource/JvmCacheDetectorAcceptanceTest.java`

**用途：** JvmCacheDetector 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** frameworkApisAreRecognizedByExactOwnerAndMethod、memberMapRequiresOptInAndMemberFieldEvidence、getterReturnFieldCanBeUsedAsMemberEvidence、collectionIsSeparatelyConfigured

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertTrue(d.matches(call("com.github.benmanes.caffeine.cache.Cache:getIfPresent(java.lang.Object)", 1)));

assertTrue(d.matches(call("com.google.common.cache.Cache:put(java.lang.Object,java.lang.Object)", 2)));

assertTrue(d.matches(call("cn.hutool.cache.Cache:remove(java.lang.Object)", 3)));

```

### `resource/JvmCacheNativeProbeTest.java`

**用途：** JvmCacheNative 专项原生数据探针，观察证据，不应当作完整验收。

**测试入口：** probe

**注意事项：** 依赖参数 `lineage.cache.jacgDir`, `lineage.cache.probe.result`；需使用匹配的分析数据。

### `resource/ResourceDetectorIsolationTest.java`

**用途：** ResourceDetectorIsolation 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** sameCallCanProduceFeignAndTdmqEvidenceIndependently、oneDetectorFailureDoesNotSuppressOtherDetectorEvidence、duplicateDetectorTypeCannotSilentlyOverrideExistingDetector

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,

assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,

assertEquals(2, result.evidence.size());

```

### `resource/ResourceEvidenceOutputContractTest.java`

**用途：** ResourceEvidenceOutputContract 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** resolvedEvidenceKeepsResourceAndOperationFields、unresolvedEvidenceKeepsL1AndDiagnosticWarnings、multipleCandidatesDoNotProduceFalseResolvedName、crsReadAndWriteOperationsArePreserved

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertEquals(1, evidence.size());

assertEquals(ResourceType.TDMQ, row.resourceType);

assertEquals("orders-topic", row.resourceName);

```

### `resource/ResourceFoundationAcceptanceTest.java`

**用途：** ResourceFoundation 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** acceptance

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertEquals(2, r.evidence.size());

assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, r.involvement.get(ResourceType.TDMQ));

assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED, r.evidence.get(0).resourceResolveStatus);

```

### `resource/ResourceRuleConfigAcceptanceTest.java`

**用途：** ResourceRuleConfig 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** loadsProjectScopedRulesAndMatchesExactSignature、missingFileIsEmptyConfig、rejectsUnsupportedType、ruleDetectorUsesResolverAndKeepsAmbiguousValuesUnresolved

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertTrue(rule.matches(hit)); assertFalse(rule.matches(miss));

assertEquals(ResourceEvidence.ResolveStatus.RESOLVED,evidence.resourceResolveStatus);

assertEquals("orders",evidence.resourceName);

```

### `resource/ResourceRuleOverloadMatchingTest.java`

**用途：** ResourceRuleOverloadMatching 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** fullSignatureMatchesOnlyTheConfiguredOverload、classMethodMatchesEveryOverloadOnTheConfiguredClass、fullSignatureDoesNotMatchWhenParameterTypesDiffer、classMethodMatchingCanBeUsedByDetectorForBothOverloads

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

**源码断言样例：**

```java

assertTrue(rule.matches(call(SEND_ONE_ARG, 1)));

assertFalse(rule.matches(call(SEND_TWO_ARGS, 2)),

assertFalse(rule.matches(call("demo.other.TdmqClient:send(java.lang.String)", 3)),

```

### `resource/TdmqNativeProbeTest.java`

**用途：** TdmqNative 专项原生数据探针，观察证据，不应当作完整验收。

**测试入口：** probe

**注意事项：** 依赖参数 `lineage.tdmq.probe.dirA`, `lineage.tdmq.probe.dirB`, `lineage.tdmq.probe.result`；需使用匹配的分析数据。

### `sql/DynamicV042Smoke.java`

**用途：** DynamicV042 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** main（独立运行）

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

### `sql/MapperScannerSmoke.java`

**用途：** MapperScanner 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** main（独立运行）

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

### `sql/MapperSqlIndexTest.java`

**用途：** MapperSqlIndex 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** scanJar

**注意事项：** 依赖参数 `lineage.jar`, `lineage.mapper`, `lineage.mapper.method`, `lineage.nested.prefix`, `lineage.sql.dialect`；需使用匹配的分析数据。

**源码断言样例：**

```java

assertFalse(hits.isEmpty(), "Mapper SQL not found; inspect keys/warnings");

```

### `sql/SqlDialectRegression.java`

**用途：** SqlDialectRegression 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** main（独立运行）

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

### `sql/SqlDialectRegressionTest.java`

**用途：** SqlDialectRegression 专项回归/辅助验证；修改对应模块后优先检查。

**测试入口：** regression

**注意事项：** 按源码构造的输入与断言验证，不代表全部业务场景。

## 6. 测试问题定位速查

|现象|优先检查|
|---|---|
|项目无法查询、JAR 更新|LineageVisualController.snapshot/verify；重新分析|
|方法找不到/重载|LineageService.searchDirectory、JacgMethodResolver、MethodMatcher|
|图缺边|LineageEngineAdapter、LineageService、原生 Runner 记录、深度|
|XML 未扫描|MapperXmlScanner、nestedScanDetails、模块前缀|
|表/CRUD 错误|DruidSqlDialectParser、方言 enhancer、DynamicSqlExtractor|
|JDBC SQL 串扰|JdbcCallSiteMatcher、JdbcSqlSourceResolver、JdbcBatchResolver|
|Feign 编码/URI 错|FeignAnnotationReader、EnterpriseFeignMetadata、StaticPropertyResolver|
|TDMQ/CRS 未命中|ResourceRuleConfigPath/Loader、ResourceRule、RuleResourceDetector；检查 owner/签名|
|资源名未解析|ResourceArgumentResolver、callPath、resourceArg、warnings|
|Hutool/Map 分类错|JvmCacheDetector、JvmCacheOptions、接收者证据|
|页面数量与 JSON 不一致|lineage-visual.html draw、metrics、CSV；LineageImpactAssembler、ResourceLineageIntegration|
|变更定位不准|ChangeAnalysisService、JacgMethodResolver、ChangeLineageBatch|

## 7. 后续维护约定

原上传 ZIP 为历史章节基线。Demo 只要求编译打包和静态扫描；遇到问题先保存完整方法签名、项目 ID、分析批次、深度、规则文件、原始 JSON、页面截图及预期结果。先判断原生调用数据、扩展检测、汇总还是页面问题，再做最小增量修改。新增能力同步补回归测试及本文。本文不证明 Maven 编译、测试通过或全部 Demo 场景准确；未提供原作者基线，不能确定每一行历史改动。

## 8. V0.8.1 当前架构与配置

# V0.8.1 发布说明
- 01 Feign 资源展示去重，Demo 基线 8→5。
- 02 TDMQ→MQ、CRS→REDIS、新增 FTP；MQ、REDIS、JVM_CACHE、FTP 仅按 lineage-resource-rules.json 显式匹配。Feign 独立。
- 03 MyBatis #{name, jdbcType=VARCHAR} 在解析前规范化，保留原始证据。
- 04 lineage-visual.json 新增 maxSqlVariants，默认64，整数1～512，配置变化后 SQL 缓存失效；覆盖血缘工作台 XML 和动态注解。
- 05 版本标识与发布整理，无新增功能。
## 已知限制
RETURNING id 为原测试容许的 Druid 方言限制；Provider SQL 不还原；动态替换、超限可能部分解析；独立 ChangeLineageService 旧入口默认64；512 未经内网压力测试。旧自动缓存识别不再启用。

# LiteFlow 配置与使用

项目编辑 → 扩展框架 → LiteFlow 配置。依赖检测仅作提示，不自动启用。按项目启用并保存规则。Demo 配置见下方（来自最新 Demo）。

```json
{
  "version": 1,
  "enabled": true,
  "executionRules": [
    {
      "owner": "demo.lineage.controller.flow.BaseFlowController",
      "method": "execute",
      "chainIdArg": 1
    }
  ],
  "componentRules": [
    {
      "baseClass": "demo.lineage.service.flow.AbstractBusinessAction",
      "entryMethod": "execute()"
    }
  ]
}
```

选择已分析项目、执行批次、Java 方法及深度（1–50），查询血缘。编排页可选择 Chain、缩放、全屏、导出；有效上下游图展示依赖及资源关联而非执行时序。

Demo 验证入口：FlowScenarioController.direct、extendedCheck、all；反向 FlowReadNode.process。GET /api/v1/lineage-visual/query 参数 projectId、execId、method、depth。动态 Chain、缺失 Chain 或不支持表达式应查看诊断，不视为完整解析。

# 性能及已知限制

最终用户截图（单次样本，SQL 缓存命中）：

| 指标 | direct | all |
|---|---:|---:|
| 整体 ms | 1623 | 8751 |
| 后端 ms | 1520 | 8547 |
| JDBC ms | 73 | 5203 |
| 前端同步渲染 ms | 14 | 105 |
| 节点/边 | 23/21 | 615/613 |
| SQL 部分解析/失败 | 1/0 | 3/0 |

前端同步渲染不含最终绘制。缺少优化前同环境完整基线，不宣称整体提升比例。综合 JDBC 仍耗时较高；大规模非 JDBC 未充分验证。MyBatis Provider SQL 无法完整还原；存储过程内部表血缘、按资源名全项目反查、批量影响接口统一未实现。静态分析不等于运行轨迹。LF-05-06 部分原计划测试未单独执行；最终五项回归由用户确认通过。

# 部署与配置迁移
备份源码、JAR、项目配置及分析数据库。V0.8.0 用户合并累计增量；已合并04用户仅合并05版本文件，保留本地差异。server/ 对应 Server 模块根目录，demo/ 对应 Demo 根目录。
在原父工程编译打包，部署并重启，Ctrl+F5。无新增数据库迁移要求；未变更的业务 JAR 无需重新分析。若 Demo 尚未应用02，更新 Demo 源码、打包并重新静态分析，配置样例复制至 Demo 实际项目配置目录。
旧 TDMQ/CRS 类型别名可加载，输出 MQ/REDIS；建议逐步改名。原自动缓存识别须补充显式规则。空规则不识别四类资源；不要用 Demo 配置覆盖内网。按实际字节码 owner/method/signature 和 resourceArg 配置。
maxSqlVariants 缺省64，按项目调整128/256/512，保存后下次查询生效，不需重启或重分析；越大可能越耗时。
回滚：恢复原 JAR、源码及配置备份；如变更分析数据，按备份策略恢复。

## 9. 当前源码完整索引

以下为发布候选包实际路径，历史逐类说明不能替代当前实现。新增类给出源码声明与依赖线索，供 IDE 定位。

### `AnalysisCompletedEvent.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `ApiHttpMethods.java`

- 声明方法线索：resolve、read、endpoints。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `DatabaseResources.java`

- 声明方法线索：from、row。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `JdbcLineageIntegration.java`

- 声明方法线索：jdbc。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LineageController.java`

- 声明方法线索：methods、query、error。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LineageEngineAdapter.java`

- 声明方法线索：configuration、run、runBatch。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LineageImpactAssembler.java`

- 声明方法线索：sqlDetails、xmlDetail、assemble。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LineageService.java`

- 声明方法线索：map、directory、search、searchDirectory、query、queryDirectories、queryInternal、indexedDirection、elapsed、direction、classify、attributes。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LineageVisualController.java`

- 声明方法线索：elapsed、project、directory、settings、settingsRead、snapshot、verify、expected、list、configuration、save、liteFlowDependency、readLiteFlowConfig、saveLiteFlowConfig、methods、locate、query、scanKey、scan、nestedPaths、nestedFilter、liteFlowSnapshots、liteFlowFingerprint、ensureLiteFlow、verifyLiteFlowConfig、buildLiteFlowIndex、refreshLiteFlowIndex、collectLiteFlow、warmSqlCache、sqlScan、refreshSqlScan、scanResponse、error。
- 扩展层显式依赖：ResourceArgumentResolver、SqlDialect、ServiceResourcesLocator、LineageVisualConfigService。

### `LiteFlowBuildLifecycle.java`

- 声明方法线索：elapsed。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LiteFlowHttpQuery.java`

- 声明方法线索：elapsed、collect、boundary。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LiteFlowIndexVersion.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LiteFlowOrchestration.java`

- 声明方法线索：tree。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LiteFlowResourceGraph.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `LiteFlowSnapshotManager.java`

- 声明方法线索：init。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `NativeResourceContext.java`

- 声明方法线索：requireHash。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `QueryLookupCache.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `ResourceLineageIntegration.java`

- 声明方法线索：isSyntheticInterfaceDispatch、hasCacheAnnotation、attr、names。
- 扩展层显式依赖：StaticPropertyResolver。

### `ServiceLineageContext.java`

- 声明方法线索：scan、scanWithResources、scanLocated。
- 扩展层显式依赖：StaticPropertyResolver、ServiceResourcesLocator。

### `change/ChangeAnalysisService.java`

- 声明方法线索：validArray、segment、ancestor、contains、hasCode、owner、issue、map、analyze、analyzeChanges、write。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `change/ChangeLineageBatch.java`

- 声明方法线索：execute、strings。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `change/ChangeLineageService.java`

- 声明方法线索：verify、run、runWithResources、runLocated。
- 扩展层显式依赖：SqlDialect、ServiceResourcesLocator。

### `change/JacgMethodResolver.java`

- 声明方法线索：declaredMember、collectOwner、resolve、write。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `change/MethodMatcher.java`

- 声明方法线索：erase、select。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `config/LineageVisualConfigService.java`

- 声明方法线索：scanMode、resourcesMode、resources、maxSqlVariants、defaults、read、validate、save。
- 扩展层显式依赖：SqlDialect、SqlVariantLimit。

### `config/ServiceResourcesLocator.java`

- 声明方法线索：result、explicit、locate、path。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `config/StaticPropertyResolver.java`

- 声明方法线索：included、load、getLoadedFileCount、getDiagnostics、property、resolve、expand。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `database/ProjectAppName.java`

- 声明方法线索：conflicts、isValid。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowComponentResolver.java`

- 声明方法线索：resolve。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowConfig.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowConfigLoader.java`

- 声明方法线索：parameters、rows、fields、string、matching、require、invalid、empty、sha256、load、parse、parseBytes。
- 扩展层显式依赖：ResourceRuleConfigPath。

### `framework/liteflow/LiteFlowDependencyDetector.java`

- 声明方法线索：detect。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowElParser.java`

- 声明方法线索：parse。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowEntryResolver.java`

- 声明方法线索：resolve。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowForwardTraversal.java`

- 声明方法线索：emit、query、expand。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowIndex.java`

- 声明方法线索：parseExpression、group、forward、reverse、rowsOfKind、complete、equals、hashCode。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowIndexBuilder.java`

- 声明方法线索：standard、add、diag、build、walk。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowIndexRepository.java`

- 声明方法线索：digest、write、read、initialize、load、save、deleteProject、retain。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowJacgEntryAdapter.java`

- 声明方法线索：resolve。
- 扩展层显式依赖：ResourceArgumentResolver。

### `framework/liteflow/LiteFlowJacgIndexCollector.java`

- 声明方法线索：refs、collect、expand。
- 扩展层显式依赖：ResourceArgumentResolver。

### `framework/liteflow/LiteFlowPathNormalizer.java`

- 声明方法线索：normalize。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowProjectSettings.java`

- 声明方法线索：path、read、save。
- 扩展层显式依赖：ResourceRuleConfigPath。

### `framework/liteflow/LiteFlowReverseTraversal.java`

- 声明方法线索：callerStep、emit、query、expand。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/LiteFlowXmlScanner.java`

- 声明方法线索：charge、read、xml、scan、complete。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `framework/liteflow/NativeRootIndex.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `jdbc/JacgJdbcReader.java`

- 声明方法线索：source、read。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `jdbc/JdbcBatchResolver.java`

- 声明方法线索：reject、receiver、replay。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `jdbc/JdbcBuilderResolver.java`

- 声明方法线索：builder、pop、fail、resolve。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `jdbc/JdbcBytecodeReader.java`

- 声明方法线索：map、signature、md5、close。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `jdbc/JdbcCallSiteMatcher.java`

- 声明方法线索：match。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `jdbc/JdbcExtractor.java`

- 声明方法线索：statement、springExecution、isJdbcCall、prepare、name、stringArg、prepared、extract、copy、getStatus。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `jdbc/JdbcSqlSourceResolver.java`

- 声明方法线索：frame、call、resolve、limit、add、arg、ret、objectArg、objectReturn、extract。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/EnterpriseFeignMetadata.java`

- 声明方法线索：leadingPlaceholderEnd、joinPath、resolve、valid、component、marker。
- 扩展层显式依赖：StaticPropertyResolver。

### `resource/FeignAnnotationReader.java`

- 声明方法线索：nativeCall、client、method。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/FeignDetector.java`

- 声明方法线索：dynamic、join、alias、scalar、values、getType、matches、isObjectGetClass、detect。
- 扩展层显式依赖：StaticPropertyResolver。

### `resource/FeignMetadata.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/JvmCacheCallInfoProvider.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/JvmCacheDetector.java`

- 声明方法线索：add、frameworkOperation、isMapOwner、isContainerOwner、containerOperation、safe、getType、matches、detect、classify。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/JvmCacheOptions.java`

- 声明方法线索：bool、defaults。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceArgumentResolver.java`

- 声明方法线索：resolve、bound、verifiedCall、limit、arg、add、ret。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceCall.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceDetector.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceDetectorRegistry.java`

- 声明方法线索：detect。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceEvidence.java`

- 声明方法线索：getInvolvementStatus。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceRule.java`

- 声明方法线索：matches。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceRuleConfig.java`

- 声明方法线索：rules。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceRuleConfigLoader.java`

- 声明方法线索：text、load、parse。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceRuleConfigPath.java`

- 声明方法线索：resolve。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceRuleConfigService.java`

- 声明方法线索：validate、file、read、save。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/ResourceType.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `resource/RuleResourceDetector.java`

- 声明方法线索：getType、matches、detect。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/DruidSqlDialectParser.java`

- 声明方法线索：parse、parseMapper、parseInternal、visit。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/DynamicSqlExtractor.java`

- 声明方法线索：escape、script、single、add、combine、append、body、expand、original、risky、collect。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/GaussAstEnhancer.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/MapperScanResult.java`

- 声明方法线索：isComplete。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/MapperSqlIndex.java`

- 声明方法线索：hasNamespace、find、keys。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/MapperSqlInfo.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/MapperXmlScanner.java`

- 声明方法线索：mapperNamespace、read、warn、scan、wanted、entry、parseAll。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/MybatisAnnotationSqlExtractor.java`

- 声明方法线索：extract。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/MybatisParameterNormalizer.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/MybatisXmlParserAdapter.java`

- 声明方法线索：parse。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/MysqlAstEnhancer.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/SqlDialect.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/SqlDialectParser.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/SqlLineageResult.java`

- 声明方法线索：pairs。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/SqlLineageService.java`

- 声明方法线索：maxSqlVariants、dialect、query、scanResult。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/SqlOperation.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/SqlParseStatus.java`

- 声明方法线索：见源码（类型或包级声明）。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/SqlVariantLimit.java`

- 声明方法线索：validate。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

### `sql/StatementEvidence.java`

- 声明方法线索：map、build。
- 扩展层显式依赖：无显式跨包导入；同包依赖见源码。

## 10. 维护决策与排障流程

1. 固定项目、execId、JAR、深度和完整方法签名，保存原始 JSON；先确认分析批次有效。
2. 原生边缺失先核查 JACG；LiteFlow 虚拟边缺失检查配置、Chain 定义、ENTRY 与诊断。THEN 的编排顺序不等于血缘图边的布局顺序。
3. SQL 先核查原始证据，再核查规范化、候选限制、方言与 CRUD 汇总；不要用运行时 SQL 猜测静态结果。
4. MQ/REDIS/JVM_CACHE/FTP 先核对显式规则及参数位置；旧自动识别和旧类型名称不得作为当前验收依据。Feign 单独识别。
5. 性能修改须同时比较结果语义、冷暖缓存、阶段耗时及诊断；不可通过减少合法路径或证据取得虚假提速。
6. 修改后同步 lineage-test.md 的测试入口和 Demo test-readme.md 的页面案例。
