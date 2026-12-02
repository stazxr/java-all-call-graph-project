# 1. 说明

每个配置参数可以通过配置文件或对应的枚举进行修改，效果相同

当前文件代表本次执行时有使用的配置参数

# 2. 使用过当前配置类的简单类名列表

RunnerGenAllGraph4Caller

# 3. 当前有使用的配置参数

## 3.1. 当前有使用的主要的配置文件参数

### 3.1.1. _jacg_config/config.properties

- 配置文件枚举类名

ConfigKeyEnum

|参数名称|参数枚举名|参数说明|
|---|---|---|
|app.name|CKE_APP_NAME|当前应用的调用关系写入数据库里的表名后缀<br>留空时使用固定表名 jacg_关键字（无后缀，便于跨项目复用与AI查询）<br>非空时表名形如 jacg_关键字_app.name（用于多项目共享同一数据库时区分表名）<br>不能包含字符-，可使用_|
|call.graph.file.short.mode|CKE_CALL_GRAPH_FILE_SHORT_MODE|生成方法完整调用链文件时，文件名是否使用更短的模式，以避免超过Windows文件系统支持的长度<br>若是，则文件名仅包含对应方法的HASH+长度；若否，则文件名还会包含方法的唯一类名及方法名|
|call.graph.gen.json.caller|CKE_CALL_GRAPH_GEN_JSON_CALLER|生成向下的方法完整调用链文件时，是否输出JSON格式的方法完整调用链文件|
|call.graph.output.detail|CKE_CALL_GRAPH_OUTPUT_DETAIL|生成方法完整调用链文件时的详细程度<br>0: 最详细 完整类名+方法名+方法参数+返回类型<br>1: 详细 完整类名+方法名+方法参数<br>2: 中等 完整类名+方法名<br>3: 最简单 简单类名（对于同名类展示完整类名）+方法名|
|call.graph.return.in.memory|CKE_CALL_GRAPH_RETURN_IN_MEMORY|生成方法完整调用链文件时，是否在内存中返回调用链数据<br>不能与 call.graph.write.to.file 开关同时设置为false|
|call.graph.write.to.file|CKE_CALL_GRAPH_WRITE_TO_FILE|生成方法完整调用链文件时，是否将调用链数据写入文件<br>不能与 call.graph.return.in.memory 同时设置为false|
|db.insert.batch.size|CKE_DB_INSERT_BATCH_SIZE|批量写入数据库时每次插入的数量|
|el.debug.mode|CKE_EL_DEBUG_MODE|是否开启表达式执行调试模式，若开启会在应用日志中输出表达式执行时的详细信息|
|el.ignore.data.max.line.num|CKE_EL_IGNORE_DATA_MAX_LINE_NUM|EL表达式忽略数据文件的最大行数，默认10万行|
|gen.call.graph.depth.limit|CKE_GEN_CALL_GRAPH_DEPTH_LIMIT|生成方法完整调用链文件时，允许生成的方法完整调用链深度限制，默认为0，小于等于0代表不限制，若需要限制请设置大于0的值|
|gen.call.graph.num.limit|CKE_GEN_CALL_GRAPH_NUM_LIMIT|生成方法完整调用链文件时，每个方法允许生成的方法调用数量限制，默认为0，小于等于0代表不限制，若需要限制请设置大于0的值|
|ignore.dup.callee.in.one.caller|CKE_IGNORE_DUP_CALLEE_IN_ONE_CALLER|生成向下的方法完整调用链文件时，在一个调用方法中出现多次的被调用方法（包含方法调用业务功能数据），是否忽略<br>true: 忽略，false: 不忽略|
|output.dir.flag|CKE_OUTPUT_DIR_FLAG|生成方法完整调用链文件的目录名中的标志<br>完整目录名使用{app.name}{output.dir.flag}_{当前时间}<br>默认为空|
|output.dir.name|CKE_OUTPUT_DIR_NAME|生成方法完整调用链文件的目录名<br>非空时优先使用本参数作为目录名，忽略 output.dir.flag<br>默认为空，使用 output.dir.flag 参数说明的格式|
|output.root.path|CKE_OUTPUT_ROOT_PATH|生成方法完整调用链文件的根目录路径，以"/"或"\\"作为分隔符，末尾是否为分隔符不影响<br>默认为当前目录|
|thread.num|CKE_THREAD_NUM|并发处理线程数量/数据源连接池数量<br>若超过了需要处理的任务数量，会使用任务数量作为线程数量|

