# lineage-test-demo — V0.4 原生 MyBatis 验收工程

41 个独立入口，覆盖 CRUD 注解、数组、Provider、动态 script、动态表名/片段、XML if/where/choose/foreach/set/trim/bind/include、跨
XML、selectKey、databaseId、CALL、子查询/UNION、多语句、Gauss CTE/MERGE/UPDATE FROM/DELETE USING/ON
CONFLICT/RETURNING/引号、混合调用。另有仅 resultMap 和仅 SQL 片段 XML。
详细步骤见 acceptance/README.md；预期矩阵见 acceptance/cases.json。integration 下测试属于血缘工具主工程，不参与本 demo
Maven 编译。
本交付已检查 XML 格式和源码案例对应关系；当前环境无 Maven 及真实 MyBatis/Spring 依赖，未执行 Maven 构建或 JACG 集成。版本选择
MyBatis 3.5.16、Spring Web 5.3.39、Java 8 字节码目标，可按本地仓库调整。
