package com.github.adrninistrator.jacgserver.lineage.change;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.github.javaparser.*;
import com.github.javaparser.ast.*;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.*;

public final class JacgMethodResolver {
    private static final Set<String> PRIMITIVES = new HashSet<>(Arrays.asList("boolean", "byte", "short", "char", "int", "long", "float", "double"));
    private final ObjectMapper json = new ObjectMapper();
    private final JavaParser parser = new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_8));

    // Deliberately conservative: no guessing from simple names or wildcard imports.
    static String qualify(String raw, CompilationUnit cu) {
        String t = MethodMatcher.erase(raw), suffix = "";
        while (t.endsWith("[]")) {
            suffix += "[]";
            t = t.substring(0, t.length() - 2);
        }
        if (PRIMITIVES.contains(t)) return t + suffix;
        for (ImportDeclaration i : cu.getImports())
            if (!i.isStatic() && !i.isAsterisk()) {
                String q = i.getNameAsString(), simple = q.substring(q.lastIndexOf('.') + 1);
                if (t.equals(simple)) return q + suffix;
                if (t.startsWith(simple + "."))
                    throw new IllegalArgumentException("Nested imported type requires binary name: " + t);
            }
        if (t.matches("[a-z][\\w]*(\\.[a-z][\\w]*)*\\.[A-Z][\\w]*")) return t + suffix;
        // java.lang names may be shadowed by same-package types: require explicit import or later symbol resolution.
        // Common java.lang names are accepted only as a documented convention; reject wildcard imports.
        if (cu.getImports().stream().anyMatch(i -> i.isAsterisk()))
            throw new IllegalArgumentException("Wildcard import: " + t);
        final String simple = t;
        if (cu.getTypes().stream().anyMatch(d -> d.getNameAsString().equals(simple)))
            return cu.getPackageDeclaration().map(p -> p.getNameAsString() + ".").orElse("") + t + suffix;
        if (Arrays.asList("String", "Long", "Integer", "Boolean", "Byte", "Short", "Character", "Float", "Double", "Object", "Class", "Void", "Throwable", "Exception", "RuntimeException", "Number").contains(t))
            return "java.lang." + t + suffix;
        throw new IllegalArgumentException("Unresolved source type: " + t);
    }

    public ObjectNode resolve(Path input, String directory, MethodMatcher.Mode mode) throws IOException {
        return resolve(json.readTree(input.toFile()), directory, mode);
    }

    public ObjectNode resolve(JsonNode raw, String directory, MethodMatcher.Mode mode) throws IOException {
        if (raw == null || !raw.isObject() || !raw.path("changedMethods").isArray())
            throw new IOException("Invalid changed-methods.json");
        ObjectNode result = ((ObjectNode) raw).deepCopy();
        Path root = Paths.get(result.path("sourceRoot").asText()).toRealPath();
        result.put("matchMode", mode.name());
        result.put("jacgDirectory", directory);
        Map<String, List<WriteDbData4MethodInfo>> cache = new HashMap<>();
        Map<Path, CompilationUnit> sources = new HashMap<>();
        Map<String, ObjectNode> targets = new TreeMap<>();
        int resolved = 0, failed = 0;
        try (MethodInfoHandler handler = new MethodInfoHandler(new ConfigureWrapper(false, directory))) {
            for (JsonNode node : result.path("changedMethods")) {
                ObjectNode m = (ObjectNode) node;
                String owner = m.path("className").asText(), name = m.path("methodName").asText();
                String key = owner + ":" + name;
                ArrayNode matches = m.putArray("matchedMethods"), candidates = m.putArray("candidateMethods");
                List<WriteDbData4MethodInfo> rows = cache.computeIfAbsent(key, k -> {
                    List<WriteDbData4MethodInfo> r = handler.queryMethodInfoByClassMethod(owner, name);
                    return r == null ? Collections.emptyList() : r;
                });
                Map<String, List<WriteDbData4MethodInfo>> bySignature = new TreeMap<>();
                for (WriteDbData4MethodInfo row : rows)
                    if (owner.equals(row.getClassName()) && name.equals(row.getMethodName()))
                        bySignature.computeIfAbsent(row.getFullMethod(), k -> new ArrayList<>()).add(row);
                bySignature.keySet().forEach(candidates::add);
                List<String> types = null;
                if (mode == MethodMatcher.Mode.FULL_SIGNATURE && !bySignature.isEmpty()) {
                    try {
                        Path p = root.resolve(m.path("filePath").asText()).normalize().toRealPath();
                        if (!p.startsWith(root)) throw new IOException("Unsafe source path");
                        CompilationUnit cu = sources.get(p);
                        if (cu == null) {
                            ParseResult<CompilationUnit> parsed = parser.parse(new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
                            if (!parsed.isSuccessful() || !parsed.getResult().isPresent())
                                throw new IOException("Source parse failed");
                            cu = parsed.getResult().get();
                            sources.put(p, cu);
                        }
                        types = new ArrayList<>();
                        for (JsonNode t : m.path("parameterTypes")) types.add(qualify(t.asText(), cu));
                        m.set("normalizedParameterTypes", json.valueToTree(types));
                    } catch (IOException | IllegalArgumentException ex) {
                        m.put("resolveReason", "TYPE_OR_SOURCE_UNRESOLVED");
                        m.put("resolveMessage", ex.getMessage());
                    }
                }
                List<String> selected = MethodMatcher.select(mode, owner, name, types, bySignature.keySet());
                boolean ambiguous = false;
                for (String sig : selected) {
                    List<WriteDbData4MethodInfo> rs = bySignature.get(sig);
                    Set<String> hashes = new HashSet<>();
                    for (WriteDbData4MethodInfo r : rs) hashes.add(r.getMethodHash());
                    if (hashes.size() != 1) {
                        ambiguous = true;
                        continue;
                    }
                    WriteDbData4MethodInfo r = rs.get(0);
                    ObjectNode hit = json.createObjectNode();
                    hit.put("fullMethod", sig);
                    hit.put("methodHash", r.getMethodHash());
                    hit.put("returnType", r.getReturnType());
                    matches.add(hit);
                    targets.put(sig, hit.deepCopy());
                }
                if (matches.size() == 0 || ambiguous) {
                    failed++;
                    m.put("resolveStatus", matches.size() == 0 ? "UNRESOLVED" : "PARTIAL");
                    if (!m.has("resolveReason"))
                        m.put("resolveReason", ambiguous ? "AMBIGUOUS_BYTECODE_METHOD" : bySignature.isEmpty() ? "NO_CANDIDATES" : "NO_EXACT_SIGNATURE");
                } else {
                    resolved++;
                    m.put("resolveStatus", "SUCCESS");
                }
            }
        }
        result.set("queryTargets", json.valueToTree(targets.values()));
        ObjectNode stats = result.putObject("resolutionStatistics");
        stats.put("resolvedMethods", resolved);
        stats.put("unresolvedMethods", failed);
        stats.put("uniqueQueryTargets", targets.size());
        result.put("resolutionStatus", failed == 0 ? "SUCCESS" : "PARTIAL");
        if (failed > 0) result.put("status", "PARTIAL");
        return result;
    }

    public void write(Path output, ObjectNode result) throws IOException {
        Files.createDirectories(output.toAbsolutePath().getParent());
        json.writerWithDefaultPrettyPrinter().writeValue(output.toFile(), result);
    }
}
