package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.*;
import com.github.adrninistrator.jacgserver.lineage.resource.ResourceRuleConfigPath;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

/**
 * Project-local, fail-closed configuration; no JAR or database access.
 */
public final class LiteFlowConfigLoader {
    public static final String FILE_NAME = "lineage-liteflow.json";
    private static final int MAX_BYTES = 1024 * 1024;
    private static final String IDENT = "[\\p{javaJavaIdentifierStart}][\\p{javaJavaIdentifierPart}]*+";
    private static final String CLASS = IDENT + "(?:\\." + IDENT + ")*+";
    private final ObjectMapper mapper = new ObjectMapper()
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);

    private static int parameters(String sig, String prefix) {
        require(sig.startsWith(prefix + "(") && sig.endsWith(")"), "INVALID_SIGNATURE");
        String args = sig.substring(prefix.length() + 1, sig.length() - 1);
        if (args.isEmpty()) return 0;
        String[] parts = args.split(",", -1);
        for (String part : parts) require(part.matches(CLASS + "(?:\\[\\])*"), "INVALID_PARAMETER_TYPE");
        return parts.length;
    }

    private static Iterable<JsonNode> rows(JsonNode root, String name) {
        JsonNode n = root.get(name);
        if (n == null) return Collections.emptyList();
        require(n.isArray() && n.size() <= 1000, "INVALID_RULE_ARRAY: " + name);
        return n;
    }

    private static void fields(JsonNode n, String... names) {
        require(n != null && n.isObject(), "EXPECTED_OBJECT");
        Set<String> allowed = new HashSet<>(Arrays.asList(names));
        n.fieldNames().forEachRemaining(k -> require(allowed.contains(k), "UNKNOWN_FIELD: " + k));
    }

    private static String string(JsonNode n, String name) {
        JsonNode v = n.get(name);
        require(v != null && v.isTextual() && !v.asText().isEmpty() && v.asText().length() <= 4096, "INVALID_FIELD: " + name);
        return v.asText();
    }

    private static String matching(JsonNode n, String name, String pattern) {
        String s = string(n, name);
        require(s.matches(pattern), "INVALID_FIELD: " + name);
        return s;
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new IllegalArgumentException(message);
    }

    private static LiteFlowConfig invalid(String message) {
        return empty(LiteFlowConfig.Status.INVALID, message);
    }

    private static LiteFlowConfig empty(LiteFlowConfig.Status status, String message) {
        return new LiteFlowConfig(status, null, Collections.emptyList(), Collections.emptyList(),
                message == null ? Collections.emptyList() : Collections.singletonList(message));
    }

    private static String sha256(byte[] bytes) {
        try {
            StringBuilder s = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes))
                s.append(String.format(Locale.ROOT, "%02x", b & 255));
            return s.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public LiteFlowConfig load(String projectConfigDir) {
        try {
            Path file = ResourceRuleConfigPath.resolve(projectConfigDir).resolveSibling(FILE_NAME);
            if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS))
                return empty(LiteFlowConfig.Status.MISSING, null);
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS))
                return invalid("CONFIG_NOT_REGULAR_FILE");
            try (InputStream in = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS);
                 ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) != -1) {
                    if (out.size() + n > MAX_BYTES) return invalid("CONFIG_TOO_LARGE");
                    out.write(buf, 0, n);
                }
                return parseBytes(out.toByteArray());
            }
        } catch (IOException | RuntimeException e) {
            return invalid("CONFIG_READ_FAILED: " + e.getClass().getSimpleName());
        }
    }

    public LiteFlowConfig parse(String content) {
        if (content == null || content.length() > MAX_BYTES) return invalid("CONFIG_EMPTY_OR_TOO_LARGE");
        return parseBytes(content.getBytes(StandardCharsets.UTF_8));
    }

    private LiteFlowConfig parseBytes(byte[] bytes) {
        if (bytes.length > MAX_BYTES) return invalid("CONFIG_TOO_LARGE");
        try {
            try (JsonParser parser = mapper.getFactory().createParser(bytes)) {
                int depth = 0;
                com.fasterxml.jackson.core.JsonToken token;
                while ((token = parser.nextToken()) != null) {
                    if (token.isStructStart()) require(++depth <= 8, "CONFIG_NESTING_LIMIT");
                    else if (token.isStructEnd()) depth--;
                }
            }
            JsonNode root = mapper.readTree(bytes);
            fields(root, "version", "enabled", "executionRules", "componentRules");
            JsonNode version = root.get("version");
            require(version != null && ((version.isIntegralNumber() && "1".equals(version.asText())) ||
                    (version.isTextual() && "1".equals(version.asText()))), "UNSUPPORTED_VERSION");
            JsonNode enabled = root.get("enabled");
            require(enabled == null || enabled.isBoolean(), "INVALID_ENABLED");
            List<LiteFlowEntryResolver.Rule> entries = new ArrayList<>();
            List<LiteFlowComponentResolver.Rule> components = new ArrayList<>();
            for (JsonNode row : rows(root, "executionRules")) {
                fields(row, "owner", "method", "signature", "chainIdArg");
                String owner = matching(row, "owner", CLASS), method = matching(row, "method", IDENT);
                String sig = row.has("signature") ? string(row, "signature") : null;
                int count = sig == null ? -1 : parameters(sig, owner + ":" + method);
                JsonNode arg = row.get("chainIdArg");
                require(arg != null && arg.isIntegralNumber() && arg.canConvertToInt() && arg.intValue() > 0,
                        "INVALID_CHAIN_ID_ARG");
                int pos = arg.intValue();
                require(count < 0 || pos <= count, "CHAIN_ID_ARG_OUT_OF_RANGE");
                require(!("com.yomahub.liteflow.core.FlowExecutor".equals(owner) && "execute2Resp".equals(method)) || pos == 1,
                        "BUILTIN_ENTRY_CONFLICT");
                boolean duplicate = false;
                for (LiteFlowEntryResolver.Rule old : entries) {
                    if (!old.owner.equals(owner) || !old.method.equals(method)) continue;
                    if (old.signature == null || sig == null || old.signature.equals(sig))
                        require(old.chainIdArg == pos, "ENTRY_RULE_CONFLICT");
                    if (Objects.equals(old.signature, sig)) duplicate = true;
                }
                if (!duplicate) entries.add(new LiteFlowEntryResolver.Rule(owner, method, sig, pos));
            }
            Map<String, String> bases = new LinkedHashMap<>();
            for (JsonNode row : rows(root, "componentRules")) {
                fields(row, "baseClass", "entryMethod");
                String base = matching(row, "baseClass", CLASS), sig = string(row, "entryMethod");
                int p = sig.indexOf('(');
                require(p > 0 && sig.substring(0, p).matches(IDENT), "INVALID_ENTRY_METHOD");
                parameters(sig, sig.substring(0, p));
                String old = bases.putIfAbsent(base, sig);
                require(old == null || old.equals(sig), "COMPONENT_RULE_CONFLICT");
                if (old == null) components.add(new LiteFlowComponentResolver.Rule(base, sig));
            }
            return new LiteFlowConfig(enabled != null && enabled.booleanValue() ? LiteFlowConfig.Status.ENABLED : LiteFlowConfig.Status.DISABLED,
                    sha256(bytes), entries, components, Collections.emptyList());
        } catch (IOException e) {
            return invalid("INVALID_JSON");
        } catch (IllegalArgumentException e) {
            return invalid(e.getMessage());
        }
    }
}