### 3.1.2. _jacg_config/config_db.properties

- 配置文件枚举类名

ConfigDbKeyEnum

|参数名称|参数枚举名|参数说明|
|---|---|---|
|db.h2.file.path|CDKE_DB_H2_FILE_PATH|H2数据库文件路径（仅当使用H2数据库时需要指定），后缀“.mv.db”支持指定，也支持不指定<br>需要使用绝对路径或相对路径。若指定为相对路径，则需要以 ./ 开头，为相对当前运行的Java应用根目录的相对路径<br>示例：D:/build/jacg_h2db.mv.db<br>示例：./build/jacg_h2db.mv.db<br>示例：D:/build/jacg_h2db<br>示例：./build/jacg_h2db|
|db.table.suffix|CDKE_DB_TABLE_SUFFIX|数据库表后缀，默认使用空不需要指定|
|db.use.h2|CDKE_DB_USE_H2|是否使用H2数据库，true: 使用，false: 不使用|
|slow.query.row.num|CDKE_SLOW_QUERY_ROW_NUM|数据库慢查询监控，查询结果数量阈值，查询结果数量大于该值时记录慢查询日志|
|slow.query.switch|CDKE_SLOW_QUERY_SWITCH|数据库慢查询监控开关，若开启，会在应用日志中打印慢查询相关信息，可搜索“出现慢查询”|
|slow.query.time|CDKE_SLOW_QUERY_TIME|数据库慢查询监控，时间阈值，单位为毫秒，查询耗时大于该值时记录慢查询日志|

## 3.2. 当前有使用的区分顺序的其他配置参数

- 配置文件枚举类名

OtherConfigFileUseListEnum

|配置文件名称|配置文件说明|配置文件枚举常量名|
|---|---|---|
|_jacg_extensions/method_annotation_formatter.properties|定义在生成方法完整调用链时，显示方法注解信息的扩展类完整类名（每行指定一项配置，可指定多行）<br>需要是 com.adrninistrator.jacg.annotation.formatter.AbstractAnnotationFormatter 类的子类<br>假如需要显示方法上的注解，请将默认的方法注解处理类 DefaultAnnotationFormatter 在最后指定<br>假如不需要显示方法上的注解，请将当前参数值置为空|OCFULE_EXTENSIONS_METHOD_ANNOTATION_FORMATTER|

## 3.3. 当前有使用的不区分顺序的其他配置参数

- 配置文件枚举类名

OtherConfigFileUseSetEnum

|配置文件名称|配置文件说明|配置文件枚举常量名|
|---|---|---|

## 3.4. 当前有使用的表达式配置参数

- 配置文件枚举类名

ElConfigEnum

|配置文件名称|配置文件说明|配置文件枚举常量名|
|---|---|---|
|_jacg_gen_all_call_graph/gen_call_graph_ignore_method_call.av|指定生成方法完整调用链时是否跳过解析特定的方法调用，支持通过方法调用类型、调用方法或被调用方法等判断|ECE_GEN_ALL_CALL_GRAPH_IGNORE_METHOD_CALL|

# 4. 主要的配置文件参数

## 4.1. _jacg_config/config.properties

- 配置文件枚举类名

ConfigKeyEnum

