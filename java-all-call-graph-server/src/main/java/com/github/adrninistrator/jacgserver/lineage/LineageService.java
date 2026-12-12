package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.adrninistrator.jacg.handler.spring.SpringHandler;
import com.adrninistrator.jacg.handler.dto.spring.SpringControllerInfo;
import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.dto.annotation.BaseAnnotationAttribute;
import com.adrninistrator.jacg.dto.annotation.StringAnnotationAttribute;
import com.adrninistrator.jacg.dto.annotation.ListStringAnnotationAttribute;
import com.adrninistrator.jacg.handler.mybatis.MybatisMsFormatedSqlHandler;
import com.adrninistrator.jacg.handler.mybatis.MyBatisMSMapperEntityHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MyBatisMSFormatedSql;
import com.github.adrninistrator.jacgserver.service.ConfigService;
import com.github.adrninistrator.jacgserver.service.impl.ExecuteServiceImpl;
import com.github.adrninistrator.jacgserver.service.ExecutionRecordService;
import com.github.adrninistrator.jacgserver.constant.Constants;

import java.util.*;
import java.util.function.Function;

import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;

import com.github.adrninistrator.jacgserver.lineage.sql.*;
import org.springframework.stereotype.Service;

@Service
public class LineageService {
    private final ConfigService config;
    private final ExecuteServiceImpl execute;
    private final ExecutionRecordService records;
    private final LineageEngineAdapter engine = new LineageEngineAdapter();

    public LineageService(ConfigService config, ExecuteServiceImpl execute, ExecutionRecordService records) {
        this.config = config;
        this.execute = execute;
        this.records = records;
    }

