package com.github.adrninistrator.jacgserver.lineage.change;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.core.JsonParser;
import com.github.javaparser.*;
import com.github.javaparser.ast.*;
import com.github.javaparser.ast.body.*;
import com.github.javaparser.ast.expr.ObjectCreationExpr;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Source-only change analysis; no JACG or Spring context required.
 */
public final class ChangeAnalysisService {
    private final ObjectMapper json = new ObjectMapper().enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION).enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    private final JavaParser parser = new JavaParser(new ParserConfiguration().setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_8));

    private static boolean validArray(JsonNode n, String key) {
        return !n.has(key) || n.get(key).isArray();
    }

    private static void segment(String s) {
        if (s == null || s.isEmpty() || s.equals(".") || s.equals("..") || s.contains("/") || s.contains("\\") || s.indexOf('\0') >= 0)
            throw new IllegalArgumentException("Invalid path segment");
    }

    private static boolean ancestor(Node a, Node b) {
        while (b.getParentNode().isPresent()) {
            b = b.getParentNode().get();
            if (a == b) return true;
        }
        return false;
    }

    private static boolean contains(Node n, int line) {
        return n.getRange().map(r -> r.begin.line <= line && r.end.line >= line).orElse(false);
    }

    private static boolean hasCode(CompilationUnit cu, int line) {
        if (!cu.getTokenRange().isPresent()) return false;
        for (JavaToken t : cu.getTokenRange().get()) {
            if (t.getCategory().isWhitespaceOrComment()) continue;
            if (t.getRange().map(r -> r.begin.line <= line && r.end.line >= line).orElse(false)) return true;
        }
        return false;
    }

    private static String owner(CompilationUnit cu, CallableDeclaration<?> m) {
        List<String> names = new ArrayList<>();
        Node n = m;
        while (n.getParentNode().isPresent()) {
            n = n.getParentNode().get();
            if (n instanceof CallableDeclaration || n instanceof ObjectCreationExpr || n instanceof EnumConstantDeclaration)
                return null;
            if (n instanceof TypeDeclaration) {
                Node parent = n.getParentNode().orElse(null);
                if (!(parent instanceof TypeDeclaration) && !(parent instanceof CompilationUnit)) return null;
                names.add(((TypeDeclaration<?>) n).getNameAsString());
            }
        }
        if (names.isEmpty()) return null;
        Collections.reverse(names);
        return cu.getPackageDeclaration().map(p -> p.getNameAsString() + ".").orElse("") + String.join("$", names);
    }

    private static void issue(List<Map<String, Object>> out, String file, JsonNode row, String reason) {
        out.add(map("filePath", file, "reason", reason, "change", row));
    }

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    public Map<String, Object> analyze(Path sourceBase, Path outputBase, String type, String branch, String version, LocalDate date) throws IOException {
        segment(type);
        segment(version);
        if (branch == null || !branch.matches("[A-Za-z0-9_]+")) throw new IllegalArgumentException("Invalid branch");
        LocalDate day = date == null ? LocalDate.now() : date;
        String ds = day.format(DateTimeFormatter.ofPattern("yyyy_MM_dd"));
        Path root = sourceBase.resolve(type).resolve(branch).toRealPath();
        if (!Files.isDirectory(root)) throw new IOException("Not a source directory: " + root);
        Path input = outputBase.resolve(type).resolve(branch + "_" + version + "_" + ds + ".log");
        JsonNode changes = json.readTree(input.toFile());
        return analyzeChanges(root, changes, type, branch, version, ds, input.toString());
    }

    public Map<String, Object> analyzeChanges(Path root, JsonNode changes, String type, String branch, String version, String ds, String input) throws IOException {
        root = root.toRealPath();
        if (changes == null || !changes.isObject()) throw new IOException("Expected JSON object");
        List<Map<String, Object>> unresolved = new ArrayList<>(), skipped = new ArrayList<>();
        Map<String, Map<String, Object>> methods = new LinkedHashMap<>();
        Iterator<Map.Entry<String, JsonNode>> entries = changes.fields();
        while (entries.hasNext()) {
            Map.Entry<String, JsonNode> e = entries.next();
            String file = e.getKey();
            JsonNode change = e.getValue();
            if (!change.isObject() || !validArray(change, "added") || !validArray(change, "deleted") || (change.has("modified") && !change.get("modified").isBoolean()) || change.has("add")) {
                unresolved.add(map("filePath", file, "reason", "INVALID_CHANGE_SCHEMA", "change", change));
                continue;
            }
            JsonNode added = change.path("added"), deleted = change.path("deleted");
            if (!file.endsWith(".java") || added.size() == 0) {
                skipped.add(map("filePath", file, "reason", !file.endsWith(".java") ? "NON_JAVA" : deleted.size() > 0 ? "DELETED_ONLY" : "NO_ADDED_LINES", "change", change));
                continue;
            }
            if (deleted.size() > 0)
                skipped.add(map("filePath", file, "reason", "DELETED_LINES_NOT_ANALYZED", "deleted", deleted));
            try {
                Path relative = Paths.get(file);
                if (relative.isAbsolute() || !root.resolve(relative).normalize().startsWith(root))
                    throw new IOException("Unsafe path");
                Path source = root.resolve(relative).toRealPath();
                if (!source.startsWith(root) || !Files.isRegularFile(source))
                    throw new IOException("Unsafe or nonregular source");
                List<String> lines = Files.readAllLines(source, StandardCharsets.UTF_8);
                ParseResult<CompilationUnit> parsed = parser.parse(String.join("\n", lines));
                if (!parsed.isSuccessful() || !parsed.getResult().isPresent()) {
                    unresolved.add(map("filePath", file, "reason", "AST_PARSE_FAILED", "problems", parsed.getProblems().toString(), "added", added));
                    continue;
                }
                CompilationUnit cu = parsed.getResult().get();
                for (JsonNode row : added) {
                    JsonNode n = row.path("line"), content = row.path("content");
                    if (!n.isIntegralNumber() || !n.canConvertToInt() || !content.isTextual()) {
                        issue(unresolved, file, row, "INVALID_LINE");
                        continue;
                    }
                    int line = n.intValue();
                    if (line < 1 || line > lines.size()) {
                        issue(unresolved, file, row, "LINE_OUT_OF_RANGE");
                        continue;
                    }
                    if (!lines.get(line - 1).equals(content.asText())) {
                        issue(unresolved, file, row, "CONTENT_MISMATCH");
                        continue;
                    }
                    if (lines.get(line - 1).trim().isEmpty() || !hasCode(cu, line)) {
                        issue(skipped, file, row, "COMMENT_OR_BLANK");
                        continue;
                    }
                    if (cu.getImports().stream().anyMatch(i -> contains(i, line))) {
                        issue(skipped, file, row, "IMPORT_CHANGE");
                        continue;
                    }
                    List<CallableDeclaration<?>> candidates = new ArrayList<>();
                    for (MethodDeclaration m : cu.findAll(MethodDeclaration.class))
                        if (contains(m, line)) candidates.add(m);
                    for (ConstructorDeclaration c : cu.findAll(ConstructorDeclaration.class))
                        if (contains(c, line)) candidates.add(c);
                    // A line alone cannot distinguish two sibling declarations on the same line.
                    List<CallableDeclaration<?>> inner = new ArrayList<>(candidates);
                    inner.removeIf(a -> candidates.stream().anyMatch(b -> a != b && ancestor(a, b)));
                    if (inner.size() != 1) {
                        issue(unresolved, file, row, inner.isEmpty() ? "OUTSIDE_METHOD" : "AMBIGUOUS_METHOD_LINE");
                        continue;
                    }
                    CallableDeclaration<?> m = inner.get(0);
                    String owner = owner(cu, m);
                    if (owner == null) {
                        issue(unresolved, file, row, "LOCAL_OR_ANONYMOUS_CLASS");
                        continue;
                    }
                    // Do not attribute local/anonymous class member declarations to an enclosing method.
                    boolean nestedBoundary = cu.findAll(TypeDeclaration.class).stream().anyMatch(t -> ancestor(m, t) && contains(t, line)) || cu.findAll(ObjectCreationExpr.class).stream().anyMatch(t -> ancestor(m, t) && t.getAnonymousClassBody().isPresent() && contains(t, line));
                    if (nestedBoundary) {
                        issue(unresolved, file, row, "NESTED_CLASS_BOUNDARY");
                        continue;
                    }
                    List<String> params = new ArrayList<>();
                    m.getParameters().forEach(p -> params.add(p.getType().asString() + (p.isVarArgs() ? "[]" : "")));
                    String name = m instanceof ConstructorDeclaration ? "<init>" : m.getNameAsString();
                    Range r = m.getRange().get();
                    String key = source.toString() + ":" + r.begin.line + ":" + r.begin.column;
                    Map<String, Object> result = methods.computeIfAbsent(key, k -> map("filePath", file, "className", owner, "methodName", name, "parameterTypes", params, "beginLine", r.begin.line, "endLine", r.end.line, "changedLines", new TreeSet<Integer>(), "locateStatus", "SUCCESS", "resolveStatus", "PENDING"));
                    @SuppressWarnings("unchecked") Set<Integer> changed = (Set<Integer>) result.get("changedLines");
                    changed.add(line);
                }
            } catch (IOException | InvalidPathException ex) {
                unresolved.add(map("filePath", file, "reason", "SOURCE_READ_FAILED", "message", ex.getMessage(), "added", added));
            }
        }
        return map("type", type, "branch", branch, "version", version, "date", ds, "sourceRoot", root.toString(), "changeFile", input, "status", unresolved.isEmpty() ? "SUCCESS" : "PARTIAL", "changedMethods", new ArrayList<>(methods.values()), "unresolvedChanges", unresolved, "skippedChanges", skipped, "statistics", map("files", changes.size(), "methods", methods.size(), "unresolvedRecords", unresolved.size(), "skippedRecords", skipped.size()));
    }

    public void write(Path output, Map<String, Object> result) throws IOException {
        Files.createDirectories(output.toAbsolutePath().getParent());
        json.writerWithDefaultPrettyPrinter().writeValue(output.toFile(), result);
    }
}
