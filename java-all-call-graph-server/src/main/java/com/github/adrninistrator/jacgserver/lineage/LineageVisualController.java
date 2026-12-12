package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.change.*;
import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;
import com.github.adrninistrator.jacgserver.lineage.resource.ResourceArgumentResolver;
import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.classes.ClassInfoHandler;
import com.adrninistrator.jacg.handler.extendsimpl.JACGExtendsImplHandler;
import com.adrninistrator.jacg.handler.method.*;
import com.adrninistrator.jacg.handler.methodcall.*;

import java.util.function.Predicate;

import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.adrninistrator.jacgserver.service.*;
import com.github.adrninistrator.jacgserver.service.impl.ExecuteServiceImpl;
import com.github.adrninistrator.jacgserver.model.vo.ProjectVO;
import com.github.adrninistrator.jacgserver.model.entity.AnalysisExecutionRecord;
import com.github.adrninistrator.jacgserver.model.dto.ExecutionRecordQueryDTO;
import com.github.adrninistrator.jacgserver.constant.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.context.event.EventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.io.IOException;

import com.github.adrninistrator.jacgserver.lineage.config.ServiceResourcesLocator;
import com.github.adrninistrator.jacgserver.lineage.config.LineageVisualConfigService;

import static com.github.adrninistrator.jacgserver.lineage.config.LineageVisualConfigService.*;

@RestController
@RequestMapping("/api/v1/lineage-visual")
@ConditionalOnProperty(name = "lineage.visual.enabled", havingValue = "true", matchIfMissing = true)
public class LineageVisualController {
    private static final Logger LOG = LoggerFactory.getLogger(LineageVisualController.class);
    private final LineageService service;
    private final ProjectService projects;
    private final ConfigService config;
    private final ExecuteServiceImpl execute;
    private final ExecutionRecordService records;
    private final LineageVisualConfigService visualConfig = new LineageVisualConfigService();
    private final ObjectMapper json = new ObjectMapper();
    // Access under the existing controller monitor; at most two project indexes.
    private final Map<String, CachedScan> sqlCache = new LinkedHashMap<>(4, 0.75f, true);
    private final LiteFlowProjectSettings liteFlowSettings = new LiteFlowProjectSettings();
    private final LiteFlowConfigLoader liteFlowConfigLoader = new LiteFlowConfigLoader();
    @Autowired
    private javax.sql.DataSource liteFlowDataSource;
    private LiteFlowSnapshotManager liteFlowSnapshots;

    public LineageVisualController(LineageService service, ProjectService projects, ConfigService config, ExecuteServiceImpl execute, ExecutionRecordService records) {
        this.service = service;
        this.projects = projects;
        this.config = config;
        this.execute = execute;
        this.records = records;
    }

    private static long elapsed(long start) {
        return (System.nanoTime() - start) / 1000000L;
    }

    private ProjectVO project(String id) {
        if (id == null || !id.matches("[a-zA-Z0-9_-]+") || !projects.projectExists(id))
            throw new IllegalArgumentException("项目不存在");
        return projects.getProject(id);
    }

    private String directory(String id, String direction) {
        String template = execute.getDefaultTemplateId(id, direction);
        if (template == null || execute.isTemplateExecuting(template))
            throw new IllegalStateException("默认模板不存在或正在执行");
        String dir = config.findTemplateDir(template, id);
        if (dir == null) throw new IllegalStateException("默认模板目录不存在");
        return dir;
    }

    private Path settings(String id) {
        return Paths.get(config.getProjectConfDir(), id, "lineage-visual.json");
    }

    private ObjectNode settingsRead(String id) throws IOException {
        return visualConfig.read(settings(id).getParent());
    }

