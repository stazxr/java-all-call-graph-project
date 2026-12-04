package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.change.*;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.adrninistrator.jacgserver.service.*;
import com.github.adrninistrator.jacgserver.service.impl.ExecuteServiceImpl;
import com.github.adrninistrator.jacgserver.model.vo.ProjectVO;
import com.github.adrninistrator.jacgserver.model.entity.AnalysisExecutionRecord;
import com.github.adrninistrator.jacgserver.model.dto.ExecutionRecordQueryDTO;
import com.github.adrninistrator.jacgserver.constant.Constants;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.io.IOException;

import com.github.adrninistrator.jacgserver.lineage.config.ServiceResourcesLocator;

@RestController
@RequestMapping("/api/v1/lineage-visual")
@ConditionalOnProperty(name = "lineage.visual.enabled", havingValue = "true", matchIfMissing = true)
public class LineageVisualController {
    private final LineageService service;
    private final ProjectService projects;
    private final ConfigService config;
    private final ExecuteServiceImpl execute;
    private final ExecutionRecordService records;
    private final ObjectMapper json = new ObjectMapper();

    public LineageVisualController(LineageService service, ProjectService projects, ConfigService config, ExecuteServiceImpl execute, ExecutionRecordService records) {
        this.service = service;
        this.projects = projects;
        this.config = config;
        this.execute = execute;
        this.records = records;
    }

    private static String scanMode(ObjectNode cfg) {
        String mode = cfg.path("scanMode").asText(cfg.path("nestedJarPrefix").asText("").trim().isEmpty() ? "AUTO" : "CUSTOM");
        if (!Arrays.asList("AUTO", "CUSTOM", "ALL").contains(mode))
            throw new IllegalArgumentException("Invalid scan mode");
        return mode;
    }

    private static String resourcesMode(ObjectNode cfg) {
        String mode = cfg.path("resourcesMode").asText("AUTO");
        if (!Arrays.asList("AUTO", "CUSTOM").contains(mode))
            throw new IllegalArgumentException("Invalid resources mode");
        return mode;
    }

    private static ServiceResourcesLocator.Result resources(String source, String mode, String custom) {
        Path root = null;
        try {
            if (source != null && !source.trim().isEmpty()) root = Paths.get(source);
        } catch (InvalidPathException ignored) {
        }
        return ServiceResourcesLocator.locate(root, "CUSTOM".equals(mode) ? custom : null);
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
        Path f = settings(id);
        return Files.exists(f) ? (ObjectNode) json.readTree(f.toFile()) : json.createObjectNode();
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
        if (!Objects.equals(p.execId, n.execId) || !p.jar.equals(n.jar) || p.modified != n.modified || p.size != n.size || !p.up.equals(n.up) || !p.down.equals(n.down) || !Objects.equals(p.source, n.source) || !p.dialect.equals(n.dialect) || !p.prefix.equals(n.prefix) || !p.scanMode.equals(n.scanMode) || !p.resourcesMode.equals(n.resourcesMode) || !p.resourcesCustom.equals(n.resourcesCustom) || p.resourcesLocation.status != n.resourcesLocation.status || !Objects.equals(p.resourcesLocation.resourcesPath, n.resourcesLocation.resourcesPath) || !p.resourcesLocation.candidates.equals(n.resourcesLocation.candidates))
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
        r.put("resourcesMode", resourcesMode(cfg));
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
        String dialect = SqlDialect.valueOf(input.path("dialect").asText()).name();
        String prefix = input.path("nestedJarPrefix").asText("");
        if (prefix.length() > 512) throw new IllegalArgumentException("扫描前缀过长");
        String mode = scanMode(input);
        if ("CUSTOM".equals(mode) && Arrays.stream(prefix.split(",")).noneMatch(s -> !s.trim().isEmpty()))
            throw new IllegalArgumentException("请填写至少一个模块前缀");
        ObjectNode cfg = json.createObjectNode().put("dialect", dialect).put("nestedJarPrefix", prefix).put("scanMode", mode);
        String rm = resourcesMode(input), rc = input.path("resourcesCustom").asText("").trim();
        if (rc.length() > 2048) throw new IllegalArgumentException("配置目录过长");
        cfg.put("resourcesMode", rm).put("resourcesCustom", rc);
        Path f = settings(id);
        Path tmp = Files.createTempFile(f.getParent(), "lineage-", ".tmp");
        try {
            json.writeValue(tmp.toFile(), cfg);
            try {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
        return configuration(id);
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
    public synchronized Map<String, Object> query(@RequestParam("projectId") String id, @RequestParam("execId") String execId, @RequestParam("method") String method, @RequestParam(value = "depth", defaultValue = "15") int depth) throws IOException {
        Snapshot p = expected(id, execId);
        if (depth < 1 || depth > 50) throw new IllegalArgumentException("Depth must be 1-50");
        List<Map<String, Object>> a = service.searchDirectory(p.up, method), b = service.searchDirectory(p.down, method);
        if (a.size() != 1 || b.size() != 1 || !Objects.equals(a.get(0).get("methodHash"), b.get(0).get("methodHash")) || !Objects.equals(a.get(0).get("returnType"), b.get(0).get("returnType")))
            throw new IllegalArgumentException("请选择唯一方法并确认上下游模板一致");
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
        ServiceLineageContext context = ServiceLineageContext.scanLocated(p.name == null ? p.id : p.name, p.jar, SqlDialect.valueOf(p.dialect), p.up, p.down, s -> {
            if ("ALL".equals(p.scanMode)) return true;
            String entry = s.replace('\\', '/');
            if ("AUTO".equals(p.scanMode)) return paths.contains(entry);
            String name = entry.substring(entry.lastIndexOf('/') + 1);
            return Arrays.stream(p.prefix.split(",")).map(String::trim).filter(x -> !x.isEmpty()).anyMatch(name::startsWith);
        }, p.resourcesLocation);
        Map<String, Object> result = service.query(context, (String) a.get(0).get("signature"), depth);
        verify(p);
        result.put("scanMode", p.scanMode);
        result.put("nativeNestedPaths", paths);
        result.put("nestedScanDetails", context.sqlService.scanResult().nestedScanDetails);
        result.put("projectId", id);
        result.put("analysisExecId", p.execId);
        return result;
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class, IOException.class})
    public ResponseEntity<Map<String, Object>> error(Exception e) {
        return ResponseEntity.badRequest().body(LineageService.map("message", e.getMessage()));
    }

    private static final class Snapshot {
        String id, name, source, up, down, execId, dialect, prefix, scanMode;
        Path jar;
        long size, modified;
        String resourcesMode, resourcesCustom;
        ServiceResourcesLocator.Result resourcesLocation;
    }
}
