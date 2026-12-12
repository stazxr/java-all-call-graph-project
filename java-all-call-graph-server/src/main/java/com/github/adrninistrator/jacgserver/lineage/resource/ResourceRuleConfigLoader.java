package com.github.adrninistrator.jacgserver.lineage.resource;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/**
 * Loads rules only from the selected project's configuration directory.
 */
public final class ResourceRuleConfigLoader {
    public static final String FILE_NAME = "lineage-resource-rules.json";
    private final ObjectMapper mapper = new ObjectMapper();

    private static String text(JsonNode node, String field, boolean required) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            if (required) throw new IllegalArgumentException("Missing " + field);
            return null;
        }
        if (!value.isTextual()) throw new IllegalArgumentException(field + " must be a string");
        String s = value.asText().trim();
        if (required && s.isEmpty()) throw new IllegalArgumentException("Blank " + field);
        return s.isEmpty() ? null : s;
    }

    public ResourceRuleConfig load(String projectConfigDir) {
        Path file = ResourceRuleConfigPath.resolve(projectConfigDir);
        if (Files.isSymbolicLink(file))
            throw new IllegalArgumentException("Symbolic rule file is not supported: " + file);
        if (Files.notExists(file)) return new ResourceRuleConfig("1", Collections.emptyList());
        if (!Files.isRegularFile(file))
            throw new IllegalArgumentException("Resource rule config is not a file: " + file);
        try {
            return parse(new String(Files.readAllBytes(file), java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalArgumentException("Cannot read resource rule config: " + file, e);
        }
    }

    public ResourceRuleConfig parse(String content) {
        try {
            JsonNode root = mapper.reader().with(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_TRAILING_TOKENS).readTree(content);
            if (root == null || !root.isObject()) throw new IllegalArgumentException("Root must be a JSON object");
            String version = text(root, "version", false);
            JsonNode rows = root.get("rules");
            if (rows == null || !rows.isArray()) throw new IllegalArgumentException("rules must be an array");
            List<ResourceRule> rules = new ArrayList<>();
            for (int i = 0; i < rows.size(); i++) {
                JsonNode row = rows.get(i);
                if (!row.isObject()) throw new IllegalArgumentException("rules[" + i + "] must be an object");
                ResourceType type;
                try {
                    String raw = text(row, "type", true);
                    type = ResourceType.valueOf("TDMQ".equals(raw) ? "MQ" : "CRS".equals(raw) ? "REDIS" : raw);
                } catch (RuntimeException e) {
                    throw new IllegalArgumentException("Invalid rules[" + i + "].type", e);
                }
                if (type != ResourceType.MQ && type != ResourceType.REDIS && type != ResourceType.FTP && type != ResourceType.JVM_CACHE)
                    throw new IllegalArgumentException("Only MQ, REDIS, FTP and JVM_CACHE custom rules are supported");
                Integer arg = null;
                JsonNode argNode = row.get("resourceArg");
                if (argNode != null && !argNode.isNull()) {
                    if (!argNode.isIntegralNumber() || !argNode.canConvertToInt())
                        throw new IllegalArgumentException("resourceArg must be an integer");
                    arg = argNode.intValue();
                }
                rules.add(new ResourceRule(text(row, "id", true), type, text(row, "owner", true),
                        text(row, "method", true), text(row, "signature", false), text(row, "operation", true), arg));
            }
            return new ResourceRuleConfig(version, rules);
        } catch (IOException e) {
            throw new IllegalArgumentException("Invalid resource rule JSON: " + e.getMessage(), e);
        }
    }
}
