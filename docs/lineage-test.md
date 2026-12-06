# lineage-test.md — Server 血缘测试与回归维护手册

## 1. 范围与运行说明

源码：`java-all-call-graph-server.zip`；SHA-256：`2736ff53f7cd14203c782e4c7548dc95199d453f2eafdb0e6cc8fb14e77a61d2`。

范围：`src/test/java/com/github/adrninistrator/jacgserver/lineage`，共 57 个 Java 文件。本文描述源码中的测试意图，不是执行报告。未执行 Maven 或真实扫描。旧测试可能绑定旧 Demo、zblog 或专用分析数据，不能直接假定适配 DEMO-MIXED-06。

在 Server 模块目录执行 `mvn -Dtest=类名 test`，单方法可用 `-Dtest=类名#方法名`。集成测试按各类源码参数提供 `-D` 配置；缺少参数可能跳过或失败。Smoke/main 需使用包含 test-classes 和依赖的 Java classpath 单独执行，不能假定 Surefire 自动运行。Probe 主要用于取证，执行成功不代表准确性验收通过。

## 2. 类索引

| 文件 | 测试目的 |
|---|---|
| `change/BatchImpactAcceptanceTest.java` | 验证变更批量查询的目标去重、单次上下文初始化、部分失败及 API/表操作汇总。 |
| `change/ChangeAnalysisTest.java` | 验证变更行定位到构造器、重载及内部类方法，区分未解析和跳过的变更；另有真实变更输入集成入口。 |
| `change/ChangeLineageBatchSmoke.java` | 用模拟查询验证批量影响汇总、部分成功、无目标和失败状态。 |
| `change/ChangeLineageTest.java` | 验证真实变更日志到方法解析、血缘查询和 API/表影响汇总的完整流程。 |
| `change/DeclaredMemberTypeResolverTest.java` | 验证内部类、接口、数组、可变参数、作用域及显式导入的类型限定和精确匹配。 |
| `change/JacgMethodResolverTest.java` | 将变更方法映射到 JACG 方法索引并输出解析结果。 |
| `change/MethodMatcherSmoke.java` | 验证完整签名与类名方法名匹配的差异及泛型擦除。 |
| `change/MixedChangeAcceptanceTest.java` | 验证混合 MyBatis/JDBC 变更批量分析及不同调用路径证据保留。 |
| `change/OverloadAcceptanceTest.java` | 验证重载变更定位、匹配模式与未解析类型的边界。 |
| `change/WildcardMethodResolverTest.java` | 验证通配符导入及嵌套显式导入下的方法类型解析。 |
| `config/ServiceResourcesLocatorAcceptanceTest.java` | 验证服务资源目录定位及配置模式。 |
| `config/StaticPropertyResolverAcceptanceTest.java` | 验证静态配置属性及占位符解析。 |
| `EnterpriseFeignAcceptanceTest.java` | 验证企业 Feign 组件关系、API 编码、默认值、冲突及未解析状态。 |
| `FeignIntegrationAcceptanceTest.java` | 验证 Feign 与 JDBC/MyBatis 混合查询中的资源证据及分类。 |
| `jdbc/JdbcAcceptanceSupport.java` | 提供 JDBC 验收共用的查询、数据及断言辅助逻辑，本身不是测试入口。 |
| `jdbc/JdbcAcceptanceTest.java` | 验证 JDBC 基础 SQL 识别及未解析、部分解析和批处理初始状态边界。 |
| `jdbc/JdbcBatchAcceptanceTest.java` | 验证 JDBC 批处理 SQL 证据与成功、未解析状态。 |
| `jdbc/JdbcBatchProbeTest.java` | 采集批处理调用点及字节码匹配诊断。 |
| `jdbc/JdbcBoundaryAcceptanceTest.java` | 验证 JDBC 解析成功、部分成功、失败和未解析边界。 |
| `jdbc/JdbcBuilderAcceptanceTest.java` | 验证字符串构造 SQL 的解析及不确定值边界。 |
| `jdbc/JdbcBuilderProbeTest.java` | 采集 SQL Builder 相关原生分析证据。 |
| `jdbc/JdbcBytecodeProbeTest.java` | 采集 JDBC 调用点字节码匹配候选及哈希诊断。 |
| `jdbc/JdbcCallSiteAcceptanceTest.java` | 验证调用点匹配、行号签名、哈希不一致及候选歧义处理。 |
| `jdbc/JdbcCrossMethodAcceptanceTest.java` | 验证跨方法参数、返回值及不同调用者 SQL 隔离。 |
| `jdbc/JdbcFullAcceptanceTest.java` | JDBC 综合验收入口，组织专项测试执行。 |
| `jdbc/JdbcPreparedCrossAcceptanceTest.java` | 验证 PreparedStatement 跨方法传递及 SQL 关联。 |
| `jdbc/JdbcProbeTest.java` | 采集 JDBC 原生分析数据供问题定位。 |
| `jdbc/JdbcReturnProbeTest.java` | 采集 JDBC 返回值相关分析证据。 |
| `LineageAcceptanceTest.java` | 验证 SQL 血缘综合案例、XML/注解来源及已知缺口分类。 |
| `LineageEngineTest.java` | 演示血缘引擎调用方式。 |
| `LineageImpactSmoke.java` | 验证影响汇总的基础 MyBatis 证据。 |
| `LineageIntegrationTest.java` | 验证真实调用图与 MyBatis 表操作集成及 MyBatis Plus 边界。 |
| `MixedLineageAcceptanceTest.java` | 验证 JDBC 与 MyBatis 混合证据、来源及汇总。 |
| `MybatisXmlParserTest.java` | 观察原生 MyBatis XML 解析结果。 |
| `resource/FeignAcceptanceTest.java` | 验证 Feign 基础注解与 HTTP 映射元数据提取。 |
| `resource/FeignEnterpriseNativeProbeTest.java` | 采集企业 Feign 原生注解及调用数据。 |
| `resource/FeignNativeProbeTest.java` | 采集基础 Feign 原生分析数据。 |
| `resource/JvmCacheDetectorAcceptanceTest.java` | 验证框架 API 精确匹配、成员 Map 开关、getter 字段证据及集合独立配置。 |
| `resource/JvmCacheNativeProbeTest.java` | 采集 JVM 缓存原生调用及字段证据，记录采集状态。 |
| `resource/ResourceDetectorIsolationTest.java` | 验证同一调用多检测器独立产出、异常隔离及重复注册保护。 |
| `resource/ResourceEvidenceOutputContractTest.java` | 验证资源名称、操作、未解析警告及多候选不误报的输出契约。 |
| `resource/ResourceFoundationAcceptanceTest.java` | 验证资源检测基础结构、L1 涉及状态及 L2 未解析证据。 |
| `resource/ResourceRuleConfigAcceptanceTest.java` | 验证项目规则加载、缺失文件、非法类型及参数解析歧义。 |
| `resource/ResourceRuleOverloadMatchingTest.java` | 验证完整签名仅命中指定重载、类名方法名匹配全部重载及类型不一致拒绝。 |
| `resource/TdmqNativeProbeTest.java` | 采集两个项目的 TDMQ 原生调用数据。 |
| `ResourceDirectCallIntegrationTest.java` | 验证直接库调用的业务调用者、路径前缀、深度边界及不同路径去重。 |
| `ResourceProjectConfigIsolationTest.java` | 验证项目模板规则隔离、十项目并发重载及错误配置边界。 |
| `ResourceRuleConfigFailureIsolationTest.java` | 验证错误自定义规则不影响内置检测器。 |
| `ResourceRuleIntegrationAcceptanceTest.java` | 验证真实项目规则命中、Topic/Key、动态参数、调用路径及项目隔离。 |
| `ServiceResourcesIntegrationAcceptanceTest.java` | 验证资源目录、客户化 Feign、混合 SQL 及无效目录降级。 |
| `sql/DynamicV042Smoke.java` | 验证动态 SQL if、choose、foreach 及失败回退。 |
| `sql/MapperScannerSmoke.java` | 验证 Mapper XML 扫描及外部 DTD 处理。 |
| `sql/MapperSqlIndexTest.java` | 验证指定 JAR 中 Mapper 方法 SQL 索引命中。 |
| `sql/SqlDialectRegression.java` | 验证多方言 CRUD、JOIN、子查询、CTE、MERGE 等表操作解析。 |
| `sql/SqlDialectRegressionTest.java` | JUnit 包装 SQL 方言回归入口。 |
| `SqlDialectParseTest.java` | 对比方言解析结果并观察原作者 XML 归一化及兼容性差异。 |
| `SqlV04Smoke.java` | 验证 MyBatis 注解 SQL 提取等基础 SQL 扩展能力。 |

## 3. 逐类说明