    public static Map<String, Object> map(Object... values) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) m.put((String) values[i], values[i + 1]);
        return m;
    }

    private static long elapsed(long start) {
        return (System.nanoTime() - start) / 1000000L;
    }

    private String directory(String project, boolean up) {
        if (project == null || !project.matches("[a-zA-Z0-9_-]+")) throw new IllegalArgumentException("非法项目 ID");
        if (execute.isProjectExecuting(project) || records.getLatestSuccessByProjectId(project) == null)
            throw new IllegalStateException("请先完成项目静态分析");
        String id = execute.getDefaultTemplateId(project, up ? Constants.DIRECTION_CALLEE : Constants.DIRECTION_CALLER);
        if (id == null || execute.isTemplateExecuting(id)) throw new IllegalStateException("默认模板不存在或正在执行");
        String dir = config.findTemplateDir(id, project);
        if (dir == null) throw new IllegalStateException("默认模板目录不存在");
        return dir;
    }

    public synchronized List<Map<String, Object>> search(String project, String input) {
        return searchDirectory(directory(project, true), input);
    }

    public List<Map<String, Object>> searchDirectory(String dir, String input) {
        if (input == null || input.indexOf(':') < 1) throw new IllegalArgumentException("请输入 类全路径:方法");
        int colon = input.indexOf(':');
        int paren = input.indexOf('(', colon);
        String cls = input.substring(0, colon), name = input.substring(colon + 1, paren < 0 ? input.length() : paren);
        List<Map<String, Object>> result = new ArrayList<>();
        try (MethodInfoHandler h = new MethodInfoHandler(engine.configuration(dir))) {
            List<WriteDbData4MethodInfo> found = h.queryMethodInfoByClassMethod(cls, name);
            if (found == null) return result;
            for (WriteDbData4MethodInfo m : found) {
                if (!cls.equals(m.getClassName())) continue;
                String signature = m.getFullMethod();
                if (paren >= 0 && !input.equals(m.getFullMethod()) && !input.equals(signature + ":" + m.getReturnType()))
                    continue;
                result.add(map("signature", signature, "returnType", m.getReturnType(), "methodHash", m.getMethodHash()));
            }
        }
        return result;
    }

    public synchronized Map<String, Object> query(String project, String signature, int depth) {
        String up = directory(project, true), down = directory(project, false);
        Map<String, Object> result = queryDirectories(up, down, signature, depth);
        result.put("projectId", project);
        return result;
    }

    public Map<String, Object> queryDirectories(String up, String down, String signature, int depth) {
        Map<String, Object> result = queryInternal(up, down, signature, depth, null, new LinkedHashMap<>());
        ResourceLineageIntegration.attach(result, down, engine);
        return result;
    }

    public synchronized Map<String, Object> query(ServiceLineageContext context, String signature, int depth) {
        return query(context, signature, depth, null);
    }

    /**
     * Explicit opt-in with a prebuilt index belonging to this analysis batch.
     */
    public synchronized Map<String, Object> query(ServiceLineageContext context, String signature, int depth, LiteFlowIndex index) {
        Map<String, Object> timing = new LinkedHashMap<>();
        long stage = System.nanoTime();
        Map<String, Object> result = queryInternal(context.upDir, context.downDir, signature, depth, context.sqlService, timing, index);
        timing.put("graphTotalMs", elapsed(stage));
        stage = System.nanoTime();
        JdbcLineageIntegration.attach(result, context, engine);
        timing.put("jdbcMs", elapsed(stage));
        stage = System.nanoTime();
        LineageImpactAssembler.assemble(result, context);
        timing.put("impactMs", elapsed(stage));
        stage = System.nanoTime();
        ResourceLineageIntegration.attach(result, context.downDir, engine, context.properties);
        timing.put("resourceMs", elapsed(stage));
        result.put("serviceTiming", timing);
        result.put("resourcesLocation", context.resourcesLocation);
        return result;
    }

    private Map<String, Object> queryInternal(String up, String down, String signature, int depth, SqlLineageService independent, Map<String, Object> timing) {
        return queryInternal(up, down, signature, depth, independent, timing, null);
    }

    private Map<String, Object> queryInternal(String up, String down, String signature, int depth, SqlLineageService independent, Map<String, Object> timing, LiteFlowIndex index) {
        long stage = System.nanoTime();
        if (depth < 1 || depth > 50) throw new IllegalArgumentException("深度范围 1-50");
        List<Map<String, Object>> matches = searchDirectory(up, signature);
        if (matches.size() != 1) throw new IllegalArgumentException("方法不存在或存在重载，请先搜索并选择完整签名");
        String exact = (String) matches.get(0).get("signature");
        if (searchDirectory(down, exact).size() != 1) throw new IllegalStateException("上下游模板方法不一致");
        List<String> warnings = new ArrayList<>();
        timing.put("lookupMs", elapsed(stage));
        stage = System.nanoTime();
        Map<String, Object> upstream = indexedDirection(up, exact, true, depth, warnings, independent, index);
        timing.put("upstreamMs", elapsed(stage));
        stage = System.nanoTime();
        Map<String, Object> downstream = indexedDirection(down, exact, false, depth, warnings, independent, index);
        timing.put("downstreamMs", elapsed(stage));
        Map<String, Object> result = map("target", exact, "maxDepth", depth, "warnings", warnings, "upstream", upstream, "downstream", downstream);
        if (index != null) {
            for (LiteFlowIndex.Row row : index.rowsOfKind(LiteFlowIndex.Kind.DIAGNOSTIC))
                warnings.add("LITEFLOW_INDEX: " + row.from + " | " + row.evidence);
            result.put("liteflowEnabled", true);
        }
        warnings.add("静态分析候选路径；受模板过滤、深度及数量限制影响，不保证完整。Feign 不跨服务。");
        if (independent == null) warnings.add("旧接口：SQL 仅返回首条已解析 XML SQL；未启用 JDBC 血缘。");
        return result;
    }

    private Map<String, Object> indexedDirection(String dir, String signature, boolean up, int depth,
                                                 List<String> warnings, SqlLineageService independent, LiteFlowIndex index) {
        if (index == null || index.rowsOfKind(LiteFlowIndex.Kind.ENTRY).isEmpty())
            return direction(dir, signature, up, depth, warnings, independent);
        try (MethodInfoHandler methods = new MethodInfoHandler(engine.configuration(dir))) {
            MethodCallHandler calls = new MethodCallHandler(methods.getDbOperWrapper());
            Map<Integer, WriteDbData4MethodCall> evidence = new HashMap<>();
            Function<Integer, WriteDbData4MethodCall> lookup = id -> {
                if (!evidence.containsKey(id)) evidence.put(id, calls.queryMethodCallByCallId(id));
                return evidence.get(id);
            };
            LiteFlowForwardTraversal.Runner runner = (roots, remaining) -> engine.runBatch(dir, roots, up, remaining);
            LiteFlowForwardTraversal.Result traversal = up
                    ? new LiteFlowReverseTraversal(index, runner, hash -> {
                WriteDbData4MethodInfo method = methods.queryMethodInfoByMethodHash(hash);
                return method == null ? null : method.getFullMethod();
            }, lookup).query(signature, depth)
                    : new LiteFlowForwardTraversal(index, runner).query(signature, depth);
            boolean fused = traversal.paths.stream().anyMatch(path -> path.stream().anyMatch(step -> step.frameworkEdge != null));
            if (!fused) {
                warnings.addAll(traversal.diagnostics);
                Map<String, Object> graph = direction(dir, signature, up, depth, warnings, independent);
                graph.put("liteflowQueryDiagnostics", new ArrayList<>(traversal.diagnostics));
                return graph;
            }
            List<String> queryDiagnostics = new ArrayList<>();
            Map<String, Object> graph = direction(dir, signature, up, depth, queryDiagnostics, independent, traversal, lookup);
            warnings.addAll(queryDiagnostics);
            graph.put("liteflowQueryDiagnostics", queryDiagnostics);
            graph.put("liteflowRunnerRuns", traversal.runnerRuns);
            return graph;
        }
    }

    private Map<String, Object> direction(String dir, String signature, boolean up, int depth, List<String> warnings, SqlLineageService independent) {
        return direction(dir, signature, up, depth, warnings, independent, null, null);
    }

    // B-04 adapter; traversal selection and lifecycle wiring belong to B-05.
    Map<String, Object> direction(String dir, String signature, boolean up, int depth, List<String> warnings,
                                  SqlLineageService independent, LiteFlowForwardTraversal.Result traversal,
                                  Function<Integer, WriteDbData4MethodCall> lookup) {
        Map<String, ? extends List<? extends MethodCallLineData>> graphs = traversal == null
                ? engine.run(dir, signature, up, depth) : Collections.emptyMap();
        List<Map<String, Object>> nodes = new ArrayList<>(), edges = new ArrayList<>(), paths = new ArrayList<>();
        Map<String, Map<String, Object>> metadata = new HashMap<>();
        if (traversal == null && graphs.isEmpty()) warnings.add((up ? "上游" : "下游") + " Runner 未返回调用链");
        try (MethodInfoHandler methods = new MethodInfoHandler(engine.configuration(dir))) {
            SpringHandler spring = new SpringHandler(methods.getDbOperWrapper());
            AnnotationHandler annotations = new AnnotationHandler(methods.getDbOperWrapper());
            MybatisMsFormatedSqlHandler sql = independent != null ? null : new MybatisMsFormatedSqlHandler(methods.getDbOperWrapper());
            MyBatisMSMapperEntityHandler tables = independent != null ? null : new MyBatisMSMapperEntityHandler(methods.getDbOperWrapper());
            Map<String, List<String>> apis = new HashMap<>();
            if (up) for (SpringControllerInfo c : spring.queryAllControllerInfo())
                apis.computeIfAbsent(c.getFullMethod() + ":" + c.getReturnType(), k -> new ArrayList<>()).add(c.getShowUri());
            Set<String> feign = Collections.emptySet(); // Feign is classified by call-site integration.
            Map<String, WriteDbData4MethodInfo> rawMethods = new HashMap<>();
            Function<MethodCallLineData, Map<String, Object>> classifier = line -> {
                String full = line.getActualFullMethod(), ret = line.getMethodReturnType();
                String key = full + ":" + ret + ":" + line.getRawMethodHash();
                Map<String, Object> info = metadata.get(key);
                if (info == null) {
                    info = map("method", full, "returnType", ret, "types", new ArrayList<String>(), "details", new ArrayList<Object>());
                    classify(info, full, ret, up, apis, feign, annotations, sql, tables, independent);
                    if (!up && line.getRawMethodHash() != null && !Objects.equals(line.getRawMethodHash(), line.getActualMethodHash())) {
                        String hash = line.getRawMethodHash();
                        if (!rawMethods.containsKey(hash))
                            rawMethods.put(hash, methods.queryMethodInfoByMethodHash(hash));
                        WriteDbData4MethodInfo raw = rawMethods.get(hash);
                        if (raw != null)
                            classify(info, raw.getFullMethod(), raw.getReturnType(), false, apis, feign, annotations, sql, tables, independent);
                    }
                    metadata.put(key, info);
                }
                return info;
            };
            if (traversal != null)
                return LiteFlowResourceGraph.assemble(traversal, up, depth, lookup, classifier, warnings);
            for (List<? extends MethodCallLineData> lines : graphs.values()) {
                List<Map<String, Object>> stack = new ArrayList<>();
                for (MethodCallLineData line : lines) {
                    int level = line.getMethodCallLevel();
                    while (stack.size() > level && !stack.isEmpty()) stack.remove(stack.size() - 1);
                    if (level < 0 || stack.size() != level) throw new IllegalStateException("调用链层级异常: " + level);
                    Map<String, Object> info = classifier.apply(line);
                    Map<String, Object> node = new LinkedHashMap<>(info);
                    String id = (up ? "u" : "d") + nodes.size();
                    node.putAll(map("id", id, "level", level, "methodHash", line.getActualMethodHash(), "rawMethodHash", line.getRawMethodHash(), "cycleLevel", line.getCycleCallLevel()));
                    nodes.add(node);
                    if (!stack.isEmpty()) {
                        Object parent = stack.get(stack.size() - 1).get("id");
                        edges.add(map("source", up ? id : parent, "target", up ? parent : id, "callId", line.getMethodCallId(), "lineNumber", line.getCallerLineNumber(), "callType", line.getCallType()));
                    }
                    stack.add(node);
                    if (!((List<?>) info.get("types")).isEmpty()) {
                        List<Object> ids = new ArrayList<>();
                        for (Map<String, Object> n : stack) ids.add(n.get("id"));
                        if (up) Collections.reverse(ids);
                        paths.add(map("nodeIds", ids, "endpointId", id, "types", info.get("types")));
                    }
                }
            }
        }
        return map("nodes", nodes, "edges", edges, "paths", paths);
    }

    @SuppressWarnings("unchecked")
    private void classify(Map<String, Object> info, String full, String ret, boolean up, Map<String, List<String>> apis, Set<String> feign, AnnotationHandler ann, MybatisMsFormatedSqlHandler sql, MyBatisMSMapperEntityHandler tables, SqlLineageService independent) {
        if (full == null || full.indexOf(':') < 0) return;
        List<String> types = (List<String>) info.get("types");
        List<Object> details = (List<Object>) info.get("details");
        if (up) {
            List<String> uri = apis.get(full + ":" + ret);
            if (uri != null) {
                types.add("API");
                Map<String, Map<String, Object>> mappings = new LinkedHashMap<>();
                Map<String, Map<String, BaseAnnotationAttribute>> all = ann.queryAnnotationMap4MethodWithReturnType(full, ret);
                if (all != null) all.forEach((name, attrs) -> mappings.put(name, attributes(attrs)));
                Set<String> httpMethods = ApiHttpMethods.resolve(mappings, attributes(ann.queryAnnotationAttributes4Class(
                        full.substring(0, full.indexOf(':')), ApiHttpMethods.PREFIX + "RequestMapping")));
                details.add(map("type", "API", "method", full, "uris", uri, "httpMethods", httpMethods,
                        "apiEndpoints", ApiHttpMethods.endpoints(uri, httpMethods)));
            }
            return;
        }
        int colon = full.indexOf(':'), paren = full.indexOf('(', colon);
        if (paren < 0) return;
        String cls = full.substring(0, colon), method = full.substring(colon + 1, paren);
        if (feign.contains(cls)) {
            if (!types.contains("FEIGN")) types.add("FEIGN");
            Map<String, Object> mappings = new LinkedHashMap<>();
            Map<String, Map<String, BaseAnnotationAttribute>> all = ann.queryAnnotationMap4MethodWithReturnType(full, ret);
            if (all != null) all.forEach((k, v) -> {
                if (k.startsWith("org.springframework.web.bind.annotation.") && k.endsWith("Mapping"))
                    mappings.put(k, attributes(v));
            });
            details.add(map("type", "FEIGN", "method", full, "client", attributes(ann.queryAnnotationAttributes4Class(cls, "org.springframework.cloud.openfeign.FeignClient")), "mappings", mappings));
        }
        if (independent != null) {
            List<Map<String, Object>> hits = LineageImpactAssembler.sqlDetails(independent, full);
            Map<String, Map<String, BaseAnnotationAttribute>> all = ann.queryAnnotationMap4MethodWithReturnType(full, ret);
            if (all != null) {
                all.forEach((annotation, attrs) -> {
                    List<SqlLineageResult> variants = MybatisAnnotationSqlExtractor.extract(annotation, attributes(attrs).get("value"), independent.dialect());

                    if (!variants.isEmpty()) {
                        Map<String, Object> detail = StatementEvidence.build(cls, method, variants);

                        detail.putAll(map("type", "MYBATIS", "method", full, "source", "MAPPER_ANNOTATION", "annotation", annotation));

                        hits.add(detail);
                    }
                });
            }
            if (!hits.isEmpty()) {
                if (!types.contains("MYBATIS")) types.add("MYBATIS");
                for (Map<String, Object> hit : hits) if (!details.contains(hit)) details.add(hit);
            } else if (independent.scanResult().index.hasNamespace(cls)) {
                if (!types.contains("MAPPER_UNRESOLVED")) types.add("MAPPER_UNRESOLVED");
            }
            return;
        }
        if (sql.checkClassMyBatisMapper(cls)) {
            WriteDbData4MyBatisMSFormatedSql row = sql.queryMapperSqlHash(cls, method);
            if (row != null) {
                if (!types.contains("MYBATIS")) types.add("MYBATIS");
                details.add(map("type", "MYBATIS", "method", full, "sql", row.getFormatedSql(), "xml", row.getXmlFilePath(), "sqlId", row.getSqlId(), "tables", tables.queryMyBatisMySqlTableInfo(cls, method)));
            }
        }
    }

    private Map<String, Object> attributes(Map<String, BaseAnnotationAttribute> attrs) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (attrs != null) attrs.forEach((k, v) -> {
            if (v instanceof StringAnnotationAttribute)
                result.put(k, ((StringAnnotationAttribute) v).getAttributeString());
            else if (v instanceof ListStringAnnotationAttribute)
                result.put(k, ((ListStringAnnotationAttribute) v).getAttributeList());
            else result.put(k, "未解析属性类型");
        });
        return result;
    }
}