    private Snapshot snapshot(String id) throws IOException {
        ProjectVO v = project(id);
        if (execute.isProjectExecuting(id)) throw new IllegalStateException("项目正在分析，请稍后查询");
        AnalysisExecutionRecord record = records.getLatestSuccessByProjectId(id);
        if (record == null) throw new IllegalStateException("请先完成项目静态分析");
        ExecutionRecordQueryDTO q = new ExecutionRecordQueryDTO();
        q.setProjectId(id);
        q.setPageSize(10);
        com.github.adrninistrator.jacgserver.model.vo.ExecutionRecordVO history = records.queryRecords(q);
        if (history == null || history.getRecords() == null || history.getRecords().isEmpty() || !Objects.equals(record.getExecId(), history.getRecords().get(0).getExecId()))
            throw new IllegalStateException("最近分析未成功，请重新执行静态分析");
        List<String> configured = v.getJavacg2Config() == null || v.getJavacg2Config().getListConfig() == null ? null : v.getJavacg2Config().getListConfig().get("OCFULE_JAR_DIR");
        List<String> actual = new ArrayList<>();
        if (record.getJarFiles() != null)
            for (String s : record.getJarFiles().split("\\r?\\n")) if (!s.trim().isEmpty()) actual.add(s.trim());
        if (configured == null || configured.size() != 1 || actual.size() != 1)
            throw new IllegalStateException("当前工作台仅支持单个业务 JAR，请检查项目分析配置");
        Path jar = Paths.get(configured.get(0)).toRealPath();
        if (!jar.equals(Paths.get(actual.get(0)).toRealPath()) || !Files.isRegularFile(jar) || !jar.toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
            throw new IllegalStateException("业务 JAR 与分析记录不一致，或不是单个 JAR 文件");
        long modified = Files.getLastModifiedTime(jar).toMillis();
        if (record.getStartTime() == null || modified > record.getStartTime().getTime())
            throw new IllegalStateException("JAR 已更新，请重新执行静态分析");
        ObjectNode cfg = settingsRead(id);
        Snapshot p = new Snapshot();
        p.id = id;
        p.name = v.getDescription();
        p.source = v.getProjectRootDir();
        p.jar = jar;
        p.modified = modified;
        p.size = Files.size(jar);
        p.execId = record.getExecId();
        p.dialect = SqlDialect.valueOf(cfg.path("dialect").asText("MYSQL")).name();
        p.maxSqlVariants = maxSqlVariants(cfg);
        p.prefix = cfg.path("nestedJarPrefix").asText("");
        p.scanMode = scanMode(cfg);
        p.resourcesMode = resourcesMode(cfg);
        p.resourcesCustom = cfg.path("resourcesCustom").asText("");
        p.resourcesLocation = resources(p.source, p.resourcesMode, p.resourcesCustom);
        p.up = directory(id, Constants.DIRECTION_CALLEE);
        p.down = directory(id, Constants.DIRECTION_CALLER);
        return p;
    }

    private void verify(Snapshot p) throws IOException {
        Snapshot n = snapshot(p.id);
        if (p.maxSqlVariants != n.maxSqlVariants || !Objects.equals(p.execId, n.execId) || !p.jar.equals(n.jar) || p.modified != n.modified || p.size != n.size || !p.up.equals(n.up) || !p.down.equals(n.down) || !Objects.equals(p.source, n.source) || !p.dialect.equals(n.dialect) || !p.prefix.equals(n.prefix) || !p.scanMode.equals(n.scanMode) || !p.resourcesMode.equals(n.resourcesMode) || !p.resourcesCustom.equals(n.resourcesCustom) || p.resourcesLocation.status != n.resourcesLocation.status || !Objects.equals(p.resourcesLocation.resourcesPath, n.resourcesLocation.resourcesPath) || !p.resourcesLocation.candidates.equals(n.resourcesLocation.candidates))
            throw new IllegalStateException("分析数据或配置已变化，请重新查询");
    }

    private Snapshot expected(String id, String execId) throws IOException {
        Snapshot p = snapshot(id);
        if (!Objects.equals(p.execId, execId)) throw new IllegalStateException("分析批次已变化，请刷新项目");
        return p;
    }

    @GetMapping("/projects")
    public List<Map<String, Object>> list() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (ProjectVO p : projects.listProjects())
            result.add(LineageService.map("projectId", p.getProjectId(), "name", p.getDescription()));
        return result;
    }

    @GetMapping("/config")
    public synchronized Map<String, Object> configuration(@RequestParam("projectId") String id) throws IOException {
        ProjectVO v = project(id);
        ObjectNode cfg = settingsRead(id);
        Map<String, Object> r = LineageService.map("name", v.getDescription(), "projectId", id, "sourceRoot", v.getProjectRootDir(), "dialect", cfg.path("dialect").asText("MYSQL"), "nestedJarPrefix", cfg.path("nestedJarPrefix").asText(""), "scanMode", scanMode(cfg), "ready", false);
        Map<String, Object> db = v.getJacgConfig() == null ? null : v.getJacgConfig().getDbConfig();
        r.put("analysisDatabase", db != null && "false".equalsIgnoreCase(String.valueOf(db.get("CDKE_DB_USE_H2"))) ? "MYSQL" : "H2");
        r.put("resourcesMode", resourcesMode(cfg));
        r.put("maxSqlVariants", maxSqlVariants(cfg));
        r.put("resourcesCustom", cfg.path("resourcesCustom").asText(""));
        r.put("resourcesLocation", resources(v.getProjectRootDir(), resourcesMode(cfg), cfg.path("resourcesCustom").asText("")));
        try {
            Snapshot p = snapshot(id);
            r.put("ready", true);
            r.put("execId", p.execId);
            r.put("jar", p.jar.toString());
            r.put("sourceReady", p.source != null && !p.source.trim().isEmpty() && Files.isDirectory(Paths.get(p.source)));
        } catch (IllegalArgumentException | IllegalStateException | IOException e) {
            r.put("message", e.getMessage());
        }
        return r;
    }

