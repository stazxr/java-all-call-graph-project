# lineage-test.md — Server 血缘测试与回归维护手册

> 更新基线：`V0.8.0-release-source.zip`。本次核对 lineage 包内 90 个生产 Java 文件、102 个测试目录 Java 文件。原章节保留为历史参考，新增章节及当前源码清单优先；不代表本地部署版本或测试执行结果。

## 1. 范围与运行说明

源码：`java-all-call-graph-server.zip`。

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
## 5. 当前版本测试目录完整清单与执行入口

以下依据发布候选包重新提取；旧章节的断言与资源名称可能过期，执行以当前 Java 源码为准。参数仅列本类直接出现的字面量，辅助类可能另有要求。

### `ApiHttpMethodsTest.java`

- 入口：mappings。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ApiHttpMethodsTest`，按方法运行；Maven：`mvn -Dtest=ApiHttpMethodsTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(Collections.singleton(verb.toUpperCase(Locale.ROOT)), ApiHttpMethods.resolve(Collections.singletonMap(ApiHttpMethods.PREFIX + verb + "Mapping", Collections.emptyMap()), Collections.emptyMap()));
assertEquals(Collections.singleton("ANY"), ApiHttpMethods.resolve(Collections.singletonMap(ApiHttpMethods.PREFIX + "RequestMapping", Collections.emptyMap()), Collections.emptyMap()));
assertEquals(Collections.singleton("UNKNOWN"), ApiHttpMethods.resolve(Collections.emptyMap(), Collections.emptyMap()));
assertEquals(new TreeSet<>(Arrays.asList("GET", "POST", "HEAD")), methods);
assertEquals(3, ApiHttpMethods.endpoints(Arrays.asList("/same", "/same"), methods).size());
```

### `DatabaseResourcesTest.java`

- 入口：preservesSameNameAndOperations、empty。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `DatabaseResourcesTest`，按方法运行；Maven：`mvn -Dtest=DatabaseResourcesTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(2, rows.size());
assertEquals("DATABASE", rows.get(0).get("resourceType"));
assertEquals("TABLE", rows.get(0).get("resourceSubtype"));
assertEquals("PROCEDURE", rows.get(1).get("resourceSubtype"));
assertEquals("schema.same", rows.get(1).get("resourceName"));
assertEquals(Arrays.asList("SELECT", "UPDATE"), rows.get(0).get("operations"));
assertEquals(Collections.singletonList("CALL"), rows.get(1).get("operations"));
assertEquals(2, table.size());
```

### `EnterpriseFeignAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.upDir`、`lineage.downDir`、`lineage.jdbc.demoJar`、`lineage.overload.demoRoot`、`lineage.feign.enterprise.result`。
- IDEA：打开 `EnterpriseFeignAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=EnterpriseFeignAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(i == 7 ? "NOT_DETECTED" : "INVOLVED", mid.at("/involvement/FEIGN").asText());
assertEquals(1, mid.path("evidence").size());
assertTrue(m.path("callerEnterprise").asBoolean());
assertEquals("SAME_COMPONENT", m.path("componentRelation").asText());
assertEquals("QUERY_USER", m.path("targetApiCode").asText());
assertEquals("GWG", m.path("gatewayMarker").asText());
assertEquals("CROSS_COMPONENT", m.path("componentRelation").asText());
assertEquals("/gateway/user-ctx/v1/user/query", m.at("/resolvedPaths/0").asText());
```

### `FeignIntegrationAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.upDir`、`lineage.downDir`、`lineage.jdbc.demoJar`、`lineage.overload.demoRoot`、`lineage.feign.integration.result`。
- IDEA：打开 `FeignIntegrationAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=FeignIntegrationAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(1, added.size());
assertEquals("SUCCESS", r.path("status").asText());
assertEquals(1, r.path("methodResults").size());
assertEquals(1, r.at("/impactSummary/middlewareResults").size());
assertEquals(MIX, r.at("/impactSummary/middlewareResults/0/queryTarget").asText());
assertTrue(failures.isEmpty(), failures.toString());
assertEquals(hit ? "INVOLVED" : "NOT_DETECTED", m.at("/involvement/FEIGN").asText(), m.toString());
assertEquals(hit ? 1 : 0, e.size());
```

### `LineageAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.jar`、`lineage.upDir`、`lineage.downDir`、`lineage.case`、`lineage.cases`。
- IDEA：打开 `LineageAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=LineageAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertFalse(report.isEmpty(), "No matching cases");
assertEquals(0, failures, "See " + out.resolve("report.json"));
```

### `LineageEngineTest.java`

- 入口：demo。
- 参数线索：`lineage.upDir`、`lineage.downDir`、`lineage.method`。
- IDEA：打开 `LineageEngineTest`，按方法运行；Maven：`mvn -Dtest=LineageEngineTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(Files.isDirectory(Paths.get(up)));
assertTrue(Files.isDirectory(Paths.get(down)));
assertEquals(1, candidates.size(), "请选择完整方法签名");
assertFalse(((List<?>) ((Map<?, ?>) result.get("upstream")).get("nodes")).isEmpty());
assertFalse(((List<?>) ((Map<?, ?>) result.get("downstream")).get("nodes")).isEmpty());
```

### `LineageImpactSmoke.java`

- 入口：main（独立运行）。
- 参数线索：无直接 lineage.* 字面量。

### `LineageIntegrationTest.java`

- 入口：integration。
- 参数线索：`lineage.jar`、`lineage.upDir`、`lineage.downDir`、`lineage.method`、`lineage.nested.prefix`、`lineage.sql.dialect`。
- IDEA：打开 `LineageIntegrationTest`，按方法运行；Maven：`mvn -Dtest=LineageIntegrationTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(((Collection<?>) summary.get("apis")).containsAll(Arrays.asList("/api/users/addUser", "/api/users/editUser", "/api/users/deleteUser")));
assertTrue(((List<?>) summary.get("tables")).stream().anyMatch(t -> "user_role_relation".equals(((Map<?, ?>) t).get("tableName")) && ((Collection<?>) ((Map<?, ?>) t).get("operations")).containsAll(Arrays.asList("UPDATE", "DELETE"))));
assertTrue(((List<?>) summary.get("unresolvedResources")).stream().anyMatch(t -> "MYBATIS_PLUS".equals(((Map<?, ?>) t).get("type"))));
```

### `LiteFlowBuildLifecycleTest.java`

- 入口：disabledAndInvalidNeverBuild、successAndPartial、failureAndStaleBuildNeverReturnIndex。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowBuildLifecycleTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowBuildLifecycleTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNull(r.index);
assertEquals(json.equals("bad") ? LiteFlowBuildLifecycle.Status.INVALID : LiteFlowBuildLifecycle.Status.DISABLED, r.status);
assertSame(i, r.index);
assertEquals(LiteFlowBuildLifecycle.Status.SUCCESS, r.status);
assertEquals(LiteFlowBuildLifecycle.Status.PARTIAL, r.status);
assertTrue(r.diagnostics.contains("NO_RESOLVED_ENTRY"));
assertEquals(LiteFlowBuildLifecycle.Status.FAILED, r.status);
assertNull(r.index);
```

### `LiteFlowFrameworkSplicePocTest.java`

- 入口：spliceRealRunnerFragments、nativeResourceAndApiBaseline。
- 参数线索：`lineage.splicePoc`、`lineage.downDir`、`lineage.upDir`、`lineage.jar`。
- IDEA：打开 `LiteFlowFrameworkSplicePocTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowFrameworkSplicePocTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertFalse(paths.isEmpty());
assertTrue(p.size() - 1 <= depth);
assertEquals(1, p.stream().filter(s -> s.chain != null).count());
assertNull(s.row);
assertNotNull(s.row.getActualMethodHash());
assertNotNull(s.row.getMethodCallId());
assertEquals(p.get(i - 1).row.getMethodCallLevel() + 1, s.row.getMethodCallLevel());
assertEquals(1, graphs.size(), root);
```

### `LiteFlowFullResourceDemoTest.java`

- 入口：fullResources。
- 参数线索：`lineage.liteflowFullResourceDemo`、`lineage.upDir`、`lineage.downDir`、`lineage.jar`、`lineage.resourcesDir`、`lineage.feignClient.order.name`、`lineage.liteflow.result`。
- IDEA：打开 `LiteFlowFullResourceDemoTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowFullResourceDemoTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNull(edge.get("callId"));
assertNotNull(resourcesArg, "Set -Dlineage.resourcesDir to the Demo bootstrap src/main/resources directory");
assertFalse(resourcesArg.trim().isEmpty(), "lineage.resourcesDir must not be empty");
assertTrue(Files.isDirectory(resources), "Invalid resources directory: " + resources);
assertEquals(6, scan.chains.size());
assertEquals("RESOLVED", context.resourcesLocation.status.name());
assertTrue(context.properties.getLoadedFileCount() > 0, "No configuration files loaded");
assertTrue(context.properties.getDiagnostics().isEmpty(), context.properties.getDiagnostics().toString());
```

### `LiteFlowHttpQueryTest.java`

