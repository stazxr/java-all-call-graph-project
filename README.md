# 全链路血缘分析工具用户操作手册

**适用版本：V0.7.5**  
**编制日期：2026-12-05**  
**适用对象：开发人员、测试人员、版本变更分析人员及项目管理员**

## 1. 工具简介

全链路血缘分析工具基于 Java 静态分析数据，结合源码方法定位和 SQL 资源解析，帮助用户识别代码变更可能影响的业务入口和数据库资源，为版本影响评估、测试范围制定及问题排查提供依据。

当前版本在原生 JACG 调用图基础上扩展 Spring Controller API、MyBatis XML/注解 SQL、JDBC、数据库表及存储过程、Feign、TDMQ、JVM_CACHE、CRS 资源识别，以及方法查询、变更行查询、可视化和结果导出。上述为源码已实现的能力范围，不代表 V0.7.5 全量准确性验收已经通过。

> 本工具分析的是静态可能关联关系，不是运行时调用监控。结果不能直接等同于实际执行记录或完整测试范围。

## 2. 快速开始

1.  准备业务源码和同一次构建生成的 JAR。
2.  打开服务端项目管理页面，创建项目并配置分析对象及范围。
3.  点击「执行静态分析」，等待执行成功。
4.  点击项目详情中的「血缘分析」，进入工作台。
5.  确认当前项目、SQL 方言及资源扫描范围。
6.  选择方法查询或变更行查询，点击「定位并分析」。
7.  查看有效上下游血缘、资源影响汇总和未解析诊断，按需导出。

## 3. 使用前准备

| 准备项       | 要求                                                          |
|--------------|---------------------------------------------------------------|
| 服务端       | 由管理员启动并保持运行，使用实际部署地址和端口                |
| 业务源码     | 变更行查询需要完整的 Java 源码，服务端可读取                  |
| 业务 JAR     | 当前每个分析项目支持一个普通 JAR 文件，可包含受支持的嵌套 JAR |
| 静态分析数据 | 当前 JAR 对应的成功分析批次及上下游默认模板                   |
| 数据隔离     | 不同项目应配置独立的 JACG 数据库或表空间                      |

源码、JAR、分析数据应来自同一次构建。路径均以服务端实际文件系统为准，不是浏览器所在电脑的本地路径。不要在查询期间替换 JAR、修改分析配置或同时重新执行静态分析。

## 4. 项目管理与静态分析

### 4.1 新建项目

进入服务端首页（例如 `http://localhost:8080/index.html` ，以实际部署为准），点击「新建项目」。

| 页面字段 | 注意事项                                   |
|---|----------------------------------------|
| 描述 | 建议包含应用及版本                              |
| app.name | 服务名，字母数字下划线组成（用作数据表后缀），建议使用服务编码        |
| 项目根目录 | 指向完整源码工程根目录，变更行查询及配置解析需要               |
| Jar/Class 文件路径 | 全链路血缘要求单个实际 JAR，不填目录、多个 JAR 或 classes 目录 |

保存后选中项目，进入编辑页面设置更多参数。Linux 部署时替换为服务端实际绝对路径。

新建项目会自动创建两个默认模板，供自动化脚本或 MCP 调用。

![新建项目](docs/images/lineage-01.png)

### 4.2 推荐项目参数（首次分析前）

项目编辑页面的高级配置包含 javacg2 主配置、List 配置、EL 配置以及 jacg 主配置、数据库配置、Set/List/EL 配置等。参数旁的说明、EL 通用说明、示例和允许变量以当前页面实际提供为准。

不要随意调整原生默认上下游模板、输出详细程度或返回内存配置；工作台依赖适配层及默认模板。数据库连接信息按实际部署填写。

![项目高级配置](docs/images/lineage-02.png)

#### 4.2.1 Class 解析扫描路径与 EL 过滤（重点）

**强烈建议在执行静态分析前配置 Class 解析过滤表达式，仅解析业务相关包及必要的企业公共组件包，避免全量解析第三方依赖。**

实际企业项目通常包含大量第三方依赖，部分 Spring Boot 可执行 JAR 中可能包含数百个依赖 JAR。如果不限制解析范围，将会产生大量与业务血缘分析无关的类、方法及调用关系，主要存在以下问题：

- **扫描耗时过长**：大量第三方 Class 参与字节码解析，显著增加静态分析时间。
- **磁盘占用过大**：产生大量分析结果文件、调用图文件及中间文件。
- **数据库存储压力**：大量无关的方法、调用关系及分析记录写入数据库。
- **查询性能下降**：基础调用关系数据量过大，可能增加血缘查询及调用图生成耗时。
- **血缘链路冗余**：引入大量第三方框架内部调用关系，增加业务链路分析和问题排查的复杂度。

血缘分析的主要目的是识别业务代码的上下游调用关系及资源影响，而不是分析第三方框架的内部实现。因此，通常只需要解析业务包及必要的企业公共组件包，即可满足日常血缘分析需求。

##### （1）配置位置

进入项目管理页面，选中对应项目，点击「编辑」，在 `javacg2 EL配置` 中找到以下配置项：

```text
_javacg2_parse_class_method_switch/parse_ignore_class.av
```

该配置项用于指定是否跳过解析对应的类，支持以下表达式变量：

