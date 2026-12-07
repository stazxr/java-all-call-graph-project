# DEMO-SQL-08 特殊 DML 专项测试

仅编译、打包和静态分析，不运行接口。配合 SQL-FIX-01；预期是语义目标，不代表已支持。按方言分别查询，不混合测试。MERGE DELETE
WHERE 为兼容语法探测，具体数据库版本及 Druid 可能不支持。每个独立入口预期一条 SQL 证据（以实际采集口径为准）。

## MYSQL — Upsert

```sql
INSERT INTO demo_user(id, user_name)
VALUES (1, 'demo')
ON DUPLICATE KEY UPDATE user_name=VALUES(user_name)
```

预期：demo_user: INSERT, UPDATE。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:mysqlUpsertXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:mysqlUpsertAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:mysqlUpsertJdbc`

## MYSQL — Replace

```sql
REPLACE INTO demo_user(id, user_name)
VALUES (1, 'demo')
```

预期：demo_user: INSERT, DELETE。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:mysqlReplaceXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:mysqlReplaceAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:mysqlReplaceJdbc`

## MYSQL — Ignore

```sql
INSERT IGNORE INTO demo_user(id, user_name)
VALUES (1, 'demo')
```

预期：demo_user: INSERT。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:mysqlIgnoreXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:mysqlIgnoreAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:mysqlIgnoreJdbc`

## MYSQL — Negative

```sql
INSERT INTO demo_user(id, user_name)
VALUES (1, 'ON DUPLICATE KEY UPDATE')
```

预期：demo_user: INSERT。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:mysqlNegativeXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:mysqlNegativeAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:mysqlNegativeJdbc`

## GAUSS — MergeBoth

```sql
MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN MATCHED THEN
UPDATE SET t.user_name=s.user_name WHEN NOT MATCHED THEN
INSERT
(
id
,
user_name
)
VALUES (s.id, s.user_name)
```

预期：demo_user: INSERT, UPDATE; demo_user_stage: SELECT。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeBothXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeBothAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeBothJdbc`

## GAUSS — MergeUpdate

```sql
MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN MATCHED THEN
UPDATE SET t.user_name=s.user_name
```

预期：demo_user: UPDATE; demo_user_stage: SELECT。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeUpdateXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeUpdateAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeUpdateJdbc`

## GAUSS — MergeInsert

```sql
MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN NOT MATCHED THEN
INSERT (id,user_name) VALUES (s.id,s.user_name)
```

预期：demo_user: INSERT; demo_user_stage: SELECT。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeInsertXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeInsertAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeInsertJdbc`

## GAUSS — MergeSubquery

```sql
MERGE INTO demo_user t USING (SELECT id,user_name FROM demo_user_stage WHERE id IN (SELECT user_id FROM demo_order)) s ON (t.id=s.id) WHEN MATCHED THEN
UPDATE SET t.user_name=s.user_name WHEN NOT MATCHED THEN
INSERT
(
id
,
user_name
)
VALUES (s.id, s.user_name)
```

预期：demo_user: INSERT, UPDATE; demo_user_stage, demo_order: SELECT。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeSubqueryXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeSubqueryAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeSubqueryJdbc`

## GAUSS — MergeDelete

```sql
MERGE INTO demo_user t USING demo_user_stage s ON (t.id=s.id) WHEN MATCHED THEN
UPDATE SET t.user_name=s.user_name
DELETE
WHERE (t.id=1)
```

预期：demo_user: UPDATE, DELETE; demo_user_stage: SELECT。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeDeleteXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeDeleteAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:gaussMergeDeleteJdbc`

## GAUSS — ConflictUpdate

```sql
INSERT INTO demo_user(id, user_name)
VALUES (1, 'demo')
ON CONFLICT (id) DO UPDATE SET user_name=EXCLUDED.user_name
```

预期：demo_user: INSERT, UPDATE。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:gaussConflictUpdateXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:gaussConflictUpdateAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:gaussConflictUpdateJdbc`

## GAUSS — ConflictNothing

```sql
INSERT INTO demo_user(id, user_name)
VALUES (1, 'demo')
ON CONFLICT (id) DO NOTHING
```

预期：demo_user: INSERT。

- Xml: `demo.lineage.controller.SpecialDmlScenarioController:gaussConflictNothingXml`
- Annotation: `demo.lineage.controller.SpecialDmlScenarioController:gaussConflictNothingAnnotation`
- Jdbc: `demo.lineage.controller.SpecialDmlScenarioController:gaussConflictNothingJdbc`

## 验收

检查物理表去重、操作集合、原始 SQL、解析状态。MERGE 不支持时应记录诊断，不将失败视为通过。