- 入口：timingDistinguishesFallbackAndDisabled、disabledAndInvalidNeverAcquire、fusedAndNativeWithoutBoundary、failureAndStaleAndTraversalDiagnosticsFallback、nativeFailurePropagates。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowHttpQueryTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowHttpQueryTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(true, timing.get("fusedAttempted"));
assertEquals(true, timing.get("nativeAttempted"));
assertTrue(((Number) timing.get(key)).longValue() >= 0);
assertEquals(false, timing.get("fusedAttempted"));
assertEquals(true, timing.get("nativeAttempted"));
assertEquals("LF05-04B-FIX-v4", field(result, "indexVersion"));
assertEquals("NATIVE", field(result, "queryMode"));
assertEquals(config.status.name(), field(result, "status"));
```

### `LiteFlowOrchestrationTest.java`

- 入口：preservesNestedOrderAndRepeatedReferences。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowOrchestrationTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowOrchestrationTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(1, output.size());
assertEquals("THEN", root.get("value"));
assertEquals("WHEN", parallel.get("value"));
assertEquals(first.get("target"), repeated.get("target"));
assertNotEquals(first.get("position"), repeated.get("position"));
assertEquals("CHAIN_REF", ((Map<?, ?>) children.get(2)).get("referenceKind"));
assertEquals(output, LiteFlowOrchestration.forQuery(index, graph));
assertEquals("THEN", ((Map<?, ?>) LiteFlowOrchestration.forQuery(index, graph).get(0).get("root")).get("value"));
```

### `LiteFlowRegressionDemoTest.java`

- 入口：regression。
- 参数线索：`lineage.liteflowRegressionDemo`、`lineage.upDir`、`lineage.downDir`、`lineage.jar`、`lineage.resourcesDir`、`lineage.feignClient.order.name`。
- IDEA：打开 `LiteFlowRegressionDemoTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowRegressionDemoTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNull(edge.get("callId"));
assertTrue(level >= 0 && level <= depth, direction + " depth " + level);
assertNull(levels.put(n.path("id").asText(), level));
assertTrue(levels.containsKey(from) && levels.containsKey(to));
assertEquals(1, direction.equals("upstream") ? levels.get(from) - levels.get(to) : levels.get(to) - levels.get(from));
assertTrue(e.path("callId").isMissingNode() || e.path("callId").isNull());
assertTrue(levels.containsKey(current));
if (previous != null) assertTrue(links.contains(previous + "|" + current), "broken path");
```

### `LiteFlowResourceGraphTest.java`

- 入口：sharedActionKeepsDistinctBranches。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowResourceGraphTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowResourceGraphTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(warnings.isEmpty());
assertEquals(7, LineageImpactAssembler.rows(graph, "nodes").size());
assertEquals(2, LineageImpactAssembler.rows(graph, "paths").size());
assertEquals(4, LineageImpactAssembler.rows(graph, "edges").stream().filter(NativeResourceContext::isBoundary).count());
assertEquals(2, LineageImpactAssembler.rows(graph, "edges").stream().filter(e -> Objects.equals(42, e.get("callId"))).count());
```

### `LiteFlowResourceParityDemoTest.java`

- 入口：regression。
- 参数线索：`lineage.liteflowResourceParityDemo`、`lineage.upDir`、`lineage.downDir`、`lineage.jar`、`lineage.resourcesDir`、`lineage.feignClient.order.name`。
- IDEA：打开 `LiteFlowResourceParityDemoTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowResourceParityDemoTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNull(edge.get("callId"));
assertTrue(level >= 0 && level <= depth, direction + " depth " + level);
assertNull(levels.put(n.path("id").asText(), level));
assertTrue(levels.containsKey(from) && levels.containsKey(to));
assertEquals(1, direction.equals("upstream") ? levels.get(from) - levels.get(to) : levels.get(to) - levels.get(from));
assertTrue(e.path("callId").isMissingNode() || e.path("callId").isNull());
assertTrue(levels.containsKey(current));
if (previous != null) assertTrue(links.contains(previous + "|" + current), "broken path");
```

### `LiteFlowRunnerBatchPocTest.java`

- 入口：compareBatchAndSingle。
- 参数线索：`lineage.batchPoc`、`lineage.upDir`、`lineage.downDir`。
- IDEA：打开 `LiteFlowRunnerBatchPocTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowRunnerBatchPocTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(1, one.size(), root);
assertTrue(one.values().iterator().next().size() > 1, "No non-root calls: " + root);
for (String key : one.keySet()) assertFalse(singles.containsKey(key), key);
assertEquals(singles, batch, "up=" + up + ", depth=" + depth);
assertTrue(r.run(), "up Runner failed");
assertTrue(r.run(), "down Runner failed");
```

### `LiteFlowServiceDemoTest.java`

- 入口：serviceQuery。
- 参数线索：`lineage.liteflowServiceDemo`、`lineage.upDir`、`lineage.downDir`、`lineage.jar`。
- IDEA：打开 `LiteFlowServiceDemoTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowServiceDemoTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNull(edge.get("callId"));
assertEquals(6, scan.chains.size());
assertFalse(hasBoundary(plain, "downstream"));
assertTrue(hasBoundary(forward, "downstream"));
assertTrue(nodes(forward, "downstream").stream().anyMatch(n -> "chain:lfDirect".equals(n.get("method"))));
assertTrue(hasBoundary(reverse, "upstream"));
assertTrue(nodes(reverse, "upstream").stream().anyMatch(n -> direct.equals(n.get("method")) && ((List<?>) n.get("types")).contains("API")));
assertFalse(hasBoundary(service.query(context, sig, 15, index), "downstream"), name);
```

### `LiteFlowSnapshotManagerTest.java`

- 入口：versionUpgradeRebuildsInsteadOfRestoringOldDiagnostics、buildRestoreInvalidateAndDelete。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowSnapshotManagerTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowSnapshotManagerTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("BUILD", manager.ensure("p", "b", "LF05-04B-v3", cfg, () -> old, () -> null).source);
assertEquals("BUILD", result.source);
assertTrue(result.build.diagnostics.isEmpty());
assertFalse(repo.load("p", "b", "LF05-04B-v3").isPresent());
assertEquals("MEMORY", restarted.ensure("p", "b", LiteFlowIndexVersion.VALUE, cfg, () -> {
assertEquals("DATABASE", new LiteFlowSnapshotManager(new LiteFlowIndexRepository(ds)).ensure("p", "b", LiteFlowIndexVersion.VALUE, cfg, () -> {
assertTrue(cfg.enabled);
assertEquals("BUILD", manager.ensure("p", "b", "f", cfg, builder, () -> null).source);
```

### `MixedLineageAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.upDir`、`lineage.downDir`、`lineage.jdbc.demoJar`、`lineage.mixed.result`。
- IDEA：打开 `MixedLineageAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=MixedLineageAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(tables.add(name), "duplicate table " + name);
assertEquals(new TreeSet<>(Arrays.asList(expected)), actual);
assertFalse(hasJdbcDiagnostic(s), s.toString());
assertEquals(2, evidence(s, "JDBC").size());
assertEquals(2, evidence(s, "MYBATIS").size());
assertTrue(evidence(s, "MYBATIS").stream().anyMatch(e -> e.path("source").asText().equals("MAPPER_XML")));
assertTrue(evidence(s, "MYBATIS").stream().anyMatch(e -> e.path("source").asText().equals("MAPPER_ANNOTATION")));
assertEquals(2, e.size());
```

### `MybatisXmlParserTest.java`

- 入口：testParseXml。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `MybatisXmlParserTest`，按方法运行；Maven：`mvn -Dtest=MybatisXmlParserTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(in, resource);
assertNotNull(info, resource);
assertNotNull(info.getStatementMap());
assertTrue(info.getStatementMap().containsKey(id), "Missing " + id);
assertFalse(info.getStatementMap().get(id).getFullSqlList().isEmpty(), id);
```

### `NativeResourceContextTest.java`

- 入口：isolatesBoundaryAndDepth、graphBoundaryContract、ordinaryPath。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `NativeResourceContextTest`，按方法运行；Maven：`mvn -Dtest=NativeResourceContextTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(Arrays.asList(101, 102), before.callPath);
assertEquals("action", service.rootHash);
assertEquals(Collections.singletonList(201), service.callPath);
assertEquals(6, service.level);
assertFalse(service.canAppend(6));
assertTrue(service.canAppend(7));
assertFalse(chain.canAppend(50));
assertThrows(IllegalArgumentException.class, () -> chain.append(1));
```

### `QueryLookupCacheTest.java`

- 入口：cachesValuesAndNullButNotExceptions。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `QueryLookupCacheTest`，按方法运行；Maven：`mvn -Dtest=QueryLookupCacheTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("value", cache.get("a", k -> { loads.incrementAndGet(); return "value"; }));
assertEquals("value", cache.get("a", k -> { fail("duplicate lookup"); return null; }));
assertNull(cache.get("b", k -> { loads.incrementAndGet(); return null; }));
assertNull(cache.get("b", k -> { fail("duplicate null lookup"); return null; }));
assertEquals(2, loads.get());
assertThrows(IllegalStateException.class, () -> cache.get("c", k -> { throw new IllegalStateException(); }));
assertEquals("retry", cache.get("c", k -> "retry"));
assertEquals("new request", new QueryLookupCache<String, String>().get("a", k -> "new request"));
```

### `ResourceDirectCallIntegrationTest.java`