| 变量 | 说明 |
|---|---|
| `class_name` | 完整类名，包含包路径 |
| `package_name` | 完整包名，末尾不包含 `.` |
| `simple_class_name` | 简单类名，不包含包路径 |

表达式执行结果说明：

- `true`：跳过当前类的解析。
- `false`：保留当前类的解析。
- 未配置表达式：不通过该配置项限制 Class 解析范围。

推荐采用业务包白名单方式，通过取反表达式排除非业务相关类。

##### （2）配置案例一：Demo 测试工程

对于 `java-all-call-graph-test` 测试工程，所有业务代码均位于 `demo.lineage` 包及其子包下，推荐配置：

```js
!string.startsWith(class_name, 'demo.lineage.')
```

配置后，仅保留以下业务相关类的解析：

- `demo.lineage.controller.*`
- `demo.lineage.service.*`
- `demo.lineage.mapper.*`
- `demo.lineage.interfaces.*`
- `demo.lineage` 下的其他业务子包。

Spring、MyBatis、Hutool、Guava、Caffeine、Redis、Pulsar 等第三方依赖的内部实现默认不纳入 Class 解析范围。

![Class 解析 EL 配置](docs/images/lineage-03.png)

##### （3）配置案例二：统一企业根包

如果企业项目的业务代码及公共组件均位于统一根包下，例如 `com.company`，可直接按照根包进行过滤：

```js
!string.startsWith(class_name, 'com.company.')
```

该方式配置简单，适用于企业内部具有统一 Java 包命名规范的项目。

##### （4）配置案例三：多个业务包及企业公共组件

如果业务代码与企业公共组件使用不同的包路径，则可以同时指定多个包前缀：

```js
!(
    string.startsWith(class_name, 'com.company.business.') ||
    string.startsWith(class_name, 'com.company.framework.') ||
    string.startsWith(class_name, 'com.company.component.tdmq.') ||
    string.startsWith(class_name, 'com.company.component.crs.')
)
```

适用于以下场景：

- 业务系统包含多个不同包路径的业务模块。
- 使用企业统一封装的 TDMQ 生产者及消费者。
- 使用企业统一封装的 CRS 客户端。
- 使用企业公共 Service、Feign 接口及其他需要追踪的公共组件。

以上包路径为示例，实际配置时应替换为项目真实包路径。

##### （5）配置案例四：业务包与指定公共类

如果某个公共组件仅需要解析少量特定类，不需要解析整个组件包，可以结合完整类名进行精确配置：

```js
!(
    string.startsWith(class_name, 'com.company.business.') ||
    class_name == 'com.company.common.MessageSender' ||
    class_name == 'com.company.common.AbstractConsumer'
)
```

该方式可以进一步控制解析范围，避免引入整个公共组件的内部调用关系。若相关类依赖其他需要追踪的父类、接口或辅助类，应按需补充白名单。

##### （6）Method 解析过滤建议

除 Class 解析范围外，还可以通过以下配置项过滤部分不需要分析的方法：

```text
_javacg2_parse_class_method_switch/parse_ignore_method.av
```

建议保留默认过滤表达式：

```js
string.endsWithAny(full_method, 'hashCode()', 'equals(java.lang.Object)')
```

不建议直接过滤全部 getter、setter、构造方法及 Lambda 方法，因为这些方法可能参与业务参数传递、对象构造、SQL 拼接、Topic 和 Cache Key 等资源名称的静态解析。

##### （7）不同扫描范围的区别

Spring Boot 可执行 JAR 中，业务 Class 通常位于 `BOOT-INF/classes/`，依赖模块位于 `BOOT-INF/lib/`。对于多模块工程，部分业务 Class 也可能位于嵌套业务模块 JAR 中。

需要注意以下配置之间的区别：

| 配置类型 | 匹配对象 | 主要作用 |
|---|---|---|
| JAR 合并过滤 | 归档名称、文件路径等 | 控制进入合并阶段的文件范围 |
| Class 解析过滤 | Java 完整类名、包名等 | 控制字节码解析及基础分析数据量 |
| Method 解析过滤 | 方法名称、方法签名等 | 控制具体方法的解析范围 |
| SQL 资源扫描范围 | 嵌套 JAR 模块 | 控制 Mapper XML 等 SQL 资源的扫描范围 |

不同配置项支持的表达式变量不同，不可直接混用。

Class 解析过滤主要减少字节码解析及后续分析数据量，不一定能够减少 JAR 合并、解压阶段产生的全部磁盘开销。对于依赖数量特别多的大型项目，可进一步结合 JAR 合并过滤进行优化。

建议在下面配置中配置跳过目录中的所有 properties 文件
```text
_javacg2_merge_file_switch/ignore_other_in_jar_war.av
```

![合并 JAR 跳过 Properties](docs/images/lineage-04.png)

##### （8）配置及使用注意事项

- 优先采用业务包白名单，不建议逐个配置第三方依赖黑名单。
- 应完整保留 Controller、Service、Mapper、Feign 接口、DTO、企业公共组件及必要的父类和接口。
- 第三方 SDK 的内部实现通常不需要解析，血缘工具主要根据业务方法对 SDK 的调用关系、方法签名、参数及资源规则进行识别。
- 如果出现资源漏报或调用链缺失，应优先检查业务包是否遗漏，以及必要的公共组件是否被过滤，按需扩大白名单范围，不建议直接恢复全量解析。
- 修改 Class 或 Method 解析过滤表达式后，必须重新执行静态分析。
- SQL 资源扫描的 ALL 模式无法恢复已经被 Class 过滤排除的调用关系。
- 保存前应通过页面提供的表达式示例及校验功能确认配置语法正确。