### 3.1 `change/BatchImpactAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.BatchImpactAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证变更批量查询的目标去重、单次上下文初始化、部分失败及 API/表操作汇总。
- **入口：** `acceptance`
- **配置参数：** `lineage.overload.demoRoot`、`lineage.batch.result`、`lineage.jar`、`lineage.upDir`、`lineage.downDir`
- **运行示例：** `mvn -Dtest=BatchImpactAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(n.isArray(), n.toString());
assertEquals(1, found, marker);
assertEquals(partial ? "PARTIAL" : "SUCCESS", r.path("status").asText());
assertEquals("SUCCESS", r.path("queryStatus").asText());
assertEquals(1, r.path("contextInitializations").asInt());
assertEquals(changed, resolved.path("changedMethods").size());
assertEquals(partial ? 1 : 0, resolved.at("/resolutionStatistics/unresolvedMethods").asInt());
assertEquals(expected.size(), stats.path("uniqueQueryTargets").asInt());
assertEquals(expected.size(), stats.path("successfulQueries").asInt());
assertEquals(0, stats.path("failedQueries").asInt());
assertTrue(actual.add(sig));
assertEquals("SUCCESS", row.path("queryStatus").asText());
assertFalse(row.at("/target/methodHash").asText().isEmpty());
assertEquals(sig, row.at("/lineage/target").asText());
assertTrue(row.at("/lineage/impactSummary/tables").isArray());
assertEquals(expected, actual);
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.2 `change/ChangeAnalysisTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.ChangeAnalysisTest`
- **类型：** JUnit 测试
- **测试目的：** 验证变更行定位到构造器、重载及内部类方法，区分未解析和跳过的变更；另有真实变更输入集成入口。
- **入口：** `locate`、`integration`
- **配置参数：** `lineage.change.type`、`lineage.change.date`、`lineage.change.sourceRoot`、`lineage.change.outputRoot`、`lineage.change.branch`、`lineage.change.version`、`lineage.change.result`
- **运行示例：** `mvn -Dtest=ChangeAnalysisTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(4, j.path("changedMethods").size());
assertEquals(3, j.path("unresolvedChanges").size());
assertEquals(3, j.path("skippedChanges").size());
assertEquals("<init>", j.at("/changedMethods/0/methodName").asText());
assertEquals(2, j.at("/changedMethods/1/changedLines").size());
assertEquals("demo.A$B", j.at("/changedMethods/3/className").asText());
org.junit.jupiter.api.Assumptions.assumeTrue(type != null, "Set lineage.change.type for integration");
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.3 `change/ChangeLineageBatchSmoke.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.ChangeLineageBatchSmoke`
- **类型：** 独立 main 测试
- **测试目的：** 用模拟查询验证批量影响汇总、部分成功、无目标和失败状态。
- **入口：** `main`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。

**源码关键检查（原文摘录，长行截断）：**