|参数名称|参数说明|参数枚举名|当前使用参数值|
|---|---|---|---|
|app.name|当前应用的调用关系写入数据库里的表名后缀<br>留空时使用固定表名 jacg_关键字（无后缀，便于跨项目复用与AI查询）<br>非空时表名形如 jacg_关键字_app.name（用于多项目共享同一数据库时区分表名）<br>不能包含字符-，可使用_|CKE_APP_NAME||
|thread.num|并发处理线程数量/数据源连接池数量<br>若超过了需要处理的任务数量，会使用任务数量作为线程数量|CKE_THREAD_NUM|20|
|db.insert.batch.size|批量写入数据库时每次插入的数量|CKE_DB_INSERT_BATCH_SIZE|1000|
|output.root.path|生成方法完整调用链文件的根目录路径，以"/"或"\\"作为分隔符，末尾是否为分隔符不影响<br>默认为当前目录|CKE_OUTPUT_ROOT_PATH||
|output.dir.flag|生成方法完整调用链文件的目录名中的标志<br>完整目录名使用{app.name}{output.dir.flag}_{当前时间}<br>默认为空|CKE_OUTPUT_DIR_FLAG||
|output.dir.name|生成方法完整调用链文件的目录名<br>非空时优先使用本参数作为目录名，忽略 output.dir.flag<br>默认为空，使用 output.dir.flag 参数说明的格式|CKE_OUTPUT_DIR_NAME||
|call.graph.output.detail|生成方法完整调用链文件时的详细程度<br>0: 最详细 完整类名+方法名+方法参数+返回类型<br>1: 详细 完整类名+方法名+方法参数<br>2: 中等 完整类名+方法名<br>3: 最简单 简单类名（对于同名类展示完整类名）+方法名|CKE_CALL_GRAPH_OUTPUT_DETAIL|1|
|ignore.dup.callee.in.one.caller|生成向下的方法完整调用链文件时，在一个调用方法中出现多次的被调用方法（包含方法调用业务功能数据），是否忽略<br>true: 忽略，false: 不忽略|CKE_IGNORE_DUP_CALLEE_IN_ONE_CALLER|false|
|call.graph.gen.json.caller|生成向下的方法完整调用链文件时，是否输出JSON格式的方法完整调用链文件|CKE_CALL_GRAPH_GEN_JSON_CALLER|false|
|gen.call.graph.num.limit|生成方法完整调用链文件时，每个方法允许生成的方法调用数量限制，默认为0，小于等于0代表不限制，若需要限制请设置大于0的值|CKE_GEN_CALL_GRAPH_NUM_LIMIT|10000|
|gen.call.graph.depth.limit|生成方法完整调用链文件时，允许生成的方法完整调用链深度限制，默认为0，小于等于0代表不限制，若需要限制请设置大于0的值|CKE_GEN_CALL_GRAPH_DEPTH_LIMIT|15|
|call.graph.write.to.file|生成方法完整调用链文件时，是否将调用链数据写入文件<br>不能与 call.graph.return.in.memory 同时设置为false|CKE_CALL_GRAPH_WRITE_TO_FILE|false|
|call.graph.return.in.memory|生成方法完整调用链文件时，是否在内存中返回调用链数据<br>不能与 call.graph.write.to.file 开关同时设置为false|CKE_CALL_GRAPH_RETURN_IN_MEMORY|true|
|call.graph.file.short.mode|生成方法完整调用链文件时，文件名是否使用更短的模式，以避免超过Windows文件系统支持的长度<br>若是，则文件名仅包含对应方法的HASH+长度；若否，则文件名还会包含方法的唯一类名及方法名|CKE_CALL_GRAPH_FILE_SHORT_MODE|false|
|el.debug.mode|是否开启表达式执行调试模式，若开启会在应用日志中输出表达式执行时的详细信息|CKE_EL_DEBUG_MODE|false|
|el.ignore.data.max.line.num|EL表达式忽略数据文件的最大行数，默认10万行|CKE_EL_IGNORE_DATA_MAX_LINE_NUM|100000|

# 5. 主要的配置文件参数

## 5.1. _jacg_config/config_db.properties

- 配置文件枚举类名

ConfigDbKeyEnum

|参数名称|参数说明|参数枚举名|当前使用参数值|
|---|---|---|---|
|db.use.h2|是否使用H2数据库，true: 使用，false: 不使用|CDKE_DB_USE_H2|true|
|db.h2.file.path|H2数据库文件路径（仅当使用H2数据库时需要指定），后缀“.mv.db”支持指定，也支持不指定<br>需要使用绝对路径或相对路径。若指定为相对路径，则需要以 ./ 开头，为相对当前运行的Java应用根目录的相对路径<br>示例：D:/build/jacg_h2db.mv.db<br>示例：./build/jacg_h2db.mv.db<br>示例：D:/build/jacg_h2db<br>示例：./build/jacg_h2db|CDKE_DB_H2_FILE_PATH|D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261201191603306/h2db/jacg|
|db.table.suffix|数据库表后缀，默认使用空不需要指定|CDKE_DB_TABLE_SUFFIX||
|slow.query.switch|数据库慢查询监控开关，若开启，会在应用日志中打印慢查询相关信息，可搜索“出现慢查询”|CDKE_SLOW_QUERY_SWITCH|true|
|slow.query.time|数据库慢查询监控，时间阈值，单位为毫秒，查询耗时大于该值时记录慢查询日志|CDKE_SLOW_QUERY_TIME|200|
|slow.query.row.num|数据库慢查询监控，查询结果数量阈值，查询结果数量大于该值时记录慢查询日志|CDKE_SLOW_QUERY_ROW_NUM|5000|