**推荐原则：在满足业务血缘分析准确性的前提下，尽可能缩小 Class 解析范围，降低扫描耗时、磁盘占用及数据库存储压力。生产环境不建议默认采用无过滤的全量静态分析方式。**

#### 4.2.2 数据库配置（重点）

血缘工具基于 JACG 静态分析能力，需要将类信息、方法信息、方法调用关系、注解信息、方法参数及返回值等基础分析数据写入数据库，供后续调用图生成及全链路血缘查询使用。

**建议使用独立部署的 MySQL 数据库服务器存储静态分析数据，不建议长期使用本地 H2 文件数据库承载大量业务项目的静态分析数据。**

##### （1）多项目数据库隔离策略

多个业务项目可以共用同一套 MySQL 数据库服务，但建议每个血缘分析项目使用独立的 Database（Schema）。

JACG 支持通过 `app.name` 区分不同应用的数据表组，因此也可以在同一个 Database 中存储多个项目的分析数据。

##### （2）数据库命名规范

建议统一使用 `jacg_` 前缀，便于区分血缘分析数据库与实际业务数据库。

Database 和 app.name 建议使用小写英文字母、数字及下划线，名称应简洁、稳定，避免使用过长的应用名称导致生成的数据表名称过长。

##### （3）血缘项目数据库参数配置

进入血缘工具项目管理页面，选中对应项目，点击「编辑」，在数据库相关配置项中设置 MySQL 连接信息及应用名称。

![项目数据库配置2](docs/images/lineage-06.png)
![项目数据库配置1](docs/images/lineage-05.png)

##### （4）批量写入及静态分析性能优化

对于大型企业项目，建议结合以下配置控制静态分析及数据库写入成本：

| 配置参数 | 推荐初始值 | 说明 |
|---|---|---|
| Class 解析过滤 | 业务包白名单 | 优先减少无关分析数据 |
| 解析线程数 | 保留默认值 | 根据构建机 CPU、内存及数据库负载调整 |
| 数据库批量写入数量 | 1000（建议初始值） | 根据实际写入性能调整 |
| rewriteBatchedStatements | true | 优化适用的 JDBC 批量写入 |
| 并发静态分析任务 | 初期建议 1 个 | 根据构建机及数据库负载逐步增加 |

不建议在未进行性能测试的情况下盲目增加线程数量及批量写入大小。过高的并发可能导致数据库连接竞争、内存占用增加、事务处理压力及磁盘 I/O 饱和。

##### （5）数据库数据清理

建议定期检查数据库容量，及时清理已经废弃且确认不再需要的项目分析数据。

#### 4.2.3 项目资源规则（TDMQ / CRS）

##### 4.2.3.1 功能说明

`lineage-resource-rules.json` 是全链路血缘分析模块提供的项目级资源识别配置文件，用于配置 TDMQ、CRS 等企业中间件 SDK 的资源识别规则。

JACG 原生静态分析负责识别 Java 方法调用关系，全链路血缘分析模块在此基础上，根据资源规则识别中间件调用的资源类型、操作类型，并尝试解析 Topic、Redis Key 等具体资源名称。

通过配置资源规则，可以适配不同版本的中间件 SDK，无需针对每个业务项目修改 Server 源码。

资源规则仅对当前项目生效，不影响其他项目。

##### 4.2.3.2 配置文件初始化

新建项目时，系统自动在项目配置目录下初始化资源规则文件：

```text
project_conf/<项目ID>/lineage-resource-rules.json
```

默认配置内容：

```json
{
  "version": "1",
  "rules": []
}
```

默认不启用任何项目自定义资源规则，避免不同业务项目之间出现错误识别。

![项目资源规则文件](docs/images/lineage-07.png)

##### 4.2.3.3 页面配置方式

进入项目管理页面，选择目标项目，打开「编辑项目配置参数」窗口，切换至「血缘资源规则」页签。

页面支持：

- 查看及编辑当前项目的资源规则 JSON。
- 查看规则配置说明。
- 加载 TDMQ、CRS 示例规则。
- 格式化 JSON。
- 校验资源规则合法性。
- 恢复默认空规则配置。
- 通过「应用」或「确定」保存配置。

资源规则文件保存在服务端当前项目的配置目录中，不需要使用人员手动登录构建机修改文件。

![血缘资源规则配置页面](docs/images/lineage-08.png)

##### 4.2.3.4 CRS 规则配置示例

以 Spring Data Redis 的 `ValueOperations.get()` 方法为例：

```json
{
  "version": "1",
  "rules": [
    {
      "id": "redis-value-get",
      "type": "CRS",
      "owner": "org.springframework.data.redis.core.ValueOperations",
      "method": "get",
      "signature": "org.springframework.data.redis.core.ValueOperations:get(java.lang.Object)",
      "operation": "READ",
      "resourceArg": 1
    }
  ]
}
```

当业务代码调用：

```java
redisTemplate.opsForValue().get("order:1001");
```

如果静态调用关系与资源规则匹配，血缘分析模块将识别该调用为 CRS 资源读取操作，并尝试解析第一个参数对应的 Redis Key。