    @PutMapping("/config")
    public synchronized Map<String, Object> save(@RequestParam("projectId") String id, @RequestBody ObjectNode input) throws IOException {
        project(id);
        visualConfig.save(settings(id).getParent(), input);
        return configuration(id);
    }

    @GetMapping("/liteflow-dependency")
    public Map<String, Object> liteFlowDependency(@RequestParam("projectId") String id) {
        ProjectVO v = project(id);
        List<String> paths = v.getJavacg2Config() == null || v.getJavacg2Config().getListConfig() == null
                ? null : v.getJavacg2Config().getListConfig().get("OCFULE_JAR_DIR");
        return LiteFlowDependencyDetector.detect(paths);
    }

    @GetMapping("/liteflow-config")
    public synchronized Map<String, Object> readLiteFlowConfig(@RequestParam("projectId") String id) throws IOException {
        project(id);
        return liteFlowSettings.read(settings(id).getParent());
    }

    @PutMapping("/liteflow-config")
    public synchronized Map<String, Object> saveLiteFlowConfig(@RequestParam("projectId") String id,
                                                               @RequestBody ObjectNode input) throws IOException {
        project(id);
        if (execute.isProjectExecuting(id)) throw new IllegalStateException("项目正在分析，请稍后保存");
        return liteFlowSettings.save(settings(id).getParent(), input);
    }

    @GetMapping("/methods")
    public synchronized List<Map<String, Object>> methods(@RequestParam("projectId") String id, @RequestParam("execId") String execId, @RequestParam("method") String method) throws IOException {
        Snapshot p = expected(id, execId);
        List<Map<String, Object>> result = service.searchDirectory(p.up, method);
        verify(p);
        return result;
    }

    @GetMapping("/locate")
    public synchronized ObjectNode locate(@RequestParam("projectId") String id, @RequestParam("execId") String execId, @RequestParam("file") String file, @RequestParam("line") int line, @RequestParam(value = "mode", defaultValue = "FULL_SIGNATURE") MethodMatcher.Mode mode) throws IOException {
        Snapshot p = expected(id, execId);
        if (p.source == null || p.source.trim().isEmpty()) throw new IllegalStateException("请先配置项目源码根目录");
        Path root = Paths.get(p.source).toRealPath(), rel = Paths.get(file);
        if (rel.isAbsolute() || !file.endsWith(".java"))
            throw new IllegalArgumentException("请输入源码根目录下的 Java 相对路径");
        Path source = root.resolve(rel).normalize().toRealPath();
        if (!source.startsWith(root) || !Files.isRegularFile(source))
            throw new IllegalArgumentException("Invalid source path");
        List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
        if (line < 1 || line > lines.size()) throw new IllegalArgumentException("行号超出范围");
        ObjectNode changes = json.createObjectNode();
        changes.putObject(file).putArray("added").addObject().put("line", line).put("content", lines.get(line - 1));
        Map<String, Object> located = new ChangeAnalysisService().analyzeChanges(root, changes, "visual", "demo", "demo", "", "interactive");
        ObjectNode result = new JacgMethodResolver().resolve(json.<ObjectNode>valueToTree(located), p.up, mode);
        verify(p);
        return result;
    }