```java
check(calls.get() == 3);
check("PARTIAL".equals(r.get("status")));
check(summary.get("apis").equals(Arrays.asList("/a")));
check(table.get("operations").equals(Arrays.asList("DELETE", "UPDATE")));
check(ChangeLineageBatch.object(table.get("operationTargets")).get("UPDATE").equals(Collections.singleton("a")));
check(((List<?>) summary.get("unresolvedResources")).size() == 2);
check("NO_TARGETS".equals(ChangeLineageBatch.execute(input(), t -> {
check("FAILED".equals(ChangeLineageBatch.execute(input(target("a")), t -> {
check("PARTIAL".equals(ChangeLineageBatch.execute(partial, t -> result("a", "SELECT")).get("status")));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.4 `change/ChangeLineageTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.ChangeLineageTest`
- **类型：** JUnit 测试
- **测试目的：** 验证真实变更日志到方法解析、血缘查询和 API/表影响汇总的完整流程。
- **入口：** `smoke`、`integration`
- **配置参数：** `lineage.change.date`、`lineage.nested.prefix`、`lineage.change.sourceRoot`、`lineage.change.outputRoot`、`lineage.change.type`、`lineage.change.branch`、`lineage.change.version`、`lineage.serviceName`、`lineage.jar`、`lineage.sql.dialect`、`lineage.upDir`、`lineage.downDir`、`lineage.change.matchMode`、`lineage.depth`、`lineage.batch.result`、`lineage.batch.expectZblog`
- **运行示例：** `mvn -Dtest=ChangeLineageTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals("SUCCESS", r.get("queryStatus"));
assertEquals("SUCCESS", r.get("status"));
assertEquals(1, r.get("contextInitializations"));
assertTrue(ChangeLineageBatch.array(s.get("apis")).containsAll(Arrays.asList("/api/users/addUser", "/api/users/editUser", "/api/users/deleteUser")));
assertTrue(ChangeLineageBatch.array(s.get("tables")).stream().map(ChangeLineageBatch::object).anyMatch(t -> "user_role_relation".equals(t.get("tableName")) && ChangeLineageBatch.array(t.get("operations")).containsAll(Arrays.asList("DELETE", "UPDATE"))));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.5 `change/DeclaredMemberTypeResolverTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.DeclaredMemberTypeResolverTest`
- **类型：** JUnit 测试
- **测试目的：** 验证内部类、接口、数组、可变参数、作用域及显式导入的类型限定和精确匹配。
- **入口：** `n01Interface`、`n02Class`、`n03Array`、`n04Varargs`、`n05Scope`、`n06Overload`、`n07MissingIndex`、`n08ExplicitImport`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=DeclaredMemberTypeResolverTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals("demo.Service$Client", q("Client"));
assertEquals("demo.Service$Data", q("Data"));
assertEquals("demo.Service$Data[][]", q("Data[][]"));
assertEquals("demo.Service$Client[]", q("Client..."));
assertEquals("demo.Service$Client", q("Client"));
assertEquals("demo.Service$Nested$Client", JacgMethodResolver.qualify("Client", cu, "demo.Service$Nested", index::contains));
assertThrows(IllegalArgumentException.class, () -> q("Alien"));
assertEquals(Collections.singletonList(a), MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", Collections.singletonList(q("Client")), Arrays.asList(a, b)));
assertThrows(IllegalArgumentException.class, () -> q("Client"));
assertTrue(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", null, Collections.singletonList("demo.Service:run(external.Client)")).isEmpty());
assertEquals("external.Outer$Inner", JacgMethodResolver.qualify("Inner", imported, "demo.Service", s -> s.equals("external.Outer$Inner")));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.6 `change/JacgMethodResolverTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.JacgMethodResolverTest`
- **类型：** JUnit 测试
- **测试目的：** 将变更方法映射到 JACG 方法索引并输出解析结果。
- **入口：** `smoke`、`integration`
- **配置参数：** `lineage.change.jacgDir`、`lineage.change.matchMode`、`lineage.change.input`、`lineage.change.resolved`
- **运行示例：** `mvn -Dtest=JacgMethodResolverTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertNotNull(dir, "Specify lineage.change.jacgDir");
assertEquals("SUCCESS", result.path("resolutionStatus").asText(), result.toPrettyString());
assertTrue(result.path("queryTargets").size() > 0);
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.7 `change/MethodMatcherSmoke.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.MethodMatcherSmoke`
- **类型：** 独立 main 测试
- **测试目的：** 验证完整签名与类名方法名匹配的差异及泛型擦除。
- **入口：** `main`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。

**源码关键检查（原文摘录，长行截断）：**

```java
check(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.A", "f", Arrays.asList("java.lang.Long", "java.util.List", "boolean"), c).size() == 1);
check(MethodMatcher.select(MethodMatcher.Mode.CLASS_METHOD, "demo.A", "f", null, c).size() == 2);
check(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.A", "f", null, c).isEmpty());
check(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.A", "f", Arrays.asList("Long", "java.util.List", "boolean"), c).isEmpty());
check(MethodMatcher.erase("Map<String,List<Long>>[]").equals("Map[]"));
check(MethodMatcher.erase("String...").equals("String[]"));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.8 `change/MixedChangeAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.MixedChangeAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证混合 MyBatis/JDBC 变更批量分析及不同调用路径证据保留。
- **入口：** `acceptance`
- **配置参数：** `lineage.overload.demoRoot`、`lineage.mixed.change.result`、`lineage.jdbc.demoJar`、`lineage.upDir`、`lineage.downDir`
- **运行示例：** `mvn -Dtest=MixedChangeAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(n.isArray(), n.toString());
check("C01", mode, new String[]{"xml.t12(", "s.executeQuery(\"SELECT count(*) FROM x_user\")"}, set(MIX), lines, work, changes, run, cases, failures);
check("C02", mode, new String[]{"xml.t12(", "execute(s, \"DELETE FROM mixed_a\")", "execute(s, \"DELETE FROM mixed_b\")", "c.prepareCall(", "s.executeUpdate(\"DELETE FROM mixed_known\")", "s.addBatch(\"UPDATE mixed_batch SET x=1\")"}, set(MIX, CTX, PROC, PART, BATCH), lines, work, changes, run, cases, failures);
assertTrue(failures.isEmpty(), failures.toString());
assertEquals(1, found, marker);
assertEquals("SUCCESS", r.path("status").asText());
assertEquals("SUCCESS", r.path("queryStatus").asText());
assertEquals(1, r.path("contextInitializations").asInt());
assertEquals(expected.size(), r.at("/resolvedChanges/changedMethods").size());
assertEquals(expected.size(), r.at("/statistics/uniqueQueryTargets").asInt());
assertEquals(expected.size(), r.at("/statistics/successfulQueries").asInt());
assertEquals(0, r.at("/statistics/failedQueries").asInt());
assertTrue(actual.add(sig));
assertEquals("SUCCESS", m.path("queryStatus").asText());
assertEquals(sig, m.at("/lineage/target").asText());
assertEquals(sig.equals(MIX) || sig.equals(CTX) ? 2 : 1, j.size(), sig);
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.9 `change/OverloadAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.OverloadAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证重载变更定位、匹配模式与未解析类型的边界。
- **入口：** `acceptance`
- **配置参数：** `lineage.overload.demoRoot`、`lineage.change.jacgDir`、`lineage.overload.result`
- **运行示例：** `mvn -Dtest=OverloadAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(1, found, marker);
assertEquals("SUCCESS", located.path("status").asText());
assertEquals(count, located.path("changedMethods").size());
if (id.equals("multiLine")) assertEquals(2, located.at("/changedMethods/0/changedLines").size());
assertFalse(target.path("methodHash").asText().isEmpty());
assertEquals(expected, actual, id + " " + mode);
assertEquals(expected.size(), result.path("queryTargets").size());
assertEquals(expected.isEmpty() ? "PARTIAL" : "SUCCESS", result.path("resolutionStatus").asText());
assertEquals(expected.isEmpty() ? "UNRESOLVED" : "SUCCESS", m.path("resolveStatus").asText());
assertEquals(mode == MethodMatcher.Mode.CLASS_METHOD ? broad.size() : expected.isEmpty() ? 0 : 1, m.path("matchedMethods").size());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.10 `change/WildcardMethodResolverTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.change.WildcardMethodResolverTest`
- **类型：** JUnit 测试
- **测试目的：** 验证通配符导入及嵌套显式导入下的方法类型解析。
- **入口：** `importsAndModes`、`nestedExplicitImport`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=WildcardMethodResolverTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals("demo.entity.Config", JacgMethodResolver.qualify("Config", cu, index::contains));
assertEquals("java.lang.Long", JacgMethodResolver.qualify("Long", cu, index::contains));
assertEquals("demo.entity.Config[]", JacgMethodResolver.qualify("Config...", cu, index::contains));
assertEquals("demo.Local", JacgMethodResolver.qualify("Local", cu, index::contains));
assertEquals(Collections.singletonList(a), MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", Arrays.asList("demo.entity.Config", "java.lang.Long"), Arrays.asList(a, b)));
assertEquals(Arrays.asList(a, b), MethodMatcher.select(MethodMatcher.Mode.CLASS_METHOD, "demo.Service", "run", null, Arrays.asList(a, b)));
assertTrue(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", null, Arrays.asList(a, b)).isEmpty());
assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("Config", cu, index::contains));
assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("Missing", cu, index::contains));
assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("Long", cu, index::contains));
assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("T", generic, q -> true));
assertEquals("demo.Outer$Inner", JacgMethodResolver.qualify("Inner", cu, index::contains));
assertEquals("demo.Outer$Inner[]", JacgMethodResolver.qualify("Inner...", cu, index::contains));
assertEquals(Collections.singletonList(sig), MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", Collections.singletonList(JacgMethodResolver.qualify("Inner", cu, index::contains)), Collections.singletonList(sig)));
assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("Inner", cu, index::contains));
assertEquals("demo.Outer.Inner", JacgMethodResolver.qualify("Inner", cu, q -> false));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.11 `config/ServiceResourcesLocatorAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.config.ServiceResourcesLocatorAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证服务资源目录定位及配置模式。
- **入口：** `acceptance`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=ServiceResourcesLocatorAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(status, r.status);
assertEquals(path, r.path());
expect(root, null, ServiceResourcesLocator.Status.RESOLVED, a.toRealPath()); // R01
expect(multi, null, ServiceResourcesLocator.Status.RESOLVED, b.toRealPath()); // R02
expect(multi, null, ServiceResourcesLocator.Status.RESOLVED, b.toRealPath()); // R03
expect(multi, null, ServiceResourcesLocator.Status.AMBIGUOUS, null); // R04
expect(root, null, ServiceResourcesLocator.Status.RESOLVED, a.toRealPath()); // R05
expect(multi, "src/main/resources", ServiceResourcesLocator.Status.RESOLVED, fallback.toRealPath()); // R06
expect(multi, "missing", ServiceResourcesLocator.Status.INVALID, null);
expect(multi, "../single/src/main/resources", ServiceResourcesLocator.Status.INVALID, null); // R07
expect(temp.resolve("missing"), null, ServiceResourcesLocator.Status.NOT_FOUND, null); // R08
expect(dir("empty"), null, ServiceResourcesLocator.Status.NOT_FOUND, null); // R09
assertEquals("one", one.property("key").value); // R10
assertEquals("one", new StaticPropertyResolver(ServiceResourcesLocator.locate(root, null).path()).property("key").value); // R11
assertEquals("two", two.property("key").value);
assertEquals("one", one.property("key").value); // R12
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.12 `config/StaticPropertyResolverAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.config.StaticPropertyResolverAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证静态配置属性及占位符解析。
- **入口：** `acceptance`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=StaticPropertyResolverAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(r.getDiagnostics().isEmpty());
assertEquals(3, r.getLoadedFileCount());
assertEquals("hello", r.property("plain").value); // P01/P03
assertEquals("EXX902GWG001", r.property("remote.name").value); // P02/P04
assertEquals("fallback", r.resolve("${absent:fallback}").value);
assertEquals(DEFAULT_USED, r.resolve("${absent:fallback}").status); // P05
assertEquals("hello", r.resolve("${plain:fallback}").value); // P06
assertEquals("/ctx/hello", r.resolve("${remote.prefix}/${plain}").value); // P07
assertEquals("hello", r.property("ref").value); // P08
assertEquals(UNRESOLVED, r.property("cycle").status); // P09
assertEquals(UNRESOLVED, r.property("absent").status); // P10
assertEquals("x", r.property("same").value);
assertEquals(2, r.property("same").sources.size()); // P11
assertEquals(CONFLICT, r.resolve("${conflict:default}").status);
assertNull(r.property("conflict").value); // P12
assertEquals("EXX999ABC001", new StaticPropertyResolver(b).property("spring.application.name").value); // P13
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.13 `EnterpriseFeignAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.EnterpriseFeignAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证企业 Feign 组件关系、API 编码、默认值、冲突及未解析状态。
- **入口：** `acceptance`
- **配置参数：** `lineage.upDir`、`lineage.downDir`、`lineage.jdbc.demoJar`、`lineage.overload.demoRoot`、`lineage.feign.enterprise.result`
- **运行示例：** `mvn -Dtest=EnterpriseFeignAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(i == 7 ? "NOT_DETECTED" : "INVOLVED", mid.at("/involvement/FEIGN").asText());
assertEquals(1, mid.path("evidence").size());
assertTrue(m.path("callerEnterprise").asBoolean());
assertEquals("SAME_COMPONENT", m.path("componentRelation").asText());
assertEquals("QUERY_USER", m.path("targetApiCode").asText());
assertEquals("GWG", m.path("gatewayMarker").asText());
assertEquals("CROSS_COMPONENT", m.path("componentRelation").asText());
assertEquals("/gateway/user-ctx/v1/user/query", m.at("/resolvedPaths/0").asText());
assertEquals("GW", m.path("gatewayMarker").asText());
assertEquals("DEFAULT_USED", m.at("/propertyResolutions/name/status").asText());
assertEquals("/default-ctx/v1/user/update", m.at("/resolvedPaths/0").asText());
assertTrue(m.path("resolvedServiceName").isNull());
assertEquals("PING", m.path("targetApiCode").asText());
if (i == 5 || i == 6) assertEquals("NONE", m.path("enterpriseMatchStatus").asText());
assertEquals(2, m.path("resolvedPaths").size());
assertEquals(2, d.at("/feignMetadata/httpMethods").size());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.14 `FeignIntegrationAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.FeignIntegrationAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证 Feign 与 JDBC/MyBatis 混合查询中的资源证据及分类。
- **入口：** `acceptance`
- **配置参数：** `lineage.upDir`、`lineage.downDir`、`lineage.jdbc.demoJar`、`lineage.overload.demoRoot`、`lineage.feign.integration.result`
- **运行示例：** `mvn -Dtest=FeignIntegrationAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
check(r, k);
assertEquals(1, added.size());
assertEquals("SUCCESS", r.path("status").asText());
assertEquals(1, r.path("methodResults").size());
check(r.at("/methodResults/0/lineage"), 8);
assertEquals(1, r.at("/impactSummary/middlewareResults").size());
assertEquals(MIX, r.at("/impactSummary/middlewareResults/0/queryTarget").asText());
assertTrue(failures.isEmpty(), failures.toString());
assertEquals(hit ? "INVOLVED" : "NOT_DETECTED", m.at("/involvement/FEIGN").asText(), m.toString());
assertEquals(hit ? 1 : 0, e.size());
assertEquals("NOT_DETECTED", m.at("/involvement/TDMQ").asText());
assertEquals(i == 4 ? "UNRESOLVED" : "RESOLVED", d.path("resourceResolveStatus").asText());
if (i != 4) assertEquals("user-service", d.path("resourceName").asText());
assertEquals(i == 6 ? 2 : 1, d.at("/evidence/callPath").size());
assertEquals(i == 2 ? 2 : 1, d.at("/feignMetadata/paths").size());
assertEquals(i == 3 ? 2 : 1, d.at("/feignMetadata/httpMethods").size());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.15 `jdbc/JdbcAcceptanceSupport.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcAcceptanceSupport`
- **类型：** 辅助类
- **测试目的：** 提供 JDBC 验收共用的查询、数据及断言辅助逻辑，本身不是测试入口。
- **入口：** 见调用方及源码声明
- **配置参数：** `lineage.jdbc.demoJar`

**维护注意事项：** 修改辅助逻辑时回归所有调用该类的验收测试。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.16 `jdbc/JdbcAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证 JDBC 基础 SQL 识别及未解析、部分解析和批处理初始状态边界。
- **入口：** `acceptance`
- **配置参数：** `lineage.jdbc.result`、`lineage.jdbc.jacgDir`
- **运行示例：** `mvn -Dtest=JdbcAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertNotNull(dir);
assertTrue(Files.isDirectory(Paths.get(dir)));
assertEquals(1, rows.size(), actual);
assertEquals(1, matches.size());
assertEquals(pairs, r.pairs, name);
assertEquals(i == 12 ? Collections.singleton("probe_schema.proc_update") : Collections.emptySet(), r.procedures, name);
assertEquals(i == 5 || i == 6 ? "UNRESOLVED" : i == 11 ? "PARTIAL" : "SUCCESS", r.getStatus(), name);
assertEquals(new int[]{1, 1, 1, 1, 0, 0, 1, 1, 1, 1, 2, 1, 2, 2, 0}[i - 1], r.evidence.size(), name);
assertTrue(r.unresolved.values().stream().anyMatch(w -> w.contains("BATCH_INITIAL_STATE_UNKNOWN")));
assertTrue(failures.isEmpty(), failures.toString());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.17 `jdbc/JdbcBatchAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcBatchAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证 JDBC 批处理 SQL 证据与成功、未解析状态。
- **入口：** `acceptance`
- **配置参数：** `lineage.jdbc.batch.acceptance.result`、`lineage.jdbc.jacgDir`、`lineage.jdbc.demoJar`
- **运行示例：** `mvn -Dtest=JdbcBatchAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertNotNull(dir);
assertEquals(1, ms.size());
assertEquals(expected, r.pairs, a[0]);
assertEquals(a[1], r.getStatus(), a[0]);
assertEquals(Integer.parseInt(a[3]), r.evidence.size(), a[0]);
assertTrue(r.procedures.isEmpty());
for (JdbcExtractor.Evidence e : r.evidence) assertEquals("SUCCESS", e.parsed.status.name());
assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(1).executionCallId);
assertEquals(a[2].split(",")[0], r.evidence.get(0).parsed.pairs().iterator().next());
assertEquals(a[2].split(",")[1], r.evidence.get(1).parsed.pairs().iterator().next());
assertEquals(r.evidence.get(0).executionCallId, r.evidence.get(1).executionCallId);
assertNotEquals(r.evidence.get(0).sqlCallId, r.evidence.get(1).sqlCallId);
assertTrue(r.unresolved.containsKey(r.evidence.get(0).executionCallId));
assertFalse(r.unresolved.containsKey(r.evidence.get(1).executionCallId));
assertTrue(failures.isEmpty(), failures.toString());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.18 `jdbc/JdbcBatchProbeTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcBatchProbeTest`
- **类型：** 诊断探针
- **测试目的：** 采集批处理调用点及字节码匹配诊断。
- **入口：** `probe`
- **配置参数：** `lineage.jdbc.jacgDir`、`lineage.jdbc.demoJar`、`lineage.jdbc.batch.probe.result`
- **运行示例：** `mvn -Dtest=JdbcBatchProbeTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
return new ClassParser(in, matches.get(0).getName()).parse();
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("JDBC BATCH PROBE: " + out.toAbsolutePath() + ", failures=" + failures);
```

**维护注意事项：** 检查原生数据、输出文件和错误状态，不把探针成功当作资源识别通过。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.19 `jdbc/JdbcBoundaryAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcBoundaryAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证 JDBC 解析成功、部分成功、失败和未解析边界。
- **入口：** `acceptance`
- **配置参数：** `lineage.jdbc.boundary.result`、`lineage.jdbc.jacgDir`
- **运行示例：** `mvn -Dtest=JdbcBoundaryAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertNotNull(dir);
assertTrue(Files.isDirectory(Paths.get(dir)));
assertEquals(pairs, r.pairs, name);
assertEquals(statuses[k], r.getStatus(), name);
assertEquals(counts[k], r.evidence.size(), name);
assertTrue(r.procedures.isEmpty(), name);
assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(1).executionCallId);
assertTrue(r.unresolved.containsKey(r.evidence.get(0).executionCallId));
assertFalse(r.unresolved.containsKey(r.evidence.get(1).executionCallId));
if (i == 25) assertEquals("FAILED", r.evidence.get(0).parsed.status.name());
assertTrue(failures.isEmpty(), failures.toString());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.20 `jdbc/JdbcBuilderAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcBuilderAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证字符串构造 SQL 的解析及不确定值边界。
- **入口：** `acceptance`
- **配置参数：** `lineage.jdbc.builder.acceptance.result`、`lineage.jdbc.jacgDir`
- **运行示例：** `mvn -Dtest=JdbcBuilderAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertNotNull(dir);
assertEquals(1, ms.size());
assertEquals(1, matches.size(), name);
assertEquals(expected, r.pairs, a[0]);
assertEquals(a[2], r.getStatus(), a[0]);
assertTrue(r.procedures.isEmpty());
assertEquals(a[2].equals("UNRESOLVED") || a[0].equals("b18") ? 0 : a[0].equals("b05") || a[0].equals("b15") || a[0].equals("b08") ? 2 : 1, r.evidence.size());
assertEquals(new TreeSet<>(Arrays.asList("SELECT * FROM builder_branch_a", "SELECT * FROM builder_branch_b")), sql);
assertEquals("SELECT * FROM builder_snapshot", r.evidence.get(0).parsed.originalSql);
assertEquals("SELECT * FROM builder_snapshot UNION SELECT * FROM builder_later", r.evidence.get(1).parsed.originalSql);
assertTrue(failures.isEmpty(), failures.toString());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.21 `jdbc/JdbcBuilderProbeTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcBuilderProbeTest`
- **类型：** 诊断探针
- **测试目的：** 采集 SQL Builder 相关原生分析证据。
- **入口：** `probe`
- **配置参数：** `lineage.jdbc.jacgDir`、`lineage.jdbc.builder.result`
- **运行示例：** `mvn -Dtest=JdbcBuilderProbeTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("JDBC BUILDER PROBE: matched=" + count + ", missing=" + missing + ", output=" + out.toAbsolutePath());
```

**维护注意事项：** 检查原生数据、输出文件和错误状态，不把探针成功当作资源识别通过。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.22 `jdbc/JdbcBytecodeProbeTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcBytecodeProbeTest`
- **类型：** 诊断探针
- **测试目的：** 采集 JDBC 调用点字节码匹配候选及哈希诊断。
- **入口：** `probe`
- **配置参数：** `lineage.jdbc.jacgDir`、`lineage.jdbc.demoJar`、`lineage.jdbc.bytecode.result`
- **运行示例：** `mvn -Dtest=JdbcBytecodeProbeTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
return new ClassParser(in, matches.get(0).getName()).parse();
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("JDBC BYTECODE PROBE: " + out.toAbsolutePath() + ", failures=" + failures);
```

**维护注意事项：** 检查原生数据、输出文件和错误状态，不把探针成功当作资源识别通过。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.23 `jdbc/JdbcCallSiteAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcCallSiteAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证调用点匹配、行号签名、哈希不一致及候选歧义处理。
- **入口：** `acceptance`
- **配置参数：** `lineage.jdbc.jacgDir`、`lineage.jdbc.demoJar`、`lineage.jdbc.callsite.result`
- **运行示例：** `mvn -Dtest=JdbcCallSiteAcceptanceTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
return new ClassParser(in, matches.get(0).getName()).parse();
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("JDBC BYTECODE PROBE: " + out.toAbsolutePath() + ", failures=" + failures);
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.24 `jdbc/JdbcCrossMethodAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcCrossMethodAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证跨方法参数、返回值及不同调用者 SQL 隔离。
- **入口：** `acceptance`
- **配置参数：** `lineage.jdbc.cross.result`、`lineage.jdbc.jacgDir`
- **运行示例：** `mvn -Dtest=JdbcCrossMethodAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertNotNull(dir);
assertEquals(1, ms.size());
assertEquals(1, matches.size(), name);
assertEquals(expected, r.pairs, a[0]);
assertEquals(a[2], r.getStatus(), a[0]);
assertTrue(r.procedures.isEmpty());
assertTrue(failures.isEmpty(), failures.toString());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.25 `jdbc/JdbcFullAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcFullAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** JDBC 综合验收入口，组织专项测试执行。
- **入口：** `acceptance`
- **配置参数：** `lineage.jdbc.full.result`
- **运行示例：** `mvn -Dtest=JdbcFullAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(failures.isEmpty() && passed == 86, failures.toString());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.26 `jdbc/JdbcPreparedCrossAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcPreparedCrossAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证 PreparedStatement 跨方法传递及 SQL 关联。
- **入口：** `acceptance`
- **配置参数：** `lineage.jdbc.prepared.result`、`lineage.jdbc.jacgDir`
- **运行示例：** `mvn -Dtest=JdbcPreparedCrossAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertNotNull(dir);
assertEquals(1, ms.size());
assertEquals(1, matches.size(), name);
assertEquals(expected, r.pairs, a[0]);
assertEquals(a[2], r.getStatus(), a[0]);
assertEquals(a[0].equals("s07") ? Collections.singleton("probe_schema.prepared_proc") : Collections.emptySet(), r.procedures);
assertEquals(a[0].equals("s06") || a[0].equals("s08") ? 0 : 1, r.evidence.size());
assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(0).sqlCallId);
assertTrue(r.receiverResolutions.containsKey(r.evidence.get(0).executionCallId));
assertTrue(failures.isEmpty(), failures.toString());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.27 `jdbc/JdbcProbeTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcProbeTest`
- **类型：** 诊断探针
- **测试目的：** 采集 JDBC 原生分析数据供问题定位。
- **入口：** `probe`
- **配置参数：** `lineage.jdbc.jacgDir`、`lineage.jdbc.result`
- **运行示例：** `mvn -Dtest=JdbcProbeTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("JDBC PROBE: calls=" + calls + ", withInfo=" + withInfo + ", missingMethods=" + missing + ", output=" + out.toAbsolutePath());
```