##### 4.2.3.5 TDMQ 规则配置示例

以下使用示意性的企业 TDMQ SDK 类名及方法签名，实际配置时需要替换为业务项目所使用的 SDK。

```json
{
  "version": "1",
  "rules": [
    {
      "id": "tdmq-sync-send",
      "type": "TDMQ",
      "owner": "com.company.tdmq.TdmqTransportSender",
      "method": "syncSendMsg",
      "signature": "com.company.tdmq.TdmqTransportSender:syncSendMsg(java.lang.String,java.lang.String,java.lang.String)",
      "operation": "SEND",
      "resourceArg": 2
    },
    {
      "id": "tdmq-sync-send-with-trace",
      "type": "TDMQ",
      "owner": "com.company.tdmq.TdmqTransportSender",
      "method": "syncSendMsg",
      "signature": "com.company.tdmq.TdmqTransportSender:syncSendMsg(java.lang.String,java.lang.String,java.lang.String,java.lang.String)",
      "operation": "SEND",
      "resourceArg": 3
    }
  ]
}
```

上述规则分别匹配三个参数及四个参数的 `syncSendMsg` 方法重载，并根据不同的参数位置解析 Topic。

##### 4.2.3.6 配置字段说明

| 字段 | 是否必填 | 说明                                                  |
|---|---|-----------------------------------------------------|
| version | 建议填写 | 配置文件版本，建议使用 `"1"`                                   |
| rules | 是 | 项目资源规则集合                                            |
| id | 是 | 规则唯一标识，例如 redis-value-get，用于识别规则命中证据。同一文件内不能重复      |
| type | 是 | 资源类型，仅支持 TDMQ、CRS                                   |
| owner | 是 | 目标方法所属类或接口的完整类名                                     |
| method | 是 | 目标方法名称                                              |
| signature | 否 | 完整方法签名，用于精确匹配重载                                     |
| operation | 是 | 资源操作类型，如 SEND、SEND_ASYNC、READ、WRITE、DELETE，不限制为固定枚举 |
| resourceArg | 否 | Topic 或 Key 在方法形参中的位置，从 1 开始，不包含调用对象  |

`signature` 使用完整类名、方法名及泛型擦除后的参数类型，不包含返回类型。

格式如下：

```text
完整类名:方法名(参数类型1,参数类型2)
```

省略 `signature` 时，按照完整类名和方法名称匹配同名重载，不支持通配符。

如果不同重载的资源参数位置不同，应分别配置精确方法签名，避免错误识别 Topic 或 Key。

##### 4.2.3.7 资源名称静态解析说明

资源规则命中仅表示静态调用关系符合对应的资源识别规则，不代表一定能够解析出具体资源名称。

对于字符串常量、部分静态配置及能够追踪的参数传递场景，血缘分析模块可尝试解析具体 Topic 或 Redis Key。

对于运行时动态生成、外部配置中心获取及其他静态分析无法确定的资源名称，可能仅展示资源类型、操作类型及相关调用证据。

当前版本不提供运行时资源探测，不要求业务应用实际启动，也不要求连接 TDMQ 或 Redis 中间件。

##### 4.2.3.8 配置生效及维护建议

仅修改资源规则时，保存配置后重新执行全链路血缘查询，并检查资源识别结果及诊断信息，一般无需重新执行 JACG 静态分析。

如果同时修改以下内容，则需要重新执行静态分析：

- 业务工程 JAR 文件。
- Class 或 Method 解析过滤规则。
- 影响方法调用及参数信息采集的静态分析配置。

项目之间的资源规则相互独立。复制项目时，可继承源项目的资源规则配置，后续修改仅对复制后的项目生效。

### 4.3 执行静态分析

选中项目，点击「执行静态分析」，通过「查询执行记录」确认最近一次执行成功。若失败，可通过执行记录及「打开日志目录」排查。

静态分析负责建立方法、调用关系等基础数据。血缘工作台查询复用这些数据，不会每次重新分析整个 JAR。上下游默认模板由工作台自动定位，无须逐个手动生成调用链。

![静态分析](docs/images/lineage-09.png)
![静态分析执行记录](docs/images/lineage-10.png)

### 4.4 进入及切换工作台

在项目详情点击「血缘分析」。使用顶部「当前项目」下拉框切换项目；新增项目或重新分析后点击「刷新项目」。确认页面显示正确的项目名称及分析批次，再进行查询。

若最新分析失败、正在执行、JAR 已变化或缺少必要模板，工作台可能拒绝查询。应修复原因并重新分析，而不是继续使用旧结果！

> 源码根目录必须配置！

![进入血缘工作台](docs/images/lineage-11.png)

## 5. 项目血缘配置

项目血缘配置是全链路血缘分析模块在 JACG 原生静态分析能力基础上提供的项目级扩展配置，主要解决以下三个问题：

- **SQL 如何解析**：使用哪种数据库 SQL 方言解析 MyBatis、JDBC 中的 SQL。
- **SQL 从哪里扫描**：扫描哪些业务模块中的 Mapper XML 等 SQL 资源。
- **业务配置从哪里读取**：从哪个源码资源目录读取静态配置，辅助解析 Feign、TDMQ、CRS 等资源涉及的配置占位符。

JACG 原生配置决定分析哪些 Java 类、方法及调用关系，项目血缘配置则决定如何在已有静态分析结果的基础上进一步识别业务资源。

