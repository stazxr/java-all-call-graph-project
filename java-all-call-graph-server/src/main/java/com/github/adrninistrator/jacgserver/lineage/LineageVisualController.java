package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.change.*;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.io.IOException;

@RestController
@RequestMapping("/api/v1/lineage-visual")
@ConditionalOnProperty(name = "lineage.visual.enabled", havingValue = "true")
public class LineageVisualController {
    private final LineageService service;
    private final ObjectMapper json = new ObjectMapper();
    @Value("${lineage.visual.name:demo}")
    private String name;
    @Value("${lineage.visual.sourceRoot}")
    private String sourceRoot;
    @Value("${lineage.visual.jar}")
    private String jar;
    @Value("${lineage.visual.upDir}")
    private String up;
    @Value("${lineage.visual.downDir}")
    private String down;
    @Value("${lineage.visual.dialect:MYSQL}")
    private String dialect;
    @Value("${lineage.visual.nestedJarPrefix:}")
    private String nestedJarPrefix;
    private ServiceLineageContext context;

    public LineageVisualController(LineageService service) {
        this.service = service;
    }

    @GetMapping("/config")
    public Map<String, Object> config() {
        return LineageService.map("name", name, "dialect", dialect);
    }

    @GetMapping("/methods")
    public synchronized List<Map<String, Object>> methods(@RequestParam("method") String method) {
        return service.searchDirectory(up, method);
    }

    @GetMapping("/locate")
    public synchronized ObjectNode locate(@RequestParam("file") String file, @RequestParam("line") int line, @RequestParam(value = "mode", defaultValue = "FULL_SIGNATURE") MethodMatcher.Mode mode) throws IOException {
        Path root = Paths.get(sourceRoot).toRealPath(), rel = Paths.get(file);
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
        return new JacgMethodResolver().resolve(json.<ObjectNode>valueToTree(located), up, mode);
    }

    @GetMapping("/query")
    public synchronized Map<String, Object> query(@RequestParam("method") String method, @RequestParam(value = "depth", defaultValue = "15") int depth) throws IOException {
        if (depth < 1 || depth > 50) throw new IllegalArgumentException("Depth must be 1-50");
        List<Map<String, Object>> a = service.searchDirectory(up, method), b = service.searchDirectory(down, method);
        if (a.size() != 1 || b.size() != 1 || !Objects.equals(a.get(0).get("methodHash"), b.get(0).get("methodHash")) || !Objects.equals(a.get(0).get("returnType"), b.get(0).get("returnType")))
            throw new IllegalArgumentException("请选择唯一方法并确认上下游模板一致");
        if (context == null)
            context = ServiceLineageContext.scan(name, Paths.get(jar), SqlDialect.valueOf(dialect), up, down, s -> !nestedJarPrefix.isEmpty() && s.startsWith(nestedJarPrefix));
        return service.query(context, (String) a.get(0).get("signature"), depth);
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class, IOException.class})
    public ResponseEntity<Map<String, Object>> error(Exception e) {
        return ResponseEntity.badRequest().body(LineageService.map("message", e.getMessage()));
    }
}