    @GetMapping("/query")
    public Map<String, Object> query(@RequestParam("projectId") String id, @RequestParam("execId") String execId, @RequestParam("method") String method, @RequestParam(value = "depth", defaultValue = "15") int depth) throws IOException {
        long entered = System.nanoTime();
        synchronized (this) {
            long start = System.nanoTime(), stage = start;
            Map<String, Object> timing = new LinkedHashMap<>();
            timing.put("controllerLockWaitMs", elapsed(entered));
            Snapshot p = expected(id, execId);
            timing.put("snapshotMs", elapsed(stage));
            stage = System.nanoTime();
            if (depth < 1 || depth > 50) throw new IllegalArgumentException("Depth must be 1-50");
            List<Map<String, Object>> a = service.searchDirectory(p.up, method), b = service.searchDirectory(p.down, method);
            if (a.size() != 1 || b.size() != 1 || !Objects.equals(a.get(0).get("methodHash"), b.get(0).get("methodHash")) || !Objects.equals(a.get(0).get("returnType"), b.get(0).get("returnType")))
                throw new IllegalArgumentException("请选择唯一方法并确认上下游模板一致");
            timing.put("methodLookupMs", elapsed(stage));
            stage = System.nanoTime();
            CachedScan previous = sqlCache.get(p.id);
            CachedScan cached = scan(p, false);
            timing.put("sqlCacheMs", elapsed(stage));
            timing.put("sqlCacheHit", previous == cached);
            stage = System.nanoTime();
            ServiceLineageContext context = new ServiceLineageContext(p.name == null ? p.id : p.name, p.jar, SqlDialect.valueOf(p.dialect), p.up, p.down, cached.scan, p.resourcesLocation, p.maxSqlVariants);
            context.reuseReport(cached.report);
            timing.put("contextMs", elapsed(stage));
            stage = System.nanoTime();
            String signature = (String) a.get(0).get("signature");
            LiteFlowConfig lfConfig = liteFlowConfigLoader.load(settings(id).getParent().toString());
            Map<String, Object> result = LiteFlowHttpQuery.run(lfConfig,
                    () -> ensureLiteFlow(p, lfConfig),
                    () -> service.query(context, signature, depth),
                    index -> service.query(context, signature, depth, index),
                    () -> {
                        verify(p);
                        verifyLiteFlowConfig(p, lfConfig);
                        return null;
                    }, e -> LOG.warn("LF-05-04 fallback projectId={} execId={}", id, execId, e));
            timing.put("serviceMs", elapsed(stage));
            stage = System.nanoTime();
            verify(p);
            result.put("scanMode", p.scanMode);
            result.put("nativeNestedPaths", cached.paths);
            result.put("sqlScanTime", cached.time);
            result.put("sqlScanMillis", cached.millis);
            result.put("nestedScanDetails", context.sqlService.scanResult().nestedScanDetails);
            result.put("projectId", id);
            result.put("analysisExecId", p.execId);
            timing.put("verifyAndResponseMs", elapsed(stage));
            timing.put("serverMs", elapsed(entered));
            timing.put("serviceStages", result.remove("serviceTiming"));
            result.put("performance", timing);
            LOG.info("Lineage performance projectId={} execId={} depth={} timing={}", id, execId, depth, timing);
            return result;
        }
    }

    private List<Object> scanKey(Snapshot p) {
        return Arrays.asList(p.id, p.execId, p.jar, p.modified, p.size, p.dialect, p.scanMode, p.prefix, p.up, p.down, p.maxSqlVariants);
    }

    private CachedScan scan(Snapshot p, boolean refresh) throws IOException {
        List<Object> key = scanKey(p);
        CachedScan old = sqlCache.get(p.id);
        if (!refresh && old != null && old.key.equals(key)) return old;
        long start = System.nanoTime();
        Set<String> paths = nestedPaths(p);
        ServiceLineageContext context = ServiceLineageContext.scanLocated(p.name == null ? p.id : p.name, p.jar, SqlDialect.valueOf(p.dialect), p.up, p.down, nestedFilter(p, paths), p.resourcesLocation, p.maxSqlVariants);
        CachedScan next = new CachedScan();
        next.key = key;
        next.scan = context.sqlService.scanResult();
        next.report = context.sqlScanReport();
        next.paths = paths;
        next.time = System.currentTimeMillis();
        next.millis = (System.nanoTime() - start) / 1000000L;
        verify(p);
        sqlCache.put(p.id, next);
        while (sqlCache.size() > 2) sqlCache.remove(sqlCache.keySet().iterator().next());
        return next;
    }