### 5.1 配置入口及初始化

进入项目管理页面，选择目标项目，打开「编辑项目配置参数」窗口，切换至「血缘分析配置」页签可以进行血缘分析配置。

新建项目时，系统自动在项目配置目录下初始化血缘分析配置文件：

```text
project_conf/<项目ID>/lineage-visual.json
```

默认配置如下：

```json
{
  "dialect": "MYSQL",
  "nestedJarPrefix": "",
  "scanMode": "AUTO",
  "resourcesMode": "AUTO",
  "resourcesCustom": ""
}
```

配置字段说明：

| 配置字段 | 默认值 | 功能说明 |
|---|---|---|
| dialect | MYSQL | 业务 SQL 解析方言 |
| scanMode | AUTO | SQL 资源扫描范围 |
| nestedJarPrefix | 空 | 自定义嵌套 JAR 文件名前缀 |
| resourcesMode | AUTO | 源码配置目录定位方式 |
| resourcesCustom | 空 | 手动指定的源码配置目录相对路径 |

配置按项目独立保存，不同项目之间互不影响。复制项目时继承源项目的血缘分析配置，后续修改独立生效。

重新执行静态分析不会覆盖已经保存的血缘分析配置。

对于符合标准工程结构的业务项目，通常直接使用默认配置即可，无需额外调整。

![血缘分析配置页签](docs/images/lineage-12.png)

### 5.2 SQL 方言

SQL 方言用于指定血缘分析引擎解析业务 SQL 时采用的数据库语法规范，主要影响 MyBatis、JDBC 等数据库访问资源的 SQL 解析、数据表识别及操作类型识别。

| 选项 | 用途 | 使用建议 |
|---|---|---|
| MYSQL | MySQL SQL 语法解析 | 默认选项，适用于 MySQL 业务系统 |
| GAUSS | Gauss 类数据库 SQL 语法解析 | 根据业务数据库类型选择，具体语法覆盖以实际解析结果为准 |

![SQL 血缘解析框架](docs/images/lineage-jg-01.png)

#### 5.2.1 与 JACG 分析数据库的区别

SQL 方言与 JACG 分析数据库属于两个不同的配置概念。

| 对比项 | JACG 分析数据库 | SQL 方言 |
|---|---|---|
| 配置位置 | jacg 数据库配置 | 血缘分析配置 |
| 功能用途 | 存储静态分析结果 | 解析业务系统 SQL |
| 配置对象 | 血缘工具使用的数据库 | 被分析业务系统使用的 SQL 语法 |
| 是否需要连接数据库 | 是 | 否 |
| 是否执行业务 SQL | 否 | 否 |

例如：

| JACG 分析数据库 | 业务数据库 | SQL 方言 |
|---|---|---|
| H2 | MySQL | MYSQL |
| MySQL | MySQL | MYSQL |
| H2 | Gauss 类数据库 | GAUSS |
| MySQL | Gauss 类数据库 | GAUSS |

应根据被分析业务系统使用的 SQL 语法选择方言，而不是根据 JACG 自身使用的存储数据库选择。

SQL 解析属于静态分析过程，不需要启动业务应用，也不需要连接业务数据库。

### 5.3 SQL 资源扫描范围

企业业务工程通常采用 Maven 多模块结构，并最终打包为 Spring Boot Fat JAR。

业务 Mapper XML 等 SQL 资源可能位于主 JAR 中，也可能分布在 `BOOT-INF/lib/` 下的多个嵌套 JAR 中。

SQL 资源扫描范围用于控制血缘分析引擎需要扫描哪些嵌套模块，减少无关第三方依赖中的 SQL 资源干扰，提高分析效率。

当前支持以下三种扫描模式：

| 模式 | 配置值 | 功能说明 | 使用建议 |
|---|---|---|---|
| 跟随 JACG 分析范围 | AUTO | 根据 JACG 分析记录匹配已分析的嵌套模块 | 默认选项，推荐日常使用 |
| 自定义模块范围 | CUSTOM | 按嵌套 JAR 文件名前缀选择模块 | 适用于已知 SQL 资源分布范围的项目 |
| 扫描全部模块 | ALL | 扫描所有受支持的嵌套 JAR | 主要用于排查 SQL 资源遗漏 |

![源码配置目录](docs/images/lineage-13.png)

#### 5.3.1 跟随 JACG 分析范围（AUTO）

AUTO 模式复用 JACG 已有静态分析记录定位业务模块，无需用户额外配置嵌套 JAR 文件名前缀。

主要优势：

- 尽量保持 Java 调用关系与 SQL 资源扫描范围一致。
- 减少无关第三方依赖中的 SQL 资源扫描。
- 降低重复 Mapper、无关 Mapper 对分析结果的干扰。
- 减少大型多模块工程的额外配置成本。

对于包含大量第三方依赖 JAR 的企业业务工程，推荐优先使用 AUTO 模式。

需要注意，AUTO 模式依赖已有 JACG 分析记录，不保证覆盖未被纳入分析范围的所有模块。

#### 5.3.2 自定义模块范围（CUSTOM）

CUSTOM 模式用于明确指定需要扫描的嵌套 JAR 模块范围。

例如业务工程包含以下模块：

```text
BOOT-INF/lib/
├── order-controller-1.0.0.jar
├── order-service-1.0.0.jar
├── order-mapper-1.0.0.jar
├── order-interfaces-1.0.0.jar
├── company-common-1.0.0.jar
└── ...
```

