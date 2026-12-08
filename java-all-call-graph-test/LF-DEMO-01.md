# LF-DEMO-01 静态分析测试说明

基于现有五模块 Demo，LiteFlow 2.13.2。只要求打包，不启动应用。

`mvn clean package -DskipTests`

重新静态解析 bootstrap/target/java-all-call-graph-test.jar（bootstrap 为完整模块名 java-all-call-graph-test-bootstrap）。保留
demo.lineage.* 类。当前 Server 尚未实现 LiteFlow 跳转，以下为未来验收预期。

| 查询方法（完整类名前缀 demo.lineage.controller.flow.FlowScenarioController:）              | 预期                          |
|--------------------------------------------------------------------------------|-----------------------------|
| direct(java.lang.Long,javax.servlet.http.HttpServletRequest)                   | lfDirect → lfRead、lfCache   |
| nested(java.lang.Long,javax.servlet.http.HttpServletRequest)                   | lfNested → lfDirect、lfWrite |
| parallel(java.lang.Long,javax.servlet.http.HttpServletRequest)                 | lfParallel → lfRead、lfWrite |
| conditional(java.lang.Long,javax.servlet.http.HttpServletRequest)              | lfChoice、两个可能分支             |
| lifecycle(java.lang.Long,javax.servlet.http.HttpServletRequest)                | PRE、主体、FINALLY 均保留          |
| all(java.lang.Long,javax.servlet.http.HttpServletRequest)                      | lfAll、lfProcedure；复用综合资源场景  |
| dynamic(java.lang.String,java.lang.Long,javax.servlet.http.HttpServletRequest) | 动态 Chain 未知，不猜测             |
| missing(java.lang.Long,javax.servlet.http.HttpServletRequest)                  | Chain 缺失诊断                  |
| forwarded(java.lang.Long,javax.servlet.http.HttpServletRequest)                | 跨方法常量 lfDirect              |

反向查询 `demo.lineage.service.flow.FlowReadNode:process()` 应定位
direct、nested、parallel、conditional、lifecycle、forwarded；`demo.lineage.service.flow.FlowWriteAction:execute()` 应定位
nested、parallel、conditional。普通 Bean `demo.lineage.service.flow.FlowOrdinaryBean:execute()` 不应被识别为流程组件。自定义基类
`demo.lineage.service.flow.AbstractBusinessAction` 的 process 明确调用 execute；Controller 基类
`demo.lineage.controller.flow.BaseFlowController` 的 execute 第一个参数是 Chain ID。

缺失组件、循环 Chain、SWITCH、循环操作符及 XML 外部实体等留待解析器专项 fixture，避免污染正常流程文件。未进行 Maven 编译或
LiteFlow EL 运行验证。
