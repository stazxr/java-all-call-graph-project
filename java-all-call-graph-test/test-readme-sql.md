# DEMO-SQL-07 复杂 SQL 测试

仅编译打包及静态分析，禁止将这些写入、删除或动态表名示例连接真实数据库执行。MYSQL 方言（CTE、窗口函数按 MySQL 8 语法）。保留原有测试。

下表为 SQL 语义预期，不代表当前 Server 已支持。READ 对应 SELECT；写入来源表、动态分支、Provider、跨方法、批量等需核对实际证据及诊断。不要将别名或
CTE 当作物理表。

| 编号  | 来源   | 完整查询入口                                                                    | 语义预期                                          |
|-----|------|---------------------------------------------------------------------------|-----------------------------------------------|
| S01 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:join`               | READ: demo_user, demo_order, demo_order_item  |
| S02 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:subquery`           | READ: demo_user, demo_order, demo_order_item  |
| S03 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:union`              | READ: demo_order, demo_order_history          |
| S04 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:cte`                | READ: demo_order, demo_user; totals 非物理表      |
| S05 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:derived`            | READ: demo_order, demo_user; t 非物理表           |
| S06 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:insertSelect`       | INSERT: demo_order_history; READ: demo_order  |
| S07 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:updateJoin`         | UPDATE: demo_order; READ: demo_user           |
| S08 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:deleteExists`       | DELETE: demo_order_item; READ: demo_order     |
| S09 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:upsert`             | INSERT/UPDATE: demo_user                      |
| S10 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:dynamic`            | READ: demo_order, demo_user (条件分支)            |
| S11 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:dynamicUpdate`      | UPDATE: demo_user                             |
| S12 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:dynamicTable`       | 动态表名，不应伪造物理表                                  |
| S13 | XML  | `demo.lineage.controller.ComplexSqlScenarioController:window`             | READ: demo_order                              |
| S14 | 注解   | `demo.lineage.controller.ComplexSqlScenarioController:annotationJoin`     | READ: demo_user, demo_order                   |
| S15 | 注解   | `demo.lineage.controller.ComplexSqlScenarioController:annotationInsert`   | INSERT: demo_order_history; READ: demo_order  |
| S16 | 注解   | `demo.lineage.controller.ComplexSqlScenarioController:annotationUpdate`   | UPDATE: demo_user; READ: demo_order           |
| S17 | 注解   | `demo.lineage.controller.ComplexSqlScenarioController:annotationDelete`   | DELETE: demo_order_item; READ: demo_order     |
| S18 | 注解   | `demo.lineage.controller.ComplexSqlScenarioController:annotationScript`   | READ: demo_order, demo_user (条件分支)            |
| S19 | 注解   | `demo.lineage.controller.ComplexSqlScenarioController:annotationProvider` | READ: demo_order, demo_user; Provider 能力边界    |
| S20 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcJoin`           | READ: demo_user, demo_order                   |
| S21 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcInsertSelect`   | INSERT: demo_order_history; READ: demo_order  |
| S22 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcNamed`          | READ: demo_order, demo_user                   |
| S23 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcBuilder`        | READ: demo_order, demo_user    1              |
| S24 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcCrossMethod`    | READ: demo_order, demo_user                   |
| S25 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcPrepared`       | UPDATE: demo_order; READ: demo_user           |
| S26 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcStatementBatch` | UPDATE: demo_order; DELETE: demo_order_item   |
| S27 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcTemplateBatch`  | UPDATE: demo_order                            |
| S28 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcCallable`       | CALL: demo_order_reconcile; 不推断过程内部表          |
| S29 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcDynamicTable`   | 动态表名，不应伪造物理表                                  |
| S30 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcCte`            | READ: demo_order, demo_user; totals 非物理表      |
| S31 | JDBC | `demo.lineage.controller.ComplexSqlScenarioController:jdbcNegative`       | 无 SQL 执行证据，不应识别 demo_never_executed           |

综合入口：`demo.lineage.controller.ComplexSqlScenarioController:all`（不包含动态表名及负例）。

反向查询示例：`demo.lineage.mapper.ComplexSqlMapper:join`、`demo.lineage.service.ComplexSqlScenarioService:jdbcPrepared`。

验收：逐项记录实际表、操作、SQL 来源、原始证据、解析状态及漏报/误报；不要求 SQL 证据数量等于表数量。先执行 mvn clean package
-DskipTests，再更新 JAR 并重新静态分析。