如果 Mapper XML 全部集中在 `order-mapper` 模块中，可以配置：

```text
order-mapper-
```

如果 SQL 资源分布在多个业务模块或公共组件中，可以填写多个前缀，使用英文逗号分隔：

```text
order-mapper-,company-common-
```

CUSTOM 模式适用于以下场景：

- Mapper XML 集中分布在一个或少量业务模块中。
- 企业内部具有明确的模块命名规范。
- AUTO 模式未能覆盖部分 SQL 资源所在模块。
- 希望进一步限制 SQL 资源扫描范围。

**注意事项：**

- 前缀匹配的是嵌套 JAR 文件名，不是 Java 包名、Maven GroupId 或源码目录名称。
- 多模块工程不一定需要配置自定义前缀，关键在于 SQL 资源的实际打包位置。
- 主 JAR 内的资源仍按现有扫描器规则处理。
- 前缀配置过于宽泛可能引入无关模块，配置过于严格则可能遗漏 SQL 资源。

#### 5.3.3 扫描全部模块（ALL）

ALL 模式扫描所有受支持的嵌套 JAR，不再通过 AUTO 或 CUSTOM 模式限制嵌套模块范围。

主要用于以下问题排查：

- Mapper 方法存在调用关系，但未识别出对应 SQL。
- SQL 资源所在模块不明确。
- 怀疑 AUTO 或 CUSTOM 模式遗漏了部分业务模块。
- 排查公共组件中的 Mapper XML。

ALL 模式可能增加扫描耗时，并引入第三方依赖中的无关 Mapper 或重复 Mapper。

对于包含数百个依赖 JAR 的大型企业工程，不建议长期使用 ALL 模式。

建议定位 SQL 缺失原因后，恢复 AUTO 模式，或者通过 CUSTOM 模式精确指定相关模块。

#### 5.3.4 扫描范围与分析边界

SQL 资源扫描范围不能替代 JavaCG2 Class、Method 解析过滤配置。

如果某个业务类或方法的调用关系已经在 JACG 静态分析阶段被过滤，即使将 SQL 资源扫描范围调整为 ALL，也无法恢复缺失的 Java 方法调用关系。

此外，深层嵌套 JAR、特殊归档结构及未被当前扫描器支持的资源形式仍存在分析限制，应结合实际扫描结果及诊断信息进行判断。

### 5.4 源码配置目录

源码配置目录用于定位业务工程中的静态配置文件，辅助血缘分析引擎解析 Java 代码中的配置占位符。

企业业务工程通常不会直接在 Java 代码中写死 Feign 目标应用名称、接口路径前缀或中间件资源名称，而是通过配置文件进行管理。

例如：

```java
@FeignClient(
    name = "${lineage.feignClient.order.name:E00000ORDER0}",
    contextId = "OrderFeignClient"
)
public interface OrderFeignClient {

    @PostMapping(
        name = "E00000ORDER0.getOrder",
        path = "${lineage.feignClient.order.urlPrefix:}/v1/getOrders"
    )
    Response<VoidVo> getOrder(Request<OrderBo> request);
}
```

对应的 `application.yml` 配置：

```yaml
lineage:
  feignClient:
    order:
      name: E00000ORDER0
      urlPrefix: /CTX
```

当源码配置目录定位成功，并且上述配置能够被静态解析时，血缘分析引擎可以进一步识别：

| 识别内容 | 静态解析结果 |
|---|---|
| Feign 目标应用名称 | E00000ORDER0 |
| 接口路径前缀 | /CTX |

源码配置目录主要用于提高 Feign 资源识别准确率，也可为当前解析器支持的其他资源配置占位符解析提供辅助信息。

#### 5.4.1 自动定位（AUTO）

AUTO 为默认模式，系统按照约定的业务工程目录结构自动定位源码资源目录。

优先查找源码根目录下直属的 Bootstrap 模块：

```text
*-bootstrap/src/main/resources
```

其次查找源码根目录下的标准资源目录：

```text
src/main/resources
```

以 Demo 工程为例：

```text
java-all-call-graph-test/
├── java-all-call-graph-test-controller/
├── java-all-call-graph-test-service/
├── java-all-call-graph-test-mapper/
├── java-all-call-graph-test-interfaces/
└── java-all-call-graph-test-bootstrap/
    └── src/
        └── main/
            └── resources/
                ├── application.yml
                ├── application-dev.yml
                ├── application-unit.yml
                └── mapper/
```

系统优先定位到：

```text
java-all-call-graph-test-bootstrap/src/main/resources
```

对于符合标准企业多模块工程结构的项目，推荐直接使用 AUTO 模式。

#### 5.4.2 手动指定（CUSTOM）

当业务工程不符合默认目录规范，或者自动定位结果不符合预期时，可以使用 CUSTOM 模式手动指定源码资源目录。

填写相对于项目源码根目录的路径，例如：

```text
java-all-call-graph-test-bootstrap/src/main/resources
```

其他业务工程也可以根据实际模块结构配置：

```text
order-start/src/main/resources
```

或者：

```text
application-server/src/main/resources
```

**注意事项：**