**维护注意事项：** 检查原生数据、输出文件和错误状态，不把探针成功当作资源识别通过。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.28 `jdbc/JdbcReturnProbeTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.jdbc.JdbcReturnProbeTest`
- **类型：** 诊断探针
- **测试目的：** 采集 JDBC 返回值相关分析证据。
- **入口：** `probe`
- **配置参数：** `lineage.jdbc.jacgDir`、`lineage.jdbc.return.result`
- **运行示例：** `mvn -Dtest=JdbcReturnProbeTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("JDBC RETURN PROBE: matched=" + count + ", missing=" + missing + ", output=" + out.toAbsolutePath());
```

**维护注意事项：** 检查原生数据、输出文件和错误状态，不把探针成功当作资源识别通过。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.29 `LineageAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.LineageAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证 SQL 血缘综合案例、XML/注解来源及已知缺口分类。
- **入口：** `acceptance`
- **配置参数：** `lineage.jar`、`lineage.upDir`、`lineage.downDir`、`lineage.case`、`lineage.cases`
- **运行示例：** `mvn -Dtest=LineageAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertFalse(report.isEmpty(), "No matching cases");
assertEquals(0, failures, "See " + out.resolve("report.json"));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.30 `LineageEngineTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.LineageEngineTest`
- **类型：** JUnit 测试
- **测试目的：** 演示血缘引擎调用方式。
- **入口：** `demo`
- **配置参数：** `lineage.upDir`、`lineage.downDir`、`lineage.method`
- **运行示例：** `mvn -Dtest=LineageEngineTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
Assumptions.assumeTrue(up != null && down != null && method != null, "请设置 lineage.upDir/downDir/method");
assertTrue(Files.isDirectory(Paths.get(up)));
assertTrue(Files.isDirectory(Paths.get(down)));
assertEquals(1, candidates.size(), "请选择完整方法签名");
assertFalse(((List<?>) ((Map<?, ?>) result.get("upstream")).get("nodes")).isEmpty());
assertFalse(((List<?>) ((Map<?, ?>) result.get("downstream")).get("nodes")).isEmpty());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.31 `LineageImpactSmoke.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.LineageImpactSmoke`
- **类型：** 独立 main 测试
- **测试目的：** 验证影响汇总的基础 MyBatis 证据。
- **入口：** `main`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。

**源码执行/输出线索：**

```java
z.write("<mapper namespace='demo.Mapper'/>".getBytes("UTF-8"));
m.put("demo.Mapper:change", Arrays.asList(p.parse("UPDATE users SET id=1", d), p.parse("DELETE FROM users", d)));
System.out.println("PASS " + s);
System.out.println(result.get("sqlScan"));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.32 `LineageIntegrationTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.LineageIntegrationTest`
- **类型：** JUnit 测试
- **测试目的：** 验证真实调用图与 MyBatis 表操作集成及 MyBatis Plus 边界。
- **入口：** `integration`
- **配置参数：** `lineage.jar`、`lineage.upDir`、`lineage.downDir`、`lineage.method`、`lineage.nested.prefix`、`lineage.sql.dialect`
- **运行示例：** `mvn -Dtest=LineageIntegrationTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(((Collection<?>) summary.get("apis")).containsAll(Arrays.asList("/api/users/addUser", "/api/users/editUser", "/api/users/deleteUser")));
assertTrue(((List<?>) summary.get("tables")).stream().anyMatch(t -> "user_role_relation".equals(((Map<?, ?>) t).get("tableName")) && ((Collection<?>) ((Map<?, ?>) t).get("operations")).containsAll(Arrays.asList("UPDATE", "DELETE"))));
assertTrue(((List<?>) summary.get("unresolvedResources")).stream().anyMatch(t -> "MYBATIS_PLUS".equals(((Map<?, ?>) t).get("type"))));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.33 `MixedLineageAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.MixedLineageAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证 JDBC 与 MyBatis 混合证据、来源及汇总。
- **入口：** `acceptance`
- **配置参数：** `lineage.upDir`、`lineage.downDir`、`lineage.jdbc.demoJar`、`lineage.mixed.result`
- **运行示例：** `mvn -Dtest=MixedLineageAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(tables.add(name), "duplicate table " + name);
assertEquals(new TreeSet<>(Arrays.asList(expected)), actual);
assertFalse(hasJdbcDiagnostic(s), s.toString());
assertEquals(2, evidence(s, "JDBC").size());
assertEquals(2, evidence(s, "MYBATIS").size());
assertTrue(evidence(s, "MYBATIS").stream().anyMatch(e -> e.path("source").asText().equals("MAPPER_XML")));
assertTrue(evidence(s, "MYBATIS").stream().anyMatch(e -> e.path("source").asText().equals("MAPPER_ANNOTATION")));
assertEquals(2, e.size());
assertEquals(e.get(0).path("executionCallId"), e.get(1).path("executionCallId"));
assertEquals(1, e.get(0).path("callPath").size());
assertEquals(1, e.get(1).path("callPath").size());
assertNotEquals(e.get(0).path("callPath"), e.get(1).path("callPath"));
assertEquals(1, evidence(s, "JDBC").size());
assertEquals(Collections.singleton("mixed_schema.sync_data"), strings(s.path("procedures")));
assertEquals(1, evidence(s, "JDBC").size());
assertTrue(hasJdbcDiagnostic(s));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.34 `MybatisXmlParserTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.MybatisXmlParserTest`
- **类型：** JUnit 测试
- **测试目的：** 观察原生 MyBatis XML 解析结果。
- **入口：** `testParseXml`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=MybatisXmlParserTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertNotNull(in, resource);
assertNotNull(info, resource);
assertNotNull(info.getStatementMap());
assertTrue(info.getStatementMap().containsKey(id), "Missing " + id);
assertFalse(info.getStatementMap().get(id).getFullSqlList().isEmpty(), id);
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.35 `resource/FeignAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.FeignAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证 Feign 基础注解与 HTTP 映射元数据提取。
- **入口：** `acceptance`
- **配置参数：** `lineage.feign.jacgDir`
- **运行示例：** `mvn -Dtest=FeignAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(i == 5 ? ResourceDetectorRegistry.Involvement.NOT_DETECTED : ResourceDetectorRegistry.Involvement.INVOLVED, r.involvement.get(ResourceType.FEIGN), name);
assertEquals(i == 5 ? 0 : 1, r.evidence.size(), name);
assertEquals(i == 4 ? null : "user-service", e.resourceName, name);
assertEquals(i == 4 ? ResourceEvidence.ResolveStatus.UNRESOLVED : ResourceEvidence.ResolveStatus.RESOLVED, e.resourceResolveStatus, name);
assertEquals(i == 2 ? Arrays.asList("POST") : i == 3 ? Arrays.asList("GET", "POST") : Arrays.asList("GET"), f.httpMethods, name);
assertEquals(new HashSet<>(i == 2 ? Arrays.asList("/user/create", "/user/new") : i == 3 ? Arrays.asList("/user/search") : i == 4 ? Arrays.asList("") : Arrays.asList("/user/{id}")), new HashSet<>(f.paths), name);
assertEquals(i == 6 ? 2 : 1, e.evidence.callPath.size(), name);
assertEquals("${probe.service.name}", f.rawServiceName);
assertEquals("${probe.service.url}", f.url);
assertEquals(1, infos.size());
assertTrue(prefix.isEmpty());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.36 `resource/FeignEnterpriseNativeProbeTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.FeignEnterpriseNativeProbeTest`
- **类型：** 诊断探针
- **测试目的：** 采集企业 Feign 原生注解及调用数据。
- **入口：** `probe`
- **配置参数：** `lineage.feign.jacgDir`、`lineage.feign.enterprise.probe.result`
- **运行示例：** `mvn -Dtest=FeignEnterpriseNativeProbeTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("FEIGN NATIVE PROBE: matched=" + methods.size() + ", missing=" + missing + ", output=" + out.toAbsolutePath());
```

**维护注意事项：** 检查原生数据、输出文件和错误状态，不把探针成功当作资源识别通过。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.37 `resource/FeignNativeProbeTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.FeignNativeProbeTest`
- **类型：** 诊断探针
- **测试目的：** 采集基础 Feign 原生分析数据。
- **入口：** `probe`
- **配置参数：** `lineage.feign.jacgDir`、`lineage.feign.probe.result`
- **运行示例：** `mvn -Dtest=FeignNativeProbeTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("FEIGN NATIVE PROBE: matched=" + methods.size() + ", missing=" + missing + ", output=" + out.toAbsolutePath());
```

**维护注意事项：** 检查原生数据、输出文件和错误状态，不把探针成功当作资源识别通过。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.38 `resource/JvmCacheDetectorAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.JvmCacheDetectorAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证框架 API 精确匹配、成员 Map 开关、getter 字段证据及集合独立配置。
- **入口：** `frameworkApisAreRecognizedByExactOwnerAndMethod`、`memberMapRequiresOptInAndMemberFieldEvidence`、`getterReturnFieldCanBeUsedAsMemberEvidence`、`collectionIsSeparatelyConfigured`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=JvmCacheDetectorAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(d.matches(call("com.github.benmanes.caffeine.cache.Cache:getIfPresent(java.lang.Object)", 1)));
assertTrue(d.matches(call("com.google.common.cache.Cache:put(java.lang.Object,java.lang.Object)", 2)));
assertTrue(d.matches(call("cn.hutool.cache.Cache:remove(java.lang.Object)", 3)));
assertFalse(d.matches(call("demo.Cache:getIfPresent(java.lang.Object)", 4)));
assertFalse(new JvmCacheDetector(off, provider("nsf", "this:memberMap")).matches(c));
assertTrue(new JvmCacheDetector(on, provider("nsf", "this:memberMap")).matches(c));
assertFalse(new JvmCacheDetector(on, provider("nov", "temp")).matches(c));
assertFalse(new JvmCacheDetector(on, provider("mas", "1")).matches(c));
assertTrue(new JvmCacheDetector(on, provider("nsf", "demo.Service:memberMap")).matches(c));
assertFalse(new JvmCacheDetector(mapOnly, provider("nsf", "this:set")).matches(c));
assertTrue(new JvmCacheDetector(both, provider("nsf", "this:set")).matches(c));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.39 `resource/JvmCacheNativeProbeTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.JvmCacheNativeProbeTest`
- **类型：** 诊断探针
- **测试目的：** 采集 JVM 缓存原生调用及字段证据，记录采集状态。
- **入口：** `probe`
- **配置参数：** `lineage.cache.jacgDir`、`lineage.cache.probe.result`
- **运行示例：** `mvn -Dtest=JvmCacheNativeProbeTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("JVM CACHE NATIVE PROBE: " + out.toAbsolutePath() + ", failures=" + failures);
```