    private Set<String> nestedPaths(Snapshot p) throws IOException {
        Set<String> paths = new HashSet<>();
        if ("AUTO".equals(p.scanMode)) {
            try (com.adrninistrator.jacg.handler.jarinfo.JarInfoHandler h = new com.adrninistrator.jacg.handler.jarinfo.JarInfoHandler(new LineageEngineAdapter().configuration(p.down))) {
                List<com.adrninistrator.jacg.dto.writedb.WriteDbData4JarInfo> rows = h.queryJarInfoByType(com.adrninistrator.javacg2.common.JavaCG2Constants.FILE_KEY_JAR_IN_JAR);
                if (rows == null) throw new IllegalStateException("无法读取 JACG 模块记录，请检查分析数据");
                for (com.adrninistrator.jacg.dto.writedb.WriteDbData4JarInfo row : rows) {
                    if (row.getJarFullPath() != null && p.jar.equals(Paths.get(row.getJarFullPath()).toRealPath()) && row.getInnerJarPath() != null)
                        paths.add(row.getInnerJarPath().replace('\\', '/'));
                }
            }
        }
        return paths;
    }

    private Predicate<String> nestedFilter(Snapshot p, Set<String> paths) {
        return s -> {
            if ("ALL".equals(p.scanMode)) return true;
            String entry = s.replace('\\', '/');
            if ("AUTO".equals(p.scanMode)) return paths.contains(entry);
            String name = entry.substring(entry.lastIndexOf('/') + 1);
            return Arrays.stream(p.prefix.split(",")).map(String::trim).filter(x -> !x.isEmpty()).anyMatch(name::startsWith);
        };
    }

    private LiteFlowSnapshotManager liteFlowSnapshots() {
        if (liteFlowSnapshots == null)
            liteFlowSnapshots = new LiteFlowSnapshotManager(new LiteFlowIndexRepository(liteFlowDataSource));
        return liteFlowSnapshots;
    }

    private String liteFlowFingerprint(Snapshot p, LiteFlowConfig cfg) {
        // Length-prefix every field; no ambiguous delimiter concatenation.
        StringBuilder key = new StringBuilder(LiteFlowIndexVersion.VALUE);
        for (Object value : Arrays.asList(cfg.fingerprint, p.jar, p.modified, p.size, p.scanMode, p.prefix, p.up, p.down)) {
            String text = String.valueOf(value);
            key.append(':').append(text.length()).append(':').append(text);
        }
        return key.toString(); // Repository hashes the complete identity.
    }

    private LiteFlowSnapshotManager.Result ensureLiteFlow(String id, String execId) throws Exception {
        project(id);
        LiteFlowConfig cfg = liteFlowConfigLoader.load(settings(id).getParent().toString());
        return ensureLiteFlow(expected(id, execId), cfg);
    }

    private void verifyLiteFlowConfig(Snapshot p, LiteFlowConfig cfg) {
        LiteFlowConfig current = liteFlowConfigLoader.load(settings(p.id).getParent().toString());
        if (current.status != cfg.status || !Objects.equals(cfg.fingerprint, current.fingerprint))
            throw new IllegalStateException("LiteFlow configuration changed during query/build");
    }

    private LiteFlowSnapshotManager.Result ensureLiteFlow(Snapshot p, LiteFlowConfig cfg) throws Exception {
        if (!cfg.enabled) return liteFlowSnapshots().ensure(p.id, p.execId, "disabled", cfg, () -> null, () -> null);
        return liteFlowSnapshots().ensure(p.id, p.execId, liteFlowFingerprint(p, cfg), cfg,
                () -> collectLiteFlow(p, cfg), () -> {
                    verify(p);
                    verifyLiteFlowConfig(p, cfg);
                    return null;
                });
    }

    @EventListener
    public synchronized void buildLiteFlowIndex(AnalysisCompletedEvent event) {
        try {
            LiteFlowSnapshotManager.Result managed = ensureLiteFlow(event.projectId, event.execId);
            LiteFlowBuildLifecycle.Result result = managed.build;
            LOG.info("LF-05-03 projectId={} execId={} status={} source={} rows={} millis={} diagnostics={}",
                    event.projectId, event.execId, result.status, managed.source,
                    result.index == null ? 0 : result.index.rows.size(), result.millis, result.diagnostics.size());
            if (!result.diagnostics.isEmpty()) LOG.warn("LF-05-03 diagnostics projectId={} details={}", event.projectId,
                    result.diagnostics.subList(0, Math.min(20, result.diagnostics.size())));
        } catch (Exception e) {
            LOG.warn("LF-05-03 event failed projectId={} execId={}", event.projectId, event.execId, e);
        }
    }