- 必须填写相对于项目源码根目录的路径。
- 不允许填写绝对路径或包含 `..` 的路径。
- 不要填写业务 JAR 文件路径。
- 不要填写单个 `application.yml` 文件路径。
- 指定目录应为实际存放业务静态配置文件的资源目录。
- 保存后应进入全链路血缘工作台确认实际定位结果。

#### 5.4.3 静态配置解析范围及限制

当前配置解析机制会排除以下配置文件，以减少开发及单元测试环境配置对识别结果的干扰：

```text
application-dev.yml
application-unit.yml
```

源码配置解析属于静态分析能力，不等同于 Spring Boot 应用启动时的完整配置加载过程。

对于以下场景，当前静态分析可能无法获取最终实际配置值：

- 外部配置中心动态下发的配置。
- 操作系统环境变量。
- JVM 启动参数。
- Spring Profile 运行时配置覆盖。
- 运行时动态计算或修改的配置。
- 其他无法通过静态分析确定的配置来源。

因此，血缘分析结果中的应用名称、接口路径、Topic 或 Redis Key 等信息，应理解为基于当前静态证据获得的资源识别结果，不代表实际运行环境中的最终运行时状态。

![源码配置目录](docs/images/lineage-14.png)

### 5.5 全链路血缘工作台配置摘要

项目血缘配置统一在项目管理页面维护，全链路血缘工作台不再提供独立的配置编辑及保存功能。

进入全链路血缘工作台后，系统自动加载当前项目已经保存的血缘分析配置，并以只读摘要形式展示。

主要展示内容包括：

- 当前项目使用的 JACG 分析数据库类型。
- SQL 方言。
- SQL 资源扫描范围。
- 自定义模块前缀（CUSTOM 模式）。
- 源码配置目录定位方式。
- 源码配置目录实际定位结果。
- 资源目录定位诊断信息。

切换项目时，自动加载对应项目的血缘分析配置。

如需修改配置，应返回项目管理页面，通过「编辑项目配置参数」窗口中的「血缘分析配置」页签进行修改。

保存后重新进入或刷新全链路血缘工作台，再执行血缘查询。

#### 5.5.1 源码配置目录定位诊断

工作台默认展示简化后的定位状态，详细原始诊断 JSON 默认折叠。

当源码配置目录定位异常、Feign 配置占位符未正确解析或其他静态配置识别结果不符合预期时，可以展开「查看详细定位诊断」进行排查。

诊断结果示例：

```json
{
  "status": "RESOLVED",
  "locationMode": "BOOTSTRAP",
  "resourcesPath": ".../java-all-call-graph-test-bootstrap/src/main/resources",
  "candidates": [
    ".../java-all-call-graph-test-bootstrap/src/main/resources"
  ],
  "diagnostics": []
}
```

诊断字段说明：

| 字段 | 功能说明 |
|---|---|
| status | 源码配置目录定位状态 |
| locationMode | 实际采用的目录定位方式 |
| resourcesPath | 最终定位到的资源目录 |
| candidates | 定位过程中发现的候选资源目录 |
| diagnostics | 定位过程中的诊断信息 |

其中，`RESOLVED` 表示源码资源目录已经成功定位，`BOOTSTRAP` 表示通过 Bootstrap 模块目录定位。

`diagnostics` 为空表示本次目录定位没有返回诊断信息，不代表所有业务配置占位符均已成功解析。

![工作台项目血缘配置摘要](docs/images/lineage-15.png)

![源码配置目录详细诊断](docs/images/lineage-16.png)

### 5.6 项目血缘配置与其他分析配置的区别

项目血缘分析涉及多个不同层面的配置，各类配置的控制对象及生效方式不同。

| 配置项 | 控制对象 | 所属配置 | 修改后的操作 |
|---|---|---|---|
| JAR 路径及归档过滤 | 待分析归档文件及资源 | JavaCG2 原生配置 | 重新静态分析 |
| Class 解析过滤 | Java 类及相关分析范围 | JavaCG2 EL 配置 | 重新静态分析 |
| Method 解析过滤 | Java 方法及相关调用关系 | JavaCG2 EL 配置 | 重新静态分析 |
| JACG 数据库配置 | 静态分析结果存储位置 | jacg 数据库配置 | 切换分析数据库后重新静态分析 |
| SQL 方言 | 业务 SQL 语法解析 | 血缘分析配置 | 保存配置并重新查询 |
| SQL 资源扫描范围 | Mapper XML 等归档资源 | 血缘分析配置 | 保存配置并重新查询 |
| 源码配置目录 | 业务静态配置文件 | 血缘分析配置 | 保存配置并重新查询 |
| TDMQ / CRS 资源规则 | 企业中间件 SDK 资源识别 | 血缘资源规则 | 保存配置并重新查询 |

其中：

- JavaCG2 原生配置主要作用于基础静态分析阶段。
- 血缘分析配置主要作用于全链路血缘查询阶段。
- 血缘资源规则主要作用于项目自定义中间件资源识别阶段。

血缘分析配置及血缘资源规则均不能恢复已经被基础静态分析过滤掉的调用关系。

### 5.7 推荐配置

对于符合标准多模块工程结构的业务项目，推荐采用以下配置：

