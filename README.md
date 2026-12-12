# Java 全链路血缘分析工具（java-all-call-graph-server）

**适用版本：V0.8.0**  
**编制日期：2026-12-12**

## 文档导航

| 章节                              | 主要内容                                 |
|---------------------------------|--------------------------------------|
| [1. 工具简介](#1-工具简介)              | 工具定位、核心能力、识别架构及分析边界                  |
| [2. 快速开始](#2-快速开始)              | 从分析材料准备到血缘查询的完整操作流程                  |
| [3. 使用前准备](#3-使用前准备)            | 业务 JAR、Java 源码及分析材料准备                |
| [4. 项目管理与静态分析](#4-项目管理与静态分析)    | 项目创建、静态分析配置、分析执行及工作台入口               |
| [5. 血缘分析配置](#5-血缘分析配置)          | SQL 解析、资源扫描、源码定位、统一资源规则及 LiteFlow 配置 |
| [6. 血缘查询](#6-血缘查询)              | 方法查询、变更行查询及查询参数说明                    |
| [7. 如何阅读分析结果](#7-如何阅读分析结果)      | 上下游血缘图、资源影响汇总、调用证据及 LiteFlow 编排关系    |
| [8. 诊断信息与问题排查](#8-诊断信息与问题排查)    | 各类诊断信息、异常原因及排查思路                     |
| [9. 技术栈、环境依赖与部署](#9-技术栈环境依赖与部署) | 核心组件版本、工程结构、IDEA 启动、Maven 构建及服务部署    |
| [10. 项目与模板日常管理](#10-项目与模板日常管理)  | 项目及模板维护、分析数据管理、备份与恢复                 |
| [11. 应用目录与文件](#11-应用目录与文件)      | 应用目录结构、配置文件、分析数据库及数据存储               |
| [12. 项目来源与维护说明](#12-项目来源与维护说明)  | 上游项目来源、工程整合、二次开发、版本维护及许可证说明          |
| [13. 变更日志](#13-变更日志)            | 版本发布记录、功能新增、功能优化及问题修复                |

## 1. 工具简介

本工具是一款面向 Java 业务系统的全链路静态代码血缘分析工具，基于 java-all-call-graph（JACG）静态分析体系进行二次开发，旨在解决复杂业务系统中调用关系梳理困难、代码变更影响范围不明确、业务资源依赖关系难以追溯等问题。

工具以业务 JAR 及 Java 源码为分析基础，在原有 Java 方法调用关系之上，融合 SQL 解析、数据库资源识别、远程服务识别、中间件资源识别及 LiteFlow 静态编排关系，建立从业务接口、Java 方法、业务流程到业务资源的全链路血缘关系。

本工具保留原有 JACG 项目管理、静态分析、模板管理及调用链查询等功能，并在此基础上提供独立的全链路血缘分析工作台，支持通过方法查询及变更行查询分析上下游调用关系与关联业务资源。

**核心能力**

| 功能分类         | 能力说明                                   |
|--------------|----------------------------------------|
| Java 调用关系    | 基于 JACG 静态分析数据，识别 Java 方法上下游调用关系       |
| API 接口识别     | 识别 Spring Controller 接口及关联业务方法         |
| SQL 解析       | 识别 MyBatis、JDBC 等 SQL 来源，支持动态 SQL 变体解析 |
| 数据库资源识别      | 识别数据库表、存储过程及相关操作类型                     |
| FEIGN 识别     | 识别远程服务调用及关联接口信息                        |
| MQ 识别        | 基于统一资源规则识别消息操作及关联 Topic                |
| REDIS 识别     | 基于统一资源规则识别 Redis 操作及关联 Key             |
| JVM_CACHE 识别 | 基于统一资源规则识别 JVM 本地缓存操作及关联 Key           |
| FTP 识别       | 基于统一资源规则识别文件传输操作及关联文件路径                |
| LiteFlow 识别  | 识别静态流程定义、组件编排及 Java 实现方法，融合上下游血缘关系     |
| 变更影响分析       | 根据 Java 源码变更行定位所属方法，分析潜在影响范围           |
| 血缘可视化        | 提供上下游血缘图、LiteFlow 流程编排图、资源影响汇总及结果导出    |
| 分析诊断         | 提供调用证据、资源解析状态、分析提示及异常诊断信息              |

**适用场景**

- 业务系统调用关系及业务流程梳理。
- Java 代码变更影响范围评估。
- 数据库、远程服务及中间件资源依赖分析。
- LiteFlow 业务流程及组件影响分析。
- 业务系统重构、模块拆分及技术架构调整。
- 回归测试范围评估及测试场景制定。
- 大型企业业务系统的代码依赖关系治理。

### 1.1 总体架构

![总体架构](docs/images/lineage-jg-1-1.png)

工具整体以 JACG 基础静态分析数据为核心，通过专项资源识别、框架编排识别及统一血缘分析，形成完整的静态代码血缘分析体系。

整体分析过程主要包括以下层次：

- **基础静态分析**：对业务 JAR 执行静态分析，建立 Java 类、方法及方法调用关系等基础数据。
- **资源与框架识别**：结合业务 JAR 中的静态资源文件、方法调用信息及项目配置，识别 SQL、数据库资源、远程服务、中间件资源及 LiteFlow 编排关系。
- **统一血缘分析**：将 Java 方法调用关系、业务资源依赖关系及 LiteFlow 隐式调用关系进行融合，构建上下游血缘关系。
- **血缘查询与结果展示**：通过方法查询或变更行查询，提供血缘关系图、资源影响汇总、节点详情、调用证据、诊断信息及结果导出能力。

各专项识别能力建立在基础静态分析数据之上，并通过统一血缘分析工作台提供查询及结果展示。

### 1.2 SQL 与数据库资源识别架构

![数据库资源识别架构](docs/images/lineage-jg-1-2.png)

基于 Java 方法调用关系，结合业务 JAR 中的 Mapper XML、MyBatis 注解及 JDBC 调用等信息，提取并解析 SQL 语句，建立 Java 方法、SQL 与数据库资源之间的血缘关系。

主要支持能力：

- **SQL 来源识别**：支持 MyBatis XML、MyBatis 注解及 JDBC 等 SQL 来源。
- **动态 SQL 解析**：支持常见 MyBatis 动态 SQL 标签、条件组合及 SQL 变体展开。
- **SQL 方言支持**：支持 MySQL、GaussDB 等 SQL 方言解析。
- **数据库资源识别**：统一识别数据库表与存储过程，并关联对应的 SQL 调用证据。
- **操作类型识别**：识别 SELECT、INSERT、UPDATE、DELETE、CALL 等数据库操作。
- **解析诊断**：对动态替换、无法静态确定的 SQL、解析失败及变体数量超限等场景提供诊断信息。

数据库资源识别采用内置识别规则，无需额外配置资源匹配规则。支持通过项目血缘配置调整 SQL 方言、资源扫描范围及动态 SQL 变体数量上限。

### 1.3 统一资源识别架构（远程服务与中间件）

![统一资源识别架构](docs/images/lineage-jg-1-3.png)

基于 Java 方法调用关系，通过内置识别器与统一资源规则识别器，识别业务代码中涉及的远程服务及中间件资源，建立 Java 方法与外部业务资源之间的血缘关系。

资源识别采用两种机制：

| 资源类型      | 识别方式 | 说明              |
|-----------|------|-----------------|
| FEIGN     | 内置识别 | 识别 Feign 远程服务调用 |
| MQ        | 规则配置 | 识别消息队列相关资源      |
| REDIS     | 规则配置 | 识别 Redis 缓存相关资源 |
| JVM_CACHE | 规则配置 | 识别 JVM 本地缓存相关资源 |
| FTP       | 规则配置 | 识别 FTP 文件传输相关资源 |

FEIGN 保留独立的内置识别器，MQ、REDIS、JVM_CACHE、FTP 统一采用配置驱动的资源识别机制，不依赖特定厂商或固定的中间件 SDK。

通过项目级配置文件 `lineage-resource-rules.json`，可根据实际业务场景配置目标类、方法、方法签名及资源参数位置等匹配规则，适配不同的中间件客户端、企业级 SDK 及自定义业务封装组件。

主要特点：

- **统一配置**：四类可配置资源采用统一的规则定义与识别机制。
- **项目隔离**：不同项目可独立配置资源识别规则。
- **灵活扩展**：支持通过调整规则适配不同的业务组件，无需针对每种 SDK 单独开发识别器。
- **调用追溯**：保留资源关联的 Java 方法及调用证据，便于定位实际业务代码。
- **配置驱动**：未配置有效规则时，不产生对应的 MQ、REDIS、JVM_CACHE、FTP 资源识别结果。

### 1.4 LiteFlow 识别架构

![LiteFlow识别架构](docs/images/lineage-jg-1-4.png)

针对 LiteFlow 框架通过 EL 表达式进行业务流程编排的特点，在 JACG 原有 Java 方法调用关系的基础上，补充 LiteFlow 静态编排关系识别能力，解决传统 Java 静态分析无法直接识别框架隐式调用关系的问题。

通过扫描业务 JAR 中的 LiteFlow XML 编排规则、执行入口及组件实现，解析 EL 表达式，建立 Chain、Component 与 Java 方法之间的静态索引关系，并将编排关系融合至统一血缘分析模型。

主要支持能力：

- **编排规则扫描**：扫描并解析 LiteFlow XML 中的 Chain 定义及 EL 表达式。
- **执行入口识别**：支持标准 LiteFlow 执行入口及自定义封装执行入口。
- **组件实现识别**：支持标准组件及自定义组件实现，建立组件 ID 与 Java 方法之间的映射关系。
- **编排语义识别**：支持顺序、并行、条件、分支、循环及嵌套 Chain 等编排关系。
- **静态索引管理**：支持 LiteFlow 静态索引持久化、缓存复用及失效管理。
- **双向血缘融合**：将 LiteFlow 隐式调用关系与 Java 方法调用关系融合，支持上下游血缘查询。
- **流程可视化**：支持 LiteFlow 流程图展示及与 Java 方法血缘图联动。
- **资源关联分析**：支持继续分析 LiteFlow 组件内部涉及的数据库、远程服务及中间件资源。
- **异常诊断**：对动态 Chain ID、缺失 Chain、缺失组件及无法静态解析的编排关系提供诊断信息。

通过项目级配置文件 `lineage-liteflow.json`，可配置 LiteFlow 分析开关、自定义执行入口及组件识别规则，以适配不同项目的框架封装方式。

### 1.5 分析能力与使用边界

本工具采用静态分析方式，无需启动业务应用，不依赖实际业务请求或运行时链路采集，也不要求连接被分析业务系统的数据库、Redis、MQ 或 FTP 等运行环境。

分析结果受业务代码实现方式、静态分析数据完整性、项目配置、框架支持范围及查询深度等因素影响。

#### 1.5.1 静态分析边界

- **运行时动态行为**：对于依赖运行时参数、反射调用、动态代理、外部配置中心或运行时生成代码的调用关系，无法保证完整识别。
- **动态参数解析**：对于无法静态确定的调用参数、资源名称及流程名称，系统可能返回部分解析或未解析结果。
- **分析数据完整性**：业务 JAR、Java 源码、静态资源文件及基础静态分析数据的完整性会影响血缘分析结果。
- **分析范围限制**：静态分析过滤规则、资源扫描范围、资源识别规则及查询深度等配置可能影响分析结果的覆盖范围。

#### 1.5.2 专项识别边界

| 分析类型         | 能力边界                                                            |
|--------------|-----------------------------------------------------------------|
| SQL 解析       | 以静态可获取的 SQL 为基础，不计算实际运行时参数及条件结果。SQL 变体数量限制及不支持的 SQL 语法可能影响解析完整性 |
| 数据库资源        | 当前主要分析粒度为数据库表、存储过程及相关操作，不提供数据库字段级数据血缘及实际数据流向追踪                  |
| 远程服务         | 识别当前项目中的远程服务调用关系，不代表已建立完整的跨应用、跨服务运行时调用链                         |
| 中间件资源        | 依赖有效的资源识别规则，动态 Topic、缓存 Key、文件路径等资源名称可能无法完整解析                   |
| LiteFlow     | 仅分析静态可识别的编排关系，不实际执行流程，不计算运行时分支选择、循环次数、线程调度及组件执行状态               |
| Java 源码变更行   | 支持根据 Java 源码行号定位所属方法，分析结果依赖源码与业务 JAR 的版本一致性                     |
| 非 Java 文件变更行 | 暂不支持直接通过 Mapper XML、LiteFlow XML 等非 Java 文件的变更行发起血缘查询           |

#### 1.5.3 分析结果使用原则

静态血缘分析结果表示代码中可能存在的调用关系、业务流程及资源依赖关系，不代表每条路径在实际业务运行过程中均会执行。

使用分析结果时，应注意以下事项：

- 已识别的血缘关系可作为代码变更影响分析及业务依赖梳理的参考。
- 未识别到某项资源，不代表业务代码一定不存在该资源依赖。
- 对于部分解析或未解析结果，应结合调用证据、诊断信息及业务源码进行判断。
- 对于重要业务变更，应结合源码检查、运行时日志及实际测试结果进行综合验证。

本工具主要用于辅助开发人员进行静态代码关系分析、业务流程梳理及变更影响评估，不替代运行时链路追踪、应用性能监控、数据库数据血缘治理及实际业务测试。

## 2. 快速开始

按照以下步骤，可以快速完成从业务工程静态分析到全链路血缘查询的完整流程。

1. **准备分析材料**：准备业务源码及同一次构建生成的 JAR，确保源码与 JAR 版本一致。
2. **启动服务端**：启动服务端应用，进入项目管理页面。
3. **创建分析项目**：创建项目，配置业务 JAR、分析对象及 Class / Method 解析过滤规则。
4. **执行静态分析**：点击「执行静态分析」，等待 JACG 基础静态分析成功。
5. **进入血缘工作台**：点击项目详情中的「血缘分析」，进入全链路血缘工作台。
6. **确认血缘配置**：检查 SQL 方言、SQL 资源扫描范围、源码目录及最大 SQL 变体数量。
7. **配置扩展识别规则（按需）**：根据业务工程实际情况，配置 MQ、JVM_CACHE、REDIS、FTP 统一资源识别规则；对于使用 LiteFlow 的工程，确认 LiteFlow 分析开关及执行入口、组件识别规则。
8. **执行血缘查询**：选择方法查询或变更行查询，设置查询条件及查询深度（默认 15），点击「定位并分析」。
9. **查看分析结果**：查看资源统计、有效上下游血缘图、节点详情、资源影响汇总、调用证据及诊断信息，按需保存血缘图。

详细的项目创建及静态分析操作参见第 4 章，血缘配置参见第 5 章，查询操作参见第 6 章，分析结果阅读及问题排查参见第 7～8 章。

### 2.1 分析流程

![分析流程1](docs/images/lineage-jg-2-1.png)

**静态分析与血缘分析的关系**

JACG 静态分析负责生成 Java 方法调用关系及相关基础分析数据，是后续血缘分析的数据基础。

血缘分析基于已有静态分析数据，结合项目血缘配置，进一步识别 SQL 与数据库资源、FEIGN、MQ、JVM_CACHE、REDIS、FTP 等业务资源，以及 LiteFlow 静态编排关系。

当业务 JAR、Class / Method 解析过滤规则等基础分析条件发生变化时，需要重新执行静态分析。

仅调整 SQL 方言、SQL 资源扫描范围、最大 SQL 变体数量、统一资源识别规则或 LiteFlow 识别配置时，通常无需重新执行 JACG 静态分析，保存配置后重新执行血缘查询即可。

具体血缘配置及生效机制参见第 5 章。

![分析流程2](docs/images/lineage-jg-2-2.png)

## 3. 使用前准备

首次部署请先阅读第 9 章的环境依赖与启动方式。原生调用链分析支持的输入范围与血缘工作台的单 JAR 要求不同。

| 准备项    | 要求                                  |
|--------|-------------------------------------|
| 服务端    | 由管理员启动并保持运行，使用实际部署地址和端口             |
| 业务源码   | 变更行查询需要完整的 Java 源码，服务端可读取           |
| 业务 JAR | 当前每个分析项目支持一个普通 JAR 文件，可包含受支持的嵌套 JAR |
| 静态分析数据 | 当前 JAR 对应的成功分析批次及上下游默认模板            |
| 数据隔离   | 不同项目应配置独立的 JACG 数据库或表空间             |

注意事项：
* 源码、JAR、分析数据应来自同一次构建。
* 路径均以服务端实际文件系统为准。
* 不要在查询期间替换JAR、修改分析配置或同时重新执行静态分析。
* 当前血缘工作台支持单 JAR 输入，应确保该 JAR 包含需要分析的业务模块及受支持的嵌套依赖。
* 确保 Mapper XML、LiteFlow XML 等需要分析的静态资源已正确打包。
* Java 源码应与业务 JAR 的构建版本一致，编译时应保留必要的行号信息。
* 避免在同一分析对象中包含同一业务模块的多个版本。

## 4. 项目管理与静态分析

### 4.1 新建项目

原生项目用于管理待分析的 Java 编译产物，包含项目 ID（毫秒级时间字符串）、描述、创建时间及代码路径。首页支持创建、编辑、复制、删除项目。原生分析可配置
JAR、WAR、JMOD 或 class 目录等输入；血缘工作台则遵循下表的单 JAR 要求。

![原生项目首页](docs/images/lineage-4-1.png)

进入服务端首页（例如 `http://localhost:8080/index.html` ，以实际部署为准），点击「新建项目」。

| 页面字段           | 注意事项                                     |
|----------------|------------------------------------------|
| 描述             | 建议包含应用及版本                                |
| app.name       | 服务名，字母数字下划线组成（用作数据表后缀），建议使用服务编码          |
| 项目根目录          | 指向完整源码工程根目录，变更行查询及配置解析需要                 |
| Jar/Class 文件路径 | 全链路血缘要求单个实际 JAR，不填目录、多个 JAR 或 classes 目录 |

保存后选中项目，进入编辑页面设置更多参数。Linux 部署时替换为服务端实际绝对路径。

新建项目会自动创建两个默认模板，供自动化脚本或 MCP 调用。

![原生项目创建](docs/images/lineage-4-1-2.png)

### 4.2 静态分析前配置

项目详情展示基本信息、操作按钮和模板列表。通过「编辑」可修改描述、代码路径及详细参数。原生参数包括键值形式的主配置、数据库配置、有序
List、无序 Set 和 EL 表达式。参数问号及示例按钮可查看说明；表达式文本框右键菜单支持插入变量、逻辑及比较运算符、集合判断和字符串方法。

![项目编辑](docs/images/lineage-4-2.png)

点击编辑配置参数按钮，打开项目参数配置页面，项目参数配置页面包含 javacg2 主配置、List 配置、EL 配置以及 jacg 主配置、数据库配置、Set/List/EL 配置等。参数旁的说明、EL
通用说明、示例和允许变量以当前页面实际提供为准。

![项目高级配置](docs/images/lineage-4-2-2.png)

本节配置决定 JACG 基础分析范围及数据存储方式。SQL、统一资源规则及 LiteFlow 等血缘配置参见第 5 章，可在静态分析完成后配置。

不要随意调整原生默认上下游模板、输出详细程度或返回内存配置；工作台依赖适配层及默认模板。数据库连接信息按实际部署填写。

#### 4.2.1 Class 解析扫描路径与 EL 过滤（重点）

**强烈建议在执行静态分析前配置 Class 解析过滤表达式，仅解析业务相关包及必要的企业公共组件包，避免全量解析第三方依赖。**

实际企业项目通常包含大量第三方依赖，部分 Spring Boot 可执行 JAR 中可能包含数百个依赖
JAR。如果不限制解析范围，将会产生大量与业务血缘分析无关的类、方法及调用关系，主要存在以下问题：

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

| 变量                  | 说明             |
|---------------------|----------------|
| `class_name`        | 完整类名，包含包路径     |
| `package_name`      | 完整包名，末尾不包含 `.` |
| `simple_class_name` | 简单类名，不包含包路径    |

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

![Class 解析 EL 配置](docs/images/lineage-4-2-3.png)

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
    string.startsWith(class_name, 'com.company.component.mq.') ||
    string.startsWith(class_name, 'com.company.component.redis.')
)
```

适用于以下场景：

- 业务系统包含多个不同包路径的业务模块。
- 使用企业统一封装的 MQ 生产者及消费者。
- 使用企业统一封装的 REDIS 客户端。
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

不建议直接过滤全部 getter、setter、构造方法及 Lambda 方法，因为这些方法可能参与业务参数传递、对象构造、SQL 拼接、Topic 和
Cache Key 等资源名称的静态解析。

##### （7）不同扫描范围的区别

Spring Boot 可执行 JAR 中，业务 Class 通常位于 `BOOT-INF/classes/`，依赖模块位于 `BOOT-INF/lib/`。对于多模块工程，部分业务
Class 也可能位于嵌套业务模块 JAR 中。

需要注意以下配置之间的区别：

| 配置类型        | 匹配对象          | 主要作用                        |
|-------------|---------------|-----------------------------|
| JAR 合并过滤    | 归档名称、文件路径等    | 控制进入合并阶段的文件范围               |
| Class 解析过滤  | Java 完整类名、包名等 | 控制字节码解析及基础分析数据量             |
| Method 解析过滤 | 方法名称、方法签名等    | 控制具体方法的解析范围                 |
| SQL 资源扫描范围  | 嵌套 JAR 模块     | 控制 Mapper XML 等 SQL 资源的扫描范围 |

不同配置项支持的表达式变量不同，不可直接混用。

Class 解析过滤主要减少字节码解析及后续分析数据量，不一定能够减少 JAR 合并、解压阶段产生的全部磁盘开销。对于依赖数量特别多的大型项目，可进一步结合
JAR 合并过滤进行优化。

建议在下面配置中配置跳过目录中的所有 properties 文件

```text
_javacg2_merge_file_switch/ignore_other_in_jar_war.av
```

![合并 JAR 跳过 Properties](docs/images/lineage-4-2-4.png)

##### （8）配置及使用注意事项

- 优先采用业务包白名单，不建议逐个配置第三方依赖黑名单。
- 应完整保留 Controller、Service、Mapper、Feign 接口、DTO、企业公共组件及必要的父类和接口。
- 第三方 SDK 的内部实现通常不需要解析，血缘工具主要根据业务方法对 SDK 的调用关系、方法签名、参数及资源规则进行识别。
- 如果出现资源漏报或调用链缺失，应优先检查业务包是否遗漏，以及必要的公共组件是否被过滤，按需扩大白名单范围，不建议直接恢复全量解析。
- 使用 LiteFlow 的工程应保留业务执行入口、组件实现类、自定义组件基类及必要的父类、接口和业务方法，避免编排关联所需的基础信息缺失。
- 修改 Class 或 Method 解析过滤表达式后，必须重新执行静态分析。
- SQL 资源扫描的 ALL 模式无法恢复已经被 Class 过滤排除的调用关系。
- 保存前应通过页面提供的表达式示例及校验功能确认配置语法正确。

**推荐原则：在满足业务血缘分析准确性的前提下，尽可能缩小 Class 解析范围，降低扫描耗时、磁盘占用及数据库存储压力。生产环境不建议默认采用无过滤的全量静态分析方式。
**

#### 4.2.2 数据库配置（重点）

血缘工具基于 JACG 静态分析能力，需要将类信息、方法信息、方法调用关系、注解信息、方法参数及返回值等基础分析数据写入数据库，供后续调用图生成及全链路血缘查询使用。

**建议使用独立部署的 MySQL 数据库服务器存储静态分析数据，不建议长期使用本地 H2 文件数据库承载大量业务项目的静态分析数据。
**

##### （1）多项目数据库隔离策略

多个业务项目可以共用同一套 MySQL 数据库服务，但建议每个血缘分析项目使用独立的 Database（Schema）。

JACG 支持通过 `app.name` 区分不同应用的数据表组，因此也可以在同一个 Database 中存储多个项目的分析数据。

##### （2）数据库命名规范

建议统一使用 `jacg_` 前缀，便于区分血缘分析数据库与实际业务数据库。

Database 和 app.name 建议使用小写英文字母、数字及下划线，名称应简洁、稳定，避免使用过长的应用名称导致生成的数据表名称过长。

##### （3）血缘项目数据库参数配置

进入血缘工具项目管理页面，选中对应项目，点击「编辑」，在数据库相关配置项中设置 MySQL 连接信息及应用名称。

![血缘项目数据库参数配置1](docs/images/lineage-4-2-5.png)
![血缘项目数据库参数配置2](docs/images/lineage-4-2-6.png)

##### （4）批量写入及静态分析性能优化

对于大型企业项目，建议结合以下配置控制静态分析及数据库写入成本：

| 配置参数                     | 推荐初始值       | 说明                   |
|--------------------------|-------------|----------------------|
| Class 解析过滤               | 业务包白名单      | 优先减少无关分析数据           |
| 解析线程数                    | 保留默认值       | 根据构建机 CPU、内存及数据库负载调整 |
| 数据库批量写入数量                | 1000（建议初始值） | 根据实际写入性能调整           |
| rewriteBatchedStatements | true        | 优化适用的 JDBC 批量写入      |
| 并发静态分析任务                 | 初期建议 1 个    | 根据构建机及数据库负载逐步增加      |

不建议在未进行性能测试的情况下盲目增加线程数量及批量写入大小。过高的并发可能导致数据库连接竞争、内存占用增加、事务处理压力及磁盘
I/O 饱和。

##### （5）数据库数据清理

建议定期检查数据库容量，及时清理已经废弃且确认不再需要的项目分析数据。

### 4.3 执行静态分析

原生静态分析将类、方法及调用关系等写入数据库，并生成执行记录。执行期间编辑、删除、复制、新建模板等相关操作会被限制，完成后恢复。通过「查询执行记录」查看状态、时间及耗时。默认使用
H2，也可按项目配置数据库。

![静态分析执行记录](docs/images/lineage-4-3.png)

选中项目，点击「执行静态分析」，通过「查询执行记录」确认最近一次执行成功。若失败，可通过执行记录及「打开日志目录」排查。

静态分析负责建立方法、调用关系等基础数据。血缘工作台查询复用这些数据，不会每次重新分析整个 JAR。上下游默认模板由工作台自动定位，无须逐个手动生成调用链。

![静态分析](docs/images/lineage-4-3-2.png)

### 4.4 进入及切换工作台

在项目详情点击「血缘分析」。使用顶部「当前项目」下拉框切换项目；新增项目或重新分析后点击「刷新项目」。确认页面显示正确的项目名称及分析批次，再进行查询。

若最新分析失败、正在执行、JAR 已变化或缺少必要模板，工作台可能拒绝查询。应修复原因并重新分析，而不是继续使用旧结果！

> 变更行查询及源码配置解析需要正确配置源码根目录。

首次执行血缘查询前，建议按照第 5 章确认项目血缘配置；如需修改，返回项目管理页面保存后刷新工作台。

![进入血缘工作台](docs/images/lineage-4-4.png)

## 5. 血缘分析配置

### 5.1 配置入口及初始化

进入项目管理页面，选择目标项目，打开「编辑项目配置参数」窗口，切换至「血缘分析配置」页签可以进行血缘分析配置。

血缘配置在已有基础静态分析数据上生效，建议在首次血缘查询前确认。配置入口分为血缘分析配置、血缘资源规则及扩展框架配置（LiteFlow），分别见本章相关小节。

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
  "resourcesCustom": "",
  "maxSqlVariants": 64
}
```

配置字段说明：

| 配置字段            | 默认值   | 功能说明            |
|-----------------|-------|-----------------|
| dialect         | MYSQL | 业务 SQL 解析方言     |
| scanMode        | AUTO  | SQL 资源扫描范围      |
| nestedJarPrefix | 空     | 自定义嵌套 JAR 文件名前缀 |
| resourcesMode   | AUTO  | 源码配置目录定位方式      |
| resourcesCustom | 空     | 手动指定的源码配置目录相对路径 |
| maxSqlVariants  | 64    | 最大SQL变体数量，推荐64  |

配置按项目独立保存，不同项目之间互不影响。复制项目时继承源项目的血缘分析配置，后续修改独立生效。

重新执行静态分析不会覆盖已经保存的血缘分析配置。

对于符合标准工程结构的业务项目，通用 SQL 和源码目录配置通常可使用默认值；中间件规则及 LiteFlow 应按项目实际情况配置。

![血缘分析配置页签](docs/images/lineage-5-1.png)

### 5.2 SQL 方言

SQL 方言用于指定血缘分析引擎解析业务 SQL 时采用的数据库语法规范，主要影响 MyBatis、JDBC 等数据库访问资源的 SQL
解析、数据表识别及操作类型识别。

| 选项    | 用途                  | 使用建议                        |
|-------|---------------------|-----------------------------|
| MYSQL | MySQL SQL 语法解析      | 默认选项，适用于 MySQL 业务系统         |
| GAUSS | Gauss 类数据库 SQL 语法解析 | 根据业务数据库类型选择，具体语法覆盖以实际解析结果为准 |

#### 5.2.1 与 JACG 分析数据库的区别

SQL 方言与 JACG 分析数据库属于两个不同的配置概念。

| 对比项        | JACG 分析数据库 | SQL 方言            |
|------------|------------|-------------------|
| 配置位置       | jacg 数据库配置 | 血缘分析配置            |
| 功能用途       | 存储静态分析结果   | 解析业务系统 SQL        |
| 配置对象       | 血缘工具使用的数据库 | 被分析业务系统使用的 SQL 语法 |
| 是否需要连接数据库  | 是          | 否                 |
| 是否执行业务 SQL | 否          | 否                 |

例如：

| JACG 分析数据库 | 业务数据库      | SQL 方言 |
|------------|------------|--------|
| H2         | MySQL      | MYSQL  |
| MySQL      | MySQL      | MYSQL  |
| H2         | Gauss 类数据库 | GAUSS  |
| MySQL      | Gauss 类数据库 | GAUSS  |

应根据被分析业务系统使用的 SQL 语法选择方言，而不是根据 JACG 自身使用的存储数据库选择。

SQL 解析属于静态分析过程，不需要启动业务应用，也不需要连接业务数据库。

### 5.3 SQL 资源扫描范围

企业业务工程通常采用 Maven 多模块结构，并最终打包为 Spring Boot Fat JAR。

业务 Mapper XML 等 SQL 资源可能位于主 JAR 中，也可能分布在 `BOOT-INF/lib/` 下的多个嵌套 JAR 中。

SQL 资源扫描范围用于控制血缘分析引擎需要扫描哪些嵌套模块，减少无关第三方依赖中的 SQL 资源干扰，提高分析效率。

当前支持以下三种扫描模式：

| 模式           | 配置值    | 功能说明                   | 使用建议                |
|--------------|--------|------------------------|---------------------|
| 跟随 JACG 分析范围 | AUTO   | 根据 JACG 分析记录匹配已分析的嵌套模块 | 默认选项，推荐日常使用         |
| 自定义模块范围      | CUSTOM | 按嵌套 JAR 文件名前缀选择模块      | 适用于已知 SQL 资源分布范围的项目 |
| 扫描全部模块       | ALL    | 扫描所有受支持的嵌套 JAR         | 主要用于排查 SQL 资源遗漏     |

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

如果某个业务类或方法的调用关系已经在 JACG 静态分析阶段被过滤，即使将 SQL 资源扫描范围调整为 ALL，也无法恢复缺失的 Java
方法调用关系。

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

| 识别内容         | 静态解析结果       |
|--------------|--------------|
| Feign 目标应用名称 | E00000ORDER0 |
| 接口路径前缀       | /CTX         |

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

### 5.5 最大 SQL 变体数量配置

#### 5.5.1 配置说明

最大 SQL 变体数量用于限制单条动态 SQL 在静态解析过程中能够展开的 SQL 变体数量，避免复杂动态 SQL 因条件组合过多而产生大量 SQL 变体，导致分析耗时及内存占用增加。

该配置属于项目级血缘分析配置，通过以下路径进行维护：

**编辑项目配置参数 → 血缘分析 → 血缘分析配置 → 最大 SQL 变体数量**

| 配置项    | 配置说明                |
|--------|---------------------|
| 配置字段   | maxSqlVariants      |
| 数据类型   | Integer             |
| 默认值    | 64                  |
| 取值范围   | 1～512               |
| 控制范围   | 单条动态 SQL            |
| 所属配置文件 | lineage-visual.json |
| 生效方式   | 保存配置后重新执行血缘查询       |

配置文件中的对应字段如下：

```json
{
  "maxSqlVariants": 64
}
```

#### 5.5.2 SQL 变体产生原因

MyBatis 动态 SQL 支持通过 `if`、`choose`、`when`、`otherwise`、`foreach`、`where`、`set`、`trim` 等标签动态构建 SQL 语句。

由于静态分析阶段无法获得实际业务运行时的参数值，因此需要根据动态 SQL 的结构及条件分支，尝试展开不同的 SQL 组合，并分别进行 SQL 解析及数据库资源识别。

例如，以下 MyBatis 动态 SQL：

```xml
<select id="queryOrder" resultType="Order">
    SELECT *
    FROM t_order
    <where>
        <if test="orderId != null">
            AND order_id = #{orderId}
        </if>
        <if test="status != null">
            AND status = #{status}
        </if>
        <if test="userId != null">
            AND user_id = #{userId}
        </if>
    </where>
</select>
```

上述 SQL 包含三个相互独立的动态条件，每个条件均存在成立和不成立两种情况，理论上可产生 8 种条件组合。

随着独立动态条件数量增加，理论上的条件组合数量也会快速增长。

| 独立动态条件数量 | 理论条件组合数量 |
|----------|---------:|
| 1        |        2 |
| 2        |        4 |
| 3        |        8 |
| 4        |       16 |
| 5        |       32 |
| 6        |       64 |
| 7        |      128 |
| 8        |      256 |
| 9        |      512 |
| 10       |     1024 |

上述数量按照每个条件相互独立、均存在成立和不成立两种情况计算，仅用于说明动态 SQL 的组合增长趋势。

实际 SQL 变体数量还受到条件互斥、嵌套结构、SQL 去重及动态 SQL 解析策略等因素影响，不一定等于理论组合数量。

#### 5.5.3 SQL 变体与数据库资源识别的关系

动态 SQL 变体不仅可能影响查询条件，还可能影响实际访问的数据库表、关联关系及数据库操作。

例如：

```xml
<select id="queryOrderDetail" resultType="OrderDetail">
    SELECT o.*
    FROM t_order o

    <if test="includePayment">
        LEFT JOIN t_payment p
            ON o.order_id = p.order_id
    </if>

    <if test="includeLogistics">
        LEFT JOIN t_logistics l
            ON o.order_id = l.order_id
    </if>

    WHERE o.order_id = #{orderId}
</select>
```

上述动态 SQL 理论上存在四种组合：

| SQL 变体        | 涉及的数据库表                       |
|---------------|-------------------------------|
| 不包含动态关联       | t_order                       |
| 包含支付信息关联      | t_order、t_payment             |
| 包含物流信息关联      | t_order、t_logistics           |
| 同时包含支付及物流信息关联 | t_order、t_payment、t_logistics |

通过对不同 SQL 变体进行静态解析，可以进一步识别动态 SQL 中潜在的数据库资源访问关系。

如果 SQL 变体数量限制过小，部分动态分支可能无法得到充分展开，进而影响 SQL 解析及数据库资源识别的完整性。

因此，最大 SQL 变体数量需要在资源识别完整性与分析性能之间进行合理平衡。

#### 5.5.4 SQL 变体数量限制机制

最大 SQL 变体数量用于控制单条动态 SQL 的变体展开规模，而不是整个项目的 SQL 数量上限。

例如，将最大 SQL 变体数量配置为 `64`，表示单条动态 SQL 的变体展开数量受到该上限约束。

当动态 SQL 的潜在变体数量超过配置上限时，系统对变体展开过程进行限制，避免继续扩大 SQL 组合规模，并提供相关诊断信息。

#### 5.5.5 推荐配置及性能影响

| 最大 SQL 变体数量 | 推荐使用场景                        |
|------------:|-------------------------------|
|          16 | 动态 SQL 较简单，且对分析性能要求较高的场景      |
|          32 | 动态条件较少的业务项目                   |
|          64 | 常规业务项目，默认推荐值                  |
|         128 | 动态条件较多、存在复杂条件组合的业务项目          |
|         256 | 存在大量复杂动态 SQL，需要进一步提高识别覆盖范围的场景 |
|         512 | 极复杂动态 SQL 的专项分析及问题排查          |

对于大多数业务项目，建议优先使用默认值 `64`。

如果血缘查询结果中出现 SQL 变体数量达到上限的相关诊断，或者发现部分动态 SQL 分支涉及的数据库资源未被识别，可尝试将配置调整为 `128` 或 `256`，并重新执行血缘查询，对比分析结果。

不建议在所有项目中直接配置为最大值 `512`。

增大 SQL 变体数量上限可能带来以下影响：

- 增加动态 SQL 展开耗时。
- 增加 SQL 语法解析耗时。
- 增加数据库资源识别耗时。
- 增加 SQL 解析结果及相关缓存的内存占用。
- 增加全链路血缘查询的整体耗时。

建议根据实际业务 SQL 的复杂程度、诊断信息及 Server 运行资源情况逐步调整配置。

#### 5.5.6 配置生效及排查建议

最大 SQL 变体数量属于血缘分析阶段配置，不影响 JACG 基础静态分析过程。

修改配置后，保存项目配置，刷新全链路血缘工作台并重新执行血缘查询即可，一般无需重新执行 JACG 静态分析。

配置变更后，相关 SQL 解析缓存需要失效并按照新的变体数量上限重新解析，避免继续使用旧配置对应的解析结果。

当出现 SQL 或数据库资源识别不完整时，建议按照以下顺序排查：

1. 确认相关 Java 方法及调用关系已被 JACG 静态分析采集。
2. 确认 Mapper XML 等 SQL 资源已正确打包并纳入扫描范围。
3. 确认 SQL 方言配置正确。
4. 检查 SQL 解析诊断信息，确认是否存在变体数量超限问题。
5. 必要时将最大 SQL 变体数量由 `64` 逐步调整为 `128`、`256`。
6. 重新执行血缘查询，对比 SQL 及数据库资源识别结果。
7. 确认识别完整性及查询性能满足实际业务需求后，保留合适的配置值。

最大 SQL 变体数量配置仅用于控制静态 SQL 变体展开规模，不会实际执行 SQL，也不会连接业务数据库。

### 5.6 统一资源识别规则（MQ / REDIS / JVM_CACHE / FTP）

#### 5.6.1 功能说明

`lineage-resource-rules.json` 是全链路血缘分析模块提供的项目级资源识别配置文件，用于配置 MQ、REDIS、JVM_CACHE、FTP 等 SDK
的资源识别规则。

JACG 原生静态分析负责识别 Java 方法调用关系，全链路血缘分析模块在此基础上，根据资源规则识别中间件调用的资源类型、操作类型，并尝试解析
Topic、Redis Key 等具体资源名称。

通过配置资源规则，可以适配不同版本的中间件 SDK，无需针对每个业务项目修改 Server 源码。

资源规则仅对当前项目生效，不影响其他项目。

#### 5.6.2 配置文件初始化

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

![项目资源规则文件](docs/images/lineage-4-2-7.png)

#### 5.6.3 页面配置方式

进入项目管理页面，选择目标项目，打开「编辑项目配置参数」窗口，切换至「血缘资源规则」页签。

页面支持：

- 查看及编辑当前项目的资源规则 JSON。
- 查看规则配置说明。
- 加载 MQ、REDIS、JVM_CACHE、FTP 示例规则。
- 格式化 JSON。
- 校验资源规则合法性。
- 恢复默认空规则配置。
- 通过「应用」或「确定」保存配置。

资源规则文件保存在服务端当前项目的配置目录中，不需要使用人员手动登录构建机修改文件。

![血缘资源规则配置页面](docs/images/lineage-4-2-8.png)

#### 5.6.4 REDIS 规则配置示例

以 Spring Data Redis 提供的 `RedisTemplate` 为例，通过配置资源识别规则，实现对 Redis Key 及相关操作类型的静态识别。

**1. 业务代码示例**

```java
@Autowired
private RedisTemplate<String, Object> redisTemplate;

public void redisExample() {
    // 写入缓存
    redisTemplate.opsForValue().set("order:1001", "订单信息");

    // 读取缓存
    redisTemplate.opsForValue().get("order:1001");

    // 删除缓存
    redisTemplate.delete("order:1001");
}
```

上述业务代码包含三种常见的 Redis 操作，均针对同一个 Redis Key：`order:1001`。

**1. 资源规则配置**

在项目的 `lineage-resource-rules.json` 配置文件中增加以下规则：

```json
{
  "version": "1",
  "rules": [
    {
      "id": "redis-value-set",
      "type": "REDIS",
      "owner": "org.springframework.data.redis.core.ValueOperations",
      "method": "set",
      "signature": "org.springframework.data.redis.core.ValueOperations:set(java.lang.Object,java.lang.Object)",
      "operation": "WRITE",
      "resourceArg": 1
    },
    {
      "id": "redis-value-get",
      "type": "REDIS",
      "owner": "org.springframework.data.redis.core.ValueOperations",
      "method": "get",
      "signature": "org.springframework.data.redis.core.ValueOperations:get(java.lang.Object)",
      "operation": "READ",
      "resourceArg": 1
    },
    {
      "id": "redis-key-delete",
      "type": "REDIS",
      "owner": "org.springframework.data.redis.core.RedisTemplate",
      "method": "delete",
      "signature": "org.springframework.data.redis.core.RedisTemplate:delete(java.lang.Object)",
      "operation": "DELETE",
      "resourceArg": 1
    }
  ]
}
```

**2. 业务调用与规则对应关系**

| 业务调用                                          | 实际匹配类           | 操作类型   | 资源参数  |
|-----------------------------------------------|-----------------|--------|-------|
| `redisTemplate.opsForValue().set(key, value)` | ValueOperations | WRITE  | 第一个参数 |
| `redisTemplate.opsForValue().get(key)`        | ValueOperations | READ   | 第一个参数 |
| `redisTemplate.delete(key)`                   | RedisTemplate   | DELETE | 第一个参数 |

虽然业务代码统一通过 `RedisTemplate` 操作 Redis，但 `opsForValue()` 返回的是 `ValueOperations` 接口，因此读取和写入规则需要匹配 `ValueOperations`，而不是 `RedisTemplate`。

`resourceArg` 用于指定资源名称所在的参数位置，从 1 开始计数。上述三个方法的 Redis Key 均为第一个参数，因此统一配置为 `1`。

**3. 预期识别结果**

当静态调用关系与上述资源规则匹配，且 Redis Key 能够静态解析时，预期识别结果如下：

| 资源类型  | 资源名称       | 操作类型   |
|-------|------------|--------|
| REDIS | order:1001 | WRITE  |
| REDIS | order:1001 | READ   |
| REDIS | order:1001 | DELETE |

血缘分析模块将 Redis 资源与对应的 Java 方法及调用证据进行关联，用于资源血缘展示及代码变更影响分析。

**4. 扩展说明**

对于 `RedisTemplate` 提供的其他操作，例如：

- `opsForHash()`：Hash 数据操作。
- `opsForList()`：List 数据操作。
- `opsForSet()`：Set 数据操作。
- `opsForZSet()`：有序集合操作。
- `expire()`：设置 Key 的过期时间。
- `hasKey()`：判断 Key 是否存在。

均可根据实际调用类、方法签名、操作类型及资源参数位置增加对应的识别规则。

对于企业内部封装的 Redis SDK 或自定义缓存工具类，也可以采用相同方式配置，无需修改血缘分析模块源码。

**注意事项：**

- REDIS 资源采用配置驱动的识别机制，不提供默认内置匹配规则。
- 未配置有效规则时，不产生对应的 REDIS 资源识别结果。
- 方法存在重载时，应根据实际静态调用签名配置匹配规则。
- 当 Redis Key 依赖运行时参数且无法静态确定时，不应将其视为已准确识别的具体 Key。
- 在已有配置文件中追加规则时，只需向 `rules` 数组中增加对应规则，不需要覆盖其他资源类型的配置。

#### 5.6.5 MQ 规则配置示例

以企业内部封装的 MQ 消息发送组件 `MqTransportSender` 为例，通过配置资源识别规则，实现对消息队列 Topic 及相关操作类型的静态识别。

**1. 业务代码示例**

```java
@Autowired
private MqTransportSender mqTransportSender;

public void mqExample() {
    // 普通消息发送
    mqTransportSender.syncSendMsg(
        "order-producer",
        "order-create-topic",
        "订单创建消息"
    );

    // 携带链路追踪信息的消息发送
    mqTransportSender.syncSendMsg(
        "order-producer",
        "trace-1001",
        "order-pay-topic",
        "订单支付消息"
    );
}
```

上述业务代码通过 `syncSendMsg()` 的两个重载方法发送消息：

- 三参数方法：Topic 位于第 2 个参数。
- 四参数方法：Topic 位于第 3 个参数。

虽然两个方法的方法名相同，但方法签名及 Topic 参数位置不同，因此需要分别配置资源识别规则。

**1. 资源规则配置**

在项目的 `lineage-resource-rules.json` 配置文件中增加以下规则：

```json
{
  "version": "1",
  "rules": [
    {
      "id": "mq-sync-send",
      "type": "MQ",
      "owner": "com.company.mq.MqTransportSender",
      "method": "syncSendMsg",
      "signature": "com.company.mq.MqTransportSender:syncSendMsg(java.lang.String,java.lang.String,java.lang.String)",
      "operation": "SEND",
      "resourceArg": 2
    },
    {
      "id": "mq-sync-send-with-trace",
      "type": "MQ",
      "owner": "com.company.mq.MqTransportSender",
      "method": "syncSendMsg",
      "signature": "com.company.mq.MqTransportSender:syncSendMsg(java.lang.String,java.lang.String,java.lang.String,java.lang.String)",
      "operation": "SEND",
      "resourceArg": 3
    }
  ]
}
```

**2. 业务调用与规则对应关系**

| 业务调用                                             | 匹配规则 ID                 | 操作类型 | Topic 参数位置 |
|--------------------------------------------------|-------------------------|------|------------|
| `syncSendMsg(producer, topic, message)`          | mq-sync-send            | SEND | 第 2 个参数    |
| `syncSendMsg(producer, traceId, topic, message)` | mq-sync-send-with-trace | SEND | 第 3 个参数    |

其中：

- `owner`：指定 MQ 消息发送组件的完整类名。
- `method`：指定需要识别的消息发送方法。
- `signature`：指定完整方法签名，用于精确区分不同的方法重载。
- `operation`：指定资源操作类型，此处为消息发送 `SEND`。
- `resourceArg`：指定 Topic 所在的参数位置，从 1 开始计数。

对于同一个类中存在多个同名方法的场景，可以通过 `signature` 精确匹配不同的方法重载，并分别指定 `resourceArg`，避免将生产者名称、链路追踪 ID 或消息内容错误识别为 Topic。

**3. 预期识别结果**

当静态调用关系与上述资源规则匹配，且 Topic 能够静态解析时，预期识别结果如下：

| 资源类型 | 资源名称               | 操作类型 |
|------|--------------------|------|
| MQ   | order-create-topic | SEND |
| MQ   | order-pay-topic    | SEND |

血缘分析模块将识别出的 MQ 资源与对应的 Java 方法及调用证据进行关联，用于资源血缘展示及代码变更影响分析。

通过血缘分析结果，可以查看指定业务方法涉及哪些消息队列 Topic，以及代码变更可能影响哪些消息发送操作。

**4. 扩展说明**

MQ 资源采用统一的配置驱动识别机制，不绑定特定消息队列产品或企业 SDK。

可根据实际业务项目使用的消息队列组件配置相应规则，例如：

- **Kafka**：`KafkaTemplate.send()`。
- **RocketMQ**：`RocketMQTemplate.syncSend()`、`asyncSend()`。
- **RabbitMQ**：`RabbitTemplate.convertAndSend()`。
- **Pulsar**：消息生产者相关发送方法。
- **企业 MQ SDK**：企业内部封装的同步发送、异步发送及其他消息操作方法。
- **自定义消息工具类**：业务项目自行封装的消息发送组件。

对于不同的 MQ 客户端，只需根据实际静态调用关系配置目标类、方法签名、操作类型及资源参数位置，无需针对每种 MQ 产品单独开发资源识别器。

**注意事项：**

- MQ 资源采用配置驱动的识别机制，不提供默认内置匹配规则。
- 未配置有效规则时，不产生对应的 MQ 资源识别结果。
- 方法存在重载时，建议配置完整方法签名，确保资源规则准确匹配。
- 不同方法的 Topic、Queue、Exchange 或 Routing Key 参数位置可能不同，应根据实际业务资源定义配置 `resourceArg`。
- 当 Topic 依赖运行时参数且无法静态确定时，不应将其视为已准确识别的具体 Topic。
- 本示例中的企业 MQ SDK 类名及方法参数含义仅用于演示，实际配置时应以业务项目使用的 SDK 为准。
- 在已有配置文件中追加规则时，只需向 `rules` 数组中增加对应规则，不需要覆盖其他资源类型的配置。

#### 5.6.6 JVM_CACHE 规则配置示例

以企业内部封装的 JVM 本地缓存组件 `LocalCache` 为例，通过配置资源识别规则，实现对本地缓存 Key 及相关操作类型的静态识别。

JVM_CACHE 主要用于识别业务应用进程内部的缓存资源，与 REDIS 等独立部署的缓存服务不同，JVM 本地缓存通常直接存储在应用进程内存中。

**1. 业务代码示例**

```java
@Autowired
private LocalCache localCache;

public void localCacheExample() {
    // 写入本地缓存
    localCache.put("order:config", "订单配置信息");

    // 读取本地缓存
    localCache.get("order:config");

    // 删除本地缓存
    localCache.remove("order:config");
}
```

上述业务代码包含三种常见的 JVM 本地缓存操作，均针对同一个缓存 Key：`order:config`。

**1. 资源规则配置**

在项目的 `lineage-resource-rules.json` 配置文件中增加以下规则：

```json
{
  "version": "1",
  "rules": [
    {
      "id": "local-cache-put",
      "type": "JVM_CACHE",
      "owner": "com.company.cache.LocalCache",
      "method": "put",
      "signature": "com.company.cache.LocalCache:put(java.lang.String,java.lang.Object)",
      "operation": "WRITE",
      "resourceArg": 1
    },
    {
      "id": "local-cache-get",
      "type": "JVM_CACHE",
      "owner": "com.company.cache.LocalCache",
      "method": "get",
      "signature": "com.company.cache.LocalCache:get(java.lang.String)",
      "operation": "READ",
      "resourceArg": 1
    },
    {
      "id": "local-cache-remove",
      "type": "JVM_CACHE",
      "owner": "com.company.cache.LocalCache",
      "method": "remove",
      "signature": "com.company.cache.LocalCache:remove(java.lang.String)",
      "operation": "DELETE",
      "resourceArg": 1
    }
  ]
}
```

**2. 业务调用与规则对应关系**

| 业务调用                         | 匹配规则 ID            | 操作类型   | 缓存 Key 参数位置 |
|------------------------------|--------------------|--------|-------------|
| `localCache.put(key, value)` | local-cache-put    | WRITE  | 第 1 个参数     |
| `localCache.get(key)`        | local-cache-get    | READ   | 第 1 个参数     |
| `localCache.remove(key)`     | local-cache-remove | DELETE | 第 1 个参数     |

上述三个方法的缓存 Key 均位于第一个参数，因此 `resourceArg` 统一配置为 `1`。

对于不包含具体缓存 Key 的操作，例如清空全部缓存的 `clear()` 方法，可根据实际业务需要配置识别规则，并省略 `resourceArg`。

**3. 预期识别结果**

当静态调用关系与上述资源规则匹配，且缓存 Key 能够静态解析时，预期识别结果如下：

| 资源类型      | 资源名称         | 操作类型   |
|-----------|--------------|--------|
| JVM_CACHE | order:config | WRITE  |
| JVM_CACHE | order:config | READ   |
| JVM_CACHE | order:config | DELETE |

血缘分析模块将识别出的 JVM_CACHE 资源与对应的 Java 方法及调用证据进行关联，用于资源血缘展示及代码变更影响分析。

通过血缘分析结果，可以查看指定业务方法涉及哪些本地缓存资源，以及代码变更可能影响哪些缓存读写或失效操作。

**4. 扩展说明**

JVM_CACHE 资源采用统一的配置驱动识别机制，不绑定特定的本地缓存框架。

可根据实际业务项目使用的缓存组件配置相应规则，例如：

| 缓存组件           | 常见操作方法                                  |
|----------------|-----------------------------------------|
| Caffeine Cache | `getIfPresent()`、`put()`、`invalidate()` |
| Guava Cache    | `getIfPresent()`、`put()`、`invalidate()` |
| Hutool Cache   | `get()`、`put()`、`remove()`、`clear()`    |
| Spring Cache   | `get()`、`put()`、`evict()`、`clear()`     |
| 企业本地缓存 SDK     | 根据实际 SDK 方法配置                           |
| 自定义本地缓存组件      | 根据实际业务封装方法配置                            |

对于不同的本地缓存组件，只需根据实际静态调用关系配置目标类、方法签名、操作类型及资源参数位置，无需针对每种缓存框架单独开发资源识别器。

**注意事项：**

- JVM_CACHE 资源采用配置驱动的识别机制，不提供默认内置匹配规则。
- 未配置有效规则时，不产生对应的 JVM_CACHE 资源识别结果。
- JVM_CACHE 与 REDIS 属于不同的资源类型，即使缓存 Key 相同，也应按照实际缓存组件分别配置。
- 对于存在多个缓存实例的场景，仅凭缓存 Key 不一定能够区分具体缓存实例。
- 对于无单一资源参数的缓存操作，可省略 `resourceArg`。
- 当缓存 Key 依赖运行时参数且无法静态确定时，不应将其视为已准确识别的具体 Key。
- 本示例中的 `LocalCache` 为示意性的企业缓存组件，实际配置时应以业务项目使用的 SDK 为准。
- 在已有配置文件中追加规则时，只需向 `rules` 数组中增加对应规则，不需要覆盖其他资源类型的配置。

#### 5.6.7 FTP 规则配置示例

以企业内部封装的 FTP 文件传输组件 `FtpClient` 为例，通过配置资源识别规则，实现对远程文件路径及相关文件操作类型的静态识别。

FTP 资源主要用于识别业务系统中涉及的文件上传、文件下载、文件删除及其他远程文件操作，建立 Java 方法与远程文件资源之间的血缘关系。

**1. 业务代码示例**

```java
@Autowired
private FtpClient ftpClient;

public void ftpExample() {
    // 上传文件
    ftpClient.upload(
        "/local/order.csv",
        "/remote/order/order.csv"
    );

    // 下载文件
    ftpClient.download(
        "/remote/order/order.csv",
        "/local/download/order.csv"
    );

    // 删除远程文件
    ftpClient.delete("/remote/order/order.csv");
}
```

上述业务代码包含三种常见的 FTP 文件操作：

- 上传文件：将本地文件上传至远程 FTP 服务器。
- 下载文件：将远程 FTP 文件下载至本地目录。
- 删除文件：删除 FTP 服务器上的指定文件。

虽然上传和下载方法均包含本地文件路径及远程文件路径，但远程文件路径所在的参数位置不同，因此需要分别配置资源识别规则。

**1. 资源规则配置**

在项目的 `lineage-resource-rules.json` 配置文件中增加以下规则：

```json
{
  "version": "1",
  "rules": [
    {
      "id": "ftp-upload",
      "type": "FTP",
      "owner": "com.company.ftp.FtpClient",
      "method": "upload",
      "signature": "com.company.ftp.FtpClient:upload(java.lang.String,java.lang.String)",
      "operation": "UPLOAD",
      "resourceArg": 2
    },
    {
      "id": "ftp-download",
      "type": "FTP",
      "owner": "com.company.ftp.FtpClient",
      "method": "download",
      "signature": "com.company.ftp.FtpClient:download(java.lang.String,java.lang.String)",
      "operation": "DOWNLOAD",
      "resourceArg": 1
    },
    {
      "id": "ftp-delete",
      "type": "FTP",
      "owner": "com.company.ftp.FtpClient",
      "method": "delete",
      "signature": "com.company.ftp.FtpClient:delete(java.lang.String)",
      "operation": "DELETE",
      "resourceArg": 1
    }
  ]
}
```

**2. 业务调用与规则对应关系**

| 业务调用                              | 匹配规则 ID      | 操作类型     | 远程路径参数位置 |
|-----------------------------------|--------------|----------|----------|
| `upload(localPath, remotePath)`   | ftp-upload   | UPLOAD   | 第 2 个参数  |
| `download(remotePath, localPath)` | ftp-download | DOWNLOAD | 第 1 个参数  |
| `delete(remotePath)`              | ftp-delete   | DELETE   | 第 1 个参数  |

FTP 资源识别的重点是远程文件资源，而不是业务应用本地的临时文件。

因此，应根据实际方法参数定义，将 `resourceArg` 配置为远程文件路径所在的位置，避免将本地文件路径错误识别为 FTP 资源。

对于建立连接、关闭连接等不存在单一远程文件参数的操作，可根据实际业务需要配置识别规则，并省略 `resourceArg`。

**3. 预期识别结果**

当静态调用关系与上述资源规则匹配，且远程文件路径能够静态解析时，预期识别结果如下：

| 资源类型 | 资源名称                    | 操作类型     |
|------|-------------------------|----------|
| FTP  | /remote/order/order.csv | UPLOAD   |
| FTP  | /remote/order/order.csv | DOWNLOAD |
| FTP  | /remote/order/order.csv | DELETE   |

血缘分析模块将识别出的 FTP 资源与对应的 Java 方法及调用证据进行关联，用于资源血缘展示及代码变更影响分析。

通过血缘分析结果，可以查看指定业务方法涉及哪些远程文件资源，以及代码变更可能影响哪些文件上传、下载或删除操作。

**4. 扩展说明**

FTP 资源采用统一的配置驱动识别机制，不绑定特定的文件传输客户端。

可根据实际业务项目使用的文件传输组件配置相应规则，例如：

| 文件传输组件                       | 常见操作方法                                        |
|------------------------------|-----------------------------------------------|
| Apache Commons Net FTPClient | `storeFile()`、`retrieveFile()`、`deleteFile()` |
| Hutool Ftp                   | `upload()`、`download()`、`delFile()`           |
| JSch ChannelSftp             | `put()`、`get()`、`rm()`                        |
| 企业 FTP SDK                   | 根据实际 SDK 方法配置                                 |
| 自定义文件传输组件                    | 根据实际业务封装方法配置                                  |

除标准 FTP 客户端外，也可根据项目的资源分类约定，将 SFTP、FTPS 等文件传输组件纳入 FTP 资源类型进行统一识别。

对于不同的文件传输组件，只需根据实际静态调用关系配置目标类、方法签名、操作类型及资源参数位置，无需针对每种文件传输客户端单独开发资源识别器。

**注意事项：**

- FTP 资源采用配置驱动的识别机制，不提供默认内置匹配规则。
- 未配置有效规则时，不产生对应的 FTP 资源识别结果。
- 不同文件传输组件的上传、下载方法参数顺序可能不同，应以实际方法签名及参数定义为准。
- 建议优先选择远程文件路径或远程目录作为资源识别参数。
- 对于不存在单一资源参数的操作，可省略 `resourceArg`。
- 当远程文件路径由运行时参数、日期、文件名或配置动态拼接，且无法静态确定时，不应将其视为已准确识别的完整路径。
- FTP 资源识别属于静态分析，不会实际连接 FTP 服务器，也不会执行文件上传、下载或删除操作。
- 仅凭远程文件路径不一定能够区分不同 FTP 服务器上的同名文件。
- 本示例中的 `FtpClient` 为示意性的企业文件传输组件，实际配置时应以业务项目使用的 SDK 为准。
- 在已有配置文件中追加规则时，只需向 `rules` 数组中增加对应规则，不需要覆盖其他资源类型的配置。

#### 5.6.8 配置字段说明

资源规则配置文件 `lineage-resource-rules.json` 采用统一的 JSON 配置结构，由配置格式版本 `version` 和资源规则集合 `rules` 组成。

MQ、REDIS、JVM_CACHE、FTP 四种资源类型共用相同的规则字段及匹配机制。

**1. 字段定义**

| 字段          | 数据类型    | 是否必填 | 说明                             |
|-------------|---------|------|--------------------------------|
| version     | String  | 否    | 配置格式版本，默认值为 `"1"`              |
| rules       | Array   | 是    | 项目资源规则集合，允许为空数组                |
| id          | String  | 是    | 规则唯一标识，用于关联规则命中证据，同一配置文件内不能重复  |
| type        | String  | 是    | 资源类型，支持 MQ、REDIS、JVM_CACHE、FTP |
| owner       | String  | 是    | 目标方法所属类或接口的完整类名                |
| method      | String  | 是    | 目标方法名称                         |
| signature   | String  | 否    | 完整方法签名，用于精确匹配指定方法及区分方法重载       |
| operation   | String  | 是    | 资源操作类型，不限制为固定枚举                |
| resourceArg | Integer | 否    | 资源名称所在的方法参数位置，从 1 开始计数，不包含调用对象 |

**1. 配置版本说明**

`version` 用于标识资源规则配置文件的格式版本。

- 未配置时，默认使用 `"1"`。
- 字段值必须为字符串，不能使用 JSON 数字类型。
- 修改版本号不会改变当前资源规则的匹配及解析行为。
- 新增、修改或删除资源规则时，无需调整版本号。
- 配置格式版本与血缘工具发布版本相互独立。

当前统一建议使用：

```json
{
  "version": "1"
}
```

**2. 方法签名及匹配机制**

`signature` 使用完整类名、方法名称及泛型擦除后的参数类型，不包含返回类型。

格式如下：

```text
完整类名:方法名(参数类型1,参数类型2)
```

例如：

```text
org.springframework.data.redis.core.ValueOperations:get(java.lang.Object)
```

资源规则支持两种匹配方式：

| 匹配方式     | 配置字段                   | 匹配范围                |
|----------|------------------------|---------------------|
| 类名与方法名匹配 | owner、method           | 指定类或接口下的同名方法，包括不同重载 |
| 完整方法签名匹配 | owner、method、signature | 指定完整方法签名对应的方法       |

匹配采用静态调用关系中的目标方法信息，不支持通配符或正则表达式匹配。

配置 `signature` 时，其类名及方法名称必须与 `owner`、`method` 保持一致。

如果不同重载方法的资源参数位置不同，应分别配置精确的方法签名及对应的 `resourceArg`，避免错误识别 Topic、缓存 Key 或远程文件路径。

**3. 资源操作类型**

`operation` 用于描述业务代码对资源执行的操作，**_不限制为固定枚举_**，可根据实际业务语义进行配置。

以下为推荐使用的操作类型：

| 资源类型      | 推荐操作类型                             |
|-----------|------------------------------------|
| MQ        | SEND、SEND_ASYNC、RECEIVE            |
| REDIS     | READ、WRITE、DELETE、EXPIRE、EXISTS    |
| JVM_CACHE | READ、WRITE、DELETE、CLEAR            |
| FTP       | UPLOAD、DOWNLOAD、DELETE、LIST、RENAME |

上述操作类型仅为推荐命名，并非系统内置的固定操作枚举。

建议同一项目及不同项目之间统一操作类型命名，避免相同业务操作使用不同名称，影响资源统计及结果阅读。

**4. 资源参数位置**

`resourceArg` 用于指定资源名称所在的方法参数位置。

例如：

```
ftpClient.upload(localPath, remotePath);
```

如果需要识别远程文件路径，则配置：

```
"resourceArg": 2
```

参数位置从 1 开始计数，不包含方法调用对象。

- `resourceArg: 1`：第一个参数。
- `resourceArg: 2`：第二个参数。
- `resourceArg: 3`：第三个参数。
- 省略 `resourceArg`：不指定普通方法参数作为资源名称来源。

该字段必须为正整数，不能配置为 0、负数、小数或字符串。

对于清空缓存、建立连接等不存在单一资源参数的操作，可以省略该字段。此时仍可识别对应的资源操作，但不保证能够解析出具体资源名称。

**5. 配置合法性要求**

- 配置文件必须为合法的 JSON 对象。
- `rules` 必须为数组，每条规则必须为 JSON 对象。
- 必填字符串字段不能为空。
- `id` 在同一配置文件内必须唯一。
- `type` 必须为支持的资源类型。
- `owner` 和 `method` 必须使用精确名称。
- `signature` 必须与配置的类名及方法名称保持一致。
- `resourceArg` 必须为正整数，并应与实际方法参数位置一致。

当项目暂时不需要识别自定义资源时，可使用以下空规则配置：

```json
{
  "version": "1",
  "rules": []
}
```

空规则配置不会产生 MQ、REDIS、JVM_CACHE、FTP 自定义资源识别结果，不影响 FEIGN、SQL 与数据库资源等其他内置识别能力。

#### 5.6.9 资源名称静态解析说明

统一资源识别分为资源规则匹配和资源名称解析两个阶段。

资源规则命中仅表示静态调用关系符合对应的资源识别规则，不代表一定能够解析出具体资源名称。

**1. 资源识别层级**

| 识别层级      | 说明                            |
|-----------|-------------------------------|
| L1：资源操作识别 | 根据配置规则识别资源类型、操作类型、目标方法及规则命中证据 |
| L2：资源名称解析 | 在资源规则命中的基础上，进一步尝试解析具体资源名称     |

L1 主要解决业务代码是否涉及某类资源操作的问题，L2 主要解决业务代码具体涉及哪个资源的问题。

即使无法解析具体资源名称，也应保留已识别的资源操作及调用证据。

**1. 不同资源类型的解析目标**

| 资源类型      | 典型资源名称        | 示例                      |
|-----------|---------------|-------------------------|
| MQ        | Topic、Queue 等 | order-create-topic      |
| REDIS     | Redis Key     | order:1001              |
| JVM_CACHE | 本地缓存 Key      | order:config            |
| FTP       | 远程文件路径或目录     | /remote/order/order.csv |

具体解析目标由资源规则及实际业务方法参数共同决定。

**2. 静态解析场景**

对于以下场景，血缘分析模块可尝试解析具体资源名称：

- 方法调用中直接使用的字符串常量。
- 能够静态追踪的局部变量及常量引用。
- 部分能够静态确定的配置值。
- 能够沿方法调用关系追踪的参数传递。
- 部分能够静态确定的字符串拼接及转换场景。

**3. 解析结果状态**

| 状态         | 说明                              |
|------------|---------------------------------|
| RESOLVED   | 已识别资源操作，并成功解析具体资源名称             |
| PARTIAL    | 已识别资源操作，但资源名称受到动态参数等因素影响，无法完整确定 |
| UNRESOLVED | 已识别资源操作，但无法可靠确定唯一资源名称，或存在其他解析异常 |

当存在多个资源名称候选、参数无法追踪或其他解析异常时，系统采用保守识别策略，保留资源操作及相关诊断信息，避免将不确定的资源名称作为准确结果展示。

**4. 静态分析边界**

对于以下场景，具体资源名称可能无法通过静态分析确定：

- 依赖 HTTP 请求参数或运行时方法参数。
- 依赖数据库查询结果。
- 依赖外部配置中心动态获取的配置。
- 依赖运行时日期、随机数或其他动态数据。
- 依赖复杂字符串构造或动态计算。
- 批量资源操作中无法静态展开的集合参数。
- 同一调用位置存在多个无法确定的资源名称候选。

例如：

```java
public void queryOrder(String orderId) {
    redisTemplate.opsForValue().get("order:" + orderId);
}
```

当 `orderId` 无法静态确定时，系统仍可识别该方法涉及 REDIS 读取操作，但不保证能够解析完整的 Redis Key。

当前版本不提供运行时资源探测，不要求业务应用实际启动，也不要求连接 MQ、Redis 或 FTP 等外部服务。

血缘分析结果表示静态可识别的潜在资源访问关系，不代表业务运行时实际发生的资源访问记录。

#### 5.6.10 资源规则维护建议

资源规则采用项目级配置管理方式，不同项目可以根据实际使用的业务 SDK、中间件组件及业务封装方式独立维护资源识别规则。

配置生效方式统一参见第 5.9 节。

**1. 资源规则维护流程**

建议按照以下流程维护资源规则：

1. 确定需要识别的业务资源类型。
2. 定位业务代码中实际使用的 SDK 类及方法。
3. 确认静态调用关系中的目标类及完整方法签名。
4. 确认资源名称对应的参数位置。
5. 配置资源规则并保存。
6. 重新执行全链路血缘查询。
7. 检查资源类型、操作类型、资源名称及规则命中证据。
8. 根据解析状态及诊断信息调整规则。

**2. 规则命名规范**

建议使用具有明确业务含义的规则 ID，采用统一的小写字母及连字符命名方式。

推荐格式：

```text
资源类型-组件或操作对象-操作名称
```

例如：

```text
redis-value-get
redis-value-set
mq-sync-send
mq-sync-send-with-trace
local-cache-put
local-cache-remove
ftp-upload
ftp-download
```

规则 ID 应保持稳定，避免无实际需要的频繁修改，便于后续问题定位、规则维护及调用证据追溯。

**3. 项目配置隔离**

不同项目的资源规则相互独立。

复制项目时，可继承源项目的资源规则配置，后续修改仅对复制后的项目生效。

对于多个项目共同使用的企业级 SDK，建议维护一份公共资源规则配置模板，并根据各项目的实际 SDK 版本及业务需求进行调整。

公共配置模板属于配置维护建议，不代表系统提供跨项目规则自动同步机制。

**4. 常见问题排查**

| 问题现象            | 建议检查内容                       |
|-----------------|------------------------------|
| 未识别出对应资源        | 是否存在有效规则、目标类及方法是否匹配          |
| 同名重载方法识别错误      | 是否配置了精确的 signature           |
| 资源名称识别错误        | resourceArg 是否对应实际资源参数位置     |
| 已识别资源操作但没有具体名称  | 检查参数传递、动态值及解析诊断              |
| 修改配置后结果未变化      | 是否保存成功并重新执行血缘查询              |
| 配置加载失败          | 检查 JSON 格式、必填字段、字段类型及重复 ID   |
| 业务代码存在调用但没有相关证据 | 检查 JACG 静态分析范围、过滤规则及分析数据是否完整 |

**5. 日常维护建议**

- 优先使用完整方法签名配置存在重载的业务方法。
- 优先选择能够明确表示业务资源的参数作为资源名称来源。
- 同一项目中避免配置重复或不必要的重叠规则。
- 统一资源类型、操作类型及规则 ID 的命名规范。
- SDK 升级后，及时检查类名、方法签名及参数位置是否发生变化。
- 保留资源规则配置的历史版本，便于问题追溯及配置回退。
- 不需要因资源规则内容调整而修改 version 字段。
- 对于无法静态确定的资源名称，应结合调用证据及诊断信息进行人工确认。

通过统一的配置管理机制，可在不修改血缘分析模块源码的情况下，持续适配不同项目的远程服务及中间件资源识别需求。

### 5.7 LiteFlow 识别配置

#### 5.7.1 功能说明

LiteFlow 血缘分析用于识别业务 JAR 中的静态流程定义、Chain、组件及 Java 执行入口，并将编排关系关联至已有 Java 调用关系。无需启动业务应用或实际执行流程。

#### 5.7.2 配置入口及文件

进入项目管理 → 编辑 → 编辑配置参数 → 扩展框架配置，维护 LiteFlow 配置。页面支持分析开关、自定义流程执行入口、自定义组件入口及高级 JSON 编辑，使用「保存 LiteFlow 配置」独立保存。

配置文件：`project_conf/<项目ID>/lineage-liteflow.json`。

#### 5.7.3 分析开关

未配置文件或未启用时，默认关闭 LiteFlow 扩展识别。关闭后保留已配置规则，查询继续使用基础血缘能力。使用 LiteFlow 的工程建议开启；标准框架用法无需额外添加自定义规则。

#### 5.7.4 标准执行入口

内置识别 `com.yomahub.liteflow.core.FlowExecutor:execute2Resp`，Chain ID 位于第一个参数。无需重复配置。

#### 5.7.5 自定义执行入口

企业封装执行入口时，可配置完整类名（`owner`）、方法名（`method`）、可选完整签名（`signature`）及 Chain ID 参数位置（`chainIdArg`，从 1 开始）。存在重载时建议使用完整签名，参数位置必须与实际方法一致。

#### 5.7.6 标准组件入口

| 标准基类                  | 入口方法                |
|-----------------------|---------------------|
| NodeComponent         | `process()`         |
| NodeBooleanComponent  | `processBoolean()`  |
| NodeSwitchComponent   | `processSwitch()`   |
| NodeForComponent      | `processFor()`      |
| NodeIteratorComponent | `processIterator()` |

以上基类位于 `com.yomahub.liteflow.core` 包，标准组件无需重复配置。

#### 5.7.7 自定义组件及完整配置示例

对于企业自定义组件基类，通过 `baseClass` 指定完整基类名，通过 `entryMethod` 指定入口方法签名（不包含类名及返回类型）。以下为 Demo 配置示例：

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

| 字段             | 说明                                |
|----------------|-----------------------------------|
| version        | 必填，支持数字 `1` 或字符串 `"1"`，建议使用数字 `1` |
| enabled        | 布尔值，省略时关闭                         |
| executionRules | 自定义执行入口数组，可省略                     |
| componentRules | 自定义组件入口数组，可省略                     |

LiteFlow 配置格式版本与资源规则配置格式版本、工具发布版本相互独立。实际类名及方法应按业务工程替换。配置不允许未知字段或相互冲突的规则。

#### 5.7.8 识别范围及分析限制

静态识别依赖可读取的流程定义、可确定的 Chain ID、组件映射及已有基础调用关系。动态生成的流程、运行时参数或缺失的组件映射可能导致部分关系无法识别，应结合诊断信息核对。编排关系表示潜在执行关系，不代表实际运行轨迹。

保存配置后重新执行血缘查询即可；索引按项目、分析批次及配置指纹选择或重建。若必要的 Java 调用关系已被过滤，应先调整第 4 章的基础分析配置并重新静态分析。

### 5.8 血缘分析推荐配置

#### 5.8.1 常规业务工程配置

对于符合标准多模块工程结构的业务项目，推荐采用以下配置：

| 配置项                               | 推荐值        | 说明                         |
|-----------------------------------|------------|----------------------------|
| SQL 方言                            | MYSQL      | 根据业务数据库实际类型调整              |
| SQL 资源扫描范围                        | AUTO       | 优先复用 JACG 分析范围             |
| 自定义模块前缀                           | 空          | 仅 CUSTOM 模式需要填写            |
| 源码配置目录                            | AUTO       | 优先自动定位 Bootstrap 模块        |
| 手动指定资源目录                          | 空          | 仅 CUSTOM 模式需要填写            |
| 最大 SQL 变体数量                       | 64         | 单条动态 SQL 的变体展开上限，复杂场景可逐步增大 |
| MQ / REDIS / JVM_CACHE / FTP 资源规则 | 按实际 SDK 配置 | 参见 5.6 统一资源识别规则            |

#### 5.8.2 大型企业工程配置建议

对于包含数百个依赖 JAR 的大型企业工程，建议同时结合第 4.2.1 节中的 Class 解析 EL 白名单配置，优先保留业务代码及必要的企业公共组件。

建议采用以下配置原则：

- 优先使用 AUTO 模式扫描 SQL 资源。
- 根据实际业务模块范围，必要时使用 CUSTOM 模式。
- ALL 模式主要用于排查 SQL 资源缺失问题，不建议作为大型工程的默认配置。
- 最大 SQL 变体数量优先使用默认值 `64`，根据诊断信息逐步调整。
- 中间件资源规则按照实际业务 SDK 精确配置，避免不必要的重叠规则。
- 优先保留必要的业务调用关系及资源识别所需的参数信息。

不建议为了排查少量 SQL 或资源识别问题，直接扩大整个 JACG 静态分析范围，也不建议直接将最大 SQL 变体数量调整至 `512`。

#### 5.8.3 LiteFlow 工程配置

使用 LiteFlow 的工程建议开启扩展识别，标准入口和组件无需重复配置；企业封装入口及组件基类按实际情况添加规则。未使用 LiteFlow 的工程保持关闭。

#### 5.8.4 问题排查顺序

建议根据问题类型依次排查：

1. 确认相关业务类、方法及调用关系是否已经被 JACG 静态分析采集。
2. 确认业务 SQL 方言配置是否正确。
3. 确认 Mapper XML 等 SQL 资源是否已经正确打包。
4. 检查 AUTO 模式是否覆盖 SQL 资源所在模块。
5. 必要时切换 CUSTOM 或临时使用 ALL 模式排查。
6. 确认源码配置目录是否正确定位。
7. 检查动态 SQL 是否存在变体数量超限问题，必要时逐步增大最大 SQL 变体数量。
8. 检查 MQ / REDIS / JVM_CACHE / FTP 资源规则是否与实际 SDK 方法签名及资源参数位置一致。
9. 使用 LiteFlow 时检查开关、执行入口、Chain ID 及组件映射。
10. 结合血缘查询结果中的解析状态、调用证据及诊断信息进一步定位问题。

应优先针对具体问题调整对应配置，避免同时修改多个配置项，导致无法准确判断问题原因及配置调整效果。

### 5.9 配置生效及维护说明

#### 5.9.1 静态分析配置与血缘分析配置的区别

项目血缘分析涉及多个不同层面的配置，各类配置的控制对象、作用阶段及生效方式不同。

| 配置项                               | 控制对象             | 所属配置          | 修改后的操作         |
|-----------------------------------|------------------|---------------|----------------|
| JAR 路径及归档过滤                       | 待分析归档文件及资源       | JavaCG2 原生配置  | 重新静态分析         |
| Class 解析过滤                        | Java 类及相关分析范围    | JavaCG2 EL 配置 | 重新静态分析         |
| Method 解析过滤                       | Java 方法及相关调用关系   | JavaCG2 EL 配置 | 重新静态分析         |
| JACG 数据库配置                        | 静态分析结果存储位置       | JACG 数据库配置    | 切换分析数据库后重新静态分析 |
| SQL 方言                            | 业务 SQL 语法解析      | 血缘分析配置        | 保存配置并重新查询      |
| SQL 资源扫描范围                        | Mapper XML 等归档资源 | 血缘分析配置        | 保存配置并重新查询      |
| 嵌套 JAR 文件名前缀                      | 自定义 SQL 资源扫描模块范围 | 血缘分析配置        | 保存配置并重新查询      |
| 源码配置目录                            | 业务静态配置文件         | 血缘分析配置        | 保存配置并重新查询      |
| 最大 SQL 变体数量                       | 单条动态 SQL 的变体展开规模 | 血缘分析配置        | 保存配置并重新查询      |
| MQ / REDIS / JVM_CACHE / FTP 资源规则 | 项目自定义中间件资源识别     | 血缘资源规则        | 保存配置并重新查询      |
| LiteFlow 识别配置                     | 流程执行入口及组件映射      | 扩展框架配置        | 保存配置并重新查询      |

其中：

- **JavaCG2 原生配置**：主要作用于基础静态分析阶段，决定待分析的归档文件、Java 类、方法及调用关系采集范围。
- **JACG 数据库配置**：主要用于管理基础静态分析结果的存储位置。
- **血缘分析配置**：主要作用于全链路血缘查询阶段，控制 SQL 资源扫描、SQL 解析、动态 SQL 变体展开及业务配置定位等行为。
- **血缘资源规则**：主要作用于项目自定义中间件资源识别阶段，控制资源类型、目标方法、操作类型及资源名称解析位置。

血缘分析配置、血缘资源规则及 LiteFlow 扩展识别均基于已有的基础静态分析数据进行扩展识别，不能恢复已经被基础静态分析过滤掉的调用关系。

同样，增大最大 SQL 变体数量也不能恢复未被扫描的 Mapper XML、缺失的 Java 方法调用关系或其他基础分析数据。

#### 5.9.2 配置生效方式

仅修改以下血缘分析相关配置时，一般无需重新执行 JACG 静态分析：

- SQL 方言。
- SQL 资源扫描范围。
- 嵌套 JAR 文件名前缀。
- 源码配置目录。
- 最大 SQL 变体数量。
- MQ / REDIS / JVM_CACHE / FTP 资源规则。
- LiteFlow 分析开关及自定义识别规则。

保存配置后，刷新全链路血缘工作台并重新执行血缘查询即可。

如果同时修改了业务代码并重新打包、业务 JAR、Class / Method 解析过滤规则，或者其他影响基础调用关系及参数信息采集的配置，则需要重新执行 JACG 静态分析。

#### 5.9.3 项目配置文件

各类项目血缘配置文件分别独立维护：

```text
project_conf/<项目ID>/
├── lineage-visual.json
├── lineage-resource-rules.json
└── lineage-liteflow.json
```

| 配置文件                        | 功能用途                                                        |
|-----------------------------|-------------------------------------------------------------|
| lineage-visual.json         | 管理 SQL 方言、SQL 资源扫描范围、嵌套 JAR 文件名前缀、源码配置目录及最大 SQL 变体数量等血缘分析配置 |
| lineage-resource-rules.json | 管理 MQ、REDIS、JVM_CACHE、FTP 等项目自定义资源识别规则                      |
| lineage-liteflow.json       | 管理 LiteFlow 分析开关、自定义执行入口及组件入口                               |

前两个配置文件在新建项目时初始化；LiteFlow 配置缺失时默认关闭，可通过扩展框架配置页面保存。

不同项目之间的血缘分析配置及资源规则相互独立，可根据实际业务工程结构、数据库类型、动态 SQL 复杂程度及中间件 SDK 使用情况分别进行配置。

#### 5.9.4 配置变更与缓存管理

血缘分析过程中会对相关扫描及解析结果进行缓存，以减少重复扫描和解析开销，提高全链路血缘查询效率。

当影响 SQL 解析结果的配置发生变化时，需要按照新的配置重新生成相关解析结果，避免继续使用旧配置对应的缓存数据。

例如：

- 修改 LiteFlow 配置后，按新的配置指纹选择或重建索引。
- 修改 SQL 方言后，按照新的 SQL 方言进行解析。
- 修改 SQL 资源扫描范围后，按照新的资源扫描范围识别 SQL。
- 修改最大 SQL 变体数量后，按照新的数量上限展开动态 SQL 变体。
- 修改资源规则后，按照新的资源规则进行匹配及资源识别。

配置保存后，应重新执行血缘查询，并检查最新的 SQL 解析结果、资源识别结果及相关诊断信息。

#### 5.9.5 日常配置维护建议

- 优先通过项目配置页面维护血缘分析配置及资源规则。
- 不同项目根据实际业务需求独立维护配置。
- 对于大型企业工程，优先采用合理的基础分析范围及 SQL 资源扫描范围。
- 最大 SQL 变体数量以满足实际识别需求为准，不盲目追求最大配置值。
- 业务 SDK 升级后，及时检查资源规则中的类名、方法签名及资源参数位置。
- 配置调整后，通过血缘查询结果及诊断信息验证实际生效情况。
- 建议保留重要项目配置的历史记录，便于问题排查及配置回退。

正常使用过程中，无需登录构建机手动修改配置文件，也无需针对不同业务项目修改 Server 源码。

通过项目级配置管理机制，可在复用 JACG 基础静态分析数据的前提下，灵活调整 SQL 解析策略及资源识别规则，兼顾血缘分析的完整性、准确性及运行性能。

### 5.10 全链路血缘工作台配置摘要

#### 5.10.1 项目配置摘要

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

如需修改配置，应返回项目管理页面，通过「编辑项目配置参数」窗口中的对应配置页签进行修改。

保存后重新进入或刷新全链路血缘工作台，再执行血缘查询。

#### 5.10.2 源码配置目录定位诊断

工作台默认展示简化后的定位状态，详细原始诊断 JSON 默认折叠。

![工作台项目血缘配置摘要](docs/images/lineage-5-5.png)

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

| 字段            | 功能说明           |
|---------------|----------------|
| status        | 源码配置目录定位状态     |
| locationMode  | 实际采用的目录定位方式    |
| resourcesPath | 最终定位到的资源目录     |
| candidates    | 定位过程中发现的候选资源目录 |
| diagnostics   | 定位过程中的诊断信息     |

其中，`RESOLVED` 表示源码资源目录已经成功定位，`BOOTSTRAP` 表示通过 Bootstrap 模块目录定位。

`diagnostics` 为空表示本次目录定位没有返回诊断信息，不代表所有业务配置占位符均已成功解析。

![源码配置目录详细诊断](docs/images/lineage-5-5-2.png)

## 6. 血缘查询

血缘查询以 Java 方法为分析起点，基于 JACG 基础静态分析数据，结合 SQL 与数据库资源识别、远程服务与中间件资源识别及 LiteFlow 静态编排关系识别能力，分析指定方法的上下游调用关系、关联业务资源及潜在影响范围。

### 6.1 查询方式

当前版本支持方法查询和变更行查询两种方式。

| 对比项  | 方法查询                 | 变更行查询                |
|------|----------------------|----------------------|
| 查询条件 | Java 类名及方法名          | Java 文件路径及源码行号       |
| 定位方式 | 根据类名及方法名匹配           | 根据源码位置定位所属方法         |
| 适用场景 | 已知具体业务方法             | 已知代码变更位置，但不知道所属方法    |
| 分析粒度 | Java 方法              | Java 方法              |
| 查询深度 | 默认 15，范围 1～50        | 默认 15，范围 1～50        |
| 分析结果 | 血缘关系图、资源汇总、调用证据及诊断信息 | 血缘关系图、资源汇总、调用证据及诊断信息 |

两种查询方式仅在目标方法的定位阶段存在差异，定位到具体 Java 方法后，均采用统一的血缘分析机制。

### 6.2 方法查询

适用于已知 Java 类名和方法名，希望查看指定方法上下游调用关系、关联业务资源及潜在影响范围的场景。

#### 6.2.1 查询操作

1. 查询方式选择「方法查询」。
2. 输入 `完整类名:方法名`，例如 `demo.lineage.controller.ComprehensiveScenarioController:all`。
3. 设置查询深度。
4. 点击「定位并分析」。只有一个候选方法时自动查询；存在多个候选方法时，选择具体方法签名，点击「分析所选方法」。
5. 查看血缘关系图、资源汇总、调用证据及诊断信息。

输入框支持长文本自动换行，但一次只接受一个查询目标。对于存在方法重载的场景，可通过候选方法下方的完整签名确认实际查询目标。

![方法查询](docs/images/lineage-6-2.png)

### 6.3 变更行查询

适用于已知 Git Diff 对应的 Java 文件及变更后源码行号，但不知道变更行所属方法的场景。

通过源码文件路径及行号定位对应的 Java 方法，并以该方法作为血缘分析起点，辅助评估代码变更可能影响的业务入口、调用关系及关联资源。

#### 6.3.1 查询操作

1. 查询方式选择「变更行查询」。
2. 输入相对于项目源码根目录的 Java 文件路径，包含必要的子模块目录。
3. 输入变更后源码行号（从 1 开始）。
4. 选择匹配方式并设置查询深度。
5. 点击「定位并分析」。如果存在多个候选方法，确认完整签名并点击「分析所选方法」。
6. 查看血缘关系图、资源汇总、调用证据及诊断信息。

![变更行查询](docs/images/lineage-6-3.png)

#### 6.3.2 匹配方式

| 对比项    | 精确签名（FULL_SIGNATURE） | 类名+方法名（CLASS_METHOD） |
|--------|----------------------|----------------------|
| 匹配依据   | 类名、方法名、参数类型          | 类名、方法名               |
| 重载方法   | 仅匹配对应签名              | 返回同名重载候选             |
| 适用场景   | 明确变更方法，优先推荐          | 类型无法解析或需要查看同名重载      |
| 页面查询   | 单个选定方法               | 单个选定方法               |
| 批量分析语义 | 精确匹配目标               | 可分析全部匹配重载            |

例如，类中存在以下两个重载方法：

```java
update(Long id);
update(String id);
```

如果变更行位于 `update(Long)` 方法中：

- **精确签名**：仅匹配 `update(Long)`。
- **类名+方法名**：返回两个同名重载方法，页面仍需选择一个具体方法进行分析。

建议优先使用精确签名匹配方式。

#### 6.3.3 支持的文件类型

当前版本采用单文件、单行定位方式，仅支持 Java 源文件的变更行定位，不直接对整个工程重新执行血缘分析。

| 文件类型        | 是否支持 | 说明                                 |
|-------------|------|------------------------------------|
| Java（.java） | 支持   | 定位有效代码变更行所属方法                      |
| XML（.xml）   | 暂不支持 | 包括 MyBatis Mapper XML、Spring XML 等 |
| 其他文件        | 不支持  | 不属于当前 Java 变更行解析范围                 |

#### 6.3.4 支持的变更行

对于 Java 文件，主要处理能够定位到具体 Java 方法的有效代码变更行。

| 变更类型       | 是否参与分析  | 说明                     |
|------------|---------|------------------------|
| 方法体内业务代码变更 | 支持      | 方法调用、条件判断、赋值、返回值及资源操作等 |
| 方法调用变更     | 支持      | 新增、修改或删除方法调用，需能够定位对应方法 |
| 方法声明变更     | 支持      | 方法签名、参数及返回类型等变更        |
| 构造方法变更     | 支持      | 能够定位到对应构造方法时参与分析       |
| Java 注解变更  | 视定位结果而定 | 能够关联到具体方法时参与分析         |
| 类级别声明变更    | 有条件支持   | 能够定位到具体方法时参与分析         |
| 字段及成员变量变更  | 有条件支持   | 能够关联到具体方法时参与分析         |

变更行仅用于定位分析目标，实际血缘分析以 Java 方法为基本单位，并非对每一行代码单独构建血缘关系。

#### 6.3.5 默认忽略的变更行

以下变更行不会单独触发血缘分析：

| 变更内容         | 处理方式 | 说明                |
|--------------|------|-------------------|
| 空白行          | 忽略   | 不包含有效代码           |
| 普通单行注释       | 忽略   | 不作为独立分析入口         |
| 多行注释         | 忽略   | 不作为独立分析入口         |
| JavaDoc 注释   | 忽略   | 不作为独立分析入口         |
| import 导入行   | 忽略   | 不作为方法级分析入口        |
| 非 Java 文件变更行 | 忽略   | 当前版本不支持此类文件的变更行定位 |

对于仅存在于变更前源码中的删除行，不能直接使用旧版本行号定位变更后的 Java 方法，需要结合变更后的源码确认有效查询位置。

### 6.4 查询深度说明

方法查询与变更行查询采用相同的查询深度配置，默认值为 `15`，允许范围为 `1～50`。

查询深度用于限制以当前查询方法为起点，向上及向下追踪调用关系的最大层数。

- **上游深度**：沿调用关系反向追踪，识别哪些方法调用了当前方法，以及可能影响的业务入口。
- **下游深度**：沿调用关系正向追踪，识别当前方法调用的其他方法及关联业务资源。

上下游使用相同的深度配置，但分别独立计算，不共享深度额度。

例如，存在以下调用关系：

```text
OrderController.submitOrder()    上游第 2 层
    ↓
OrderFacade.submitOrder()        上游第 1 层
    ↓
OrderService.createOrder()       当前查询方法（第 0 层）
    ↓
OrderRepository.save()           下游第 1 层
    ↓
OrderMapper.insert()             下游第 2 层
```

以 `OrderService.createOrder()` 作为查询目标：

| 查询深度 | 上游最大追踪层数 | 下游最大追踪层数 |
|-----:|---------:|---------:|
|    1 |        1 |        1 |
|   15 |       15 |       15 |
|   30 |       30 |       30 |
|   50 |       50 |       50 |

深度不足可能导致部分调用关系及数据库、远程服务、中间件等资源未被识别。

### 6.5 使用建议

#### 6.5.1 查询方式选择

- 已知具体 Java 类名及方法名时，优先使用方法查询。
- 已知 Git Diff 变更文件及行号时，优先使用变更行查询。
- 存在方法重载时，优先确认完整方法签名，避免分析错误的方法。

#### 6.5.2 推荐查询深度

| 查询深度  | 推荐使用场景          |
|-------|-----------------|
| 1～10  | 局部调用关系分析        |
| 15    | 常规血缘分析，默认推荐值    |
| 20～30 | 复杂业务流程及多模块工程分析  |
| 31～50 | 深层调用关系及资源缺失问题排查 |

建议优先使用默认深度 `15`，根据实际调用链复杂程度逐步增加。

深度越大，可能涉及的调用节点及资源越多，同时也可能增加查询耗时、内存占用及图形渲染压力。

调整查询深度后，直接重新执行血缘查询即可，无需重新执行 JACG 静态分析。

#### 6.5.3 分析边界

- 增大查询深度不能恢复已经被基础静态分析过滤掉的调用关系。
- 查询深度与最大 SQL 变体数量属于不同的控制参数，分别控制调用关系追踪范围及动态 SQL 变体展开规模。
- 变更行查询应确保源码版本与 JACG 静态分析使用的业务 JAR 版本一致，避免源码定位结果与静态分析数据不匹配。
- 血缘查询结果表示静态分析条件下的潜在调用关系及资源影响范围，不代表业务运行时的实际执行轨迹。

## 7. 如何阅读分析结果

### 7.1 分析结果概览

血缘分析完成后，系统以当前查询方法为分析起点，展示上下游有效调用关系、关联业务资源、资源影响范围及相关识别证据。

分析结果主要由以下部分组成：

| 展示区域     | 功能说明                       |
|----------|----------------------------|
| 分析状态及耗时  | 展示本次分析状态、总耗时及各阶段耗时         |
| 顶部资源统计   | 快速了解当前查询涉及的资源类型及数量         |
| 有效上下游血缘图 | 展示业务入口、目标方法、中间方法及关联资源之间的关系 |
| 节点详情     | 展示选中节点的详细信息、解析状态及识别证据      |
| 资源影响汇总   | 集中展示当前查询涉及的各类业务资源          |
| 解析诊断     | 展示静态分析过程中发现的解析限制及异常信息      |

通过分析结果，可以了解当前目标方法可能影响哪些业务入口，以及可能涉及哪些数据库表、存储过程、远程服务、消息队列、本地缓存、Redis 缓存及文件传输资源。

分析结果基于静态调用关系及资源识别规则，不代表业务运行时实际执行记录。

### 7.2 顶部资源统计

顶部统计按照当前查询涉及的资源类型及 SQL 证据进行分类展示。

![资源统计](docs/images/lineage-7-2.png)

| 统计指标      | 统计内容         | 阅读说明                   |
|-----------|--------------|------------------------|
| API       | 已识别的业务接口     | 判断可能受到影响的业务入口          |
| 数据库资源     | 数据库表及存储过程    | 判断可能涉及的数据资源范围          |
| SQL 证据    | 调用及 SQL 来源记录 | 判断数据库资源的识别依据及 SQL 来源规模 |
| FEIGN     | 远程服务调用资源     | 判断可能涉及的远程服务及接口         |
| MQ        | 消息队列资源       | 判断可能涉及的消息发送及其他消息操作     |
| JVM_CACHE | JVM 本地缓存资源   | 判断可能涉及的应用进程内缓存操作       |
| REDIS     | Redis 缓存资源   | 判断可能涉及的 Redis 缓存操作     |
| FTP       | 文件传输资源       | 判断可能涉及的远程文件操作          |

#### 7.2.1 统计口径说明

- 数据库资源由数据库表及存储过程组成，顶部同时展示资源总数及分类数量。
- SQL 证据统计的是调用及 SQL 来源记录，同一数据库资源可能对应多条 SQL 证据。
- FEIGN、MQ、JVM_CACHE、REDIS、FTP 按当前查询返回的对应资源记录进行统计，不能直接等同于去重后的服务、Topic、Key 或文件数量。
- 部分解析及解析失败的资源记录仍可能计入对应资源类型的统计。
- 统计数量为 0，表示当前查询范围内未识别到对应资源，不代表实际业务一定不存在该类资源。

### 7.3 有效上下游血缘图

有效上下游血缘图以当前查询方法为中心，展示业务入口、Java 方法及关联业务资源之间的静态调用关系。

#### 7.3.1 血缘方向

- **上游血缘**：展示哪些业务入口及中间方法可能调用当前目标方法。
- **下游血缘**：展示当前目标方法可能调用哪些方法，以及这些方法可能关联哪些业务资源。

例如：

```text
API
 ↓
Controller
 ↓
Service
 ↓
目标方法
 ↓
业务处理方法
 ├── Mapper → 数据库资源
 ├── FeignClient → FEIGN
 ├── 消息发送组件 → MQ
 ├── 本地缓存组件 → JVM_CACHE
 ├── RedisTemplate → REDIS
 └── 文件传输组件 → FTP
```

当目标方法发生变更时，可以通过上游血缘判断可能受到影响的业务入口，通过下游血缘判断可能涉及的业务资源。

#### 7.3.2 节点颜色及连线说明

| 节点或标识     | 颜色  | 含义                  |
|-----------|-----|---------------------|
| API       | 蓝色  | 已识别的业务接口            |
| 目标方法      | 橙色  | 当前查询分析的方法           |
| 中间方法      | 灰色  | 有效调用路径上的普通 Java 方法  |
| 数据库资源     | 绿色  | 已识别的数据库表及存储过程       |
| FEIGN     | 紫色  | 远程服务调用资源            |
| MQ        | 粉色  | 消息队列资源              |
| JVM_CACHE | 金黄色 | JVM 本地缓存资源          |
| REDIS     | 青蓝色 | Redis 缓存资源          |
| FTP       | 橙色  | 文件传输资源              |
| 部分解析      | 橙褐色 | 已识别资源调用，但部分资源信息无法确定 |
| 解析失败      | 红色  | 资源信息未能有效解析          |
| 实线箭头      | —   | Java 方法调用方向         |
| 虚线箭头      | —   | Java 方法与业务资源之间的关联关系 |

SQL 证据仅作为统计及详情展示项，不作为独立资源节点展示。

目标方法与 FTP 节点均使用橙色系，应结合节点名称及资源类型进行区分。

#### 7.3.3 有效调用路径

血缘图会隐藏与有效资源关联无关的普通方法分支，保留连接业务入口、目标方法及业务资源所需的有效调用路径。

因此，有效上下游血缘图并不是完整的 Java 方法调用树，而是面向业务资源影响分析的调用关系图。

当调用链中包含 LiteFlow 编排关系时，血缘分析还会结合已识别的静态编排关系，补充传统 Java 方法调用关系中无法直接体现的隐式调用路径。

### 7.4 血缘图操作

| 操作          | 功能说明                    |
|-------------|-------------------------|
| + / −       | 放大或缩小血缘图                |
| Ctrl + 鼠标滚轮 | 快速调整缩放比例                |
| 拖动画布空白处     | 平移血缘图                   |
| 原始比例        | 恢复原始缩放比例                |
| 适应画布        | 自动调整血缘图显示比例             |
| 全屏          | 扩大血缘图展示区域               |
| 完整链路        | 同时展示上游及下游有效血缘           |
| 仅上游         | 重点查看目标方法的调用来源           |
| 仅下游         | 重点查看目标方法关联的下游资源         |
| 简洁视图        | 折叠普通中间方法，突出业务入口、目标方法及资源 |
| 点击节点        | 高亮关联路径，并在右侧展示节点详情       |
| 取消高亮        | 取消当前节点及路径的高亮状态          |
| 保存 SVG      | 将血缘图保存为 SVG 矢量图片        |
| 保存 PNG      | 将血缘图保存为 PNG 图片          |

对于调用关系复杂、资源节点较多的业务场景，建议优先使用简洁视图查看整体影响范围，再通过完整链路查看具体调用过程。

方向切换、缩放及简洁视图仅调整图形展示方式，不改变本次查询的资源影响汇总结果。

### 7.5 各类资源及节点详情

点击血缘图中的节点，可以在右侧详情区域查看对应的节点信息。

不同类型节点具有不同的业务含义，应结合资源名称、操作类型、解析状态、调用路径及原始证据进行判断。

#### 7.5.1 目标方法及中间方法

目标方法表示当前查询的 Java 方法，中间方法表示有效调用路径上的其他 Java 方法。

重点查看以下信息：

| 信息     | 说明                 |
|--------|--------------------|
| 完整方法签名 | 确认节点对应的类名、方法名及参数类型 |
| 节点类型   | 区分当前目标方法与普通中间方法    |
| API 信息 | 当前方法关联的业务接口信息（如存在） |
| 调用关系   | 当前方法关联的调用方及被调用方    |
| 调用方数量  | 不同调用方方法的数量         |
| 调用位置数量 | 已识别的具体调用位置数量       |
| 调用编号   | 静态分析生成的调用记录编号      |
| 源码行号   | 调用位置对应的源码行号        |
| 原始证据   | 当前节点关联的原始分析数据      |

同一个 Java 方法可能在其他方法中被多次调用，因此调用方数量、调用位置数量及血缘图连线数量不一定相同。

阅读方法节点时，应优先确认完整方法签名，再结合调用路径及源码行号定位实际业务代码。

#### 7.5.2 API

**资源含义**

API 表示当前工程中已识别的业务接口，主要用于判断目标方法可能影响哪些业务入口。

**重点查看信息**

| 信息   | 说明                              |
|------|---------------------------------|
| 请求方式 | GET、POST、PUT、DELETE 等 HTTP 请求方式 |
| 接口路径 | 静态分析识别到的接口 URI                  |
| 关联方法 | 接口对应的 Java 方法                   |
| 调用路径 | 接口与当前目标方法之间的有效调用关系              |
| 原始证据 | 接口识别及关联方法的原始信息                  |

**结果示例**

```text
POST /enterprise/comprehensive/all
    ↓
ComprehensiveScenarioController.all()
    ↓
相关业务处理方法
```

表示该接口可能通过对应的 Controller 方法进入相关业务调用流程。

**如何判断影响**

当目标方法发生变更时，应重点关注：

- 哪些业务接口可能受到影响。
- 接口对应的 Controller 方法是什么。
- 接口通过哪些业务方法调用目标方法。
- 哪些接口需要纳入回归测试范围。

API 表示当前工程的业务入口，不代表已经识别出其他工程对该接口的实际调用关系。

#### 7.5.3 数据库资源

**资源含义**

数据库资源统一包含数据库表及存储过程，用于展示当前查询可能涉及的数据访问范围。

数据库资源主要通过 MyBatis Mapper XML、MyBatis SQL 注解及已支持的 JDBC SQL 场景进行识别。

##### 7.5.3.1 数据库表

数据库表节点用于展示已识别的表名及关联数据库操作。

| 操作类型   | 含义   |
|--------|------|
| SELECT | 查询数据 |
| INSERT | 新增数据 |
| UPDATE | 修改数据 |
| DELETE | 删除数据 |

对于 JOIN、子查询、多表关联及 UPSERT 等 SQL，应以实际解析出的数据库资源及操作类型为准。

**重点查看信息**

| 信息     | 说明                           |
|--------|------------------------------|
| 数据库表名  | 静态 SQL 中识别到的数据库表             |
| 操作类型   | 当前调用涉及的数据库操作                 |
| 关联方法   | 对应的 Mapper、JDBC 或其他 SQL 关联方法 |
| SQL 来源 | Mapper XML、SQL 注解或 JDBC 等来源  |
| SQL 内容 | 静态分析获取或还原的 SQL               |
| 解析状态   | SQL 是否成功解析                   |
| 调用证据   | 数据库操作对应的调用方法及位置              |

**结果示例**

| 数据库表           | 操作类型                 |
|----------------|----------------------|
| t_order        | SELECT、INSERT、UPDATE |
| t_order_detail | SELECT、INSERT        |
| t_payment      | SELECT               |

上述结果表示当前查询可能涉及订单表、订单明细表及支付表，其中订单表和订单明细表存在数据写入操作。

**如何判断影响**

- SELECT：重点关注查询逻辑、查询条件及返回数据是否受到影响。
- INSERT：重点关注新增数据及相关业务流程。
- UPDATE：重点关注已有数据修改及更新条件。
- DELETE：重点关注数据删除范围及相关业务约束。

同一张数据库表可能关联多个 Mapper 方法、多条 SQL 证据及多种操作类型，因此不能仅根据数据库表数量判断影响程度。

##### 7.5.3.2 存储过程

存储过程节点用于展示静态 SQL 中识别到的存储过程调用。

例如：

```
CALL PROC_UPDATE_ORDER(?)
```

可能识别出以下资源：

```text
资源类型：存储过程
资源名称：PROC_UPDATE_ORDER
```

阅读存储过程结果时，应重点查看过程名称、关联方法、SQL 内容及调用路径。

需要注意，识别到存储过程名称不代表已经分析了数据库内部的存储过程实现，也不代表已经获得该过程内部访问的全部数据库表。

如果需要进一步确认存储过程内部的数据影响范围，应结合数据库中的实际过程定义进行分析。

#### 7.5.4 SQL 证据

**证据含义**

SQL 证据用于说明数据库资源的识别依据，帮助从数据库表或存储过程追溯至实际 SQL 及 Java 调用位置。

SQL 证据不是独立业务资源，不作为独立节点展示。

**重点查看信息**

| 信息     | 说明                         |
|--------|----------------------------|
| SQL 来源 | MyBatis XML、SQL 注解或 JDBC 等 |
| SQL 内容 | 静态获取或还原的 SQL               |
| 数据库表   | 当前 SQL 中识别到的数据库表           |
| 存储过程   | 当前 SQL 中识别到的存储过程           |
| 操作类型   | 对应数据库资源的操作类型               |
| 解析状态   | 当前 SQL 的解析结果               |
| 调用编号   | 对应的静态调用记录编号                |
| 调用路径   | 分析起点至 SQL 关联方法的调用路径        |
| 诊断信息   | SQL 解析过程中发现的限制或异常          |

**SQL 解析状态**

| 状态      | 含义                     |
|---------|------------------------|
| SUCCESS | SQL 已成功解析              |
| PARTIAL | SQL 已部分解析，可能存在未完整识别的信息 |
| FAILED  | SQL 未能有效解析             |

**结果示例**

```
SELECT * FROM t_order WHERE order_id = ?
```

```
UPDATE t_order SET status = ? WHERE order_id = ?
```

上述两条 SQL 均关联 `t_order`，但分别对应查询和更新操作。

因此，同一个数据库资源可能关联多条 SQL 证据。

**如何判断影响**

阅读 SQL 证据时，应重点确认：

- SQL 来源是否符合实际业务代码。
- SQL 涉及哪些数据库表或存储过程。
- 是否存在写入、更新或删除操作。
- 是否存在动态 SQL 变体。
- 是否存在部分解析或解析失败。
- SQL 对应的 Mapper 方法及实际调用路径。

对于动态 SQL，多个候选 SQL 变体表示静态分析识别到的潜在 SQL 结构，不代表业务运行时会同时执行所有变体。

最大 SQL 变体数量可能影响动态 SQL 的识别覆盖范围，相关配置参见第 5.5 节。

当前版本暂不支持 MyBatis Provider SQL 还原。出现 `PROVIDER_SQL_UNRESOLVED` 时，应结合源码人工确认数据库影响范围。

#### 7.5.5 FEIGN

**资源含义**

FEIGN 用于展示当前查询可能涉及的远程服务调用，包括普通微服务调用及已支持的 GW 网关调用场景。

FEIGN 采用内置识别机制，无需配置统一资源识别规则。

**重点查看信息**

| 信息     | 说明                       |
|--------|--------------------------|
| 资源名称   | 静态解析得到的 FeignClient 服务名称 |
| 调用类型   | GW 网关调用或普通微服务调用          |
| 组件关系   | 已识别的同组件调用或跨组件调用关系        |
| 目标服务编码 | 根据接口定义识别的目标服务编码          |
| 目标接口编码 | 根据接口定义识别的目标接口编码          |
| 请求方式   | HTTP 请求方式                |
| 请求上下文  | 已解析的请求路径前缀               |
| 接口路径   | 目标接口对应的路径                |
| 完整请求路径 | 根据静态服务信息及接口路径推导的请求地址     |
| 显式 URL | FeignClient 中配置的 URL     |
| 调用证据   | 关联的 Java 方法及调用位置         |
| 技术详情   | Context ID、原始证据等技术信息     |

不同类型的 FEIGN 调用展示的信息可能有所区别，部分字段仅适用于特定调用类型。

**结果示例**

普通微服务调用：

```text
资源类型：FEIGN
目标服务：order-service
请求方式：POST
接口路径：/order/create
```

GW 网关调用：

```text
资源类型：FEIGN
调用类型：GW 网关调用
目标服务编码：ORDER
目标接口编码：CREATE_ORDER
```

以上为结果阅读示例，具体字段及内容以实际解析结果为准。

**如何判断影响**

- 确认调用的是哪个远程服务及接口。
- 区分普通微服务调用与 GW 网关调用。
- 确认是否涉及跨组件调用。
- 检查目标服务编码及目标接口编码是否完整。
- 通过调用证据定位实际 FeignClient 调用位置。
- 判断相关远程接口是否需要纳入联调及回归测试范围。

FEIGN 识别结果表示当前工程可能发起的远程调用，不代表已经继续分析目标服务内部的 Java 方法及数据库资源，也不代表运行时实际请求地址已经得到验证。

#### 7.5.6 MQ

**资源含义**

MQ 用于展示通过项目资源规则识别的消息队列相关操作，主要用于分析消息发送及关联 Topic 等资源。

MQ 采用配置驱动的识别机制，具体匹配组件及操作类型由 `lineage-resource-rules.json` 定义。

**重点查看信息**

| 信息     | 说明                           |
|--------|------------------------------|
| 资源名称   | 静态解析得到的 Topic、Queue 等资源名称    |
| 操作类型   | 项目规则定义的操作，例如 SEND、SEND_ASYNC |
| 资源解析   | 资源名称的静态解析状态                  |
| 命中规则   | 当前调用匹配的资源规则 ID               |
| 匹配方式   | 完整方法签名或类名与方法名匹配              |
| 资源参数位置 | 规则中配置的资源名称参数位置               |
| 调用证据   | 消息操作对应的调用方法及位置               |
| 诊断信息   | 资源名称无法完整解析的原因                |

**结果示例**

| 资源名称或展示名称          | 操作类型       | 解析状态 |
|--------------------|------------|------|
| order-create-topic | SEND       | 解析成功 |
| order-pay-topic    | SEND_ASYNC | 解析成功 |
| 入参 Topic           | SEND       | 部分解析 |
| 动态拼接 Topic         | SEND       | 部分解析 |

上述结果中，前两条记录已识别具体 Topic，后两条记录已识别消息发送操作，但无法完整确定实际 Topic 名称。

**如何判断影响**

- 确认当前方法可能向哪些 Topic 发送消息。
- 区分同步发送、异步发送及其他已配置的消息操作。
- 检查命中规则及 Topic 参数位置是否正确。
- 对于动态 Topic，结合调用证据及源码确认实际值。
- 评估消息发送逻辑变化可能产生的下游业务影响。

当前主要支持固定 Topic、可追踪的跨方法参数传递及部分固定方法返回值场景。

对于通过复杂对象属性、成员变量注入或外部配置中心动态获取的 Topic，可能无法完整解析。

当前 MQ 血缘主要用于识别消息操作及相关资源，不代表已经建立完整的生产者、Topic、消费者之间的跨工程调用关系。

#### 7.5.7 JVM_CACHE

**资源含义**

JVM_CACHE 用于展示业务应用进程内部的本地缓存操作，例如 Caffeine、Guava Cache、Hutool Cache 或企业自定义缓存组件。

JVM_CACHE 采用配置驱动的识别机制，不再依赖内置缓存识别规则，也不会仅因普通 Map 存在 `get()`、`put()` 方法而自动识别为缓存资源。

**重点查看信息**

| 信息     | 说明                 |
|--------|--------------------|
| 资源名称   | 静态解析得到的本地缓存 Key    |
| 操作类型   | 项目规则定义的缓存操作        |
| 资源解析   | 缓存 Key 或操作范围的解析状态  |
| 命中规则   | 当前调用匹配的本地缓存资源规则    |
| 匹配方式   | 完整方法签名或类名与方法名匹配    |
| 资源参数位置 | 缓存 Key 对应的方法参数位置   |
| 调用证据   | 实际缓存调用方法及位置        |
| 诊断信息   | 动态 Key、整体缓存操作等相关说明 |

**常见操作类型**

| 操作类型         | 含义             |
|--------------|----------------|
| READ         | 读取本地缓存         |
| READ_OR_LOAD | 读取缓存或在未命中时加载数据 |
| WRITE        | 写入或更新本地缓存      |
| DELETE       | 删除或失效指定缓存      |
| CLEAR        | 清理整体缓存         |

上述操作类型为常见命名，实际展示以项目资源规则中的配置值为准。

**结果示例**

| 资源名称或展示名称       | 操作类型   | 解析状态      |
|-----------------|--------|-----------|
| order:config    | READ   | 解析成功      |
| order:config    | WRITE  | 解析成功      |
| user:permission | DELETE | 解析成功      |
| 动态 Key          | READ   | 部分解析      |
| 整体缓存操作          | CLEAR  | 不涉及单一 Key |

整体缓存操作不要求存在具体 Key，应结合命中规则及调用方法判断实际清理范围。

**如何判断影响**

- 确认当前方法涉及哪些本地缓存资源。
- 区分缓存读取、写入、失效及整体清理操作。
- 对于 READ_OR_LOAD，关注缓存未命中时可能触发的加载逻辑。
- 对于 DELETE、CLEAR，重点评估缓存失效及重新加载的影响。
- 对于动态 Key，结合调用证据确认实际缓存范围。
- 确认缓存组件及缓存实例是否符合实际业务逻辑。

不同 JVM 缓存实例可能使用相同的 Key，因此仅凭 Key 名称不能认定为同一个缓存实例。

JVM_CACHE 表示应用进程内部的缓存资源，不应与 REDIS 等外部缓存资源混淆。

#### 7.5.8 REDIS

**资源含义**

REDIS 用于展示通过项目资源规则识别的 Redis 缓存操作，包括 RedisTemplate、StringRedisTemplate 及企业封装的 Redis SDK 等相关调用。

REDIS 采用配置驱动的识别机制，资源名称通常为静态解析得到的 Redis Key。

**重点查看信息**

| 信息     | 说明                    |
|--------|-----------------------|
| 资源名称   | 静态解析得到的 Redis Key     |
| 操作类型   | 项目规则定义的 Redis 操作      |
| 资源解析   | Redis Key 的静态解析状态     |
| 命中规则   | 当前调用匹配的 REDIS 资源规则 ID |
| 匹配方式   | 完整方法签名或类名与方法名匹配       |
| 资源参数位置 | Redis Key 对应的方法参数位置   |
| 调用证据   | 实际 Redis 调用方法及位置      |
| 诊断信息   | 动态 Key、批量 Key 或其他解析限制 |

**常见操作类型**

| 操作类型   | 含义              |
|--------|-----------------|
| READ   | 读取 Redis 缓存     |
| WRITE  | 写入或更新 Redis 缓存  |
| DELETE | 删除指定 Key        |
| EXPIRE | 设置或调整 Key 的过期时间 |
| EXISTS | 判断 Key 是否存在     |

实际操作类型以项目资源规则配置为准。

**结果示例**

| 资源名称或展示名称  | 操作类型   | 解析状态 |
|------------|--------|------|
| order:1001 | READ   | 解析成功 |
| order:1001 | WRITE  | 解析成功 |
| order:1001 | DELETE | 解析成功 |
| 入参 Key     | READ   | 部分解析 |
| 动态拼接 Key   | WRITE  | 部分解析 |
| 批量 Key     | READ   | 部分解析 |

同一个 Redis Key 可能对应多个调用位置及不同操作类型，因此 REDIS 统计数量不一定等于唯一 Key 数量。

**资源名称解析说明**

当前可尝试识别以下场景：

- 固定字符串 Key。
- 可追踪的跨方法参数传递。
- 部分固定方法返回值。
- 已支持的 BoundValueOperations 绑定 Key 场景。
- 动态 Key 来源。
- 批量 Key 操作。

对于 `multiGet()`、`multiSet()` 等批量操作，当前版本可以识别相关资源操作，但不逐一展开集合或 Map 中的全部 Key。

例如：

```
redisTemplate.opsForValue().get("order:" + orderId);
```

当 `orderId` 无法静态确定时，系统可以识别 REDIS 读取操作及动态拼接来源，但不会将不完整的字符串作为已确认的实际 Key。

**如何判断影响**

- 确认当前方法可能访问哪些 Redis Key。
- 区分读取、写入、删除及过期时间调整等操作。
- 重点关注缓存写入、删除及失效操作。
- 对于动态 Key 或批量 Key，结合调用证据确认实际资源范围。
- 检查 Redis 资源规则是否与实际调用类、方法签名及参数位置一致。

REDIS 识别结果不代表已经连接 Redis 服务，也不代表已获取实际缓存内容、过期时间或运行时访问记录。

#### 7.5.9 FTP

**资源含义**

FTP 用于展示通过项目资源规则识别的远程文件传输操作，例如文件上传、下载、删除及其他文件管理操作。

FTP 采用配置驱动的识别机制，资源名称通常为远程文件路径、文件名或远程目录。

**重点查看信息**

| 信息     | 说明                  |
|--------|---------------------|
| 资源名称   | 静态解析得到的远程文件路径或目录    |
| 操作类型   | 项目规则定义的文件操作         |
| 资源解析   | 远程路径的静态解析状态         |
| 命中规则   | 当前调用匹配的 FTP 资源规则 ID |
| 匹配方式   | 完整方法签名或类名与方法名匹配     |
| 资源参数位置 | 远程文件路径对应的方法参数位置     |
| 调用证据   | 实际文件传输调用方法及位置       |
| 诊断信息   | 文件路径无法完整解析的原因       |

**常见操作类型**

| 操作类型     | 含义        |
|----------|-----------|
| UPLOAD   | 上传文件      |
| DOWNLOAD | 下载文件      |
| DELETE   | 删除远程文件    |
| LIST     | 查询远程文件或目录 |
| RENAME   | 重命名远程文件   |

实际操作类型以项目资源规则配置为准。

**结果示例**

| 资源名称                      | 操作类型     | 解析状态 |
|---------------------------|----------|------|
| /remote/order/order.csv   | UPLOAD   | 解析成功 |
| /remote/report/report.csv | DOWNLOAD | 解析成功 |
| /remote/temp/data.csv     | DELETE   | 解析成功 |
| 未确定的远程文件路径                | UPLOAD   | 部分解析 |

上述结果表示当前查询可能涉及对应远程文件的上传、下载及删除操作。

**如何判断影响**

- 确认当前方法涉及哪些远程文件或目录。
- 区分上传、下载、删除及其他文件操作。
- 检查资源名称是否为远程路径，而非本地临时文件路径。
- 检查命中规则及资源参数位置是否正确。
- 对于动态文件名或目录，结合源码确认实际文件范围。
- 重点评估文件上传、覆盖、删除等可能影响其他业务系统的操作。

仅凭远程文件路径不一定能够区分不同 FTP 服务器上的同名文件。

FTP 资源识别不会实际连接文件服务器，也不会执行文件传输操作或验证远程文件是否存在。

### 7.6 资源解析状态及诊断

#### 7.6.1 资源解析状态

资源调用识别与资源名称解析是两个不同的过程。

例如，系统已经识别某个 Java 方法属于 MQ 消息发送操作，但由于 Topic 来自运行时参数，可能无法进一步确定具体 Topic 名称。

因此，资源名称未解析不代表资源调用识别失败。

| 状态             | 页面展示 | 含义                      |
|----------------|------|-------------------------|
| RESOLVED       | 解析成功 | 当前支持范围内的资源信息已得到静态确认     |
| PARTIAL        | 部分解析 | 已识别资源调用，但部分资源信息无法完整确定   |
| UNRESOLVED     | 解析失败 | 已识别资源调用，但缺少有效证据确定具体资源信息 |
| NOT_APPLICABLE | 不适用  | 当前资源不适用相应的解析过程          |

上述状态用于描述资源解析结果，与 SQL 证据中的 SUCCESS、PARTIAL、FAILED 状态有所区别。

部分解析及解析失败的资源仍具有影响评估价值，不应直接忽略。

#### 7.6.2 常见资源名称展示

| 展示名称       | 含义                  |
|------------|---------------------|
| 入参 Key     | Key 来自当前查询起点的方法参数   |
| 入参 Topic   | Topic 来自当前查询起点的方法参数 |
| 动态 Key     | Key 来自运行时动态数据       |
| 动态 Topic   | Topic 来自运行时动态数据     |
| 动态拼接 Key   | Key 来自字符串拼接或构造过程    |
| 动态拼接 Topic | Topic 来自字符串拼接或构造过程  |
| 批量 Key     | 涉及多个 Key，当前版本未逐一展开  |
| 整体缓存操作     | 操作不针对单一缓存 Key       |

上述展示名称用于说明资源来源或操作范围，不代表实际资源名称。

例如，两条资源记录均显示为「动态 Key」，并不代表它们访问的是同一个 Redis Key。

#### 7.6.3 查询起点对解析结果的影响

资源名称解析与当前查询起点及参数传递路径有关。

例如：

```java
public void execute() {
    cacheWrite("user:001", "value");
}

public void cacheWrite(String key, String value) {
    cache.put(key, value);
}
```

以不同方法作为查询起点，可能得到不同的资源解析结果：

| 查询起点       | 资源名称或展示名称 | 预期解析状态   |
|------------|-----------|----------|
| execute    | user:001  | RESOLVED |
| cacheWrite | 入参 Key    | PARTIAL  |

直接查询 `cacheWrite()` 时，Key 来源于当前查询起点的方法入参。

虽然血缘图可能展示其上游调用方，但当前版本不继续向所有上游调用方追踪参数实际值。

如果需要进一步确认具体资源名称，可以选择更靠近业务入口的上游方法重新执行血缘查询。

### 7.7 调用证据与原始证据

调用证据用于说明血缘关系及资源识别结果的来源，便于从分析结果定位到实际业务代码。

#### 7.7.1 调用证据

展开节点详情中的「调用证据」，可以查看相关调用信息。

| 信息   | 说明                |
|------|-------------------|
| 调用方  | 发起调用的 Java 方法完整签名 |
| 被调用方 | 被调用的 Java 方法完整签名  |
| 调用编号 | 静态分析生成的调用记录编号     |
| 源码行号 | 调用位置对应的源码行号       |
| 调用路径 | 当前证据关联的调用关系       |

当同一个资源存在多条调用证据时，应结合调用方、被调用方及源码行号区分具体业务操作。

#### 7.7.2 命中规则

MQ、JVM_CACHE、REDIS、FTP 均采用项目资源规则进行识别。

展开对应资源详情中的「命中规则」，可以查看实际匹配的规则信息。

| 信息     | 说明                |
|--------|-------------------|
| 规则 ID  | 当前调用命中的资源规则标识     |
| 目标类    | 规则配置的完整类名         |
| 目标方法   | 规则配置的方法名称         |
| 方法签名   | 用于精确匹配的方法签名       |
| 资源参数位置 | 规则配置的 resourceArg |
| 操作类型   | 规则配置的 operation   |
| 配置来源   | 当前规则对应的项目配置来源     |

通过「复制规则 JSON」可以获取对应规则配置内容，用于核对及维护资源识别规则。

如果发现资源类型、操作类型或资源名称识别不符合预期，应优先检查实际命中的规则及资源参数位置。

#### 7.7.3 原始证据

原始证据以 JSON 格式展示后端返回的详细分析数据，支持语法高亮及复制。

常见字段如下：

| 字段                    | 说明          |
|-----------------------|-------------|
| resourceType          | 资源类型        |
| resourceName          | 静态解析得到的资源名称 |
| operation             | 资源操作类型      |
| originalOperation     | 原始操作名称      |
| ruleId                | 命中的资源规则 ID  |
| resourceResolveStatus | 资源解析状态      |
| callerMethod          | 调用方完整方法签名   |
| calleeMethod          | 被调用方完整方法签名  |
| callId                | 调用记录编号      |
| lineNumber            | 调用位置对应的源码行号 |
| callPath              | 当前证据关联的调用路径 |
| warnings              | 解析诊断信息      |
| matchedRule           | 实际命中的资源规则配置 |
| feignMetadata         | FEIGN 相关元数据 |

不同资源类型返回的字段可能有所区别，并非所有资源均包含上述全部字段。

例如：

```json
{
  "resourceType": "REDIS",
  "resourceName": null,
  "operation": "READ",
  "resourceResolveStatus": "PARTIAL"
}
```

上述示例表示已识别 REDIS 读取操作，但实际 Redis Key 尚未确定。

遇到异常分析结果时，可以通过「复制 JSON」获取完整原始证据，结合方法签名、调用编号及诊断信息进行问题定位。

### 7.8 资源影响汇总

资源影响汇总集中展示当前查询识别到的各类业务资源及对应操作，适合快速查看目标方法的整体影响范围。

| 资源分类      | 重点查看内容           |
|-----------|------------------|
| API       | 请求方式、接口路径及关联方法   |
| 数据库资源     | 数据库表、存储过程及操作类型   |
| FEIGN     | 目标服务、目标接口及调用类型   |
| MQ        | Topic 等资源名称及消息操作 |
| JVM_CACHE | 本地缓存 Key 及缓存操作   |
| REDIS     | Redis Key 及缓存操作  |
| FTP       | 远程文件路径及文件操作      |

SQL 证据用于支撑数据库资源识别，不属于独立的业务资源分类。

资源影响汇总与血缘图、节点详情及原始证据的用途有所区别：

| 展示方式     | 主要用途              |
|----------|-------------------|
| 顶部资源统计   | 快速了解资源影响规模        |
| 有效上下游血缘图 | 理解业务入口、方法及资源之间的关系 |
| 节点详情     | 查看具体资源信息及解析状态     |
| 资源影响汇总   | 集中查看业务资源影响清单      |
| 原始证据     | 追溯资源识别依据及实际调用位置   |

资源影响汇总不会因为血缘图切换为仅上游、仅下游或简洁视图而改变。

对于同一资源存在多个操作类型或调用位置的情况，应结合资源名称、操作类型及调用证据进行判断。

### 7.9 分析状态及耗时

血缘分析完成后，页面会展示本次查询的分析状态及总耗时。

展开「查看耗时明细」，可以进一步了解各分析阶段的耗时情况。

| 耗时指标           | 说明                                   |
|----------------|--------------------------------------|
| 方法定位（前端）       | 定位候选方法所消耗的时间                         |
| 接口请求及 JSON 解码  | 请求后端接口、等待响应及 JSON 解码耗时               |
| 前端同步渲染         | 前端处理结果及同步构建页面的耗时                     |
| 后端总耗时          | 后端处理本次血缘查询的整体耗时                      |
| Controller 锁等待 | 请求等待相关处理锁的耗时                         |
| 项目快照校验         | 校验项目分析数据及配置状态的耗时                     |
| 方法匹配           | 定位实际目标方法的耗时                          |
| SQL 缓存获取或扫描    | 获取 SQL 扫描缓存或执行资源扫描的耗时                |
| 上下文初始化         | 初始化本次分析上下文的耗时                        |
| 血缘服务总耗时        | 血缘分析服务的整体耗时                          |
| 上游调用链及元数据      | 获取上游调用关系及相关元数据的耗时                    |
| 下游调用链及元数据      | 获取下游调用关系及相关元数据的耗时                    |
| JDBC 识别        | JDBC SQL 识别相关耗时                      |
| SQL 影响组装       | SQL 证据及数据库资源结果组装耗时                   |
| 其他资源识别         | FEIGN、MQ、JVM_CACHE、REDIS、FTP 等资源识别耗时 |
| 结果校验及组装        | 最终结果校验及响应组装耗时                        |

阅读耗时信息时，需要注意：

- SQL 缓存命中表示复用了已有 SQL 扫描结果，不代表全部血缘查询结果来自缓存。
- SQL 缓存未命中不代表 SQL 解析失败。
- 各阶段耗时可能存在包含关系，不能直接将所有耗时相加作为总耗时。
- 接口请求及 JSON 解码耗时包含后端处理等环节，不能直接理解为网络传输耗时。
- 原始调用链节点及边数量不等同于最终有效血缘图展示的节点及连线数量。

当查询耗时较长时，可结合查询深度、调用分支数量、SQL 资源扫描范围、最大 SQL 变体数量及缓存状态进行排查。

### 7.10 分析结果阅读建议

#### 7.10.1 推荐阅读顺序

实际使用时，建议按照以下顺序阅读分析结果：

1. 确认目标方法完整签名及查询深度是否正确。
2. 查看顶部资源统计，了解整体影响规模。
3. 查看上游血缘，确认可能受到影响的业务接口。
4. 查看下游血缘，确认可能关联的各类业务资源。
5. 查看资源操作类型，区分读取、写入、删除及其他操作。
6. 查看解析状态及诊断信息，重点关注未完整解析的资源。
7. 通过调用证据及原始证据追溯实际业务代码。
8. 核对资源影响汇总，形成业务影响清单。
9. 根据需要保存血缘图或导出相关分析结果。

#### 7.10.2 各类资源的影响评估重点

| 资源分类      | 影响评估重点                         |
|-----------|--------------------------------|
| API       | 哪些业务接口需要纳入回归测试                 |
| 数据库资源     | 哪些表涉及数据写入、更新或删除，是否涉及存储过程       |
| SQL 证据    | SQL 来源、动态 SQL 分支及解析完整性         |
| FEIGN     | 哪些远程服务及接口需要联调，是否涉及跨组件调用        |
| MQ        | 哪些消息操作可能受到影响，Topic 是否能够准确识别    |
| JVM_CACHE | 是否涉及本地缓存写入、失效、重新加载或整体清理        |
| REDIS     | 是否涉及 Redis Key 写入、删除、过期时间及批量操作 |
| FTP       | 是否涉及远程文件上传、下载、删除或目录操作          |

对于部分解析及解析失败的资源，应结合调用证据及实际源码进一步确认影响范围。

#### 7.10.3 分析结果使用边界

- 静态调用关系表示可能存在的调用路径，不代表业务运行时一定执行。
- 未识别到资源不代表实际业务不存在资源影响。
- 资源解析成功不代表运行时实际资源值已经得到验证。
- 动态 SQL、动态参数、反射、复杂对象属性及外部配置可能导致部分资源无法完整识别。
- 查询深度及资源参数来源追踪分别受到各自的保护限制。
- 当前版本主要提供单工程静态血缘分析能力，不直接代表完整的跨工程调用关系。
- 血缘分析结果应作为代码变更影响评估、业务资源梳理及回归测试范围制定的辅助依据，不能完全替代代码评审及实际测试。

### 7.11 LiteFlow 编排分析结果

对于使用 LiteFlow 框架的业务工程，启用 LiteFlow 分析并正确配置识别规则后，系统可在基础 Java 调用关系的基础上，进一步识别 LiteFlow 静态编排关系、组件实现方法及关联业务资源。

LiteFlow 分析结果主要通过有效上下游血缘图和 LiteFlow 流程编排两个视图展示。

| 展示视图          | 主要用途                               |
|---------------|------------------------------------|
| 有效上下游血缘图      | 查看 Java 方法、LiteFlow 隐式调用关系及关联业务资源  |
| LiteFlow 流程编排 | 查看 Chain、Component、EL 表达式及静态流程控制关系 |

LiteFlow 属于框架编排关系识别能力，不作为独立的业务资源类型进行顶部统计。组件涉及的数据库资源、FEIGN、MQ、JVM_CACHE、REDIS、FTP 等资源仍归入对应资源分类。

#### 7.11.1 查看 LiteFlow 分析结果

当本次血缘查询识别到可展示的 LiteFlow 流程时，页面提供「LiteFlow 流程编排」视图。

1. 执行方法查询或变更行查询。
2. 查看有效上下游血缘图及资源影响汇总。
3. 切换至「LiteFlow 流程编排」。
4. 通过流程选择框选择需要查看的 Chain。
5. 查看流程表达式、流程图及组件关联信息。
6. 点击组件节点，定位对应的组件血缘或 Java 方法。
7. 结合解析提示及调用证据确认实际影响范围。

如果当前查询涉及多个 LiteFlow 流程，可以通过流程选择框切换查看。

#### 7.11.2 索引状态及查询模式

LiteFlow 流程分析区域展示索引状态、查询模式及索引来源，用于判断当前 LiteFlow 分析结果的可用性。

**索引状态**

| 状态            | 说明                  |
|---------------|---------------------|
| 可用（READY）     | LiteFlow 静态索引可正常使用  |
| 部分解析（PARTIAL） | 部分流程、组件或执行入口未能完整解析  |
| 已禁用（DISABLED） | 当前项目未启用 LiteFlow 分析 |
| 配置无效（INVALID） | LiteFlow 配置存在问题     |
| 异常（ERROR）     | 索引构建或相关处理过程中发生异常    |

**查询模式**

| 模式                | 说明                                  |
|-------------------|-------------------------------------|
| 融合血缘（FUSED）       | 结合 Java 调用关系及 LiteFlow 静态编排关系进行血缘分析 |
| 原生血缘（NATIVE）      | 使用基础 Java 调用关系进行血缘分析                |
| 回退至原生血缘（FALLBACK） | LiteFlow 扩展分析无法正常完成时，回退至基础血缘分析      |

**索引来源**

| 来源              | 说明                |
|-----------------|-------------------|
| 内存缓存（MEMORY）    | 使用已有的内存索引         |
| 持久化索引（DATABASE） | 使用已保存的静态索引        |
| 重新构建（BUILD）     | 根据当前项目数据及配置重新构建索引 |
| 无（NONE）         | 当前未使用 LiteFlow 索引 |

展开「索引技术详情」，可以进一步查看索引版本、记录数及索引耗时。

索引记录数表示静态索引中的记录规模，不代表 Chain 数量、组件数量或业务资源数量。

#### 7.11.3 Chain 与 Component

LiteFlow 编排分析主要涉及以下对象：

| 对象        | 含义                      | 阅读重点               |
|-----------|-------------------------|--------------------|
| Chain     | LiteFlow 流程定义           | 流程 ID、EL 表达式及流程来源  |
| Component | LiteFlow 业务组件           | 组件 ID、关联 Java 实现方法 |
| 执行入口      | 触发 LiteFlow 流程的 Java 调用 | 执行方法及 Chain ID 来源  |
| 编排操作符     | 定义组件之间的控制关系             | 顺序、并行、条件、循环等编排语义   |
| 子流程       | 当前 Chain 引用的其他 Chain    | 主流程与子流程之间的关系       |
| 未解析引用     | 无法完整识别的流程或组件引用          | 解析提示及实际定义          |

例如，存在以下 LiteFlow 流程定义：

```xml
<chain name="lfDirect">
    THEN(lfRead, lfCache);
</chain>
```

其中：

- `lfDirect` 为 Chain ID，表示一个 LiteFlow 流程。
- `THEN` 为顺序编排操作符。
- `lfRead` 为第一个执行组件。
- `lfCache` 为第二个执行组件。

对应的静态编排关系为：

```text
lfDirect
    ↓
THEN
    ↓
lfRead
    ↓
lfCache
```

表示该流程按照 `lfRead`、`lfCache` 的顺序进行编排。

组件 ID 不一定与 Java 类名或方法名一致，需要结合组件识别规则及关联血缘节点确认实际实现方法。

展开「流程表达式与来源」，可以查看原始 EL 表达式及对应流程定义来源，用于核对流程图是否符合实际编排配置。

#### 7.11.4 LiteFlow 流程图

LiteFlow 流程图用于展示 EL 表达式对应的静态编排结构及控制关系。

与普通 Java 血缘图不同，LiteFlow 流程图重点展示组件之间的编排语义，而不是 Java 方法之间的直接调用关系。

**节点及连线说明**

| 图形标识 | 含义                 |
|------|--------------------|
| 蓝色节点 | LiteFlow 编排操作符     |
| 白色节点 | 组件或字面量             |
| 紫色节点 | 子流程引用              |
| 虚线   | 编排结构关联             |
| 箭头   | 静态控制方向             |
| 菱形节点 | 辅助循环判断节点，不属于实际业务组件 |

**常见编排操作符**

| 操作符      | 编排语义   | 阅读说明             |
|----------|--------|------------------|
| THEN     | 顺序编排   | 按照定义顺序执行组件       |
| WHEN     | 并行编排   | 多个组件或子流程采用并行编排   |
| IF       | 条件编排   | 根据条件选择对应执行分支     |
| SWITCH   | 选择编排   | 根据选择结果进入对应分支     |
| FOR      | 循环编排   | 按照循环条件执行对应组件或子流程 |
| WHILE    | 条件循环   | 根据条件决定是否继续循环     |
| ITERATOR | 迭代编排   | 根据迭代对象执行对应组件或子流程 |
| PRE      | 前置编排   | 在关联流程主体执行前进行处理   |
| FINALLY  | 最终处理编排 | 展示流程中的最终处理逻辑     |

对于嵌套表达式，应结合外层操作符及内部组件关系进行阅读，不能仅根据节点的上下或左右位置判断执行顺序。

例如：

```xml
<chain name="orderFlow">
    THEN(
        validateOrder,
        WHEN(saveOrder, writeCache),
        sendMessage
    );
</chain>
```

其静态编排关系可以理解为：

```text
validateOrder
      ↓
     WHEN
   ┌──┴──┐
saveOrder  writeCache
   └──┬──┘
      ↓
 sendMessage
```

该表达式表示先执行订单校验，再进入订单保存与缓存写入的并行编排，随后进入消息发送组件。

流程图展示的是 EL 表达式定义的静态控制关系，不代表实际运行时的线程调度、分支选择、循环次数或组件执行结果。

**子流程查看**

当流程中包含其他 Chain 的引用时，可点击对应子流程节点查看其内部编排结构，并通过「返回上级流程」返回原流程。

**流程图操作**

LiteFlow 流程图支持缩放、适应画布、全屏展示以及保存 SVG、PNG 图片。

当图形展示不可用时，系统可切换为结构视图，继续展示已解析的编排层级关系。

#### 7.11.5 LiteFlow 流程图与血缘图联动

LiteFlow 流程编排视图与有效上下游血缘图支持关联定位，便于从业务流程追溯至具体 Java 实现及业务资源。

**从 LiteFlow 流程图定位血缘节点**

点击流程图中的组件节点，可以查看当前组件关联的血缘信息。

| 操作         | 说明                       |
|------------|--------------------------|
| 定位组件血缘     | 切换至血缘图并定位对应组件节点          |
| 定位 Java 方法 | 定位组件关联的具体 Java 实现方法      |
| 选择血缘实例     | 同一个组件关联多个血缘实例时，选择需要查看的实例 |

如果当前组件未找到对应血缘节点，页面会展示相关提示。

如果组件节点存在于分析结果中，但未进入当前有效血缘图，也可能无法直接在图中定位，例如该节点未形成有效资源关联路径。

**从血缘图定位 LiteFlow 流程**

对于存在 LiteFlow 编排关联的血缘节点，可在节点详情中展开「关联 LiteFlow 编排」，查看关联流程数量及引用位置。

点击对应引用位置，可以切换至 LiteFlow 流程编排视图，并定位该节点在流程中的对应位置。

同一个组件可能被多个 Chain 引用，也可能在同一个 Chain 中出现多次。因此，组件 ID、流程引用位置及血缘实例并非一一对应。

#### 7.11.6 LiteFlow 组件关联资源

LiteFlow 组件内部可能包含数据库访问、远程服务调用、消息发送、缓存操作及文件传输等业务逻辑。

系统通过组件与 Java 实现方法之间的映射关系，将 LiteFlow 静态编排关系与基础 Java 调用关系进行关联，进一步识别组件涉及的业务资源。

例如：

```text
业务 API
    ↓
Java 执行入口
    ↓
LiteFlow Chain
    ├── lfRead
    │     └── Java 业务方法
    │           └── 数据库表（SELECT）
    │
    ├── lfCache
    │     └── Java 业务方法
    │           └── REDIS（WRITE）
    │
    └── lfSend
          └── Java 业务方法
                └── MQ（SEND）
```

上述示例表示一个 LiteFlow 流程可能涉及数据库查询、Redis 缓存写入及消息发送操作。

**各类资源阅读重点**

| 资源分类      | 阅读重点                     |
|-----------|--------------------------|
| API       | 哪些业务接口可能触发当前 LiteFlow 流程 |
| 数据库资源     | 哪些组件涉及数据库表或存储过程操作        |
| SQL 证据    | 组件关联的 SQL 内容、来源及解析状态     |
| FEIGN     | 哪些组件涉及远程服务调用             |
| MQ        | 哪些组件涉及消息发送及 Topic        |
| JVM_CACHE | 哪些组件涉及本地缓存操作             |
| REDIS     | 哪些组件涉及 Redis Key 及缓存操作   |
| FTP       | 哪些组件涉及远程文件操作             |

查看具体资源时，建议先通过 LiteFlow 流程图确认组件所在的业务流程及编排位置，再定位对应血缘节点，查看资源名称、操作类型、解析状态及调用证据。

LiteFlow 流程图中的组件数量不等于资源数量。同一个组件可能涉及多个业务资源，多个组件也可能访问同一个业务资源。

#### 7.11.7 LiteFlow 变更影响分析

LiteFlow 支持结合执行入口及组件实现方法进行上下游血缘分析。

| 查询目标               | 分析重点                       |
|--------------------|----------------------------|
| Controller 或业务入口方法 | 查看可能触发的 LiteFlow 流程及关联业务资源 |
| LiteFlow 执行入口      | 查看关联 Chain、组件及下游资源         |
| LiteFlow 组件实现方法    | 查看可能引用该组件的流程、上游业务入口及下游资源   |
| 组件内部业务方法           | 查看关联组件、业务流程及具体资源操作         |

当某个 LiteFlow 组件实现方法发生变更时，可以通过上游血缘分析判断哪些流程及业务接口可能受到影响，再通过下游血缘分析判断可能涉及哪些业务资源。

对于使用变更行查询的场景，当前仍以 Java 文件及源码行号定位所属方法。

LiteFlow XML 流程定义可以参与静态编排关系识别，但当前不支持直接通过 XML 变更行定位 Java 方法并发起血缘查询。

#### 7.11.8 解析提示及异常结果

LiteFlow 流程分析区域提供项目解析提示及当前分析提示。

| 提示类型   | 说明                                         |
|--------|--------------------------------------------|
| 项目解析提示 | 整个项目在 LiteFlow 索引构建及解析过程中产生的提示，不一定影响当前查询方法 |
| 当前分析提示 | 本次血缘查询过程中产生的解析提示，与当前分析目标相关                 |
| 原始技术诊断 | 详细的技术诊断信息，用于进一步定位问题                        |

常见解析提示如下：

| 页面提示     | 诊断编码                      | 说明                     |
|----------|---------------------------|------------------------|
| 调用参数无法确定 | ROOT_ARG_UNRESOLVED       | 无法静态确定调用参数的实际值         |
| 流程名称无法确定 | CHAIN_ID_UNRESOLVED       | 无法静态确定执行入口对应的 Chain ID |
| 流程定义不存在  | CHAIN_NOT_FOUND           | 静态索引中未找到对应的流程定义        |
| 类信息缺失    | CLASS_METADATA_MISSING    | 基础分析数据缺少相关类信息          |
| 组件入口未找到  | COMPONENT_ENTRY_NOT_FOUND | 未找到对应组件的 Java 入口方法     |
| 组件类型无法确定 | COMPONENT_TYPE_UNRESOLVED | 无法确定组件类型或继承关系          |

对于部分解析结果，应结合已识别的流程、组件及业务资源进行判断，不应直接忽略整个 LiteFlow 分析结果。

如果流程表达式存在暂不支持的语法、定义不唯一或其他解析异常，系统可能无法完整展示对应流程图。

当页面未出现「LiteFlow 流程编排」视图时，建议检查：

1. 当前项目是否启用 LiteFlow 分析。
2. 执行入口及组件识别规则是否正确。
3. 业务 JAR 中是否包含对应流程定义。
4. Class / Method 解析过滤规则是否排除了相关业务类。
5. 当前查询方法是否与 LiteFlow 流程存在关联。
6. 查询深度是否覆盖相关执行入口或组件方法。

具体配置方式参见第 5.7 节，详细问题排查参见第 8 章。

#### 7.11.9 LiteFlow 分析结果阅读建议

建议按照以下顺序阅读 LiteFlow 分析结果：

1. 确认索引状态及查询模式。
2. 查看当前查询关联的 Chain。
3. 核对 EL 表达式及流程定义来源。
4. 查看流程图中的顺序、并行、条件及循环编排关系。
5. 定位组件对应的血缘节点及 Java 实现方法。
6. 查看组件关联的业务资源及调用证据。
7. 检查项目解析提示及当前分析提示。
8. 综合判断可能受到影响的业务流程、接口及资源。

需要注意，LiteFlow 分析基于静态流程定义及 Java 调用关系，不会实际执行 LiteFlow 流程，也不会计算运行时条件结果、循环次数及组件执行状态。

分析结果主要用于业务流程梳理、代码变更影响评估、资源影响分析及回归测试范围制定。

## 8. 诊断信息与问题排查

本章用于说明血缘分析过程中可能出现的诊断信息、产生原因及处理建议，帮助使用人员快速定位配置问题、分析数据问题、资源识别问题及当前版本的能力限制。

诊断信息可能出现在页面提示、SQL 扫描报告、资源节点详情、原始证据 JSON、静态分析日志及 Server 运行日志中。

### 8.1 诊断信息分类

| 分类   | 说明                   | 处理原则              |
|------|----------------------|-------------------|
| 正常提示 | 用于说明当前分析过程、识别依据或资源特征 | 无需处理              |
| 能力边界 | 当前版本不支持或不深入解析的场景     | 结合源码人工确认          |
| 配置问题 | 项目配置、扫描范围或资源规则不正确    | 检查并修正配置           |
| 数据问题 | 静态分析数据缺失、不一致或已过期     | 检查构建产物及分析记录       |
| 解析异常 | SQL、资源参数或调用关系解析失败    | 结合原始证据定位原因        |
| 程序异常 | 分析过程中发生非预期异常         | 检查 Server 日志并反馈问题 |

诊断编码可能携带附加参数，通常使用冒号分隔。

例如：

```text
ROOT_ARG_UNRESOLVED:1
ARG_SOURCE_UNRESOLVED:1482:1
RETURN_SOURCE_UNRESOLVED:1481
```

查询诊断说明时，可以优先搜索冒号前的诊断编码。

### 8.2 项目配置及静态分析异常

#### 8.2.1 项目及分析状态

| 页面提示或日志                      | 产生原因                  | 处理建议           |
|------------------------------|-----------------------|----------------|
| 项目不存在                        | 当前项目不存在或已删除           | 返回项目管理页面重新选择   |
| 项目正在分析，请稍后查询                 | 静态分析尚未结束              | 等待静态分析完成       |
| 请先完成项目静态分析                   | 当前项目没有可用的分析记录         | 执行项目静态分析       |
| 最近分析未成功，请重新执行静态分析            | 最近一次静态分析失败            | 检查分析日志，修复后重新执行 |
| 默认模板不存在或正在执行                 | 上下游默认模板缺失或正在使用        | 检查模板状态及配置      |
| 默认模板目录不存在                    | 默认模板配置目录缺失            | 检查项目配置目录       |
| 当前工作台仅支持单个业务 JAR             | 配置了多个业务 JAR 或不符合工作台要求 | 检查 JAR 路径配置    |
| 业务 JAR 与分析记录不一致，或不是单个 JAR 文件 | 当前构建产物与分析记录不匹配        | 检查实际分析产物       |
| JAR 已更新，请重新执行静态分析            | JAR 更新时间晚于分析记录        | 重新执行静态分析       |
| 分析数据或配置已变化，请重新查询             | 查询过程中项目快照发生变化         | 刷新并重新查询        |
| 分析批次已变化，请刷新项目                | 当前分析批次已不是页面使用的批次      | 刷新页面           |
| 无法读取 JACG 模块记录，请检查分析数据       | JACG 分析数据读取异常         | 检查数据库及静态分析记录   |

#### 8.2.2 数据库及项目标识

| 异常现象                     | 可能原因             | 处理建议                |
|--------------------------|------------------|---------------------|
| 数据库连接失败                  | 地址、端口、账号、密码或网络异常 | 检查数据库配置             |
| 数据库创建失败                  | 数据库账号缺少相应权限      | 检查数据库创建权限           |
| 数据表创建失败                  | 权限不足或数据库结构异常     | 检查建表日志              |
| Data too long for column | 字段容量不足           | 根据异常中的表名及字段名检查数据库结构 |
| app.name 已存在             | 项目标识重复           | 使用其他唯一项目标识          |
| app.name 创建后不可修改         | 尝试修改已有项目标识       | 保留原项目标识或重新创建项目      |
| 静态分析数据读取异常               | 数据库配置或项目标识不一致    | 检查当前项目与分析数据的对应关系    |

如果 `jacg_properties_conf` 对应项目数据表中的 `properties_value` 字段出现长度不足，应检查是否存在体积较大的 Properties
文件，并确认字段容量是否满足实际数据要求。

不建议在未确认问题原因的情况下直接删除数据库或全部分析数据。

### 8.3 源码及资源配置目录诊断

源码配置目录主要用于定位应用配置文件，并辅助解析 FEIGN 服务名称、请求上下文等静态配置属性。

| 诊断编码                         | 含义                    | 处理建议               |
|------------------------------|-----------------------|--------------------|
| SOURCE_ROOT_UNAVAILABLE      | 源码根目录不可用              | 检查源码根目录配置          |
| RESOURCES_NOT_FOUND          | 未找到符合自动定位规则的资源目录      | 检查工程目录结构或使用 CUSTOM |
| MULTIPLE_BOOTSTRAP_RESOURCES | 存在多个候选 bootstrap 资源目录 | 使用 CUSTOM 指定实际资源目录 |
| CUSTOM_RESOURCES_INVALID     | 自定义资源目录配置无效           | 检查自定义配置            |
| CUSTOM_PATH_INVALID          | 自定义路径无效               | 使用源码根目录内的相对路径      |
| INVALID_PATH                 | 路径解析异常                | 检查路径格式及实际目录        |
| RESOURCES_UNAVAILABLE        | 配置属性解析时资源目录不可用        | 检查资源目录定位结果         |
| SCAN_FAILED                  | 配置文件扫描失败              | 检查文件访问权限及异常日志      |
| LOAD_FAILED                  | 配置文件加载失败              | 检查对应配置文件格式         |

当页面显示「源码配置目录定位成功」且没有目录定位异常时，表示目录定位阶段正常。

目录定位成功不代表所有配置属性均能成功解析。

### 8.4 方法定位及变更行诊断

#### 8.4.1 方法定位异常

| 异常提示                     | 含义              | 处理建议               |
|--------------------------|-----------------|--------------------|
| 请选择唯一方法并确认上下游模板一致        | 方法匹配结果不唯一或模板不一致 | 使用完整方法签名重新定位       |
| Depth must be 1-50       | 查询深度超出允许范围      | 将查询深度设置为 1～50      |
| Expected one class entry | 字节码类匹配数量不符合预期   | 检查 JAR 中的类路径及重复类   |
| 方法不存在或未匹配到方法             | 当前分析数据中没有对应方法   | 检查类名、方法名、参数类型及分析范围 |
| 存在多个候选方法                 | 存在方法重载或匹配范围过大   | 选择实际需要分析的完整方法签名    |

完整方法签名示例：

```text
demo.lineage.service.UserService:queryUser(java.lang.Long)
```

如果方法确实存在于源码中，但无法在分析数据中定位，应检查：

- 当前 JAR 是否包含对应类。
- 当前源码是否与 JAR 版本一致。
- Class 解析过滤规则是否排除了对应类。
- Method 解析过滤规则是否排除了对应方法。
- 最近一次静态分析是否成功。

#### 8.4.2 变更行诊断

| 诊断编码                       | 含义             | 处理建议             |
|----------------------------|----------------|------------------|
| INVALID_CHANGE_SCHEMA      | 变更数据结构不符合要求    | 检查变更集输入格式        |
| NON_JAVA                   | 非 Java 文件      | 当前版本不处理          |
| DELETED_ONLY               | 仅存在删除行         | 当前版本不直接定位已删除代码   |
| NO_ADDED_LINES             | 不存在可分析的新增行     | 检查变更集内容          |
| DELETED_LINES_NOT_ANALYZED | 删除行未参与分析       | 属于当前能力边界         |
| AST_PARSE_FAILED           | Java 源码语法树解析失败 | 检查源码完整性及语法       |
| INVALID_LINE               | 变更行号无效         | 检查输入行号           |
| LINE_OUT_OF_RANGE          | 行号超出源码范围       | 检查源码版本及行号        |
| CONTENT_MISMATCH           | 变更内容与当前源码不一致   | 检查变更集与源码版本       |
| OUTSIDE_METHOD             | 变更行不属于可定位的方法   | 检查是否为字段、类声明等变更   |
| AMBIGUOUS_METHOD_LINE      | 无法唯一确定所属方法     | 检查对应源码结构         |
| LOCAL_OR_ANONYMOUS_CLASS   | 涉及局部类或匿名类定位限制  | 结合源码人工确认         |
| NESTED_CLASS_BOUNDARY      | 变更行涉及嵌套类边界     | 检查实际方法归属         |
| SOURCE_READ_FAILED         | 源码文件读取失败       | 检查文件路径及权限        |
| TYPE_OR_SOURCE_UNRESOLVED  | 参数类型或源码信息无法确定  | 检查源码及类型定义        |
| AMBIGUOUS_BYTECODE_METHOD  | 存在多个字节码候选方法    | 检查方法签名及重载情况      |
| NO_CANDIDATES              | 没有匹配的字节码方法     | 检查 JAR 版本及静态分析范围 |
| NO_EXACT_SIGNATURE         | 未匹配到完全一致的方法签名  | 检查参数类型及方法定义      |

空白行、注释行及 import 行不单独触发方法级血缘分析。

部分变更被忽略不代表变更分析程序执行失败。

### 8.5 SQL 扫描及 Mapper XML 诊断

#### 8.5.1 SQL 扫描范围及文件识别

| 诊断编码                  | 含义                        | 处理建议             |
|-----------------------|---------------------------|------------------|
| ENTRY_LIMIT           | 扫描条目数量达到保护上限              | 检查扫描范围，避免无关依赖    |
| DEPTH_LIMIT           | 嵌套扫描深度达到保护上限              | 检查 JAR 嵌套结构      |
| NO_SQL                | 当前文件未识别到有效 SQL            | 检查文件是否包含 SQL 定义  |
| EMPTY_SQL             | SQL 内容为空                  | 检查对应 SQL 定义      |
| DUPLICATE_MAPPER_ID   | 存在重复的 Mapper Statement ID | 检查重复 XML 或重复模块   |
| DUPLICATE_FRAGMENT    | 存在重复 SQL 片段定义             | 检查 sql 片段 ID     |
| SQL_FRAGMENT_ONLY     | 当前文件仅包含 SQL 片段            | 通常无需处理           |
| RESULT_MAP_ONLY       | 当前文件仅包含 ResultMap 定义      | 通常无需处理           |
| NO_MATCHING_STATEMENT | 未找到符合条件的 SQL Statement    | 检查 Mapper XML 内容 |

SQL 扫描范围采用 AUTO、CUSTOM 或 ALL 时，应确认实际业务 Mapper XML 所在模块已包含在扫描范围内。

如果 SQL 扫描报告中不存在目标 Mapper 对应的 SQL，应优先排查扫描范围，而不是直接判断 SQL 解析器存在问题。

#### 8.5.2 MyBatis Mapper 未识别

当 Mapper 方法没有关联数据库表时，建议依次检查：

1. Mapper 接口是否包含在当前 JAR 中。
2. Mapper XML 是否包含在当前 SQL 扫描范围内。
3. XML namespace 是否与 Mapper 接口完整类名一致。
4. SQL Statement ID 是否与 Mapper 方法名称一致。
5. SQL 扫描报告是否包含对应 SQL。
6. 直接查询 Mapper 方法是否能够识别数据库表。
7. Service 到 Mapper 的原始调用关系是否存在。

Mapper 接口没有声明 `@Mapper` 注解时，应进一步检查实际接口调用关系及 SQL 匹配结果，不能仅根据注解是否存在判断数据库血缘识别是否正常。

### 8.6 SQL 内容及动态 SQL 诊断

#### 8.6.1 MyBatis 动态 SQL

| 诊断编码                          | 含义                    | 处理建议                   |
|-------------------------------|-----------------------|------------------------|
| SCRIPT_XML_ERROR              | 注解中的 script XML 解析失败  | 检查 XML 语法              |
| DYNAMIC_VARIANT_LIMIT         | 动态 SQL 候选变体达到保护上限     | 检查复杂动态条件               |
| DYNAMIC_DEPTH_LIMIT           | 动态 SQL 嵌套深度达到保护上限     | 检查动态标签嵌套               |
| ENTITY_UNRESOLVED             | XML 实体未能解析            | 检查 XML 实体引用            |
| INCLUDE_UNRESOLVED            | include 引用的 SQL 片段未找到 | 检查 refid 及扫描范围         |
| INCLUDE_PROPERTIES_UNRESOLVED | include 属性替换未完整解析     | 检查 include property 配置 |
| UNSUPPORTED_DYNAMIC_TAG       | 存在不支持的动态 SQL 标签       | 结合源码人工确认               |
| ORIGINAL_SQL_DEPTH_LIMIT      | 原始 SQL 提取达到深度限制       | 检查 SQL 结构              |
| ORIGINAL_SQL_SIZE_LIMIT       | 原始 SQL 提取达到长度限制       | 检查超长 SQL               |
| EMPTY_DYNAMIC_SQL             | 动态 SQL 未生成有效内容        | 检查动态 SQL 定义            |

动态 SQL 部分解析时，已经识别到的数据库表仍具有参考价值，但不能认为所有可能的 SQL 分支均已完整覆盖。

#### 8.6.2 SQL 注解及 Provider

| 诊断编码                         | 含义                          | 处理建议               |
|------------------------------|-----------------------------|--------------------|
| ANNOTATION_VALUE_UNRESOLVED  | SQL 注解内容未能解析                | 检查注解中的 SQL 定义      |
| ANNOTATION_SCRIPT_UNRESOLVED | SQL 注解脚本未能完整解析              | 检查 script 内容       |
| PROVIDER_SQL_UNRESOLVED      | MyBatis Provider SQL 暂不支持还原 | 根据 Provider 实现人工确认 |

`PROVIDER_SQL_UNRESOLVED` 属于当前版本明确的能力边界，不属于静态分析执行失败。

#### 8.6.3 SQL 语法及数据库方言

| 诊断编码                     | 含义               | 处理建议                    |
|--------------------------|------------------|-------------------------|
| DYNAMIC_SUBSTITUTION     | SQL 包含动态字符串替换    | 检查 `${}` 是否涉及表名或 SQL 片段 |
| UNCLASSIFIED_TABLE       | 表已识别，但操作类型未能确定   | 检查 SQL 结构               |
| NO_TABLE_IDENTIFIED      | 未识别到数据库表         | 检查 SQL 是否涉及表或存储过程       |
| UNHANDLED_TABLE_SOURCE   | 存在未支持的表来源结构      | 检查 SQL 语法及方言            |
| UPDATE_TARGET_UNRESOLVED | UPDATE 目标表未能完整确定 | 检查多表 UPDATE 及别名         |

SQL 方言应与业务 SQL 使用的数据库语法一致，而不是与 JACG 分析数据存储使用的数据库类型一致。

### 8.7 JDBC SQL 解析诊断

#### 8.7.1 JDBC 调用及 SQL 来源

| 诊断编码                             | 含义                        | 处理建议                       |
|----------------------------------|---------------------------|----------------------------|
| SQL_SOURCE_UNRESOLVED            | 未能确定 SQL 字符串来源            | 检查 SQL 参数构造过程              |
| EMPTY_SQL                        | SQL 内容为空                  | 检查实际传入的 SQL                |
| SQL_PARSE_PARTIAL                | SQL 部分解析                  | 查看已识别资源及诊断                 |
| SQL_PARSE_FAILED                 | SQL 解析失败                  | 检查 SQL 内容及方言               |
| PREPARED_RECEIVER_UNRESOLVED     | PreparedStatement 对象来源不明确 | 检查对象创建及传递过程                |
| PREPARE_SOURCE_UNRESOLVED        | 未能定位 prepareStatement 来源  | 检查 SQL 初始化逻辑               |
| SPRING_JDBC_OVERLOAD_UNSUPPORTED | Spring JDBC 方法重载暂不支持      | 检查实际方法签名                   |
| JDBC_OVERLOAD_UNSUPPORTED        | JDBC 方法重载暂不支持             | 检查实际方法签名                   |
| BATCH_RECEIVER_UNRESOLVED        | 批处理对象来源无法确定               | 检查 Statement 创建过程          |
| BATCH_STATE_UNRESOLVED           | 批处理状态无法确定                 | 检查 addBatch、clearBatch 等调用 |
| BATCH_INITIAL_STATE_UNKNOWN      | 批处理初始状态不明确                | 检查对象是否跨方法传递                |

#### 8.7.2 StringBuilder SQL 解析

对于通过 StringBuilder 或 StringBuffer 构造 SQL 的场景，诊断信息可能采用以下组合形式：

```text
BUILDER_UNRESOLVED:BUILDER_CONTROL_FLOW_UNRESOLVED
```

| 内部诊断编码                          | 含义                           |
|---------------------------------|------------------------------|
| BUILDER_METHOD_UNRESOLVED       | 未能唯一定位对应字节码方法                |
| BUILDER_HASH_MISMATCH           | 方法标识与字节码不一致                  |
| BUILDER_CALLSITE_UNRESOLVED     | 未能匹配实际调用位置                   |
| BUILDER_CONTROL_FLOW_UNRESOLVED | SQL 构造过程包含无法解析的控制流           |
| BUILDER_OPERATION_UNSUPPORTED   | 存在暂不支持的字节码操作                 |
| BUILDER_FIELD_UNRESOLVED        | 字段来源无法确定                     |
| BUILDER_OBJECT_UNRESOLVED       | StringBuilder 对象来源不明确        |
| BUILDER_DYNAMIC_ARGUMENT        | append 等操作包含无法确定的动态参数        |
| BUILDER_ESCAPE_UNRESOLVED       | StringBuilder 对象传递到无法继续追踪的位置 |
| BUILDER_TARGET_UNRESOLVED       | 未获得目标 SQL 内容                 |
| BUILDER_LIMIT                   | 字节码追踪达到保护限制                  |

出现上述诊断时，应重点检查 SQL 是否存在复杂分支、循环、成员变量、跨方法对象传递或运行时动态拼接。

#### 8.7.3 JDBC 批处理

`BATCH_UNRESOLVED` 表示 JDBC 批处理过程未能完整还原，后续内容为具体原因。

| 内部诊断编码                     | 含义                           |
|----------------------------|------------------------------|
| CALLSITE                   | 调用位置匹配失败                     |
| EXCEPTION_FLOW             | 异常控制流无法完整处理                  |
| ESCAPE_OR_FLOW             | 对象逃逸或控制流不明确                  |
| LOOP                       | 存在无法处理的循环                    |
| MULTIPLE_BRANCHES          | 存在超出支持范围的分支                  |
| CONTROL_FLOW               | 控制流无法完整解析                    |
| PARAMETER_ALIAS            | 存在无法确定的参数别名关系                |
| CROSS_METHOD_ESCAPE        | 批处理对象跨方法传递，无法继续追踪            |
| RECEIVER                   | 调用接收对象无法确定                   |
| OBJECT_ORIGIN              | 对象创建来源无法确定                   |
| CLOSED                     | 对象状态涉及关闭操作                   |
| PREPARED_SOURCE            | PreparedStatement SQL 来源无法确定 |
| UNSUPPORTED_JDBC_OPERATION | 存在未支持的 JDBC 操作               |
| LIMIT                      | 批处理追踪达到保护限制                  |

JDBC 批处理解析失败不代表实际 JDBC 程序执行失败，仅表示静态分析未能完整还原其 SQL 操作。

### 8.8 FEIGN 诊断

#### 8.8.1 FEIGN 接口及请求信息

| 诊断编码                         | 含义                   | 处理建议                  |
|------------------------------|----------------------|-----------------------|
| MAPPING_ALIAS_CONFLICT       | Mapping 注解的别名属性存在冲突  | 检查 value、path 等属性     |
| MAPPING_NOT_FOUND            | 未找到有效 Mapping 注解     | 检查接口方法定义              |
| MULTIPLE_MAPPING_ANNOTATIONS | 存在多个 Mapping 注解      | 检查注解定义是否明确            |
| HTTP_METHOD_UNRESOLVED       | HTTP 请求方式无法确定        | 检查 Mapping 注解         |
| SERVICE_NAME_UNRESOLVED      | FeignClient 服务名称无法解析 | 检查 name、value 及配置属性   |
| URL_UNRESOLVED               | 显式 URL 无法解析          | 检查 URL 配置             |
| EXPLICIT_URL_TARGET          | 当前接口使用显式 URL         | 正常提示，无需处理             |
| PATH_UNRESOLVED              | 请求路径无法完整解析           | 检查 path、value 及配置属性   |
| GATEWAY_TARGET_UNRESOLVED    | 网关实际目标接口信息无法完整确定     | 检查 Mapping name 及目标编码 |

对于 GW 网关调用，应分别检查资源名称、目标服务编码、目标接口编码、请求上下文及接口路径。

完整请求路径不再额外拼接目标服务编码。

#### 8.8.2 配置属性及占位符解析

| 诊断编码                    | 含义              | 处理建议                    |
|-------------------------|-----------------|-------------------------|
| NULL_INPUT              | 待解析属性为空         | 检查注解属性                  |
| MISSING                 | 未找到对应配置属性       | 检查 YAML、Properties 或默认值 |
| DEFAULT                 | 使用占位符中的默认值      | 正常提示，确认默认值是否符合预期        |
| CONFLICT                | 同一配置属性存在多个不同候选值 | 检查重复配置                  |
| CYCLE                   | 配置属性存在循环引用      | 修正属性引用关系                |
| MALFORMED_PLACEHOLDER   | 占位符格式不完整        | 检查 `${}` 格式             |
| UNSUPPORTED_KEY         | 配置属性名称结构不支持     | 检查嵌套占位符                 |
| SPEL_UNSUPPORTED        | 不支持 SpEL 表达式求值  | 结合源码及配置人工确认             |
| CONFIG_INDEX_INCOMPLETE | 配置属性索引不完整       | 检查资源目录及文件加载诊断           |
| LIMIT_EXCEEDED          | 配置属性解析达到保护限制    | 检查复杂嵌套引用                |

FEIGN 配置属性解析能力不等同于通用 Spring 运行时配置注入分析能力。

当前版本不保证能够还原所有 Profile、外部配置中心及运行时覆盖后的最终属性值。

### 8.9 通用资源参数解析诊断

本节适用于 MQ、REDIS、JVM_CACHE、FTP 等使用通用资源参数解析能力的资源类型。

部分诊断编码也会出现在 JDBC SQL 来源追踪过程中。

#### 8.9.1 参数来源诊断

| 诊断编码                               | 含义              | 处理建议                   |
|------------------------------------|-----------------|------------------------|
| ROOT_ARG_UNRESOLVED                | 资源来自当前查询起点的方法入参 | 属于部分解析场景，可选择上游方法重新分析   |
| DYNAMIC_KEY_SOURCE                 | 已识别动态参数来源       | 结合源码确认实际 Key 或 Topic   |
| STRING_BUILDER_KEY_SOURCE          | 资源名称来自字符串构造过程   | 当前不还原完整动态表达式           |
| ARG_SOURCE_MISSING                 | 缺少对应参数来源记录      | 检查 JACG 参数分析数据         |
| ARG_SOURCE_UNRESOLVED              | 参数来源无法确定        | 检查参数传递及构造过程            |
| ARG_SOURCE_CALLSITE_NOT_FOUND      | 未找到对应参数调用位置     | 检查调用链数据                |
| UNSUPPORTED_ARG_TYPE               | 参数来源类型暂不支持      | 检查对象属性、成员变量等来源         |
| EMPTY_RESOURCE_VALUE               | 解析得到的资源名称为空     | 检查实际参数值                |
| INVALID_RESOURCE_ARGUMENT_POSITION | 资源参数位置无效        | 检查 resourceArg 配置及方法签名 |
| RESOURCE_ARGUMENT_UNRESOLVED       | 资源参数未能解析        | 结合其他诊断及调用证据确认          |

#### 8.9.2 方法返回值诊断

| 诊断编码                          | 含义              | 处理建议        |
|-------------------------------|-----------------|-------------|
| RETURN_SOURCE_UNRESOLVED      | 方法返回值来源无法确定     | 检查返回值构造过程   |
| NON_STRING_RETURN             | 返回值不符合字符串资源解析要求 | 检查返回类型      |
| RETURN_CONVERSION_UNSUPPORTED | 存在暂不支持的返回值转换    | 检查类型转换及包装逻辑 |
| RETURN_FIELD_UNSUPPORTED      | 返回值涉及暂不支持的字段来源  | 检查成员变量及对象属性 |
| RETURN_CYCLE                  | 返回值追踪存在循环       | 属于递归保护机制    |
| INVALID_RETURN_CALL           | 返回值关联调用记录无效     | 检查静态分析数据    |

#### 8.9.3 调用路径及保护限制

| 诊断编码                              | 含义                | 处理建议              |
|-----------------------------------|-------------------|-------------------|
| INVALID_CALL_PATH                 | 调用路径不满足解析校验要求     | 检查调用路径长度及调用关系     |
| INVALID_SOURCE_CALL               | 参数来源调用记录不符合校验要求   | 检查对应 callId 及调用关系 |
| SOURCE_LIMIT                      | 参数来源追踪达到深度或数量限制   | 缩小分析范围或选择更合适的查询起点 |
| CANDIDATE_LIMIT                   | 资源候选值数量达到保护上限     | 检查复杂参数分支          |
| MULTIPLE_RESOURCE_NAME_CANDIDATES | 存在多个候选资源名称，无法唯一确定 | 结合实际调用逻辑确认        |

当前通用资源参数解析保护限制：

| 限制项        |       当前值 |
|------------|----------:|
| 血缘查询深度     | 1～50，默认15 |
| 资源调用路径长度上限 |        50 |
| 参数来源递归深度上限 |        10 |
| 参数追踪节点数量上限 |      1000 |
| 资源名称候选数量上限 |        64 |

血缘查询深度可以通过页面调整，其他资源参数解析限制由后端控制。

达到保护限制不代表程序异常，其目的是避免复杂调用关系导致无限递归或过高的分析开销。

### 8.10 统一资源识别规则诊断

#### 8.10.1 资源规则加载及参数解析

| 诊断编码                              | 含义           | 处理建议             |
|-----------------------------------|--------------|------------------|
| RESOURCE_RULE_CONFIG_PATH         | 当前资源规则配置文件路径 | 正常提示             |
| RESOURCE_RULE_CONFIG_COUNT        | 当前加载的资源规则数量  | 正常提示             |
| RESOURCE_RULE_CONFIG_MISSING      | 未找到项目资源规则文件  | 检查项目资源规则配置       |
| RESOURCE_RULE_CONFIG_ERROR        | 资源规则读取或解析异常  | 检查 JSON 格式及规则内容  |
| RESOURCE_ARGUMENT_NOT_CONFIGURED  | 未配置资源参数位置    | 根据实际方法签名判断是否需要配置 |
| RESOURCE_RESOLVER_NOT_CONFIGURED  | 资源参数解析器未配置   | 检查 Server 实现及版本  |
| RESOURCE_RESOLUTION_RETURNED_NULL | 参数解析器未返回有效结果 | 检查 Server 日志     |
| RESOURCE_RESOLUTION_FAILED        | 参数解析过程发生异常   | 检查附带异常类型及堆栈      |
| RESOURCE_NAME_UNRESOLVED          | 未能确定资源名称     | 检查调用证据及参数来源      |

资源规则配置文件：

```text
project_conf/<project-id>/lineage-resource-rules.json
```

检查规则时，应重点确认：

- owner 是否为实际被调用类的完整类名。
- method 是否与实际方法名称一致。
- signature 是否与完整方法签名一致。
- resourceArg 是否为正确的参数位置。
- operation 是否符合预期的资源操作定义。

resourceArg 从 1 开始计数。

对于不涉及单个资源参数的操作，不应为了消除诊断而随意配置 resourceArg。

### 8.11 各类中间件资源诊断

#### 8.11.1 MQ 资源诊断

| 异常现象          | 可能原因             | 处理建议          |
|---------------|------------------|---------------|
| 未识别到 MQ 资源    | 规则未匹配实际发送方法      | 检查发送组件及方法签名   |
| Topic 未解析     | 参数来源不明确          | 查看通用资源参数诊断    |
| 入参 Topic      | Topic 来自当前查询起点   | 可选择上游业务方法重新分析 |
| 动态 Topic      | Topic 由运行时动态来源提供 | 结合源码确认        |
| 动态拼接 Topic    | Topic 由字符串构造产生   | 当前不还原完整表达式    |
| 消费方法未识别 Topic | 当前不支持完整消费订阅关系分析  | 属于当前能力边界      |

通过 `@Value`、复杂对象属性或运行时配置获取 Topic 的场景，当前不保证能够解析实际 Topic Name。

#### 8.11.2 REDIS 绑定 Key 及批量操作

| 诊断编码                              | 含义                 | 处理建议                         |
|-----------------------------------|--------------------|------------------------------|
| BOUND_RECEIVER_SOURCE_UNSUPPORTED | 绑定缓存对象来源暂不支持       | 检查 BoundValueOperations 创建方式 |
| BOUND_RECEIVER_SOURCE_AMBIGUOUS   | 存在多个绑定对象候选来源或来源不明确 | 检查对象传递过程                     |
| BOUND_FACTORY_UNSUPPORTED         | 绑定对象创建方法暂不支持       | 检查 boundValueOps 等方法         |
| BATCH_KEY_NOT_EXPANDED            | 批量操作中的多个 Key 未逐一展开 | 属于当前能力边界                     |

对于 `multiGet()`、`multiSet()` 等操作，当前版本主要识别批量操作及资源类型，不逐一展开集合或 Map 中的全部 Key。

不应将集合中的任意一个 Key 直接作为整个批量操作的唯一资源名称。

#### 8.11.3 JVM_CACHE 资源诊断

| 异常现象               | 排查思路                               |
|--------------------|------------------------------------|
| 未识别到缓存资源           | 检查规则是否匹配实际调用类、方法及签名                |
| 缓存 Key 未解析         | 检查 `resourceArg` 及参数来源，参见 8.9、8.10 |
| 整体缓存操作无 Key        | 确认操作是否涉及单一资源，不应随意配置参数位置            |
| Spring Cache 注解未识别 | 注解不作为内置资源识别入口，检查实际调用及规则            |

#### 8.11.4 FTP 资源诊断

| 异常现象        | 排查思路                                   |
|-------------|----------------------------------------|
| 未识别到 FTP 资源 | 检查实际文件传输组件及规则匹配情况                      |
| 文件路径未解析     | 检查 `resourceArg`、方法签名及参数来源，参见 8.9、8.10 |
| 动态文件路径无法确定  | 结合调用证据及源码确认路径构造过程                      |
| 操作不涉及单一文件路径 | 根据实际操作判断是否需要配置资源参数                     |

### 8.12 调用链及资源集成诊断

| 诊断编码                                   | 含义             | 处理建议             |
|----------------------------------------|----------------|------------------|
| TRAVERSAL_INCOMPLETE                   | 调用链遍历未完整完成     | 检查查询深度及调用链诊断     |
| MISSING_PARENT                         | 缺少调用链父节点       | 检查原始调用关系         |
| CALL_UNVERIFIED                        | 调用记录未通过校验      | 检查 callId 及异常信息  |
| DIRECT_CALL_PATH_UNVERIFIED            | 直接调用路径无法确认     | 检查对应方法调用关系       |
| DIRECT_CALL_QUERY_SKIPPED              | 直接调用查询被跳过      | 检查附加原因           |
| MISSING_METHOD_IDENTITY                | 缺少有效方法标识       | 检查方法签名及分析数据      |
| DIRECT_CALL_QUERY_NULL                 | 直接调用查询未返回有效结果  | 检查 JACG 数据       |
| DIRECT_CALL_IDENTITY_MISMATCH          | 调用记录与方法标识不一致   | 检查分析数据一致性        |
| DIRECT_CALL_QUERY_FAILED               | 直接调用查询失败       | 检查数据库及 Server 日志 |
| RESOURCE_ROOT_AMBIGUOUS                | 无法唯一确定资源分析起点   | 检查目标方法及调用路径      |
| RESOURCE_ROOT_UNRESOLVED               | 资源分析起点无法确定     | 检查目标方法定位结果       |
| RESOURCE_EVIDENCE_WITHOUT_GRAPH_ANCHOR | 资源证据缺少有效图形关联节点 | 检查证据对应调用路径       |
| RESOURCE_INTEGRATION_FAILED            | 资源血缘集成过程发生异常   | 检查 Server 异常堆栈   |

出现上述诊断时，应特别关注当前分析数据是否完整。

有效血缘图未展示某个方法，不一定代表原始调用链中不存在该方法，也可能是该分支未识别到有效资源。

### 8.13 SQL 缓存及性能排查

#### 8.13.1 SQL 缓存状态

| 状态或日志             | 含义              | 处理建议             |
|-------------------|-----------------|------------------|
| SQL 缓存命中          | 复用已有 SQL 扫描结果   | 正常               |
| SQL 缓存未命中         | 需要重新获取或扫描 SQL   | 正常               |
| SQL 缓存预热触发失败      | 静态分析后的缓存预热未正常触发 | 检查 Server 日志     |
| SQL 缓存预热未完成，可手动扫描 | 缓存预热未正常完成       | 执行手动 SQL 扫描并检查日志 |

SQL 缓存命中与 SQL 解析成功是两个不同概念。

即使缓存命中，缓存结果中仍可能包含部分解析或解析失败的 SQL。

#### 8.13.2 查询耗时过长

| 耗时较高的阶段        | 重点排查方向             |
|----------------|--------------------|
| 方法定位           | 方法候选数量、数据库查询       |
| Controller 锁等待 | 并发查询及相关处理锁         |
| 项目快照校验         | 文件访问及项目配置读取        |
| SQL 缓存获取或扫描    | 扫描范围、JAR 数量、XML 数量 |
| 上游调用链及元数据      | 上游分支数量、查询深度        |
| 下游调用链及元数据      | 下游分支数量、查询深度        |
| JDBC 识别        | 复杂 SQL 构造及参数来源追踪   |
| 其他资源识别         | 资源规则数量、参数追踪及注解查询   |
| 接口请求及 JSON 解码  | 后端处理、响应体大小及网络情况    |
| 前端同步渲染         | 图形节点数量及浏览器性能       |

性能排查时，建议使用同一项目、同一方法、相同查询深度进行多次对照测试。

首次查询与后续查询可能因 SQL 缓存状态不同而存在耗时差异。

不建议仅根据一次查询耗时判断性能是否异常，也不建议直接放开所有扫描及递归限制。

### 8.14 LiteFlow 编排识别诊断

#### 8.14.1 配置及静态索引排查

未识别到 LiteFlow 编排关系时，优先检查项目的 `lineage-liteflow.json` 配置、分析开关、执行入口及组件识别规则（参见第 5.7 节），再确认业务 JAR 中包含目标 XML、执行入口及组件实现类。检查静态分析过滤规则是否排除了相关方法。

如果 JAR 已更新，应重新执行静态分析；如果仅修改血缘配置，应保存配置后重新查询，并结合日志确认静态索引是否正常更新或复用。

#### 8.14.2 执行入口及组件映射诊断

| 诊断编码                      | 排查思路                             |
|---------------------------|----------------------------------|
| ROOT_ARG_UNRESOLVED       | 检查 Chain ID 是否来自查询起点入参，尝试从上游方法查询 |
| CHAIN_ID_UNRESOLVED       | 检查执行入口配置、Chain ID 参数位置及参数来源      |
| CHAIN_NOT_FOUND           | 检查目标 Chain 定义、XML 打包及扫描情况        |
| CLASS_METADATA_MISSING    | 检查组件类是否包含在 JAR 中及静态分析数据是否完整      |
| COMPONENT_ENTRY_NOT_FOUND | 检查组件实现方法、入口识别规则及方法过滤规则           |
| COMPONENT_TYPE_UNRESOLVED | 检查组件类型及自定义组件识别配置                 |

#### 8.14.3 编排关系及血缘融合排查

- Chain 已识别但组件缺失：检查 EL 表达式中的组件 ID、嵌套 Chain 定义及组件实现映射。
- 组件已识别但 Java 血缘缺失：检查组件入口方法及原始调用关系，再检查查询深度和分析过滤规则。
- 流程图与预期编排不一致：对照原始 EL 表达式及调用证据，区分编排语义与普通 Java 调用关系；不要将顺序编排误判为并行编排。
- 组件内部资源未识别：直接查询组件实现方法，并按对应 SQL、FEIGN 或统一资源规则诊断章节排查。

动态 Chain ID 或无法静态确定的编排关系可能产生部分解析结果，应结合源码及诊断信息判断，不应仅凭流程图认定运行时执行路径。

## 9. 技术栈、环境依赖与部署

本工具采用 Maven 多模块工程进行统一管理，基于 JACG 静态分析体系提供 Web 服务及全链路血缘分析能力。

本章主要介绍工具自身的核心技术栈、运行环境、工程结构、编译构建及部署方式。被分析业务系统的 JAR、源码及静态资源准备要求参见第 3 章。

### 9.1 核心技术栈及版本

#### 9.1.1 基础环境

| 技术或组件   | 版本要求    | 主要用途            |
|---------|---------|-----------------|
| JDK     | 8       | Java 工程编译及服务端运行 |
| Maven   | 3.5.4   | 多模块工程构建及依赖管理    |
| Web 浏览器 | 现代主流浏览器 | 项目管理、血缘查询及可视化展示 |

#### 9.1.2 核心分析组件

| 技术或组件                      | 版本     | 主要用途                      |
|----------------------------|--------|---------------------------|
| java-callgraph2            | 4.1.0  | Java 字节码静态分析及方法调用关系生成     |
| java-all-call-graph（JACG）  | 4.1.2  | 静态分析数据处理、分析数据入库及调用链生成     |
| java-all-call-graph-server | 0.0.3  | Web 服务、项目管理、分析任务管理及调用链可视化 |
| Alibaba Druid              | 1.2.15 | SQL 语法解析、数据库资源及操作类型识别     |

#### 9.1.3 服务端及数据存储组件

| 技术或组件             | 版本      | 主要用途            |
|-------------------|---------|-----------------|
| Spring Boot       | 2.7.18  | 服务端应用基础框架       |
| H2                | 2.1.214 | 本地分析数据及相关业务数据存储 |
| MySQL JDBC Driver | 8.4.0   | MySQL 分析数据库连接   |
| Log4j2            | 2.17.2  | 应用日志管理          |

#### 9.1.4 业务框架适配及验证版本

| 技术或框架                  | 适配或验证版本 | 主要用途                         |
|------------------------|---------|------------------------------|
| Spring MVC             | 待确认     | Controller API 接口识别          |
| Spring Cloud OpenFeign | 待确认     | FEIGN 远程服务调用识别               |
| MyBatis                | 待确认     | Mapper XML、注解 SQL 及动态 SQL 识别 |
| LiteFlow               | 2.13.2  | 静态流程编排、组件识别及 Java 血缘融合       |

**版本说明：**

- 本工具独立维护版本号，当前版本为 V0.8.0。
- JACG 及 java-all-call-graph-server 的版本表示本工具二次开发所基于的上游版本，不代表本工具自身版本。
- 核心依赖的实际版本以项目 Maven 配置文件及最终构建产物为准。
- 业务框架适配及验证版本用于说明当前静态识别能力的验证基线，不代表工具运行时必须安装对应的业务框架。
- MQ、REDIS、JVM_CACHE、FTP 采用配置驱动的资源识别机制，不限定具体中间件厂商及客户端 SDK 版本。
- JDK 编译目标版本、工具运行版本及被分析业务 JAR 的字节码版本属于不同概念，应分别确认其兼容性。

### 9.2 工程结构

本工具采用统一的 Maven 多模块工程结构，主要模块如下：

```text
java-all-call-graph-project/
├── pom.xml
├── java-all-call-graph/
│   ├── pom.xml
│   └── src/
├── java-all-call-graph-server/
│   ├── pom.xml
│   └── src/
├── java-all-call-graph-test/
│   ├── pom.xml
│   └── src/
├── docs/
├── LICENSE
├── NOTICE
├── THIRD-PARTY-NOTICES.md
└── README.md
```

| 模块或文件                      | 主要职责                    |
|----------------------------|-------------------------|
| 根目录 pom.xml                | Maven 多模块工程管理及统一构建      |
| java-all-call-graph        | 静态分析数据处理、分析数据入库及调用链生成   |
| java-all-call-graph-server | Web 服务、项目管理、全链路血缘分析及可视化 |
| java-all-call-graph-test   | 业务场景模拟、功能验证及回归测试        |
| docs                       | 项目文档及相关图片资源             |

java-callgraph2 通过 Maven 依赖方式引入，不作为独立源码模块进行管理。

测试模块主要用于功能开发、业务场景模拟及回归验证，不属于血缘工具服务端运行所必需的独立应用。

上游项目来源、工程整合方式及许可证说明参见第 12 章。

### 9.3 IDEA 启动

开发及本地调试场景可通过 IntelliJ IDEA 直接启动服务端。

#### 9.3.1 导入工程

1. 使用 IntelliJ IDEA 打开工程根目录。
2. 以根目录 `pom.xml` 导入 Maven 多模块工程。
3. 配置 Project SDK、Maven 及相关编译环境。
4. 等待 Maven 依赖下载及模块加载完成。
5. 确认各模块能够正常编译。

#### 9.3.2 启动服务端

在 `java-all-call-graph-server` 模块中找到 `JacgServerApplication` 主类，创建并执行 Application 运行配置。

主要检查以下运行配置：

| 配置项                     | 说明                         |
|-------------------------|----------------------------|
| Main class              | JacgServerApplication      |
| Use classpath of module | java-all-call-graph-server |
| JRE                     | 与工程兼容的 JDK                 |
| Working directory       | 根据应用配置及本地开发目录确定            |
| VM options              | 按需配置外部配置文件、输出根目录及 JVM 参数   |

启动成功后，通过浏览器访问服务端地址：

```text
http://127.0.0.1:8080/
```

实际访问地址及端口以应用配置为准。

使用相对路径配置输出根目录时，应注意 IDEA 的 Working directory 设置，避免不同启动方式将分析数据写入不同目录。

### 9.4 应用配置

#### 9.4.1 服务端应用配置

服务端外部应用配置文件为：

```text
conf/application.yml
```

主要配置参数如下：

| 参数                            | 含义          | 默认值  |
|-------------------------------|-------------|------|
| `server.port`                 | HTTP 服务监听端口 | 8080 |
| `jacgserver.output.root.path` | 应用数据输出根目录   | `./` |

配置示例：

```yaml
server:
  port: 8080

jacgserver:
  output:
    root:
      path: D:/lineage-data
```

服务端启动后，通过浏览器访问实际配置的服务地址及端口。

#### 9.4.2 日志配置

日志配置文件为：

```text
conf/log4j2.xml
```

主要用于配置：

- 应用日志级别。
- 日志输出格式。
- 控制台及文件日志输出。
- 日志文件存储位置。
- 日志滚动及历史日志保留策略。

具体日志输出行为以实际 `log4j2.xml` 配置为准。

#### 9.4.3 应用数据输出目录

应用数据输出根目录用于组织项目配置、模板配置、分析数据库、分析日志及相关执行结果。

可通过以下方式指定输出根目录：

- `application.yml` 中的 `jacgserver.output.root.path` 配置。
- JVM 参数 `-Djacgserver.output.root.path`。
- Windows 启动脚本的 `-o` 或 `--output` 参数。

建议在正式部署时使用独立且固定的数据输出目录，避免因应用启动目录变化或版本升级导致历史项目及分析数据无法定位。

应用目录结构及各类配置文件用途参见第 11 章。

## 10. 项目与模板日常管理

本章主要介绍项目及模板的日常维护、分析数据管理、备份及相关操作注意事项。

项目创建、静态分析及血缘分析配置的详细操作参见第 4、5 章。

### 10.1 项目管理

项目是静态分析数据、模板配置及血缘分析配置的基本管理单位。

主要管理操作如下：

| 操作     | 说明                      |
|--------|-------------------------|
| 项目复制   | 基于已有项目复制相关配置，用于创建新的分析项目 |
| 项目删除   | 删除项目及其相关配置、模板和日志等数据     |
| 项目目录查看 | 查看项目相关配置及分析数据存储位置       |
| 分析记录查看 | 查看项目历史静态分析执行记录及执行状态     |
| 项目配置维护 | 根据业务工程变化调整项目分析配置        |

项目复制后，应重新确认业务 JAR、源码目录、分析数据库及血缘配置是否符合新项目要求。

复制项目配置不代表已完成新项目的静态分析，分析结果是否可用应以新项目的实际静态分析记录为准。

项目删除属于不可恢复操作，执行前应确认相关项目配置、分析数据及执行结果是否需要保留或备份。

### 10.2 模板管理

本工具保留 JACG Server 原有的模板管理、调用链生成、关键字堆栈生成及执行记录查询等功能，可用于独立的 Java 方法调用链分析。

模板归属于项目，主要用于维护调用链分析入口、调用方向及相关执行配置。

血缘工作台依赖项目默认的上下游模板，日常维护时应注意：

- 不应随意修改或删除血缘工作台依赖的默认上下游模板。
- 原生自定义模板可根据实际业务分析需求独立创建及维护。
- 模板执行依赖所属项目已有的静态分析数据。
- 项目及所属模板共享项目数据库配置。
- 模板执行期间，应避免修改相关执行配置或删除模板。

原生模板及调用链功能的详细使用方式可参考上游项目 [java-all-call-graph-server](https://github.com/Adrninistrator/java-all-call-graph-server)。

### 10.3 分析数据及目录管理

项目配置、模板配置、分析数据库、执行日志及分析结果等数据应根据实际项目进行独立管理。

日常维护时应注意：

- 不同项目应保持分析数据库及相关分析数据隔离。
- 避免多个项目误用同一份分析数据库。
- 避免直接修改正在使用的数据库文件及静态分析结果。
- 不应在静态分析或血缘查询任务执行期间删除相关配置、缓存及索引文件。
- 定期检查应用数据输出目录的磁盘空间及历史执行结果占用情况。

原生目录查看功能可用于定位应用根目录、项目日志目录及调用链输出目录。该功能沿用上游实现，主要适用于 Windows 环境。

应用目录结构及文件用途参见第 11 章。

### 10.4 项目备份与恢复

#### 10.4.1 备份范围

对于需要长期维护的业务分析项目，建议定期备份项目配置及必要的分析数据。

主要备份内容如下：

| 备份内容          | 说明                              |
|---------------|---------------------------------|
| 项目管理数据        | 项目信息、模板信息及相关管理记录                |
| 项目静态分析配置      | JACG 主配置、List、Set、EL 等配置        |
| 项目血缘配置        | SQL 方言、资源扫描范围、源码目录及 SQL 变体数量等配置 |
| 统一资源识别规则      | MQ、REDIS、JVM_CACHE、FTP 资源识别规则   |
| LiteFlow 识别配置 | 分析开关、执行入口及组件识别规则                |
| 分析数据库         | Java 类、方法、调用关系及相关静态分析数据         |
| 执行记录及分析结果     | 按实际维护需求保留相关执行记录、日志及输出结果         |
| 外部应用配置        | 服务端应用配置及日志配置                    |

对于使用 H2 等本地文件数据库的部署方式，建议在停止服务端及相关分析任务后进行文件备份。

对于使用外部数据库的项目，应采用对应数据库支持的备份方式，避免仅备份项目配置而遗漏实际分析数据。

#### 10.4.2 恢复注意事项

恢复项目配置及分析数据时，应注意：

- 确保工具版本与备份数据兼容。
- 确保项目配置、模板配置及分析数据库相互对应。
- 确保业务 JAR 与 Java 源码版本一致。
- 检查原有文件路径及数据库连接配置是否仍然有效。
- 根据实际情况重新执行静态分析、重建缓存或静态索引。

恢复完成后，建议通过方法查询及资源血缘查询验证项目分析结果是否正常。

### 10.5 日常维护原则

- 业务 JAR 或分析对象发生变化后，应根据实际情况重新执行静态分析。
- 项目级血缘配置发生变化后，应按照对应配置的生效机制重新执行血缘查询或更新相关索引。
- 保持业务 JAR、Java 源码及静态分析数据的版本一致性。
- 修改重要配置、删除项目或升级工具版本前，应做好必要的数据备份。
- 对于异常分析结果，应结合调用证据、诊断信息及业务源码进行排查。

相关血缘配置说明参见第 5 章，诊断信息及问题排查参见第 8 章。

## 11. 应用目录与文件

以下为原作者说明中的基础目录布局，实际部署以配置及生成结果为准。

```text
应用根目录/
├── conf/
│   ├── application.yml
│   └── log4j2.xml
└── h2db/
    └── record.mv.db

输出根目录/
├── project_conf/
│   ├── project.json
│   └── <project-id>/
│       ├── config/
│       ├── lineage-visual.json
│       ├── lineage-resource-rules.json
│       ├── lineage-liteflow.json
│       ├── h2db/
│       │   └── jacg.mv.db
│       └── templates/
│           └── <template-id>/
│               └── config/
├── _jacg_o_ee/
├── _jacg_o_er/
└── log/
    └── <project-id>/
        ├── analysis.log
        └── <template-id>/
            └── callgraph.log
```

| 文件或目录                         | 用途                                    |
|-------------------------------|---------------------------------------|
| `project.json`                | 项目基本信息列表                              |
| `config/`                     | 项目或模板的引擎配置                            |
| `record.mv.db`                | 项目及模板执行记录                             |
| `jacg.mv.db`                  | 项目静态分析数据（H2 模式）                       |
| `_jacg_o_ee/`                 | 向上调用链输出                               |
| `_jacg_o_er/`                 | 向下调用链输出                               |
| `log/`                        | 静态分析与调用链日志                            |
| `lineage-visual.json`         | SQL 方言、资源扫描范围、源码配置目录及最大 SQL 变体数量等血缘配置 |
| `lineage-resource-rules.json` | MQ、REDIS、JVM_CACHE、FTP 统一资源识别规则       |
| `lineage-liteflow.json`       | LiteFlow 分析开关、执行入口及组件识别规则             |

原生调用链输出目录按执行记录组织。血缘扩展配置、资源扫描及诊断说明参见第 5、8 章。

## 12. 项目来源与维护说明

### 12.1 上游项目来源与工程整合

本工具基于 Adrninistrator 开发的 java-all-call-graph 系列项目进行工程整合及二次开发，依托原有 Java 静态分析、调用关系生成、分析数据入库、项目管理及 Web 可视化能力，进一步扩展面向企业业务系统的全链路血缘分析功能。

#### 12.1.1 上游项目来源

| 项目名称                       | 项目地址                                                                   | 主要职责                          |
|----------------------------|------------------------------------------------------------------------|-------------------------------|
| java-callgraph2            | [GitHub](https://github.com/Adrninistrator/java-callgraph2)            | Java 字节码静态分析、类及方法识别、方法调用关系生成  |
| java-all-call-graph        | [GitHub](https://github.com/Adrninistrator/java-all-call-graph)        | 静态分析数据入库、上下游调用链生成、调用关系及变更影响分析 |
| java-all-call-graph-server | [GitHub](https://github.com/Adrninistrator/java-all-call-graph-server) | Web 服务、项目管理、分析任务管理及调用链可视化     |

感谢原作者及相关开源项目贡献者提供的基础能力，为本工具的工程整合及血缘分析功能扩展提供了技术基础。

#### 12.1.2 工程整合方式

为降低多个独立工程的依赖管理、编译构建、部署及维护成本，本工具将相关源码模块整合至同一代码仓库，采用统一的 Maven 多模块工程进行管理。

当前工程主要由以下模块组成：

| 项目或模块                      | 集成方式        | 主要职责                        |
|----------------------------|-------------|-----------------------------|
| java-all-call-graph        | 上游源码整合及二次开发 | Java 静态分析数据处理、分析数据入库及调用关系生成 |
| java-all-call-graph-server | 上游源码整合及二次开发 | Web 服务、项目管理、全链路血缘分析及可视化     |
| java-all-call-graph-test   | 自主开发        | 业务场景模拟、功能验证、回归测试及血缘分析验收     |
| java-callgraph2            | Maven 依赖引入  | Java 字节码静态分析及基础调用关系生成       |

其中：

- `java-all-call-graph` 与 `java-all-call-graph-server` 采用源码整合方式，统一进行工程构建及维护。
- `java-all-call-graph-test` 为本工具自主新增的测试模块，并非上游项目原有模块。
- `java-callgraph2` 通过 Maven 依赖方式引入，未将其源码合并至本项目仓库。

工程整合以统一依赖管理、简化构建部署及降低维护成本为目标，不改变上游项目原有的版权归属及许可证要求。

### 12.2 二次开发与功能扩展

本工具保留原有 JACG 项目管理、静态分析、模板管理及调用链查询等基础功能，在此基础上构建独立的全链路血缘分析工作台，针对企业业务系统的代码关系梳理、业务资源识别及变更影响分析场景进行功能扩展。

主要扩展方向如下：

| 扩展方向       | 主要内容                               |
|------------|------------------------------------|
| 工程整合       | Maven 多模块工程、统一依赖管理、编译构建及部署适配       |
| 血缘分析       | 方法级血缘查询、源码变更行查询、上下游调用关系及资源影响分析     |
| 业务接口识别     | Spring Controller API 接口及关联业务方法识别  |
| SQL 与数据库资源 | SQL 来源识别、动态 SQL 变体解析、数据库表及存储过程识别   |
| 远程服务识别     | FEIGN 远程服务调用及关联接口识别                |
| 统一资源识别     | MQ、REDIS、JVM_CACHE、FTP 配置驱动的资源识别机制 |
| 业务编排识别     | LiteFlow 静态编排解析、组件映射及双向血缘融合        |
| 血缘可视化      | 上下游血缘图、LiteFlow 流程图、资源影响汇总及调用证据展示  |
| 项目级配置      | SQL 解析配置、统一资源规则及 LiteFlow 识别配置     |
| 性能与诊断      | 分析缓存、静态索引、解析状态及异常诊断机制              |
| 测试与验收      | 独立测试模块、典型业务场景及功能回归验证               |

本工具以 JACG 基础静态分析数据为核心，在血缘分析层进一步进行业务资源识别、框架编排解析及上下游关系整合，不以替代原有 JACG 静态分析引擎为目标。

### 12.3 版本管理与维护

本工具采用独立的版本管理机制，与上游项目及第三方依赖版本分别维护。

当前版本为 **V0.8.0**，作为全链路血缘分析工具的首个正式发布基线版本，也是后续功能扩展、问题修复及版本维护的起点。

后续版本主要围绕以下方向进行维护：

- 静态血缘分析准确性及完整性优化。
- SQL 解析及数据库资源识别能力增强。
- 企业中间件资源识别规则及参数解析能力扩展。
- LiteFlow 及其他业务编排框架适配。
- 大型业务系统分析性能、静态索引及缓存机制优化。
- 血缘可视化及交互体验优化。
- 分析诊断、异常处理及系统稳定性提升。
- 自动化测试、回归验证及典型业务场景覆盖。
- 上游组件兼容性及第三方依赖维护。

本工具版本号不代表 JACG、java-callgraph2 或其他第三方依赖的版本号，具体依赖版本以项目 Maven 配置文件 `pom.xml` 为准。

各版本的功能新增、功能优化及问题修复记录参见第 13 章变更日志。

本项目为独立维护的二次开发版本，并非上游项目的官方发布版本。

### 12.4 开源许可证及版权说明

本项目尊重上游项目及第三方组件的知识产权，保留原始版权声明、作者信息及适用的许可证文件。

本项目拟采用 Apache License 2.0 作为自主开发且具备对外授权权利部分的许可证。上游源码及第三方组件仍遵循其各自适用的许可证及授权要求。

#### 12.4.1 各模块许可证及授权范围

| 项目或模块                      | 代码来源及集成方式   | 许可证及授权说明               |
|----------------------------|-------------|------------------------|
| java-all-call-graph        | 上游源码整合及二次开发 | Apache License 2.0     |
| java-all-call-graph-server | 上游源码整合及二次开发 | 上游许可证及修改、分发授权待确认       |
| java-callgraph2            | Maven 依赖引入  | Apache License 2.0     |
| java-all-call-graph-test   | 自主开发        | 拟采用 Apache License 2.0 |
| 自主新增血缘分析功能                 | 自主开发        | 拟采用 Apache License 2.0 |
| 自主新增工程整合代码                 | 自主开发        | 拟采用 Apache License 2.0 |

自主开发部分的授权以本项目权利人具备相应版权及对外授权权利为前提。

对于 `java-all-call-graph-server`，目前尚未确认上游项目适用的许可证及修改、重新分发授权，相关授权以原作者后续明确的许可证或授权说明为准。

根目录 LICENSE 文件不构成对未获得授权的上游代码的重新授权，也不改变第三方组件原有的许可证要求。

在相关上游授权尚未明确之前，不对相关代码及其构建产物作超出原有授权范围的公开分发。

#### 12.4.2 许可证及版权声明文件

本项目在工程根目录维护以下许可证及版权声明文件：

| 文件名称                                             | 文件说明                                       |
|--------------------------------------------------|--------------------------------------------|
| [LICENSE](LICENSE)                               | Apache License 2.0 标准许可证正文，具体适用范围以相关授权说明为准 |
| [NOTICE](NOTICE)                                 | 上游项目来源、版权归属及二次开发声明                         |
| [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) | 上游项目、第三方组件及相关许可证说明                         |

对于采用源码整合方式引入的上游项目，保留其原有的 LICENSE 文件、适用的 NOTICE 文件及源码版权声明。

本项目的工程整合、功能扩展及版本维护不改变上游项目和第三方组件原有的版权归属。

#### 12.4.3 第三方依赖说明

本工具使用的第三方组件主要涉及以下技术领域：

- Java 字节码及静态代码分析。
- Web 服务及应用框架。
- 数据库存储及数据访问。
- SQL 解析及数据库资源识别。
- JSON、XML 等数据格式处理。
- 图形可视化及前端交互。

第三方依赖的具体名称及版本以项目 Maven 配置、前端依赖配置（如有）及实际构建产物为准。

各第三方组件的版权及相关权利归各自权利人所有，其使用、修改及分发应遵循对应的许可证要求。

对外分发源码或构建产物时，应根据实际包含的第三方组件保留适用的许可证正文、版权声明及其他必要的授权说明。

## 13. 变更日志

本章用于记录全链路血缘分析工具各版本的功能新增、功能优化、问题修复及兼容性调整。

V0.8.0 作为首个正式发布基线版本，主要记录当前版本所具备的功能及技术能力，不再单独记录正式发布前内部开发版本的迭代过程。

### V0.8.0 — 正式发布基线

#### 工程构建与基础功能

- 采用统一的 Maven 多模块工程，支持统一依赖管理、编译构建及部署。
- 整合 java-all-call-graph 与 java-all-call-graph-server 源码模块。
- 通过 Maven 依赖方式引入 java-callgraph2。
- 保留原生项目管理、静态分析、模板管理及调用链查询等基础功能。
- 提供独立的 java-all-call-graph-test 测试模块，用于业务场景模拟、功能验证及回归测试。

#### 全链路血缘分析

- 提供独立的全链路血缘分析工作台。
- 支持 Java 方法查询及源码变更行查询。
- 支持 Java 方法上下游调用关系及潜在影响范围分析。
- 支持 Spring Controller API 接口及关联业务方法识别。
- 支持上下游血缘图、节点详情、资源影响汇总及调用证据展示。
- 支持血缘图保存及相关分析结果导出。

#### SQL 与数据库资源识别

- 支持 MyBatis XML、MyBatis 注解及 JDBC 等 SQL 来源识别。
- 支持 MySQL、GaussDB 等 SQL 方言解析。
- 支持常见 MyBatis 动态 SQL 标签、条件组合及 SQL 变体展开。
- 支持 MyBatis 绑定参数规范化处理。
- 支持数据库表、存储过程及相关操作类型识别。
- 支持项目级 SQL 方言、资源扫描范围及最大 SQL 变体数量配置。
- 提供 SQL 解析状态、调用证据及异常诊断信息。

#### 远程服务与统一资源识别

- 支持 FEIGN 远程服务调用及关联接口识别。
- MQ、REDIS、JVM_CACHE、FTP 统一采用配置驱动的资源识别机制。
- 支持通过目标类、方法、方法签名及资源参数位置等规则识别业务资源。
- 支持不同中间件客户端、企业级 SDK 及自定义业务封装组件适配。
- 支持资源名称静态解析、资源影响汇总及调用证据追溯。
- 支持通过项目级 `lineage-resource-rules.json` 文件独立管理资源识别规则。

#### LiteFlow 静态编排识别

- 支持 LiteFlow 2.13.2 静态编排分析。
- 支持 LiteFlow XML 中的 Chain 定义及 EL 表达式解析。
- 支持标准执行入口及自定义封装执行入口识别。
- 支持标准组件及自定义组件实现方法映射。
- 支持顺序、并行、条件、分支、循环及嵌套 Chain 等静态编排关系识别。
- 支持 LiteFlow 静态索引持久化、缓存复用及失效管理。
- 支持 LiteFlow 编排关系与 Java 方法调用关系的双向血缘融合。
- 支持 LiteFlow 流程图展示及与 Java 方法血缘图联动。
- 支持 LiteFlow 组件内部数据库、远程服务及中间件资源关联分析。
- 提供动态 Chain ID、缺失 Chain、缺失组件及无法静态解析场景的诊断信息。
- 支持通过项目级 `lineage-liteflow.json` 文件管理 LiteFlow 识别配置。

#### 项目级血缘配置

支持以下独立的项目级血缘配置文件：

| 配置文件                          | 主要用途                              |
|-------------------------------|-----------------------------------|
| `lineage-visual.json`         | SQL 方言、资源扫描范围、源码目录及最大 SQL 变体数量等配置 |
| `lineage-resource-rules.json` | MQ、REDIS、JVM_CACHE、FTP 统一资源识别规则   |
| `lineage-liteflow.json`       | LiteFlow 分析开关、执行入口及组件识别规则         |

不同项目可独立维护血缘分析配置，以适配不同业务系统的代码结构、技术框架及资源调用方式。

#### 性能优化与分析诊断

- 支持血缘查询缓存及相关分析数据复用。
- 优化上下游调用链遍历、资源关系融合及结果汇总。
- 支持资源及调用证据去重。
- 支持 LiteFlow 静态索引及缓存管理。
- 提供资源解析状态、分析提示、调用证据及异常诊断信息。
- 支持结合原始调用证据及诊断信息进行分析结果追溯与问题排查。

#### 文档与使用说明

- 提供总体架构、SQL 与数据库资源识别架构、统一资源识别架构及 LiteFlow 识别架构说明。
- 提供快速开始、分析材料准备、项目管理及静态分析操作说明。
- 提供项目级血缘配置、资源规则配置及 LiteFlow 配置示例。
- 提供血缘查询、分析结果阅读及诊断信息说明。
- 提供环境依赖、编译构建、部署及日常管理说明。
- 提供项目来源、许可证、版权声明及版本维护说明。

V0.8.0 以 Java 静态代码血缘分析、业务资源识别及 LiteFlow 静态编排分析为核心，建立统一的血缘分析基础能力，为后续版本的分析准确性提升、框架适配及性能优化提供基础。