# 6. 不区分顺序的其他配置参数

## 6.1. _jacg_gen_all_call_graph/method_class_4caller.properties

- 配置文件枚举类名与常量名

OtherConfigFileUseSetEnum.OCFUSE_METHOD_CLASS_4CALLER

- 参数说明

```
(作用) 生成指定类调用或方法向下的方法完整调用链时的配置文件（每行指定一项配置，可指定多行）
(内容) 指定需要生成的类名+方法前缀/代码行号，可指定起始代码行号、结束代码行号
(格式1) {类名}
(格式2) {类名}:{方法名}
(格式3) {类名}:{方法名}({参数})
(格式4) {类名}:{方法名}({参数}):{方法返回类型}
(格式5) {类名}:{代码行号}
(格式6) 以上格式2~5可后缀 {起始代码行号}-{结束代码行号}，用于控制输出范围
(格式说明) 假如仅指定了{类名}，则会处理对应类的所有方法
(格式说明) {类名}可指定简单类名或完整类名；若存在同名类，则需要指定完整类名
(格式说明) 若存在同名方法，则需要指定方法参数以区分
(格式说明) {代码行号}用于定位对应的方法，不是控制输出范围；如C:f1()方法代码起止行号范围为{100,203}，则可指定以上范围的任意数字代表需要处理C:f1()方法
(格式说明) {起始代码行号}-{结束代码行号}为可选参数，仅向下调用链支持；若不指定则输出指定的整个方法向下的方法完整调用链；若指定则输出方法指定行号范围内向下的方法完整调用链，即 >= 起始代码行号 且 <= 结束代码行号的范围
(格式说明) {方法返回类型}需要指定完整类型
(示例)
Test1
com.test.Test1
Test1:func1
Test1:func1 139-492
Test1:func1(
Test1:func1(java.lang.String)
Test1:func1(java.lang.String) 139-492
com.test.Test1:func1 395-1358
com.test.Test1:func1(
com.test.Test1:func1(java.lang.String)
com.test.Test1:func1(java.lang.String):java.lang.String
com.test.Test1:func1(java.lang.String):java.lang.String 395-1358
Test1:139
Test1:139 139-492
```

- 当前使用参数值

```
com.github.stazxr.zblog.base.service.impl.UserServiceImpl:checkUsernameExist(com.github.stazxr.zblog.base.domain.entity.User)
```

## 6.2. _jacg_gen_all_call_graph/caller_graph_callee_arg_type_polymorphism.properties

- 配置文件枚举类名与常量名

OtherConfigFileUseSetEnum.OCFUSE_CALLER_GRAPH_CALLEE_ARG_TYPE_POLYMORPHISM

- 参数说明

```
(作用) 生成向下方法完整调用链时，指定哪些方法参数作为被调用对象涉及多态时的类型替换（每行指定一项配置，可指定多行）
(作用) 即对被调用类型使用实际传入的子类类型替换方法参数定义的父类类型
(前提) 使用 java-callgraph2 组件解析方法调用时需要将 parse.method.call.type.value 参数值设置为 true
(限制) 仅支持获取被调用方法被直接调用（没有嵌套多层调用）时的子类类型
(限制) 仅支持调用被调用方法时使用一种子类类型，不支持多种
(格式1) {参数作为被调用对象时需要替换被调用类型的完整方法}={对应的参数序号，从1开始}
(格式2) {参数作为被调用对象时需要替换被调用类型的完整方法}:{方法返回类型}={对应的参数序号，从1开始}
(示例)
a.b.C:f1(int,a.b.Super)=2
a.b.C:f1(int,a.b.Super):java.lang.String=1
```

- 当前使用参数值

```
```

## 6.3. _jacg_business_data_type/business_data_type_show_4er.properties

- 配置文件枚举类名与常量名

OtherConfigFileUseSetEnum.OCFUSE_BUSINESS_DATA_TYPE_SHOW_4ER

- 参数说明

```
生成向下的方法完整调用链时，指定默认支持的业务功能数据需要显示哪些类型。若不指定则不显示
默认支持的业务功能数据类型参考 DefaultBusinessDataTypeEnum 枚举类，supportEr=true的type
method_call_info
method_arg_generics_type
method_return_generics_type
mybatis_mysql_table
mybatis_mysql_write_table
```

- 当前使用参数值