- 入口：directLibraryCallKeepsBusinessCallerAndExtendsVerifiedPath、nestedDirectLibraryCallPreservesBusinessPathPrefix、directCallRespectsDepthBoundary、sameCallIdOnDifferentPathsIsNotDuplicate。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceDirectCallIntegrationTest`，按方法运行；Maven：`mvn -Dtest=ResourceDirectCallIntegrationTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(ResourceCall.Direction.DOWNSTREAM, call.direction);
assertEquals(row.getCallerFullMethod(), call.callerMethod);
assertEquals(row.getCalleeFullMethod(), call.calleeMethod);
assertEquals(510, call.callId);
assertEquals(25, call.lineNumber);
assertEquals(Collections.singletonList(510), call.callPath);
assertEquals(Arrays.asList(101, 205, 900), call.callPath);
assertTrue(ResourceLineageIntegration.canAppendDirectCall(Collections.emptyList(), 1));
```

### `ResourceProjectConfigIsolationTest.java`

- 入口：bothTemplatesUseOnlyTheirOwnProject、tenProjectsConcurrentAndReload、malformedRulesAreContainedAtIntegrationBoundary。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceProjectConfigIsolationTest`，按方法运行；Maven：`mvn -Dtest=ResourceProjectConfigIsolationTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(expected, rule(p));
assertEquals(expected, rule(dir));
assertTrue(new ResourceRuleConfigLoader().load(a.resolve("templates/default_template_4ee").toString()).rules.isEmpty());
assertEquals("b", rule(b));
for (int i = 0; i < 10; i++) assertEquals("r" + i, results.get(i).get(10, TimeUnit.SECONDS));
assertEquals("updated", rule(projects.get(0)));
assertEquals("r1", rule(projects.get(1)));
assertTrue(ResourceLineageIntegration.loadProjectRules(a.resolve("templates/default_template_4er").toString(), diagnostics).rules.isEmpty());
```

### `ResourceRuleConfigFailureIsolationTest.java`

