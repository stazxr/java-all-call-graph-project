# 第三方组件及许可证说明

## 1. 上游项目

| 组件                                                                                         | 集成方式            | 许可证及授权状态                                             |
|--------------------------------------------------------------------------------------------|-----------------|------------------------------------------------------|
| [java-all-call-graph](https://github.com/Adrninistrator/java-all-call-graph)               | 源码整合及二次开发       | Apache License 2.0；保留所采用上游版本的原始 LICENSE、版权及适用 NOTICE |
| [java-all-call-graph-server](https://github.com/Adrninistrator/java-all-call-graph-server) | 源码整合及二次开发       | 许可证及修改、再分发授权待确认；不因根目录 LICENSE 而获得授权                  |
| [java-callgraph2](https://github.com/Adrninistrator/java-callgraph2)                       | Maven 依赖，不包含其源码 | Apache License 2.0；发布包含该依赖的产物时保留适用许可证及声明             |

## 2. 自主开发部分及授权范围

java-all-call-graph-test 为自主新增模块，不属于上游项目。根目录 Maven 整合配置及自主新增血缘功能，在权利人具备授权权利并确认采用 Apache-2.0 的前提下，按该许可证授权。涉及上游代码的修改仍须遵循其原始授权。

根目录 LICENSE 为 Apache License 2.0 标准正文：https://www.apache.org/licenses/LICENSE-2.0 。该文件不覆盖授权未明确的 Server 上游代码，也不改变其他第三方组件的许可证。

## 3. Maven 及其他第三方依赖

直接及传递依赖以实际 Maven 构建配置及发布产物为准。java-callgraph2 通过 com.github.adrninistrator:java-callgraph2 引入，版本由 Maven 属性管理。

发布源码、依赖 JAR、Fat JAR 或部署包前，应按实际包含的组件及版本核对许可证、版权、NOTICE 和其他分发义务；同时检查前端静态资源、字体及图形库等非 Maven 组件。适用的原始声明和许可证文本应随分发产物保留。

本清单为发布准备阶段的初始清单，并非完整依赖许可证审计结果。待确认 Server 授权并完成依赖审计后，应更新本文件及发布包中的声明。

## 4. 版权及归属

上游代码及第三方组件的版权归各自权利人所有。本项目不代表上游官方发布，不主张对上游原始代码拥有版权。本文件仅说明来源及授权边界，不授予额外权利。
