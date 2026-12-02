# 验收步骤

1. 独立打开根 pom.xml，使用 JDK 8+、Maven 执行 `mvn clean package`。产物 target/lineage-test-demo-1.0.0.jar。普通
   JAR，无需启动，无需业务数据库。
2. JACG 新建项目，输入该 JAR；如需要解析依赖，执行 `mvn dependency:copy-dependencies`，将 target/dependency 中依赖 JAR
   同时加入分析输入（不要将依赖当成业务服务）。保留 demo.lineage 包、Mapper XML、注解；完成静态分析，取得上下游模板目录。
3. 将 integration/LineageAcceptanceTest.java 复制到血缘工具主工程
   src/test/java/com/github/adrninistrator/jacgserver/lineage/，不要覆盖旧的 zblog 测试。将 cases.json 放到任意绝对路径。
4. IDEA 运行 LineageAcceptanceTest.acceptance，VM options 示例（替换路径）：

```
-Dlineage.jar=D:/demo/target/lineage-test-demo-1.0.0.jar
-Dlineage.upDir=D:/jacg/project/templates/default_template_4ee
-Dlineage.downDir=D:/jacg/project/templates/default_template_4er
-Dlineage.cases=D:/demo/acceptance/cases.json
-Dlineage.case=t01
```

5. 单个案例先跑 t01、t05、t12、t25，再跑动态案例。`-Dlineage.case=all` 跑全部；也可用逗号分隔。每个案例自动选择
   MYSQL/GAUSS，按方言复用 XML 扫描上下文。两个方言的 XML 同在一个 JAR，因此全局 sqlScan 会包含另一方言的
   SQL；不要用全局成功率验收，按目标方法 evidence 验收。
6. 输出 target/lineage-acceptance/<case>.json 和 report.json；失败也保留报告。GAP 为当前能力缺口探测，若不满足完整预期且有未解析记录，记
   KNOWN_GAP；若无证据/无诊断或 API 不匹配则 FAIL。普通案例要求准确的表操作集合、过程、来源及 SUCCESS；非法 SQL 要求 FAILED
   且有诊断。GAP 的完整预期不是当前已实现承诺。
7. 这是静态分析夹具，不执行 Mapper SQL。故意包含非法 SQL、跨文件引用、数据库专属语法、动态片段等；不保证所有 Mapper
   可在同一真实数据库执行。selectKey 的参数回填、数据库版本及业务语义不在本轮运行验收范围。无数据库 DDL、无真实 Gauss 验证。
