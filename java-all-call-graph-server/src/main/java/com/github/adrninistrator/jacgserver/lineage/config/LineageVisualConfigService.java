package com.github.adrninistrator.jacgserver.lineage.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlVariantLimit;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Single persistence contract for project management and lineage queries.
 */
public final class LineageVisualConfigService {
    public static final String FILE_NAME = "lineage-visual.json";
    private final ObjectMapper json = new ObjectMapper();

    public static String scanMode(ObjectNode cfg) {
        String mode = cfg.path("scanMode").asText(cfg.path("nestedJarPrefix").asText("").trim().isEmpty() ? "AUTO" : "CUSTOM");
        if (!Arrays.asList("AUTO", "CUSTOM", "ALL").contains(mode))
            throw new IllegalArgumentException("Invalid scan mode");
        return mode;
    }

    public static String resourcesMode(ObjectNode cfg) {
        String mode = cfg.path("resourcesMode").asText("AUTO");
        if (!Arrays.asList("AUTO", "CUSTOM").contains(mode))
            throw new IllegalArgumentException("Invalid resources mode");
        return mode;
    }

    public static ServiceResourcesLocator.Result resources(String source, String mode, String custom) {
        Path root = null;
        try {
            if (source != null && !source.trim().isEmpty()) root = Paths.get(source);
        } catch (InvalidPathException ignored) {
        }
        return ServiceResourcesLocator.locate(root, "CUSTOM".equals(mode) ? custom : null);
    }

    public static int maxSqlVariants(ObjectNode cfg) {
        JsonNode n = cfg.get("maxSqlVariants");
        if (n == null) return SqlVariantLimit.DEFAULT;
        if (!n.isIntegralNumber() || !n.canConvertToInt()) throw new IllegalArgumentException("maxSqlVariants 必须为整数");
        return SqlVariantLimit.validate(n.intValue());
    }

    public ObjectNode defaults() {
        return json.createObjectNode().put("dialect", "MYSQL").put("nestedJarPrefix", "")
                .put("scanMode", "AUTO").put("resourcesMode", "AUTO").put("resourcesCustom", "").put("maxSqlVariants", SqlVariantLimit.DEFAULT);
    }

    public ObjectNode read(Path directory) throws IOException {
        Path f = directory.resolve(FILE_NAME);
        if (!Files.exists(f)) return defaults();
        JsonNode node = json.readTree(f.toFile());
        if (!(node instanceof ObjectNode)) throw new IllegalArgumentException("血缘配置必须为 JSON 对象");
        ObjectNode input = (ObjectNode) node;
        if (!input.has("dialect")) input.put("dialect", "MYSQL");
        return validate(input);
    }

    public ObjectNode validate(ObjectNode input) {
        for (String key : Arrays.asList("dialect", "nestedJarPrefix", "scanMode", "resourcesMode", "resourcesCustom")) {
            if (input.has(key) && !input.get(key).isTextual())
                throw new IllegalArgumentException(key + " 必须为字符串");
        }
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
        if ("CUSTOM".equals(rm)) {
            if (rc.isEmpty() || rc.startsWith("/") || rc.startsWith("\\") || rc.matches("^[A-Za-z]:.*") || Paths.get(rc).isAbsolute() || Arrays.asList(rc.replace('\\', '/').split("/")).contains(".."))
                throw new IllegalArgumentException("请填写源码根目录内的相对资源路径");
        }
        cfg.put("maxSqlVariants", maxSqlVariants(input));
        return cfg;
    }

    public void save(Path directory, ObjectNode input) throws IOException {
        ObjectNode cfg = validate(input);
        Path f = directory.resolve(FILE_NAME);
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
    }

}