**维护注意事项：** 检查原生数据、输出文件和错误状态，不把探针成功当作资源识别通过。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.40 `resource/ResourceDetectorIsolationTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.ResourceDetectorIsolationTest`
- **类型：** JUnit 测试
- **测试目的：** 验证同一调用多检测器独立产出、异常隔离及重复注册保护。
- **入口：** `sameCallCanProduceFeignAndTdmqEvidenceIndependently`、`oneDetectorFailureDoesNotSuppressOtherDetectorEvidence`、`duplicateDetectorTypeCannotSilentlyOverrideExistingDetector`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=ResourceDetectorIsolationTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
assertEquals(2, result.evidence.size());
assertTrue(result.evidence.stream().anyMatch(e -> e.resourceType == ResourceType.FEIGN));
assertTrue(result.evidence.stream().anyMatch(e -> e.resourceType == ResourceType.TDMQ));
assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN,
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
assertEquals(1, result.evidence.size());
assertEquals(ResourceType.TDMQ, result.evidence.get(0).resourceType);
assertTrue(result.diagnostics.stream().anyMatch(d -> d.startsWith("JVM_CACHE:DETECTOR_FAILED:")));
assertThrows(IllegalArgumentException.class,
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.41 `resource/ResourceEvidenceOutputContractTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.ResourceEvidenceOutputContractTest`
- **类型：** JUnit 测试
- **测试目的：** 验证资源名称、操作、未解析警告及多候选不误报的输出契约。
- **入口：** `resolvedEvidenceKeepsResourceAndOperationFields`、`unresolvedEvidenceKeepsL1AndDiagnosticWarnings`、`multipleCandidatesDoNotProduceFalseResolvedName`、`crsReadAndWriteOperationsArePreserved`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=ResourceEvidenceOutputContractTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(1, evidence.size());
assertEquals(ResourceType.TDMQ, row.resourceType);
assertEquals("orders-topic", row.resourceName);
assertEquals(ResourceEvidence.ResolveStatus.RESOLVED, row.resourceResolveStatus);
assertEquals("SEND", row.operation);
assertEquals("send", row.originalOperation);
assertEquals("rule-1", row.ruleId);
assertTrue(row.warnings.isEmpty());
assertEquals("INVOLVED", row.getInvolvementStatus());
assertEquals(1, evidence.size());
assertEquals("INVOLVED", row.getInvolvementStatus());
assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED, row.resourceResolveStatus);
assertNull(row.resourceName);
assertEquals("SEND", row.operation);
assertEquals("send", row.originalOperation);
assertTrue(row.warnings.contains("ARG_SOURCE_MISSING:11:1"));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.42 `resource/ResourceFoundationAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.ResourceFoundationAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证资源检测基础结构、L1 涉及状态及 L2 未解析证据。
- **入口：** `acceptance`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=ResourceFoundationAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(2, r.evidence.size());
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, r.involvement.get(ResourceType.TDMQ));
assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED, r.evidence.get(0).resourceResolveStatus);
assertNotEquals(r.evidence.get(0).evidence.callPath, r.evidence.get(1).evidence.callPath);
assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN, r.involvement.get(ResourceType.CRS));
assertEquals(ResourceDetectorRegistry.Involvement.NOT_DETECTED, registry.detect(Collections.singletonList(other), true).involvement.get(ResourceType.TDMQ));
assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN, registry.detect(Collections.singletonList(other), false).involvement.get(ResourceType.TDMQ));
assertThrows(IllegalArgumentException.class, () -> new ResourceRule("bad", ResourceType.TDMQ, "demo.Client", "send", null, "SEND", 0));
assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN, new ResourceDetectorRegistry(Collections.singletonList(broken)).detect(Collections.singletonList(a), true).involvement.get(ResourceType.CRS));
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
assertEquals(1, resolverFailureResult.evidence.size());
assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,
assertTrue(resolverFailureResult.evidence.get(0).warnings.stream()
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.43 `resource/ResourceRuleConfigAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.ResourceRuleConfigAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证项目规则加载、缺失文件、非法类型及参数解析歧义。
- **入口：** `loadsProjectScopedRulesAndMatchesExactSignature`、`missingFileIsEmptyConfig`、`rejectsUnsupportedType`、`ruleDetectorUsesResolverAndKeepsAmbiguousValuesUnresolved`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=ResourceRuleConfigAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(rule.matches(hit)); assertFalse(rule.matches(miss));
@Test void missingFileIsEmptyConfig() throws Exception { Path dir=Files.createTempDirectory("lineage-rules-empty-"); try { assertTrue(new ResourceRuleConfigLoader().load(dir.toString()).rules.isEmpty()); } finally { Files.deleteIfExists(dir); } }
try { Files.write(dir.resolve(ResourceRuleConfigLoader.FILE_NAME),"{\"rules\":[{\"id\":\"bad\",\"type\":\"FEIGN\",\"owner\":\"demo.Client\",\"method\":\"send\",\"operation\":\"SEND\"}]}".getBytes("UTF-8")); assertThrows(IllegalArgumentException.class,()->new ResourceRuleConfigLoader().load(dir.toString())); }
assertEquals(ResourceEvidence.ResolveStatus.RESOLVED,evidence.resourceResolveStatus);
assertEquals("orders",evidence.resourceName);
assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,ambiguous.detect(call).get(0).resourceResolveStatus);
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.44 `resource/ResourceRuleOverloadMatchingTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.ResourceRuleOverloadMatchingTest`
- **类型：** JUnit 测试
- **测试目的：** 验证完整签名仅命中指定重载、类名方法名匹配全部重载及类型不一致拒绝。
- **入口：** `fullSignatureMatchesOnlyTheConfiguredOverload`、`classMethodMatchesEveryOverloadOnTheConfiguredClass`、`fullSignatureDoesNotMatchWhenParameterTypesDiffer`、`classMethodMatchingCanBeUsedByDetectorForBothOverloads`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=ResourceRuleOverloadMatchingTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(rule.matches(call(SEND_ONE_ARG, 1)));
assertFalse(rule.matches(call(SEND_TWO_ARGS, 2)),
assertFalse(rule.matches(call("demo.other.TdmqClient:send(java.lang.String)", 3)),
assertTrue(rule.matches(call(SEND_ONE_ARG, 1)));
assertTrue(rule.matches(call(SEND_TWO_ARGS, 2)),
assertFalse(rule.matches(call("demo.other.TdmqClient:send(java.lang.String)", 3)),
assertFalse(rule.matches(call(OWNER + ":sendAsync(java.lang.String)", 4)),
assertFalse(rule.matches(call(OWNER + ":send(java.lang.Object)", 1)));
assertFalse(rule.matches(call(OWNER + ":send(java.lang.String,int)", 2)));
assertTrue(detector.matches(call(SEND_ONE_ARG, 1)));
assertTrue(detector.matches(call(SEND_TWO_ARGS, 2)));
assertFalse(detector.matches(call("demo.other.TdmqClient:send(java.lang.String)", 3)));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.45 `resource/TdmqNativeProbeTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.resource.TdmqNativeProbeTest`
- **类型：** 诊断探针
- **测试目的：** 采集两个项目的 TDMQ 原生调用数据。
- **入口：** `probe`
- **配置参数：** `lineage.tdmq.probe.dirA`、`lineage.tdmq.probe.dirB`、`lineage.tdmq.probe.result`
- **运行示例：** `mvn -Dtest=TdmqNativeProbeTest test`（按需补充上述参数）。

**源码执行/输出线索：**

```java
new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
System.out.println("TDMQ native probe: " + out.toAbsolutePath());
```

**维护注意事项：** 检查原生数据、输出文件和错误状态，不把探针成功当作资源识别通过。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.46 `ResourceDirectCallIntegrationTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.ResourceDirectCallIntegrationTest`
- **类型：** JUnit 测试
- **测试目的：** 验证直接库调用的业务调用者、路径前缀、深度边界及不同路径去重。
- **入口：** `directLibraryCallKeepsBusinessCallerAndExtendsVerifiedPath`、`nestedDirectLibraryCallPreservesBusinessPathPrefix`、`directCallRespectsDepthBoundary`、`sameCallIdOnDifferentPathsIsNotDuplicate`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=ResourceDirectCallIntegrationTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(ResourceCall.Direction.DOWNSTREAM, call.direction);
assertEquals(row.getCallerFullMethod(), call.callerMethod);
assertEquals(row.getCalleeFullMethod(), call.calleeMethod);
assertEquals(510, call.callId);
assertEquals(25, call.lineNumber);
assertEquals(Collections.singletonList(510), call.callPath);
assertEquals(Arrays.asList(101, 205, 900), call.callPath);
assertTrue(ResourceLineageIntegration.canAppendDirectCall(Collections.emptyList(), 1));
assertFalse(ResourceLineageIntegration.canAppendDirectCall(Collections.singletonList(254), 1));
assertTrue(ResourceLineageIntegration.canAppendDirectCall(Collections.singletonList(254), 2));
assertFalse(ResourceLineageIntegration.canAppendDirectCall(Arrays.asList(254, 256), 2));
assertFalse(ResourceLineageIntegration.canAppendDirectCall(null, 2));
assertTrue(paths.add(ResourceLineageIntegration.createDirectResourceCall(row, Arrays.asList(101, 205)).callPath));
assertTrue(paths.add(ResourceLineageIntegration.createDirectResourceCall(row, Arrays.asList(102, 205)).callPath));
assertFalse(paths.add(ResourceLineageIntegration.createDirectResourceCall(row, Arrays.asList(101, 205)).callPath));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.47 `ResourceProjectConfigIsolationTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.ResourceProjectConfigIsolationTest`
- **类型：** JUnit 测试
- **测试目的：** 验证项目模板规则隔离、十项目并发重载及错误配置边界。
- **入口：** `bothTemplatesUseOnlyTheirOwnProject`、`tenProjectsConcurrentAndReload`、`malformedRulesAreContainedAtIntegrationBoundary`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=ResourceProjectConfigIsolationTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(expected, rule(p));
assertEquals(expected, rule(dir));
assertTrue(new ResourceRuleConfigLoader().load(a.resolve("templates/default_template_4ee").toString()).rules.isEmpty());
assertEquals("b", rule(b));
for (int i = 0; i < 10; i++) assertEquals("r" + i, results.get(i).get(10, TimeUnit.SECONDS));
assertEquals("updated", rule(projects.get(0)));
assertEquals("r1", rule(projects.get(1)));
assertTrue(ResourceLineageIntegration.loadProjectRules(a.resolve("templates/default_template_4er").toString(), diagnostics).rules.isEmpty());
assertTrue(diagnostics.stream().anyMatch(s -> s.startsWith("RESOURCE_RULE_CONFIG_ERROR:")));
assertEquals("b", rule(b));
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.48 `ResourceRuleConfigFailureIsolationTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.ResourceRuleConfigFailureIsolationTest`
- **类型：** JUnit 测试
- **测试目的：** 验证错误自定义规则不影响内置检测器。
- **入口：** `malformedCustomRulesDoNotDisableBuiltinDetectors`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=ResourceRuleConfigFailureIsolationTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertTrue(config.rules.isEmpty());
assertTrue(diagnostics.stream().anyMatch(x -> x.startsWith("RESOURCE_RULE_CONFIG_ERROR:")));
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, result.involvement.get(ResourceType.FEIGN));
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, result.involvement.get(ResourceType.JVM_CACHE));
assertEquals(2, result.evidence.size());
assertEquals("UNKNOWN", result.involvement.get(ResourceType.TDMQ).name());
assertEquals("UNKNOWN", result.involvement.get(ResourceType.CRS).name());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.49 `ResourceRuleIntegrationAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.ResourceRuleIntegrationAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证真实项目规则命中、Topic/Key、动态参数、调用路径及项目隔离。
- **入口：** `acceptance`
- **配置参数：** `lineage.rules.projectA`、`lineage.rules.projectB`、`lineage.jdbc.demoJar`、`lineage.rules.result`
- **运行示例：** `mvn -Dtest=ResourceRuleIntegrationAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertEquals(hit ? "INVOLVED" : "NOT_DETECTED",m.path("involvement").path(type).asText(),m.toString());
assertEquals(root.resolve("lineage-resource-rules.json").toRealPath(),Paths.get(d.asText().substring("RESOURCE_RULE_CONFIG_PATH:".length())).toRealPath()); loaded = true;
assertTrue(loaded,"Missing config path diagnostic");
assertTrue(hit,"Unexpected resource evidence");
assertTrue(e.at("/evidence/calleeMethod").asText().startsWith("demo.lineage.tdmq."+side+"."));
assertEquals(n==4 ? "UNRESOLVED" : "RESOLVED",e.path("resourceResolveStatus").asText(),e.toString());
assertFalse(warning.asText().startsWith("INVALID_SOURCE_CALL:"), e.toString());
assertFalse(warning.asText().startsWith("INVALID_RETURN_CALL:"), e.toString());
assertTrue(e.path("resourceName").isNull());
assertTrue(rootArgument, "Expected unresolved root argument: " + e);
else assertEquals(side+(n==5?".async":n==6?".impl":n==7?".returned":n>=8?":key":".orders"),e.path("resourceName").asText());
assertTrue(path.isArray() && path.size()>0 && path.size()<=depth);
assertEquals(e.at("/evidence/callId").asInt(),path.get(path.size()-1).asInt());
assertTrue(e.at("/evidence/callId").asInt()>0);
assertEquals(2,path.size());
assertFalse(e.at("/evidence/calleeMethod").asText().contains("Impl:"),
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.50 `ServiceResourcesIntegrationAcceptanceTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.ServiceResourcesIntegrationAcceptanceTest`
- **类型：** JUnit 测试
- **测试目的：** 验证资源目录、客户化 Feign、混合 SQL 及无效目录降级。
- **入口：** `acceptance`
- **配置参数：** `lineage.upDir`、`lineage.downDir`、`lineage.jdbc.demoJar`、`lineage.overload.demoRoot`、`lineage.resources.result`
- **运行示例：** `mvn -Dtest=ServiceResourcesIntegrationAcceptanceTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
check(degraded, 8);
assertEquals("INVALID", degraded.at("/resourcesLocation/status").asText()); // R14
assertEquals(1, added.size());
assertEquals(1, ea.size());
assertEquals("SUCCESS", r.path("status").asText());
assertEquals(2, r.path("methodResults").size());
assertEquals(1, r.path("propertyResolverInitializations").asInt());
assertEquals("BOOTSTRAP", r.at("/resourcesLocation/locationMode").asText());
assertEquals("RESOLVED", lineage.at("/resourcesLocation/status").asText());
assertTrue(lineage.at("/impactSummary/middleware/evidence/0/detail/feignMetadata/enterprise/callerEnterprise").asBoolean());
assertTrue(failures.isEmpty(), failures.toString());
assertEquals(hit ? "INVOLVED" : "NOT_DETECTED", m.at("/involvement/FEIGN").asText(), m.toString());
assertEquals(hit ? 1 : 0, e.size());
assertEquals("NOT_DETECTED", m.at("/involvement/TDMQ").asText());
assertEquals(i == 4 ? "UNRESOLVED" : "RESOLVED", d.path("resourceResolveStatus").asText());
if (i != 4) assertEquals("user-service", d.path("resourceName").asText());
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.51 `sql/DynamicV042Smoke.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.sql.DynamicV042Smoke`
- **类型：** 独立 main 测试
- **测试目的：** 验证动态 SQL if、choose、foreach 及失败回退。
- **入口：** `main`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。

**源码关键检查（原文摘录，长行截断）：**

```java
check(r.size() == 1 && r.get(0).status == SqlParseStatus.SUCCESS && r.get(0).sql.contains("c19") && r.get(0).originalSql.contains("<if"), "20 if");
check(r.size() == 2 && m.get("statementId").equals("demo.Mapper.find") && ((Map<?, ?>) m.get("tables")).size() == 2, "choose");
check(r.size() == 1 && r.get(0).status == SqlParseStatus.SUCCESS && r.get(0).originalSql.contains("<foreach"), "foreach");
check(r.stream().anyMatch(x -> x.status == SqlParseStatus.FAILED) && r.stream().anyMatch(x -> x.status == SqlParseStatus.SUCCESS), "fallback");
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.52 `sql/MapperScannerSmoke.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.sql.MapperScannerSmoke`
- **类型：** 独立 main 测试
- **测试目的：** 验证 Mapper XML 扫描及外部 DTD 处理。
- **入口：** `main`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。

**源码执行/输出线索：**

```java
z.write(data[i]);
Files.write(p, zip(new String[]{"BOOT-INF/classes/mapper/a.xml", "BOOT-INF/lib/business.jar", "other.xml"}, new byte[][]{xml, inner, "<other/>".getBytes(StandardCharsets.UTF_8)}));
MapperScanResult r = new MapperXmlScanner((in, path, d) -> Collections.singletonMap("demo.Mapper:update", Collections.singletonList(new DruidSqlDialectParser().parse("UPDATE app.users SET id=1", d))), n -> true).scan(p, SqlDialect.GAUSS);
System.out.println("PASS archives=" + r.archives + " mapper=" + r.mapperFiles + " sql=" + r.sqlCount + " duplicate warning=" + r.warnings);
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.53 `sql/MapperSqlIndexTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.sql.MapperSqlIndexTest`
- **类型：** JUnit 测试
- **测试目的：** 验证指定 JAR 中 Mapper 方法 SQL 索引命中。
- **入口：** `scanJar`
- **配置参数：** `lineage.jar`、`lineage.mapper`、`lineage.mapper.method`、`lineage.nested.prefix`、`lineage.sql.dialect`
- **运行示例：** `mvn -Dtest=MapperSqlIndexTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
org.junit.jupiter.api.Assumptions.assumeTrue(jar != null, "Set lineage.jar");
assertFalse(hits.isEmpty(), "Mapper SQL not found; inspect keys/warnings");
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。 本类涉及外部参数，运行前核对 JAR、项目目录及分析数据是否属于同一批次。

### 3.54 `sql/SqlDialectRegression.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.sql.SqlDialectRegression`
- **类型：** 独立 main 测试
- **测试目的：** 验证多方言 CRUD、JOIN、子查询、CTE、MERGE 等表操作解析。
- **入口：** `main`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。

**源码执行/输出线索：**

```java
SqlLineageResult r = p.parse(c[1], SqlDialect.GAUSS);
System.out.println(c[0] + " " + ok + " " + r.status + " " + r.pairs() + " " + r.warnings);
SqlLineageResult m = p.parse("UPDATE user_role_relation SET DELETED=1 WHERE USER_ID=1", SqlDialect.MYSQL);
System.out.println("MATCH=" + pass + "/17");
SqlLineageResult d = p.parse("SELECT * FROM ${tableName} WHERE id=#{id}", SqlDialect.GAUSS);
System.out.println("dynamic " + d.status + " " + d.warnings);
SqlLineageResult n = p.parse("INSERT INTO app.users(id) VALUES (1) ON CONFLICT (id) DO NOTHING", SqlDialect.GAUSS);
System.out.println("doNothing OK");
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.55 `sql/SqlDialectRegressionTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.sql.SqlDialectRegressionTest`
- **类型：** JUnit 测试
- **测试目的：** JUnit 包装 SQL 方言回归入口。
- **入口：** `regression`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=SqlDialectRegressionTest test`（按需补充上述参数）。

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.56 `SqlDialectParseTest.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.SqlDialectParseTest`
- **类型：** JUnit 测试
- **测试目的：** 对比方言解析结果并观察原作者 XML 归一化及兼容性差异。
- **入口：** `testDialect`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。
- **运行示例：** `mvn -Dtest=SqlDialectParseTest test`（按需补充上述参数）。

**源码关键检查（原文摘录，长行截断）：**

```java
assertNotNull(in, name);
assertNotNull(info, name);
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

### 3.57 `SqlV04Smoke.java`

- **完整类名：** `com.github.adrninistrator.jacgserver.lineage.SqlV04Smoke`
- **类型：** 独立 main 测试
- **测试目的：** 验证 MyBatis 注解 SQL 提取等基础 SQL 扩展能力。
- **入口：** `main`
- **配置参数：** 本文件未直接出现 lineage.* 参数字面量；仍可能通过辅助类读取。

**源码执行/输出线索：**

```java
r = new DruidSqlDialectParser().parse(sql, d);
System.out.println(d + " annotation / CALL / unresolved PASS");
```

**维护注意事项：** 保持断言的业务语义；失败时先核对输入、分析批次和预期，再定位实现，不直接放宽断言。

## 4. 回归顺序建议

先执行不依赖外部数据的断言测试，再执行配置、规则、SQL 和调用点专项；准备匹配的 JACG 数据后执行集成验收，失败时用对应 Probe 定位。最后使用 Demo 的 test-readme.md 验证实际页面。本文不替代页面测试，也不证明所有测试已通过。