```
```

# 7. 区分顺序的其他配置参数

## 7.1. _jacg_extensions/method_annotation_formatter.properties

- 配置文件枚举类名与常量名

OtherConfigFileUseListEnum.OCFULE_EXTENSIONS_METHOD_ANNOTATION_FORMATTER

- 参数说明

```
定义在生成方法完整调用链时，显示方法注解信息的扩展类完整类名（每行指定一项配置，可指定多行）
需要是 com.adrninistrator.jacg.annotation.formatter.AbstractAnnotationFormatter 类的子类
假如需要显示方法上的注解，请将默认的方法注解处理类 DefaultAnnotationFormatter 在最后指定
假如不需要显示方法上的注解，请将当前参数值置为空
```

- 当前使用参数值

```
com.adrninistrator.jacg.annotation.formatter.SpringMvcRequestMappingFormatter
com.adrninistrator.jacg.annotation.formatter.SpringTransactionalFormatter
com.adrninistrator.jacg.annotation.formatter.DefaultAnnotationFormatter
```

# 8. 表达式配置参数

## 8.1. _jacg_gen_all_call_graph/gen_call_graph_ignore_method_call.av

- 配置文件枚举类名与常量名

ElConfigEnum.ECE_GEN_ALL_CALL_GRAPH_IGNORE_METHOD_CALL

- 参数说明

指定生成方法完整调用链时是否跳过解析特定的方法调用，支持通过方法调用类型、调用方法或被调用方法等判断

- 允许使用的变量

|变量名称|变量类型|变量描述|变量值示例|
|---|---|---|---|
|method_call_type|String|方法调用类型<br>参考 JavaCG2CallTypeEnum 类|VIR INT SPE STA DYN _SPR_ACT_I _SPR_ACT_C _ACT_I _ACT_C _ITF _BSM _LM _RIR1 _RIR2 _CIC1 _CIC2 _TCID1 _TCID2 _TCWRID1 _TCWRID2 _TSR _SCC _CCS _CCS_SPE _CCS_I _CCID _ICID _MA _MAA ILLEGAL|
|er_class_name|String|调用方完整类名|a.b.Class1|
|er_package_name|String|调用方完整包名<br>不会以.结束|a.b|
|er_simple_class_name|String|调用方简单类名|Class1|
|er_method_name|String|调用方方法名<br>不包括括号及方法参数|method1|
|er_method_arg_num|int|调用方方法参数数量|0<br>1|
|er_full_method|String|调用方完整方法<br>包括括号及方法参数|a.b.Class1:method1(int)|
|ee_class_name|String|被调用方完整类名|a.b.Class1|
|ee_package_name|String|被调用方完整包名<br>不会以.结束|a.b|
|ee_simple_class_name|String|被调用方简单类名|Class1|
|ee_method_name|String|被调用方方法名<br>不包括括号及方法参数|method1|
|ee_method_arg_num|int|被调用方方法参数数量|0<br>1|
|ee_full_method|String|被调用方完整方法<br>包括括号及方法参数|a.b.Class1:method1(int)|
|flags_enum|List<String>|方法调用标志枚举<br>指定 MethodCallFlagsEnum 类的常量名称，代表需要处理包含/不包含哪些标志的方法调用<br>如 MCFE_ER_METHOD_ANNOTATION|MCFE_ER_METHOD_ANNOTATION	调用方法有注解<br>MCFE_EE_METHOD_ANNOTATION	被调用方法有注解<br>MCFE_METHOD_CALL_INFO	存在方法调用信息<br>MCFE_EE_ARGS_WITH_GENERICS_TYPE	被调用方法参数存在泛型类型<br>MCFE_ER_ARGS_WITH_GENERICS_TYPE	调用方法参数存在泛型类型<br>MCFE_EE_MYBATIS_MAPPER	被调用方法为Mybatis Mapper<br>MCFE_EE_MYBATIS_MAPPER_WRITE	被调用方法为Mybatis写数据库的Mapper方法<br>MCFE_EE_BUSINESS_DATA	被调用方法存在业务功能数据<br>MCFE_EE_RETURN_WITH_GENERICS_TYPE	被调用方法返回存在泛型类型<br>MCFE_ER_RETURN_WITH_GENERICS_TYPE	调用方法返回存在泛型类型<br>MCFE_EE_DTO_GET_SET_METHOD	被调用方法属于dto的get/set方法|

- 当前使用参数值

```
```