    /**
     * Explicit refresh/restore; ordinary queries share the same snapshot manager.
     */
    @PostMapping("/liteflow-index")
    public synchronized Map<String, Object> refreshLiteFlowIndex(@RequestParam("projectId") String id,
                                                                 @RequestParam("execId") String execId) {
        try {
            expected(id, execId);
            LiteFlowSnapshotManager.Result managed = ensureLiteFlow(id, execId);
            LiteFlowBuildLifecycle.Result r = managed.build;
            return LineageService.map("indexVersion", LiteFlowIndexVersion.VALUE, "status", r.status.name(), "source", managed.source,
                    "rows", r.index == null ? 0 : r.index.rows.size(), "millis", r.millis, "diagnostics", r.diagnostics);
        } catch (Exception e) {
            LOG.warn("LF-05-03 refresh failed projectId={}", id, e);
            return LineageService.map("indexVersion", LiteFlowIndexVersion.VALUE, "status", "FAILED", "source", "NONE", "rows", 0,
                    "diagnostics", Collections.singletonList(e.getClass().getSimpleName()));
        }
    }

    private LiteFlowIndex collectLiteFlow(Snapshot p, LiteFlowConfig cfg) throws IOException {
        LiteFlowXmlScanner.Result scan = new LiteFlowXmlScanner().scan(p.jar, nestedFilter(p, nestedPaths(p)));
        try (MethodInfoHandler m = new MethodInfoHandler(new LineageEngineAdapter().configuration(p.down))) {
            MethodCallHandler c = new MethodCallHandler(m.getDbOperWrapper());
            ResourceArgumentResolver a = new ResourceArgumentResolver(c,
                    new MethodCallInfoHandler(m.getDbOperWrapper()), new MethodArgReturnHandler(m.getDbOperWrapper()));
            return new LiteFlowJacgIndexCollector(c, m, new ClassInfoHandler(m.getDbOperWrapper()),
                    new AnnotationHandler(m.getDbOperWrapper()), new JACGExtendsImplHandler(m.getDbOperWrapper()), a)
                    .collect(scan, cfg.executionRules, cfg.componentRules);
        }
    }

    /**
     * Runs on the existing background analysis worker, outside the analysis lifecycle.
     */
    @EventListener
    public synchronized void warmSqlCache(AnalysisCompletedEvent event) {
        try {
            Snapshot p = expected(event.projectId, event.execId);
            CachedScan c = scan(p, false);
            LOG.info("SQL 缓存预热完成: projectId={}, execId={}, scanMillis={}",
                    event.projectId, event.execId, c.millis);
        } catch (Exception e) {
            LOG.warn("SQL 缓存预热未完成，可手动扫描: projectId={}, execId={}",
                    event.projectId, event.execId, e);
        }
    }

    @GetMapping("/sql-scan")
    public synchronized Map<String, Object> sqlScan(@RequestParam("projectId") String id, @RequestParam("execId") String execId) throws IOException {
        Snapshot p = expected(id, execId);
        CachedScan c = sqlCache.get(id);
        if (c == null || !c.key.equals(scanKey(p))) return LineageService.map("available", false);
        verify(p);
        return scanResponse(p, c);
    }

    @PostMapping("/sql-scan")
    public synchronized Map<String, Object> refreshSqlScan(@RequestParam("projectId") String id, @RequestParam("execId") String execId) throws IOException {
        Snapshot p = expected(id, execId);
        CachedScan c = scan(p, true);
        return scanResponse(p, c);
    }

    private Map<String, Object> scanResponse(Snapshot p, CachedScan c) {
        return LineageService.map("available", true, "projectId", p.id, "analysisExecId", p.execId,
                "serviceName", p.name, "sqlDialect", p.dialect, "scanMode", p.scanMode,
                "sqlScan", c.report, "nestedScanDetails", c.scan.nestedScanDetails,
                "nativeNestedPaths", c.paths, "sqlScanTime", c.time, "sqlScanMillis", c.millis);
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class, IOException.class})
    public ResponseEntity<Map<String, Object>> error(Exception e) {
        return ResponseEntity.badRequest().body(LineageService.map("message", e.getMessage()));
    }

    private static final class CachedScan {
        List<Object> key;
        com.github.adrninistrator.jacgserver.lineage.sql.MapperScanResult scan;
        Map<String, Object> report;
        Set<String> paths;
        long time, millis;
    }

    private static final class Snapshot {
        String id, name, source, up, down, execId, dialect, prefix, scanMode;
        Path jar;
        long size, modified;
        String resourcesMode, resourcesCustom;
        int maxSqlVariants;
        ServiceResourcesLocator.Result resourcesLocation;
    }
}
