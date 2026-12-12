package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.fasterxml.jackson.databind.node.ObjectNode;
import com.github.adrninistrator.jacgserver.lineage.resource.ResourceRuleConfigPath;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Project-local configuration editor; validates before replacing the file.
 */
public final class LiteFlowProjectSettings {
    private final LiteFlowConfigLoader loader = new LiteFlowConfigLoader();

    private Path path(Path dir) {
        return ResourceRuleConfigPath.resolve(dir.toString()).resolveSibling(LiteFlowConfigLoader.FILE_NAME);
    }

    public Map<String, Object> read(Path dir) throws IOException {
        Path f = path(dir);
        LiteFlowConfig cfg = loader.load(dir.toString());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", cfg.status.name());
        result.put("diagnostics", cfg.diagnostics);
        String content = null;
        if (cfg.status == LiteFlowConfig.Status.MISSING) {
            content = "{\n  \"version\": 1,\n  \"enabled\": false,\n  \"executionRules\": [],\n  \"componentRules\": []\n}";
        } else if (Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS)) {
            try (InputStream in = Files.newInputStream(f, LinkOption.NOFOLLOW_LINKS)) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1 && out.size() + n <= 1024 * 1024) out.write(buf, 0, n);
                byte[] bytes = n == -1 ? out.toByteArray() : new byte[1024 * 1024 + 1];
                if (bytes.length <= 1024 * 1024) content = new String(bytes, StandardCharsets.UTF_8);
            }
        }
        result.put("content", content);
        return result;
    }

    public Map<String, Object> save(Path dir, ObjectNode input) throws IOException {
        if (input == null || !input.path("content").isTextual()) throw new IllegalArgumentException("缺少配置内容");
        String content = input.path("content").asText();
        LiteFlowConfig cfg = loader.parse(content);
        if (cfg.status == LiteFlowConfig.Status.INVALID)
            throw new IllegalArgumentException(String.join("; ", cfg.diagnostics));
        Path f = path(dir);
        if (Files.exists(f, LinkOption.NOFOLLOW_LINKS) && !Files.isRegularFile(f, LinkOption.NOFOLLOW_LINKS))
            throw new IllegalArgumentException("配置文件不是普通文件");
        Map<String, Object> old = read(dir);
        if (!input.has("original") || !Objects.equals(old.get("content"), input.path("original").isTextual() ? input.path("original").asText() : null)
                || !Objects.equals(old.get("status"), input.path("status").asText()))
            throw new IllegalStateException("配置已变化，请重新读取");
        if (old.get("content") == null) throw new IllegalStateException("原配置无法安全读取，请手动修复");
        if (Objects.equals(old.get("content"), content) && cfg.status.name().equals(old.get("status"))) return old;
        Path tmp = Files.createTempFile(f.getParent(), "liteflow-", ".tmp");
        try {
            Files.write(tmp, content.getBytes(StandardCharsets.UTF_8));
            Files.move(tmp, f, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
        return read(dir);
    }
}