| 配置项 | 推荐值 | 说明 |
|---|---|---|
| SQL 方言 | MYSQL | 根据业务数据库实际类型调整 |
| SQL 资源扫描范围 | AUTO | 优先复用 JACG 分析范围 |
| 自定义模块前缀 | 空 | 仅 CUSTOM 模式需要填写 |
| 源码配置目录 | AUTO | 优先自动定位 Bootstrap 模块 |
| 手动指定资源目录 | 空 | 仅 CUSTOM 模式需要填写 |
| TDMQ / CRS 资源规则 | 按实际 SDK 配置 | 参见 4.2.3 项目资源规则 |

对于包含数百个依赖 JAR 的大型企业工程，建议同时结合第 4.2.1 节中的 Class 解析 EL 白名单配置，优先保留业务代码及必要的企业公共组件。

不建议为了排查少量 SQL 或资源识别问题，直接扩大整个 JACG 静态分析范围。

建议根据问题类型依次排查：

1. 确认相关业务类、方法及调用关系是否已经被 JACG 静态分析采集。
2. 确认业务 SQL 方言配置是否正确。
3. 确认 Mapper XML 等 SQL 资源是否已经正确打包。
4. 检查 AUTO 模式是否覆盖 SQL 资源所在模块。
5. 必要时切换 CUSTOM 或临时使用 ALL 模式排查。
6. 确认源码配置目录是否正确定位。
7. 检查 TDMQ / CRS 资源规则是否与实际 SDK 方法签名一致。
8. 结合血缘查询结果中的诊断信息进一步定位问题。

### 5.8 配置生效及维护说明

仅修改 SQL 方言、SQL 资源扫描范围、源码配置目录或 TDMQ / CRS 资源规则时，一般无需重新执行 JACG 静态分析。

保存配置后，刷新全链路血缘工作台并重新执行血缘查询即可。

如果同时修改了业务代码、业务 JAR、Class / Method 解析过滤规则，或者其他影响基础调用关系及参数信息采集的配置，则必须重新执行 JACG 静态分析。

项目血缘配置文件与项目资源规则文件分别独立维护：

```text
project_conf/<项目ID>/
├── lineage-visual.json
└── lineage-resource-rules.json
```

| 配置文件 | 功能用途 |
|---|---|
| lineage-visual.json | 管理 SQL 方言、SQL 扫描范围及源码配置目录 |
| lineage-resource-rules.json | 管理 TDMQ、CRS 等项目自定义资源识别规则 |

两个配置文件均在新建项目时自动初始化，并通过项目配置页面统一维护。

正常使用过程中，无需登录构建机手动修改配置文件，也无需针对不同业务项目修改 Server 源码。

## 6. 方法查询

适用于已知 Java 类名和方法名，希望查看该方法上下游影响的场景。

1.  查询方式选择「方法查询」。
2.  输入 `完整类名:方法名`，例如 `demo.lineage.controller.ComprehensiveScenarioController:all`。
3.  设置深度（默认 15，允许 1–50）。
4.  点击「定位并分析」。只有一个候选时自动查询；多个候选时选择具体签名，点击「分析所选方法」。
5.  查看图形和资源汇总。

输入框支持长文本自动换行，但一次只接受一个查询目标。候选方法下方可查看完整签名。深度是调用链层数限制，不是资源数量；深度不足可能导致远端资源未被发现，复杂项目应按需增加。

![方法查询](docs/images/lineage-17.png)

## 7. 变更行查询

适用于已知 Git Diff 对应 Java 文件和变更后行号，但不知道所属方法的场景。

1.  查询方式选择「变更行查询」。
2.  输入相对于项目源码根目录的 Java 文件路径，包含必要的子模块目录。
3.  输入变更后源码行号（从 1 开始）。
4.  选择匹配方式，点击「定位并分析」。
5.  如果存在多个候选，确认完整签名并点击「分析所选方法」。

![变更行查询](docs/images/lineage-18.png)

### 7.1 两种匹配方式

| 对比项       | 精确签名（FULL_SIGNATURE） | 类名+方法名（CLASS_METHOD）    |
|--------------|----------------------------|--------------------------------|
| 匹配依据     | 类名、方法名、参数类型     | 类名、方法名                   |
| 重载方法     | 仅匹配对应签名             | 返回同名重载候选               |
| 适用场景     | 明确变更方法，优先推荐     | 类型无法解析或需要查看同名重载 |
| 页面查询     | 单个选定方法               | 单个选定方法                   |
| 批量分析语义 | 精确匹配目标               | 可分析全部匹配重载             |

例如类中有 `update(Long)` 和 `update(String)`，若变更位于前者，精确签名只匹配 `update(Long)`；类名+方法名返回两个候选，页面仍需选择一个进行分析。

### 7.2 变更行边界

空行、注释、import 变更行不单独触发分析。当前页面是单文件单行定位。

## 8. 如何阅读分析结果

### 8.1 顶部统计

| 指标     | 含义                                              |
|----------|---------------------------------------------------|
| 上游 API | 当前查询识别到的业务入口汇总数量                  |
| 数据库表 | 当前查询识别到的不同表数量                        |
| 存储过程 | 当前查询识别到的过程名称数量                      |
| SQL 证据 | 调用及 SQL 来源证据记录数量，同一资源可有多条证据 |
| FEIGN / TDMQ / JVM_CACHE / CRS | 当前页面按对应类型的中间件证据条数统计，并非唯一资源数量 |

例如 2 张表、4 条 SQL 证据，不表示执行了 4 次数据库操作，也不表示有 4 张表。

![资源统计](docs/images/lineage-19.png)

TODO...