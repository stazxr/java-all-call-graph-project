# Lineage Spring Boot Multi-module Demo

一个全新建立的 Spring Boot 多模块静态血缘扫描 Demo，不依赖或复制旧版 `lineage-test-demo`。

## 模块结构

```text
java-all-call-graph-test/
├── pom.xml
├── java-all-call-graph-test-bootstrap/    # Spring Boot 启动类、配置
├── java-all-call-graph-test-controller/   # REST API 测试入口
├── java-all-call-graph-test-service/      # API/MyBatis/JDBC/Feign/TDMQ/JVM_CACHE/CRS 单一和混合场景
├── java-all-call-graph-test-mapper/       # MyBatis Mapper、Provider、POJO
├── java-all-call-graph-test-interfaces/   # Feign 下游接口声明
├── config/
│   ├── lineage-resource-rules.json
│   └── lineage-resource-rules-class-method.example.json
└── test-readme.md
```

## 构建

需要 JDK 8+ 和 Maven 3.8+：

```bash
mvn clean package -DskipTests
```

只构建启动模块：

```bash
mvn -pl java-all-call-graph-test-bootstrap -am clean package -DskipTests
```

可执行 JAR：

```text
bootstrap/target/java-all-call-graph-test.jar
```

## 测试说明

完整案例、方法定位表达式、预期资源和验收顺序见 [test-readme.md](test-readme.md)。

## 规则文件

将 `config/lineage-resource-rules.json` 复制到血缘工具当前项目目录下的 `project_conf/<项目ID>/lineage-resource-rules.json`。Class-method 模式示例单独保存，不要与正式规则文件同时自动加载。
