package com.github.adrninistrator.jacgserver.lineage.change;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.classes.ClassInfoHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.github.javaparser.*;
import com.github.javaparser.ast.*;
import com.github.javaparser.ast.body.TypeDeclaration;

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
        return qualify(raw, cu, q -> false);
    }

    static String qualify(String raw, CompilationUnit cu, java.util.function.Predicate<String> exists) {
        return qualify(raw, cu, null, exists);
    }

    static String qualify(String raw, CompilationUnit cu, String owner, java.util.function.Predicate<String> exists) {
        String t = MethodMatcher.erase(raw), suffix = "";
        while (t.endsWith("[]")) {
            suffix += "[]";
            t = t.substring(0, t.length() - 2);
        }
        if (PRIMITIVES.contains(t)) return t + suffix;
        if (owner != null && t.matches("[A-Za-z_$][\\w$]*")) {
            final String simpleName = t;
            if (cu.findAll(com.github.javaparser.ast.type.TypeParameter.class).stream().anyMatch(p -> p.getNameAsString().equals(simpleName)))
                throw new IllegalArgumentException("Type variable: " + t);
            String member = declaredMember(cu, owner, t, exists);
            if (member != null) return member + suffix;
        }
        for (ImportDeclaration i : cu.getImports())
            if (!i.isStatic() && !i.isAsterisk()) {
                String q = i.getNameAsString(), simple = q.substring(q.lastIndexOf('.') + 1);
                if (t.equals(simple)) return importedBinaryName(q, exists) + suffix;
                if (t.startsWith(simple + "."))
                    throw new IllegalArgumentException("Nested imported type requires binary name: " + t);
            }
        if (t.matches("[a-z][\\w]*(\\.[a-z][\\w]*)*\\.[A-Z][\\w]*")) return t + suffix;
        if (!t.matches("[A-Za-z_$][\\w$]*")) throw new IllegalArgumentException("Unresolved source type: " + t);
        final String simple = t;
        String pkg = cu.getPackageDeclaration().map(p -> p.getNameAsString() + ".").orElse("");
        // A type variable is not a class name. Conservatively reject any matching declaration in this unit.
        if (cu.findAll(com.github.javaparser.ast.type.TypeParameter.class).stream().anyMatch(p -> p.getNameAsString().equals(simple)))
            throw new IllegalArgumentException("Type variable: " + t);
        if (cu.getTypes().stream().anyMatch(d -> d.getNameAsString().equals(simple))) return pkg + t + suffix;
        Set<String> possible = new TreeSet<>();
        if (exists.test(pkg + t)) possible.add(pkg + t);
        if (Arrays.asList("String", "Long", "Integer", "Boolean", "Byte", "Short", "Character", "Float", "Double", "Object", "Class", "Void", "Throwable", "Exception", "RuntimeException", "Number").contains(t))
            possible.add("java.lang." + t);
        for (ImportDeclaration i : cu.getImports())
            if (i.isAsterisk()) {
                if (i.isStatic()) throw new IllegalArgumentException("Static wildcard import: " + t);
                String q = i.getNameAsString() + "." + t;
                if (exists.test(q)) possible.add(q);
            }
        if (possible.size() != 1)
            throw new IllegalArgumentException(possible.isEmpty() ? "Unresolved source type: " + t : "Ambiguous source type: " + t + " " + possible);
        return possible.iterator().next() + suffix;
    }

    // Match the source owner structurally; never search unrelated nested declarations.
    private static String declaredMember(CompilationUnit cu, String owner, String simple, java.util.function.Predicate<String> exists) {
        String pkg = cu.getPackageDeclaration().map(p -> p.getNameAsString() + ".").orElse("");
        List<TypeDeclaration<?>> scopes = new ArrayList<>();
        for (TypeDeclaration<?> top : cu.getTypes()) collectOwner(top, pkg + top.getNameAsString(), owner, scopes);
        if (scopes.size() != 1) throw new IllegalArgumentException("Source owner not unique: " + owner);
        TypeDeclaration<?> scope = scopes.get(0);
        int count = 0;
        for (com.github.javaparser.ast.body.BodyDeclaration<?> member : scope.getMembers())
            if (member instanceof TypeDeclaration && ((TypeDeclaration<?>) member).getNameAsString().equals(simple))
                count++;
        if (count == 0) return null;
        String binary = owner + "$" + simple;
        if (count != 1 || !exists.test(binary))
            throw new IllegalArgumentException("Unverified declared member type: " + binary);
        return binary;
    }

    private static void collectOwner(TypeDeclaration<?> type, String binary, String owner, List<TypeDeclaration<?>> matches) {
        if (binary.equals(owner)) matches.add(type);
        for (com.github.javaparser.ast.body.BodyDeclaration<?> member : type.getMembers())
            if (member instanceof TypeDeclaration) {
                TypeDeclaration<?> nested = (TypeDeclaration<?>) member;
                collectOwner(nested, binary + "$" + nested.getNameAsString(), owner, matches);
            }
    }

    // Preserve ordinary explicit imports; resolve nested binary names using the native class index.
    static String importedBinaryName(String sourceName, java.util.function.Predicate<String> exists) {
        Set<String> matches = new TreeSet<>();
        if (exists.test(sourceName)) matches.add(sourceName);
        String candidate = sourceName;
        int dot = candidate.lastIndexOf('.');
        while (dot >= 0) {
            candidate = candidate.substring(0, dot) + "$" + candidate.substring(dot + 1);
            if (exists.test(candidate)) matches.add(candidate);
            dot = candidate.lastIndexOf('.');
        }
        if (matches.size() > 1)
            throw new IllegalArgumentException("Ambiguous binary type: " + sourceName + " " + matches);
        return matches.isEmpty() ? sourceName : matches.iterator().next();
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
        Map<String, Boolean> knownClasses = new HashMap<>();
        try (MethodInfoHandler handler = new MethodInfoHandler(new ConfigureWrapper(false, directory));
             ClassInfoHandler classes = new ClassInfoHandler(new ConfigureWrapper(false, directory))) {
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
                        List<String> normalized = new ArrayList<>();
                        for (JsonNode t : m.path("parameterTypes"))
                            normalized.add(qualify(t.asText(), cu, owner, q -> knownClasses.computeIfAbsent(q, classes::checkExistsByClassName)));
                        types = normalized;
                        m.set("normalizedParameterTypes", json.valueToTree(types));
                        m.put("resolutionBasis", "SOURCE_IMPORTS_AND_JACG_CLASS_INDEX");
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
