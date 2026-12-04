# V0.7.2.1 Regression Runner FIX2

## 安装
将 `run-lineage-tests.bat` 放到项目根目录（与根 `pom.xml` 同级），覆盖旧脚本。

## 命令
在 Git Bash：
- `./run-lineage-tests.bat quick`
- `./run-lineage-tests.bat feature`
- `./run-lineage-tests.bat integration <project_conf_id>`
- `./run-lineage-tests.bat full <project_conf_id>`

## FIX2 修复
1. 显式传入项目 ID 时严格校验 `project_conf/<ID>`；不存在立即失败，不会回退或自动选择其他项目。
2. integration/full 必须明确传入项目 ID，避免多项目仓库误选。
3. 4ee/4er 固定从同一项目的 `templates` 子目录读取。
4. 自动定位 `lineage-test-demo/target/lineage-test-demo-1.0.0.jar`；找不到时只接受唯一一个非 sources/javadoc/original JAR。
5. 自动传递 `lineage.jdbc.demoJar` 和 `lineage.overload.demoRoot`。
6. 每轮输出日志和 summary 到 `target/lineage-test-report`。

## 注意
- 本脚本针对当前工程结构及已确认的测试类名称编写。
- `full` 模式中的历史测试类清单基于当前对话中已确认的测试类；若仓库中某个测试类名称不同，Surefire 会提示 No tests were executed 或测试选择问题，需要按仓库实际类名调整。
- 此文件尚未在用户 Windows 工程中执行验证。请先执行 `quick`，再执行指定项目的 `integration`。