- 入口：malformedCustomRulesDoNotDisableBuiltinDetectors。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceRuleConfigFailureIsolationTest`，按方法运行；Maven：`mvn -Dtest=ResourceRuleConfigFailureIsolationTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(config.rules.isEmpty());
assertTrue(diagnostics.stream().anyMatch(x -> x.startsWith("RESOURCE_RULE_CONFIG_ERROR:")));
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, result.involvement.get(ResourceType.FEIGN));
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, result.involvement.get(ResourceType.JVM_CACHE));
assertEquals(2, result.evidence.size());
assertEquals("UNKNOWN", result.involvement.get(ResourceType.MQ).name());
assertEquals("UNKNOWN", result.involvement.get(ResourceType.REDIS).name());
```

### `ResourceRuleIntegrationAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.rules.projectA`、`lineage.rules.projectB`、`lineage.jdbc.demoJar`、`lineage.rules.result`。
- IDEA：打开 `ResourceRuleIntegrationAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=ResourceRuleIntegrationAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(hit ? "INVOLVED" : "NOT_DETECTED",m.path("involvement").path(type).asText(),m.toString());
assertEquals(root.resolve("lineage-resource-rules.json").toRealPath(),Paths.get(d.asText().substring("RESOURCE_RULE_CONFIG_PATH:".length())).toRealPath()); loaded = true;
assertTrue(loaded,"Missing config path diagnostic");
assertTrue(hit,"Unexpected resource evidence");
assertTrue(e.at("/evidence/calleeMethod").asText().startsWith("demo.lineage.tdmq."+side+"."));
assertEquals(n==4 ? "UNRESOLVED" : "RESOLVED",e.path("resourceResolveStatus").asText(),e.toString());
assertFalse(warning.asText().startsWith("INVALID_SOURCE_CALL:"), e.toString());
assertFalse(warning.asText().startsWith("INVALID_RETURN_CALL:"), e.toString());
```

### `ServiceResourcesIntegrationAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.upDir`、`lineage.downDir`、`lineage.jdbc.demoJar`、`lineage.overload.demoRoot`、`lineage.resources.result`。
- IDEA：打开 `ServiceResourcesIntegrationAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=ServiceResourcesIntegrationAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("INVALID", degraded.at("/resourcesLocation/status").asText()); // R14
assertEquals(1, added.size());
assertEquals(1, ea.size());
assertEquals("SUCCESS", r.path("status").asText());
assertEquals(2, r.path("methodResults").size());
assertEquals(1, r.path("propertyResolverInitializations").asInt());
assertEquals("BOOTSTRAP", r.at("/resourcesLocation/locationMode").asText());
assertEquals("RESOLVED", lineage.at("/resourcesLocation/status").asText());
```

### `SpringCacheAnnotationEvidenceTest.java`

- 入口：rootClearAndInheritedName、cacheableNames。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `SpringCacheAnnotationEvidenceTest`，按方法运行；Maven：`mvn -Dtest=SpringCacheAnnotationEvidenceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("CLEAR", ev.get("operation"));
assertEquals("lineage-users", ev.get("resourceName"));
assertEquals("RESOLVED", ev.get("resourceResolveStatus"));
assertFalse(((Map<?, ?>) ev.get("evidence")).containsKey("callId"));
assertEquals(2, ev.size());
assertEquals("READ_OR_LOAD", ev.get(0).get("operation"));
```

### `SqlDialectParseTest.java`

- 入口：testDialect。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `SqlDialectParseTest`，按方法运行；Maven：`mvn -Dtest=SqlDialectParseTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(in, name);
assertNotNull(info, name);
```

### `SqlV04Smoke.java`

- 入口：main（独立运行）。
- 参数线索：无直接 lineage.* 字面量。

### `change/BatchImpactAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.overload.demoRoot`、`lineage.batch.result`、`lineage.jar`、`lineage.upDir`、`lineage.downDir`。
- IDEA：打开 `BatchImpactAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=BatchImpactAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(n.isArray(), n.toString());
assertEquals(1, found, marker);
assertEquals(partial ? "PARTIAL" : "SUCCESS", r.path("status").asText());
assertEquals("SUCCESS", r.path("queryStatus").asText());
assertEquals(1, r.path("contextInitializations").asInt());
assertEquals(changed, resolved.path("changedMethods").size());
assertEquals(partial ? 1 : 0, resolved.at("/resolutionStatistics/unresolvedMethods").asInt());
assertEquals(expected.size(), stats.path("uniqueQueryTargets").asInt());
```

### `change/ChangeAnalysisTest.java`

- 入口：locate、integration。
- 参数线索：`lineage.change.type`、`lineage.change.date`、`lineage.change.sourceRoot`、`lineage.change.outputRoot`、`lineage.change.branch`、`lineage.change.version`、`lineage.change.result`。
- IDEA：打开 `ChangeAnalysisTest`，按方法运行；Maven：`mvn -Dtest=ChangeAnalysisTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(4, j.path("changedMethods").size());
assertEquals(3, j.path("unresolvedChanges").size());
assertEquals(3, j.path("skippedChanges").size());
assertEquals("<init>", j.at("/changedMethods/0/methodName").asText());
assertEquals(2, j.at("/changedMethods/1/changedLines").size());
assertEquals("demo.A$B", j.at("/changedMethods/3/className").asText());
```

### `change/ChangeLineageBatchSmoke.java`

- 入口：main（独立运行）。
- 参数线索：无直接 lineage.* 字面量。

### `change/ChangeLineageTest.java`

- 入口：smoke、integration。
- 参数线索：`lineage.change.date`、`lineage.nested.prefix`、`lineage.change.sourceRoot`、`lineage.change.outputRoot`、`lineage.change.type`、`lineage.change.branch`、`lineage.change.version`、`lineage.serviceName`、`lineage.jar`、`lineage.sql.dialect`、`lineage.upDir`、`lineage.downDir`、`lineage.change.matchMode`、`lineage.depth`、`lineage.batch.result`、`lineage.batch.expectZblog`。
- IDEA：打开 `ChangeLineageTest`，按方法运行；Maven：`mvn -Dtest=ChangeLineageTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("SUCCESS", r.get("queryStatus"));
assertEquals("SUCCESS", r.get("status"));
assertEquals(1, r.get("contextInitializations"));
assertTrue(ChangeLineageBatch.array(s.get("apis")).containsAll(Arrays.asList("/api/users/addUser", "/api/users/editUser", "/api/users/deleteUser")));
assertTrue(ChangeLineageBatch.array(s.get("tables")).stream().map(ChangeLineageBatch::object).anyMatch(t -> "user_role_relation".equals(t.get("tableName")) && ChangeLineageBatch.array(t.get("operations")).containsAll(Arrays.asList("DELETE", "UPDATE"))));
```

### `change/DeclaredMemberTypeResolverTest.java`

- 入口：n01Interface、n02Class、n03Array、n04Varargs、n05Scope、n06Overload、n07MissingIndex、n08ExplicitImport。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `DeclaredMemberTypeResolverTest`，按方法运行；Maven：`mvn -Dtest=DeclaredMemberTypeResolverTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("demo.Service$Client", q("Client"));
assertEquals("demo.Service$Data", q("Data"));
assertEquals("demo.Service$Data[][]", q("Data[][]"));
assertEquals("demo.Service$Client[]", q("Client..."));
assertEquals("demo.Service$Client", q("Client"));
assertEquals("demo.Service$Nested$Client", JacgMethodResolver.qualify("Client", cu, "demo.Service$Nested", index::contains));
assertThrows(IllegalArgumentException.class, () -> q("Alien"));
assertEquals(Collections.singletonList(a), MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", Collections.singletonList(q("Client")), Arrays.asList(a, b)));
```

### `change/JacgMethodResolverTest.java`

- 入口：smoke、integration。
- 参数线索：`lineage.change.jacgDir`、`lineage.change.matchMode`、`lineage.change.input`、`lineage.change.resolved`。
- IDEA：打开 `JacgMethodResolverTest`，按方法运行；Maven：`mvn -Dtest=JacgMethodResolverTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(dir, "Specify lineage.change.jacgDir");
assertEquals("SUCCESS", result.path("resolutionStatus").asText(), result.toPrettyString());
assertTrue(result.path("queryTargets").size() > 0);
```

### `change/MethodMatcherSmoke.java`

- 入口：main（独立运行）。
- 参数线索：无直接 lineage.* 字面量。

### `change/MixedChangeAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.overload.demoRoot`、`lineage.mixed.change.result`、`lineage.jdbc.demoJar`、`lineage.upDir`、`lineage.downDir`。
- IDEA：打开 `MixedChangeAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=MixedChangeAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(n.isArray(), n.toString());
assertTrue(failures.isEmpty(), failures.toString());
assertEquals(1, found, marker);
assertEquals("SUCCESS", r.path("status").asText());
assertEquals("SUCCESS", r.path("queryStatus").asText());
assertEquals(1, r.path("contextInitializations").asInt());
assertEquals(expected.size(), r.at("/resolvedChanges/changedMethods").size());
assertEquals(expected.size(), r.at("/statistics/uniqueQueryTargets").asInt());
```

### `change/OverloadAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.overload.demoRoot`、`lineage.change.jacgDir`、`lineage.overload.result`。
- IDEA：打开 `OverloadAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=OverloadAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(1, found, marker);
assertEquals("SUCCESS", located.path("status").asText());
assertEquals(count, located.path("changedMethods").size());
if (id.equals("multiLine")) assertEquals(2, located.at("/changedMethods/0/changedLines").size());
assertFalse(target.path("methodHash").asText().isEmpty());
assertEquals(expected, actual, id + " " + mode);
assertEquals(expected.size(), result.path("queryTargets").size());
assertEquals(expected.isEmpty() ? "PARTIAL" : "SUCCESS", result.path("resolutionStatus").asText());
```

### `change/WildcardMethodResolverTest.java`

- 入口：importsAndModes、nestedExplicitImport。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `WildcardMethodResolverTest`，按方法运行；Maven：`mvn -Dtest=WildcardMethodResolverTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("demo.entity.Config", JacgMethodResolver.qualify("Config", cu, index::contains));
assertEquals("java.lang.Long", JacgMethodResolver.qualify("Long", cu, index::contains));
assertEquals("demo.entity.Config[]", JacgMethodResolver.qualify("Config...", cu, index::contains));
assertEquals("demo.Local", JacgMethodResolver.qualify("Local", cu, index::contains));
assertEquals(Collections.singletonList(a), MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", Arrays.asList("demo.entity.Config", "java.lang.Long"), Arrays.asList(a, b)));
assertEquals(Arrays.asList(a, b), MethodMatcher.select(MethodMatcher.Mode.CLASS_METHOD, "demo.Service", "run", null, Arrays.asList(a, b)));
assertTrue(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", null, Arrays.asList(a, b)).isEmpty());
assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("Config", cu, index::contains));
```

### `config/LineageVisualConfigServiceTest.java`

- 入口：defaultsAndIsolation、invalidSavePreservesFile、variantLimitValidation、legacyPrefix。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LineageVisualConfigServiceTest`，按方法运行；Maven：`mvn -Dtest=LineageVisualConfigServiceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(service.defaults(), service.read(a));
assertTrue(Files.exists(a.resolve(LineageVisualConfigService.FILE_NAME)));
assertEquals(custom, service.read(a));
assertEquals(service.defaults(), service.read(b));
assertThrows(IllegalArgumentException.class, () -> service.save(dir, service.defaults().put("dialect", "INVALID")));
assertThrows(IllegalArgumentException.class, () -> service.save(dir, service.defaults().put("scanMode", "CUSTOM")));
assertThrows(IllegalArgumentException.class, () -> service.save(dir, service.defaults().put("resourcesMode", "CUSTOM").put("resourcesCustom", "../outside")));
assertEquals(service.defaults(), service.read(dir));
```

### `config/ServiceResourcesLocatorAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ServiceResourcesLocatorAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=ServiceResourcesLocatorAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(status, r.status);
assertEquals(path, r.path());
assertEquals("one", one.property("key").value); // R10
assertEquals("one", new StaticPropertyResolver(ServiceResourcesLocator.locate(root, null).path()).property("key").value); // R11
assertEquals("two", two.property("key").value);
assertEquals("one", one.property("key").value); // R12
```

### `config/StaticPropertyResolverAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `StaticPropertyResolverAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=StaticPropertyResolverAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(r.getDiagnostics().isEmpty());
assertEquals(3, r.getLoadedFileCount());
assertEquals("hello", r.property("plain").value); // P01/P03
assertEquals("EXX902GWG001", r.property("remote.name").value); // P02/P04
assertEquals("fallback", r.resolve("${absent:fallback}").value);
assertEquals(DEFAULT_USED, r.resolve("${absent:fallback}").status); // P05
assertEquals("hello", r.resolve("${plain:fallback}").value); // P06
assertEquals("/ctx/hello", r.resolve("${remote.prefix}/${plain}").value); // P07
```

### `database/ProjectAppNameTest.java`

- 入口：detectsCaseInsensitiveConflicts、validatesNames。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ProjectAppNameTest`，按方法运行；Maven：`mvn -Dtest=ProjectAppNameTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(ProjectAppName.conflicts("E00301ORDER0", "e00301order0"));
assertTrue(ProjectAppName.conflicts("Order_Service", "ORDER_SERVICE"));
assertFalse(ProjectAppName.conflicts("Order_Service", "Order_Service2"));
assertFalse(ProjectAppName.conflicts("Order_Service", null));
assertTrue(ProjectAppName.isValid("e00301order0"));
assertTrue(ProjectAppName.isValid("E00301ORDER0"));
assertTrue(ProjectAppName.isValid("Order_Service"));
assertTrue(ProjectAppName.isValid("A"));
```

### `framework/liteflow/LiteFlowConfigLoaderTest.java`

- 入口：projectIsolationAndFingerprint、defaultAndInvalid、conflicts、badFile。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowConfigLoaderTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowConfigLoaderTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(LiteFlowConfig.Status.MISSING, loader.load(a.toString()).status);
assertTrue(c.enabled);
assertEquals(1, c.executionRules.get(0).chainIdArg);
assertEquals("execute()", c.componentRules.get(0).signature);
assertEquals(64, c.fingerprint.length());
assertEquals(c.fingerprint, loader.load(a.toString()).fingerprint);
assertNotEquals(c.fingerprint, loader.parse(VALID + " ").fingerprint);
assertFalse(loader.load(b.toString()).enabled);
```

### `framework/liteflow/LiteFlowDependencyDetectorTest.java`

- 入口：dependencyStates。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowDependencyDetectorTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowDependencyDetectorTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(name.startsWith("demo/") ? "NOT_DETECTED" : "DETECTED", LiteFlowDependencyDetector.detect(Collections.singletonList(p.toString())).get("status"));
assertEquals("UNKNOWN", LiteFlowDependencyDetector.detect(Collections.emptyList()).get("status"));
```

### `framework/liteflow/LiteFlowExtendedElTest.java`

- 入口：literalsNeverBecomeReferences、specializedEntries。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowExtendedElTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowExtendedElTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(3, index.forward("chain:x").stream().filter(r -> r.kind == LiteFlowIndex.Kind.COMPONENT_REF).count());
assertFalse(index.rows.stream().anyMatch(r -> r.to.equals("component:3") || r.to.equals("component:group")));
assertTrue(r.resolve("x").methods.contains("demo.X:" + pair[1]));
```

### `framework/liteflow/LiteFlowForwardDemoTest.java`

- 入口：realDemo。
- 参数线索：`lineage.liteflowForwardDemo`、`lineage.downDir`、`lineage.jar`。
- IDEA：打开 `LiteFlowForwardDemoTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowForwardDemoTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(15, scan.chains.size());
assertEquals(new TreeSet<>(Arrays.asList("lfDirect", "lfNested", "lfParallel", "lfConditional", "lfLifecycle", "lfAllResources", "lfSwitch", "lfFixedLoop", "lfDynamicLoop", "lfWhileLoop", "lfIteratorLoop", "lfMixed", "lfTagged", "lfBreakLoop", "lfExtendedCheck")),
assertTrue(result.paths.stream().anyMatch(path -> path.stream().anyMatch(step -> step.id.equals("chain:" + e[1])) && path.get(path.size() - 1).id.endsWith(e[2])), e[0] + " " + result.diagnostics);
assertTrue(result.paths.stream().allMatch(path -> path.size() <= 16));
assertTrue(j >= evidence.size() + 1);
assertNotNull(nativeStep.nativeRow);
assertEquals(evidence.get(k).getCallId(), nativeStep.nativeRow.getMethodCallId());
assertTrue(result.paths.stream().anyMatch(path -> path.stream().anyMatch(step -> step.frameworkEdge != null) && path.get(path.size() - 1).id.contains("ScenarioService:")), e[0]);
```

### `framework/liteflow/LiteFlowIndexDemoTest.java`

- 入口：realDemo。
- 参数线索：`lineage.liteflowIndexDemo`、`lineage.downDir`、`lineage.jar`。
- IDEA：打开 `LiteFlowIndexDemoTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowIndexDemoTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(6, scan.chains.size());
assertEquals(1, i.forward("component:lfRead").size());
assertEquals(1, i.forward("component:lfWrite").size());
assertEquals(1, i.forward("component:lfChoice").size());
assertEquals(1, i.forward("component:lfAll").size());
assertEquals(1, i.forward("component:lfCache").size());
assertEquals(1, i.forward("component:lfProcedure").size());
assertEquals(1, found.size(), e[0]);
```

### `framework/liteflow/LiteFlowIndexTest.java`

- 入口：delegatedEntryKeepsIndependentCalls、graphAndCodec、persistence、cycleAndMissing。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowIndexTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowIndexTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(3, index.reverse("chain:a").stream().filter(r -> r.kind == LiteFlowIndex.Kind.ENTRY && r.from.equals("methodHash:root")).count());
assertEquals(1, index.forward("methodHash:other").size());
assertEquals(1, index.reverse("chain:b").stream().filter(r -> r.kind == LiteFlowIndex.Kind.ENTRY).count());
assertFalse(index.forward("methodHash:root").stream().anyMatch(r -> r.to.equals("chain:a") && r.evidence.startsWith("[11] |")));
assertTrue(i.complete());
assertEquals(2, i.forward("chain:a").size());
assertEquals(2, i.reverse("component:n").size());
assertEquals(1, i.reverse("method:demo.Node:process()").size());
```

### `framework/liteflow/LiteFlowJacgEntryAdapterTest.java`

- 入口：actualSuperCallAndForwarding、rejectSyntheticAndWrongContext。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowJacgEntryAdapterTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowJacgEntryAdapterTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(Collections.singleton("lfNested"), adapter.resolve("nested", Collections.singletonList(501)).chains);
assertEquals(Collections.singleton("lfDirect"), adapter.resolve("forwarded", Arrays.asList(508, 509)).chains);
assertTrue(adapter.resolve("relay", Collections.singletonList(509)).chains.isEmpty());
assertNull(adapter.resolve("other", Arrays.asList(600, 501), warnings));
assertTrue(warnings.get(0).startsWith("ENTRY_CALL_TYPE_UNSUPPORTED"));
assertNull(adapter.resolve("wrong", Collections.singletonList(501)));
```

### `framework/liteflow/LiteFlowKindIndexTest.java`

- 入口：preservesOrderAndDeduplication。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowKindIndexTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowKindIndexTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(Arrays.asList(b,a),index.rowsOfKind(LiteFlowIndex.Kind.CHAIN));
assertEquals(Collections.singletonList(d),index.rowsOfKind(LiteFlowIndex.Kind.DIAGNOSTIC));
assertTrue(index.rowsOfKind(LiteFlowIndex.Kind.ENTRY).isEmpty());
assertFalse(index.complete());
assertThrows(UnsupportedOperationException.class, () -> index.rowsOfKind(LiteFlowIndex.Kind.CHAIN).clear());
```

### `framework/liteflow/LiteFlowParsedCacheTest.java`

- 入口：reuseAndIsolation、evictsLeastRecentlyUsed、characterBudget。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowParsedCacheTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowParsedCacheTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertSame(a.parseExpression(el), a.parseExpression(el));
assertNotSame(a.parseExpression(el), b.parseExpression(el));
assertThrows(UnsupportedOperationException.class, () -> a.parseExpression(el).children.clear());
assertThrows(IllegalArgumentException.class, () -> a.parseExpression("UNKNOWN(x)"));
assertSame(hot, a.parseExpression("hot"));
assertNotSame(old, a.parseExpression("old"));
assertNotSame(old, a.parseExpression(first));
```

### `framework/liteflow/LiteFlowPathNormalizerTest.java`

- 入口：boundary、entryEvidence。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowPathNormalizerTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowPathNormalizerTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(4, n.get(4).level);
assertEquals(Collections.singletonList(34), n.get(4).nativeContext);
assertEquals("n", n.get(4).contextRootHash);
assertNull(n.get(3).callId);
assertEquals(Collections.singletonList(12), n.get(1).nativeContext);
assertTrue(LiteFlowPathNormalizer.normalize(p, true, id -> null).get(4).nativeContext.isEmpty());
assertEquals(Arrays.asList(a, b), LiteFlowPathNormalizer.verifyEntry(edge, id -> id == 12 ? a : b));
assertThrows(IllegalArgumentException.class, () -> LiteFlowPathNormalizer.verifyEntry(edge, id -> a));
```

### `framework/liteflow/LiteFlowProjectSettingsTest.java`

- 入口：saveAndRejectInvalid、isolatedProjects。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowProjectSettingsTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowProjectSettingsTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("MISSING", old.get("status"));
assertEquals("ENABLED", saved.get("status"));
assertThrows(IllegalArgumentException.class, () -> settings.save(dir, input(saved, "{\"version\":2}")));
assertThrows(IllegalStateException.class, () -> settings.save(dir, input(old, enabled)));
assertEquals(enabled, settings.read(dir).get("content"));
assertEquals("DISABLED", settings.save(dir, input(saved, "{\"version\":1,\"enabled\":false}")).get("status"));
assertEquals("MISSING", settings.read(other).get("status"));
```

### `framework/liteflow/LiteFlowResolverTest.java`

- 入口：entries、components。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowResolverTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowResolverTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(Collections.singleton("lfDirect"), r.resolve(1, "a", nativeCall, p -> new LiteFlowEntryResolver.Values(Collections.singleton("lfDirect"), Collections.emptyList())).chains);
assertEquals(Collections.singleton("lfNested"), r.resolve(2, "b", nativeCall, p -> new LiteFlowEntryResolver.Values(Collections.singleton("lfNested"), Collections.emptyList())).chains);
assertTrue(r.resolve(3, "c", nativeCall, p -> new LiteFlowEntryResolver.Values(Collections.emptyList(), Collections.emptyList())).diagnostics.contains("CHAIN_ID_UNRESOLVED"));
assertTrue(r.resolve(4, "d", nativeCall, p -> new LiteFlowEntryResolver.Values(Collections.singleton("missing"), Collections.emptyList())).chains.isEmpty());
assertNull(r.resolve(5, "e", "other.FlowExecutor:execute2Resp(java.lang.String)", p -> {
assertEquals(Collections.singleton("lfNested"), r.resolve(6, "f", "demo.lineage.controller.flow.BaseFlowController:execute(java.lang.String,java.lang.Object,javax.servlet.http.HttpServletRequest)", p -> new LiteFlowEntryResolver.Values(Collections.singleton("lfNested"), Collections.emptyList())).chains);
assertEquals(Collections.singleton("demo.FlowWriteAction:execute()"), r.resolve("lfWrite").methods);
assertEquals(Collections.singleton("demo.FlowReadNode:process()"), r.resolve("lfRead").methods);
```

### `framework/liteflow/LiteFlowReverseDemoTest.java`

- 入口：realDemo。
- 参数线索：`lineage.liteflowReverseDemo`、`lineage.upDir`、`lineage.jar`。
- IDEA：打开 `LiteFlowReverseDemoTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowReverseDemoTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
LiteFlowXmlScanner.Result scan=new LiteFlowXmlScanner().scan(Paths.get(jar),n->false);assertEquals(15, scan.chains.size());
assertEquals(new TreeSet<>(Arrays.asList("lfDirect", "lfNested", "lfParallel", "lfConditional", "lfLifecycle", "lfAllResources", "lfSwitch", "lfFixedLoop", "lfDynamicLoop", "lfWhileLoop", "lfIteratorLoop", "lfMixed", "lfTagged", "lfBreakLoop", "lfExtendedCheck")),
assertTrue(path.size()<=16);
assertEquals(ev.get(ev.size()-1).getCalleeFullMethod(),step.nativeRow.getActualFullMethod());
assertEquals(call.getCallId(),path.get(j+1+k).nativeRow.getMethodCallId());
assertEquals(call.getCallerMethodHash(),path.get(j+1+k).nativeRow.getActualMethodHash());
assertFalse(apiHashes.contains(step.nativeRow.getActualMethodHash()),"relay must not be an API");
assertTrue(multi,"multi-hop ENTRY evidence missing");
```

### `framework/liteflow/LiteFlowSpecialComponentTest.java`

- 入口：boundariesAndEntries、collectorMissingClassDiagnostics、missingBusinessMethodIsNotHidden。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowSpecialComponentTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowSpecialComponentTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(LiteFlowComponentResolver.isFrameworkBoundary(bases[i]));
assertEquals(Collections.singleton("demo.Base:" + methods[i]), r.resolve("x").methods);
assertTrue(r.resolve("x").diagnostics.isEmpty());
assertTrue(missing.resolve("x").methods.isEmpty());
assertTrue(missing.resolve("x").diagnostics.contains("COMPONENT_TYPE_UNRESOLVED"));
assertFalse(LiteFlowComponentResolver.isFrameworkBoundary("demo.Base"));
assertFalse(LiteFlowComponentResolver.isFrameworkBoundary("com.yomahub.liteflow.core.Unknown"));
assertTrue(warnings.isEmpty());
```

### `framework/liteflow/LiteFlowTraversalSafetyTest.java`

- 入口：cycleAndIndependentEntries、malformedAndStaleEntryRejected。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowTraversalSafetyTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowTraversalSafetyTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(result.diagnostics.contains("FRAMEWORK_CYCLE: chain:a"));
assertEquals(1, result.runnerRuns);
assertTrue(path.size() <= 11);
assertEquals(new TreeSet<>(Arrays.asList(11, 21)), entries);
assertEquals(2, result.paths.stream().filter(p -> p.get(p.size() - 1).id.equals("chain:a")).count());
assertThrows(IllegalArgumentException.class, () -> LiteFlowPathNormalizer.verifyEntry(e, id -> null), evidence);
```

### `framework/liteflow/LiteFlowXmlScannerTest.java`

- 入口：parser、xml。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `LiteFlowXmlScannerTest`，按方法运行；Maven：`mvn -Dtest=LiteFlowXmlScannerTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("PRE", n.children.get(0).value);
assertEquals("a", n.children.get(0).children.get(0).value);
assertEquals("TO", p.parse("SWITCH(a).to(b,c)").children.get(1).value);
assertTrue(p.parse("FOR(3).DO(a)").children.get(0).literal);
assertThrows(IllegalArgumentException.class, () -> p.parse("THEN(3)"));
assertThrows(IllegalArgumentException.class, () -> p.parse("THEN(a).unknown(b)"));
assertThrows(IllegalArgumentException.class, () -> p.parse("THEN(a,"));
assertEquals(3, r.chains.size());
```

### `framework/liteflow/NativeRootIndexTest.java`

- 入口：uniqueAndAmbiguousRoots。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `NativeRootIndexTest`，按方法运行；Maven：`mvn -Dtest=NativeRootIndexTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertSame(one, index.unique("a"));
assertNull(index.unique("b"));
assertNull(index.unique("missing"));
for (int i = 0; i < 100; i++) assertSame(one, index.unique("a"));
```

### `jdbc/JdbcAcceptanceSupport.java`

- 入口：辅助类或其他声明，见源码。
- 参数线索：`lineage.jdbc.demoJar`。

### `jdbc/JdbcAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.jdbc.result`、`lineage.jdbc.jacgDir`。
- IDEA：打开 `JdbcAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=JdbcAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(dir);
assertTrue(Files.isDirectory(Paths.get(dir)));
assertEquals(1, rows.size(), actual);
assertEquals(1, matches.size());
assertEquals(pairs, r.pairs, name);
assertEquals(i == 12 ? Collections.singleton("probe_schema.proc_update") : Collections.emptySet(), r.procedures, name);
assertEquals(i == 5 || i == 6 ? "UNRESOLVED" : i == 11 ? "PARTIAL" : "SUCCESS", r.getStatus(), name);
assertEquals(new int[]{1, 1, 1, 1, 0, 0, 1, 1, 1, 1, 2, 1, 2, 2, 0}[i - 1], r.evidence.size(), name);
```

### `jdbc/JdbcBatchAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.jdbc.batch.acceptance.result`、`lineage.jdbc.jacgDir`、`lineage.jdbc.demoJar`。
- IDEA：打开 `JdbcBatchAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=JdbcBatchAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(dir);
assertEquals(1, ms.size());
assertEquals(expected, r.pairs, a[0]);
assertEquals(a[1], r.getStatus(), a[0]);
assertEquals(Integer.parseInt(a[3]), r.evidence.size(), a[0]);
assertTrue(r.procedures.isEmpty());
for (JdbcExtractor.Evidence e : r.evidence) assertEquals("SUCCESS", e.parsed.status.name());
assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(1).executionCallId);
```

### `jdbc/JdbcBatchProbeTest.java`

- 入口：probe。
- 参数线索：`lineage.jdbc.jacgDir`、`lineage.jdbc.demoJar`、`lineage.jdbc.batch.probe.result`。
- IDEA：打开 `JdbcBatchProbeTest`，按方法运行；Maven：`mvn -Dtest=JdbcBatchProbeTest test`（补齐实际参数）。

### `jdbc/JdbcBoundaryAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.jdbc.boundary.result`、`lineage.jdbc.jacgDir`。
- IDEA：打开 `JdbcBoundaryAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=JdbcBoundaryAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(dir);
assertTrue(Files.isDirectory(Paths.get(dir)));
assertEquals(pairs, r.pairs, name);
assertEquals(statuses[k], r.getStatus(), name);
assertEquals(counts[k], r.evidence.size(), name);
assertTrue(r.procedures.isEmpty(), name);
assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(1).executionCallId);
assertTrue(r.unresolved.containsKey(r.evidence.get(0).executionCallId));
```

### `jdbc/JdbcBuilderAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.jdbc.builder.acceptance.result`、`lineage.jdbc.jacgDir`。
- IDEA：打开 `JdbcBuilderAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=JdbcBuilderAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(dir);
assertEquals(1, ms.size());
assertEquals(1, matches.size(), name);
assertEquals(expected, r.pairs, a[0]);
assertEquals(a[2], r.getStatus(), a[0]);
assertTrue(r.procedures.isEmpty());
assertEquals(a[2].equals("UNRESOLVED") || a[0].equals("b18") ? 0 : a[0].equals("b05") || a[0].equals("b15") || a[0].equals("b08") ? 2 : 1, r.evidence.size());
assertEquals(new TreeSet<>(Arrays.asList("SELECT * FROM builder_branch_a", "SELECT * FROM builder_branch_b")), sql);
```

### `jdbc/JdbcBuilderProbeTest.java`

- 入口：probe。
- 参数线索：`lineage.jdbc.jacgDir`、`lineage.jdbc.builder.result`。
- IDEA：打开 `JdbcBuilderProbeTest`，按方法运行；Maven：`mvn -Dtest=JdbcBuilderProbeTest test`（补齐实际参数）。

### `jdbc/JdbcBytecodeProbeTest.java`

- 入口：probe。
- 参数线索：`lineage.jdbc.jacgDir`、`lineage.jdbc.demoJar`、`lineage.jdbc.bytecode.result`。
- IDEA：打开 `JdbcBytecodeProbeTest`，按方法运行；Maven：`mvn -Dtest=JdbcBytecodeProbeTest test`（补齐实际参数）。

### `jdbc/JdbcBytecodeReaderArchiveTest.java`

- 入口：plain、bootClasses、warClasses、bootNested、warNested、missing、duplicateNested、duplicateAcrossLocations。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `JdbcBytecodeReaderArchiveTest`，按方法运行；Maven：`mvn -Dtest=JdbcBytecodeReaderArchiveTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(in);
assertEquals(CLS, JdbcBytecodeReader.load(jar, CLS).getClassName());
assertTrue(assertThrows(IllegalStateException.class, () -> verify(null)).getMessage().contains("found 0"));
assertTrue(assertThrows(IllegalStateException.class, () -> verify(null, "BOOT-INF/lib/a.jar", "BOOT-INF/lib/b.jar")).getMessage().contains("found 2"));
assertTrue(assertThrows(IllegalStateException.class, () -> verify("BOOT-INF/classes/", "BOOT-INF/lib/a.jar")).getMessage().contains("found 2"));
```

### `jdbc/JdbcCallSiteAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.jdbc.jacgDir`、`lineage.jdbc.demoJar`、`lineage.jdbc.callsite.result`。
- IDEA：打开 `JdbcCallSiteAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=JdbcCallSiteAcceptanceTest test`（补齐实际参数）。

### `jdbc/JdbcCrossMethodAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.jdbc.cross.result`、`lineage.jdbc.jacgDir`。
- IDEA：打开 `JdbcCrossMethodAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=JdbcCrossMethodAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(dir);
assertEquals(1, ms.size());
assertEquals(1, matches.size(), name);
assertEquals(expected, r.pairs, a[0]);
assertEquals(a[2], r.getStatus(), a[0]);
assertTrue(r.procedures.isEmpty());
assertTrue(failures.isEmpty(), failures.toString());
```

### `jdbc/JdbcFullAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.jdbc.full.result`。
- IDEA：打开 `JdbcFullAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=JdbcFullAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(failures.isEmpty() && passed == 86, failures.toString());
```

### `jdbc/JdbcPreparedCrossAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.jdbc.prepared.result`、`lineage.jdbc.jacgDir`。
- IDEA：打开 `JdbcPreparedCrossAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=JdbcPreparedCrossAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertNotNull(dir);
assertEquals(1, ms.size());
assertEquals(1, matches.size(), name);
assertEquals(expected, r.pairs, a[0]);
assertEquals(a[2], r.getStatus(), a[0]);
assertEquals(a[0].equals("s07") ? Collections.singleton("probe_schema.prepared_proc") : Collections.emptySet(), r.procedures);
assertEquals(a[0].equals("s06") || a[0].equals("s08") ? 0 : 1, r.evidence.size());
assertNotEquals(r.evidence.get(0).executionCallId, r.evidence.get(0).sqlCallId);
```

### `jdbc/JdbcProbeTest.java`

- 入口：probe。
- 参数线索：`lineage.jdbc.jacgDir`、`lineage.jdbc.result`。
- IDEA：打开 `JdbcProbeTest`，按方法运行；Maven：`mvn -Dtest=JdbcProbeTest test`（补齐实际参数）。

### `jdbc/JdbcReturnProbeTest.java`

- 入口：probe。
- 参数线索：`lineage.jdbc.jacgDir`、`lineage.jdbc.return.result`。
- IDEA：打开 `JdbcReturnProbeTest`，按方法运行；Maven：`mvn -Dtest=JdbcReturnProbeTest test`（补齐实际参数）。

### `jdbc/SpringJdbcExtractorTest.java`

- 入口：join、ownersAndOperations、unsupportedAndNegative、existingResolverReused。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `SpringJdbcExtractorTest`，按方法运行；Maven：`mvn -Dtest=SpringJdbcExtractorTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(JdbcExtractor.isJdbcCall(method));
assertEquals(new TreeSet<>(Arrays.asList("SELECT:demo_user", "SELECT:demo_order")), r.pairs);
assertEquals(1, r.evidence.size());
assertEquals("SUCCESS", r.getStatus());
assertTrue(JdbcExtractor.isJdbcCall(method));
assertEquals(Collections.singleton("DELETE:demo_user"), extract(owner+":update(java.lang.String,java.util.Map)", "DELETE FROM demo_user WHERE id=:id").pairs);
assertTrue(r.evidence.isEmpty());
assertTrue(r.unresolved.get(1).contains("SPRING_JDBC_OVERLOAD_UNSUPPORTED"));
```

### `resource/FeignAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：`lineage.feign.jacgDir`。
- IDEA：打开 `FeignAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=FeignAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(i == 5 ? ResourceDetectorRegistry.Involvement.NOT_DETECTED : ResourceDetectorRegistry.Involvement.INVOLVED, r.involvement.get(ResourceType.FEIGN), name);
assertEquals(i == 5 ? 0 : 1, r.evidence.size(), name);
assertEquals(i == 4 ? null : "user-service", e.resourceName, name);
assertEquals(i == 4 ? ResourceEvidence.ResolveStatus.UNRESOLVED : ResourceEvidence.ResolveStatus.RESOLVED, e.resourceResolveStatus, name);
assertEquals(i == 2 ? Arrays.asList("POST") : i == 3 ? Arrays.asList("GET", "POST") : Arrays.asList("GET"), f.httpMethods, name);
assertEquals(new HashSet<>(i == 2 ? Arrays.asList("/user/create", "/user/new") : i == 3 ? Arrays.asList("/user/search") : i == 4 ? Arrays.asList("") : Arrays.asList("/user/{id}")), new HashSet<>(f.paths), name);
assertEquals(i == 6 ? 2 : 1, e.evidence.callPath.size(), name);
assertEquals("${probe.service.name}", f.rawServiceName);
```

### `resource/FeignEnterpriseNativeProbeTest.java`

- 入口：probe。
- 参数线索：`lineage.feign.jacgDir`、`lineage.feign.enterprise.probe.result`。
- IDEA：打开 `FeignEnterpriseNativeProbeTest`，按方法运行；Maven：`mvn -Dtest=FeignEnterpriseNativeProbeTest test`（补齐实际参数）。

### `resource/FeignMethodReferenceTest.java`

- 入口：helperDoesNotProduceFeignEvidence、actualInterfaceMethodStillMatches。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `FeignMethodReferenceTest`，按方法运行；Maven：`mvn -Dtest=FeignMethodReferenceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertFalse(detector.matches(helper));
assertTrue(detector.detect(helper).isEmpty());
assertTrue(detector.matches(real));
```

### `resource/FeignNativeProbeTest.java`

- 入口：probe。
- 参数线索：`lineage.feign.jacgDir`、`lineage.feign.probe.result`。
- IDEA：打开 `FeignNativeProbeTest`，按方法运行；Maven：`mvn -Dtest=FeignNativeProbeTest test`（补齐实际参数）。

### `resource/FeignRequestPathTest.java`

- 入口：direct、explicitUrl、unresolvedExplicitUrl、unresolved。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `FeignRequestPathTest`，按方法运行；Maven：`mvn -Dtest=FeignRequestPathTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("AAAAAAORDER1", m.resolvedServiceName);
assertEquals("AAAAAAORDER0", m.targetServiceCode);
assertEquals("getOrder", m.targetApiCode);
assertEquals("/EOO301CTX", m.requestPaths.get(0).requestContext);
assertEquals("/v1/getOrders", m.requestPaths.get(0).apiPath);
assertEquals("http://AAAAAAORDER1/v1/getOrders", m.requestPaths.get(0).fullRequestPath);
assertEquals("inventory-service", m.resolvedServiceName);
assertEquals("http://127.0.0.1:19093/inventory/health", m.requestPaths.get(0).fullRequestPath);
```

### `resource/JvmCacheDetectorAcceptanceTest.java`

- 入口：frameworkApisAreRecognizedByExactOwnerAndMethod、memberMapRequiresOptInAndMemberFieldEvidence、getterReturnFieldCanBeUsedAsMemberEvidence、collectionIsSeparatelyConfigured、hutoolKeyAndMaintenance、dynamicAndUnknownRemainDistinct。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `JvmCacheDetectorAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=JvmCacheDetectorAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(d.matches(call("com.github.benmanes.caffeine.cache.Cache:getIfPresent(java.lang.Object)", 1)));
assertTrue(d.matches(call("com.google.common.cache.Cache:put(java.lang.Object,java.lang.Object)", 2)));
assertTrue(d.matches(call("cn.hutool.cache.Cache:remove(java.lang.Object)", 3)));
assertFalse(d.matches(call("demo.Cache:getIfPresent(java.lang.Object)", 4)));
assertFalse(new JvmCacheDetector(off, provider("nsf", "this:memberMap")).matches(c));
assertTrue(new JvmCacheDetector(on, provider("nsf", "this:memberMap")).matches(c));
assertFalse(new JvmCacheDetector(on, provider("nov", "temp")).matches(c));
assertFalse(new JvmCacheDetector(on, provider("mas", "1")).matches(c));
```

### `resource/JvmCacheNativeProbeTest.java`

- 入口：probe。
- 参数线索：`lineage.cache.jacgDir`、`lineage.cache.probe.result`。
- IDEA：打开 `JvmCacheNativeProbeTest`，按方法运行；Maven：`mvn -Dtest=JvmCacheNativeProbeTest test`（补齐实际参数）。

### `resource/ResourceArgumentMetadataTest.java`

- 入口：actualRedisRows、reversedRows、typeOnly、unknownCandidate、unsupportedSource、multipleValues、argumentForwarding、constantReturn、boundReceiver、dynamicGetter、batchKeyNotExpanded、builderKeyNotExpanded、longPathConstant、pathTooLong、longPathForwardingAndDepthLimit、invalidLongPathStillRejected、rootArgumentPartial、tdmqPartialOnlyForKnownSources。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceArgumentMetadataTest`，按方法运行；Maven：`mvn -Dtest=ResourceArgumentMetadataTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(Collections.singleton("redis:string"),r.values);
assertTrue(r.warnings.isEmpty());
assertEquals(ResourceEvidence.ResolveStatus.RESOLVED,evidence(r).resourceResolveStatus);
assertEquals("redis:string",evidence(r).resourceName);
@Test void reversedRows() { assertTrue(resolve(value(0,"redis:string"),type(0)).warnings.isEmpty()); }
@Test void typeOnly() { assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,evidence(resolve(type(0))).resourceResolveStatus); }
assertFalse(r.warnings.isEmpty());
assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,evidence(r).resourceResolveStatus);
```

### `resource/ResourceDetectorIsolationTest.java`

- 入口：sameCallCanProduceFeignAndTdmqEvidenceIndependently、oneDetectorFailureDoesNotSuppressOtherDetectorEvidence、duplicateDetectorTypeCannotSilentlyOverrideExistingDetector。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceDetectorIsolationTest`，按方法运行；Maven：`mvn -Dtest=ResourceDetectorIsolationTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
assertEquals(2, result.evidence.size());
assertTrue(result.evidence.stream().anyMatch(e -> e.resourceType == ResourceType.FEIGN));
assertTrue(result.evidence.stream().anyMatch(e -> e.resourceType == ResourceType.MQ));
assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN,
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED,
assertEquals(1, result.evidence.size());
```

### `resource/ResourceEvidenceOutputContractTest.java`

- 入口：resolvedEvidenceKeepsResourceAndOperationFields、unresolvedEvidenceKeepsL1AndDiagnosticWarnings、multipleCandidatesDoNotProduceFalseResolvedName、crsReadAndWriteOperationsArePreserved。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceEvidenceOutputContractTest`，按方法运行；Maven：`mvn -Dtest=ResourceEvidenceOutputContractTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(1, evidence.size());
assertEquals(ResourceType.MQ, row.resourceType);
assertEquals("orders-topic", row.resourceName);
assertEquals(ResourceEvidence.ResolveStatus.RESOLVED, row.resourceResolveStatus);
assertEquals("SEND", row.operation);
assertEquals("send", row.originalOperation);
assertEquals("rule-1", row.ruleId);
assertNotNull(row.matchedRule);
```

### `resource/ResourceFoundationAcceptanceTest.java`

- 入口：acceptance。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceFoundationAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=ResourceFoundationAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(2, r.evidence.size());
assertEquals(ResourceDetectorRegistry.Involvement.INVOLVED, r.involvement.get(ResourceType.MQ));
assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED, r.evidence.get(0).resourceResolveStatus);
assertNotEquals(r.evidence.get(0).evidence.callPath, r.evidence.get(1).evidence.callPath);
assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN, r.involvement.get(ResourceType.REDIS));
assertEquals(ResourceDetectorRegistry.Involvement.NOT_DETECTED, registry.detect(Collections.singletonList(other), true).involvement.get(ResourceType.MQ));
assertEquals(ResourceDetectorRegistry.Involvement.UNKNOWN, registry.detect(Collections.singletonList(other), false).involvement.get(ResourceType.MQ));
assertThrows(IllegalArgumentException.class, () -> new ResourceRule("bad", ResourceType.MQ, "demo.Client", "send", null, "SEND", 0));
```

### `resource/ResourceRuleConfigAcceptanceTest.java`

- 入口：loadsProjectScopedRulesAndMatchesExactSignature、missingFileIsEmptyConfig、rejectsUnsupportedType、ruleDetectorUsesResolverAndKeepsAmbiguousValuesUnresolved、fourTypesAndLegacyAliasesAreExplicitOnly。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceRuleConfigAcceptanceTest`，按方法运行；Maven：`mvn -Dtest=ResourceRuleConfigAcceptanceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(rule.matches(hit)); assertFalse(rule.matches(miss));
@Test void missingFileIsEmptyConfig() throws Exception { Path dir=Files.createTempDirectory("lineage-rules-empty-"); try { assertTrue(new ResourceRuleConfigLoader().load(dir.toString()).rules.isEmpty()); } finally { Files.deleteIfExists(dir); } }
try { Files.write(dir.resolve(ResourceRuleConfigLoader.FILE_NAME),"{\"rules\":[{\"id\":\"bad\",\"type\":\"FEIGN\",\"owner\":\"demo.Client\",\"method\":\"send\",\"operation\":\"SEND\"}]}".getBytes("UTF-8")); assertThrows(IllegalArgumentException.class,()->new ResourceRuleConfigLoader().load(dir.toString())); }
assertEquals(ResourceEvidence.ResolveStatus.RESOLVED,evidence.resourceResolveStatus);
assertEquals("orders",evidence.resourceName);
assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,ambiguous.detect(call).get(0).resourceResolveStatus);
assertEquals(type, rule.type);
assertFalse(new RuleResourceDetector(type, Collections.emptyList()).matches(call));
```

### `resource/ResourceRuleConfigServiceTest.java`

- 入口：defaultAndInvalidSavePreservesFile、copiesAreIndependent。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceRuleConfigServiceTest`，按方法运行；Maven：`mvn -Dtest=ResourceRuleConfigServiceTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(ResourceRuleConfigService.DEFAULT_JSON, service.read(path));
assertTrue(Files.exists(dir.resolve(ResourceRuleConfigLoader.FILE_NAME)));
assertThrows(IllegalArgumentException.class, () -> service.save(path, "{\"rules\":false}"));
assertEquals(ResourceRuleConfigService.DEFAULT_JSON, service.read(path));
assertTrue(new ResourceRuleConfigLoader().load(path).rules.isEmpty());
assertEquals(json, service.read(a.toString()));
assertThrows(IllegalArgumentException.class, () -> service.save(a.toString(), json.replace(":1", ":1.5")));
```

### `resource/ResourceRuleOverloadMatchingTest.java`

- 入口：fullSignatureMatchesOnlyTheConfiguredOverload、classMethodMatchesEveryOverloadOnTheConfiguredClass、fullSignatureDoesNotMatchWhenParameterTypesDiffer、classMethodMatchingCanBeUsedByDetectorForBothOverloads。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `ResourceRuleOverloadMatchingTest`，按方法运行；Maven：`mvn -Dtest=ResourceRuleOverloadMatchingTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertTrue(rule.matches(call(SEND_ONE_ARG, 1)));
assertFalse(rule.matches(call(SEND_TWO_ARGS, 2)),
assertFalse(rule.matches(call("demo.other.TdmqClient:send(java.lang.String)", 3)),
assertTrue(rule.matches(call(SEND_ONE_ARG, 1)));
assertTrue(rule.matches(call(SEND_TWO_ARGS, 2)),
assertFalse(rule.matches(call("demo.other.TdmqClient:send(java.lang.String)", 3)),
assertFalse(rule.matches(call(OWNER + ":sendAsync(java.lang.String)", 4)),
assertFalse(rule.matches(call(OWNER + ":send(java.lang.Object)", 1)));
```

### `resource/TdmqNativeProbeTest.java`

- 入口：probe。
- 参数线索：`lineage.tdmq.probe.dirA`、`lineage.tdmq.probe.dirB`、`lineage.tdmq.probe.result`。
- IDEA：打开 `TdmqNativeProbeTest`，按方法运行；Maven：`mvn -Dtest=TdmqNativeProbeTest test`（补齐实际参数）。

### `sql/DynamicV042Smoke.java`

- 入口：main（独立运行）。
- 参数线索：无直接 lineage.* 字面量。

### `sql/MapperNamespaceIndexTest.java`

- 入口：exactNamespaceAndIncrementalAdd。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `MapperNamespaceIndexTest`，按方法运行；Maven：`mvn -Dtest=MapperNamespaceIndexTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertFalse(index.hasNamespace("demo.Mapper"));
assertTrue(index.hasNamespace("demo.Mapper"));
assertFalse(index.hasNamespace("demo"));
assertFalse(index.hasNamespace("demo.Mapper2"));
assertEquals(2, index.find("demo.Mapper", "read").size());
assertTrue(index.find("demo.Mapper", "missing").isEmpty());
```

### `sql/MapperScannerSmoke.java`

- 入口：main（独立运行）。
- 参数线索：无直接 lineage.* 字面量。

### `sql/MapperSqlIndexTest.java`

- 入口：scanJar。
- 参数线索：`lineage.jar`、`lineage.mapper`、`lineage.mapper.method`、`lineage.nested.prefix`、`lineage.sql.dialect`。
- IDEA：打开 `MapperSqlIndexTest`，按方法运行；Maven：`mvn -Dtest=MapperSqlIndexTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertFalse(hits.isEmpty(), "Mapper SQL not found; inspect keys/warnings");
```

### `sql/MybatisParameterNormalizationTest.java`

- 入口：boundParameters、substitutionAndIncompleteTokensRemain、mapperXmlAndAnnotations。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `MybatisParameterNormalizationTest`，按方法运行；Maven：`mvn -Dtest=MybatisParameterNormalizationTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals("a=? AND b=?", MybatisParameterNormalizer.normalize("a="+p+" AND b="+p));
assertEquals(SqlParseStatus.SUCCESS,r.status,r.warnings.toString());
assertTrue(r.pairs().contains("SELECT:demo_user"));
assertEquals(sql,r.sql);
assertEquals(sql,r.originalSql);
assertEquals("SELECT * FROM ${table} WHERE a=? AND b=#{unfinished",MybatisParameterNormalizer.normalize(sql));
assertEquals("\\#{escaped}",MybatisParameterNormalizer.normalize("\\#{escaped}"));
assertFalse(results.isEmpty());
```

### `sql/SpecialDmlTest.java`

- 入口：mysqlUpsert、mysqlPlainAndIgnore、mysqlReplace、gaussMerge、gaussConflict。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `SpecialDmlTest`，按方法运行；Maven：`mvn -Dtest=SpecialDmlTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(SqlParseStatus.SUCCESS, r.status, r.warnings.toString());
assertEquals(new TreeSet<>(Arrays.asList(expected)), r.pairs());
```

### `sql/SqlDialectRegression.java`

- 入口：main（独立运行）。
- 参数线索：无直接 lineage.* 字面量。

### `sql/SqlDialectRegressionTest.java`

- 入口：regression。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `SqlDialectRegressionTest`，按方法运行；Maven：`mvn -Dtest=SqlDialectRegressionTest test`（补齐实际参数）。

### `sql/SqlVariantLimitTest.java`

- 入口：annotationLimits、mapperLimits。
- 参数线索：无直接 lineage.* 字面量。
- IDEA：打开 `SqlVariantLimitTest`，按方法运行；Maven：`mvn -Dtest=SqlVariantLimitTest test`（补齐实际参数）。
- 关键断言摘录（仅定位线索，不是完整用例）：

```java
assertEquals(limit, rows.size());
assertTrue(r.pairs().contains("SELECT:demo_user"));
assertEquals(limit < 128, r.warnings.contains("DYNAMIC_VARIANT_LIMIT: " + limit));
assertEquals(limit == 128, r.coverageComplete);
```

## 6. 当前版本回归执行策略

| 改动 | 优先回归 | 必要人工验证 |
|---|---|---|
| LiteFlow 解析、索引、缓存 | LiteFlowExtendedElTest、LiteFlowIndexTest、LiteFlowParsedCacheTest、LiteFlowTraversalSafetyTest | direct、extendedCheck、反向 process |
| Feign 去重 | FeignMethodReferenceTest、FeignRequestPathTest、FeignIntegrationAcceptanceTest | 同一资源不同调用路径证据保留 |
| 资源规则 | ResourceRuleConfigServiceTest、ResourceRuleOverloadMatchingTest、ResourceProjectConfigIsolationTest | MQ、REDIS、JVM_CACHE、FTP 正负例 |
| SQL 规范化与限制 | MybatisParameterNormalizationTest、SqlVariantLimitTest、SpecialDmlTest、SqlDialectRegressionTest | XML、注解、超限诊断 |
| JDBC | JdbcFullAcceptanceTest、SpringJdbcExtractorTest | 混合 SQL、批处理、过程 |

以上为推荐回归组合，不是已经执行的结果；历史集成测试须先核对 fixture 与当前断言。IDEA Run Configuration 的 VM options 填 `-D` 参数，不需要 Python。

## 7. 验收记录与失败分类

| 测试类/案例 | JAR/批次 | 预期 | 实际 | 状态 | 证据路径 |
|---|---|---|---|---|---|
| 待填写 | | | | NOT_RUN | |

PASS：实际断言通过；FAIL：实际断言失败；SKIPPED：条件未满足；BLOCKED：缺依赖或数据；NOT_RUN：未执行。Probe 输出成功不能代替业务断言。

失败时先核对版本与 fixture（例如旧 LiteFlow 六条 Chain 与当前十五条 Chain），再比较原始证据、调用路径及汇总。不得为通过测试直接放宽断言。性能回归使用同一批次、深度、配置，分别记录冷暖缓存及多次耗时，保留 JSON；无可比基线不报告提升比例。

## 8. 发布验收参考

# 最终验收
01～04 阶段验收由用户确认通过；本地六个 Node 测试脚本通过。未在此环境运行 Maven 全量编译、JUnit 或真实浏览器/数据库。
1. 原工程构建 Server，重启并刷新，确认 Server V0.8.1 / JACG V4.1.2。
2. Demo all 深度30：API1、数据库资源4（表3/过程1）、SQL证据28、FEIGN5、MQ9、JVM_CACHE24、REDIS22、FTP1；LiteFlow 编排正常。Provider 3条部分解析允许存在。
3. 内网代表性业务方法确认 Feign 去重、实际规则命中、jdbcType SQL、复杂 Mapper 上限配置。若内网不可立即验证，明确记录待验证，不宣称已通过。
无需重做01～04全部验收。发布后保留已知限制。
