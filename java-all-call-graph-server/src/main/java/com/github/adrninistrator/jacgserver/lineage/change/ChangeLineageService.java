package com.github.adrninistrator.jacgserver.lineage.change;

import com.github.adrninistrator.jacgserver.lineage.*;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;

import com.github.adrninistrator.jacgserver.lineage.config.ServiceResourcesLocator;

import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Predicate;

/**
 * Single-service orchestration. Caller must supply matching source, JAR and completed JACG analysis.
 */
public final class ChangeLineageService {
    private final ObjectMapper json = new ObjectMapper();

    private static void verify(LineageService engine, String dir, String sig, Map<String, Object> target) {
        List<Map<String, Object>> matches = engine.searchDirectory(dir, sig);
        if (matches.size() != 1 || !Objects.equals(matches.get(0).get("methodHash"), target.get("methodHash")) || !Objects.equals(matches.get(0).get("returnType"), target.get("returnType")))
            throw new IllegalStateException("JACG target mismatch: " + sig + " in " + dir);
    }

    public Map<String, Object> run(Path sourceRoot, Path outputRoot, String type, String branch, String version, LocalDate date,
                                   String serviceName, Path jar, SqlDialect dialect, String upDir, String downDir, Predicate<String> nestedFilter,
                                   MethodMatcher.Mode mode, int depth, Path resultDir) throws IOException {
        return runLocated(sourceRoot, outputRoot, type, branch, version, date, serviceName, jar, dialect, upDir, downDir, nestedFilter, mode, depth, resultDir, ServiceResourcesLocator.locate(sourceRoot.resolve(type).resolve(branch), null));
    }

    public Map<String, Object> runWithResources(Path sourceRoot, Path outputRoot, String type, String branch, String version, LocalDate date,
                                                String serviceName, Path jar, SqlDialect dialect, String upDir, String downDir, Predicate<String> nestedFilter,
                                                MethodMatcher.Mode mode, int depth, Path resultDir, Path resources) throws IOException {
        return runLocated(sourceRoot, outputRoot, type, branch, version, date, serviceName, jar, dialect, upDir, downDir, nestedFilter, mode, depth, resultDir, ServiceResourcesLocator.explicit(resources));
    }

    public Map<String, Object> runLocated(Path sourceRoot, Path outputRoot, String type, String branch, String version, LocalDate date,
                                          String serviceName, Path jar, SqlDialect dialect, String upDir, String downDir, Predicate<String> nestedFilter,
                                          MethodMatcher.Mode mode, int depth, Path resultDir, ServiceResourcesLocator.Result location) throws IOException {
        if (depth < 1 || depth > 50) throw new IllegalArgumentException("Depth must be 1-50");
        Objects.requireNonNull(mode);
        Objects.requireNonNull(nestedFilter);
        Objects.requireNonNull(dialect);
        if (!Files.isRegularFile(jar) || !Files.isDirectory(Paths.get(upDir)) || !Files.isDirectory(Paths.get(downDir)))
            throw new IOException("Missing JAR or JACG template directory");
        Files.createDirectories(resultDir);
        // Require a fresh directory so failed runs cannot leave a misleading old final result.
        for (String name : Arrays.asList("changed-methods.json", "resolved-methods.json", "change-lineage.json"))
            if (Files.exists(resultDir.resolve(name)))
                throw new IOException("Use a fresh result directory: " + resultDir);
        ChangeAnalysisService locator = new ChangeAnalysisService();
        Map<String, Object> changed = locator.analyze(sourceRoot, outputRoot, type, branch, version, date);
        Path changedFile = resultDir.resolve("changed-methods.json");
        locator.write(changedFile, changed);
        JacgMethodResolver resolver = new JacgMethodResolver();
        ObjectNode resolved = resolver.resolve(changedFile, upDir, mode);
        resolver.write(resultDir.resolve("resolved-methods.json"), resolved);
        @SuppressWarnings("unchecked") Map<String, Object> input = json.convertValue(resolved, Map.class);
        final ServiceLineageContext ctx = resolved.path("queryTargets").size() == 0 ? null : ServiceLineageContext.scanLocated(serviceName, jar, dialect, upDir, downDir, nestedFilter, location);
        LineageService engine = new LineageService(null, null, null);
        Map<String, Object> result = ChangeLineageBatch.execute(input, t -> {
            String sig = ChangeLineageBatch.required(t, "fullMethod");
            verify(engine, upDir, sig, t);
            verify(engine, downDir, sig, t);
            return engine.query(ctx, sig, depth);
        });
        result.put("serviceName", serviceName);
        result.put("jarPath", jar.toAbsolutePath().toString());
        result.put("sqlDialect", dialect.name());
        result.put("upDir", upDir);
        result.put("downDir", downDir);
        result.put("maxDepth", depth);
        result.put("contextInitializations", ctx == null ? 0 : 1);
        result.put("resourcesLocation", location);
        result.put("propertyResolverInitializations", ctx == null ? 0 : 1);
        Path tmp = Files.createTempFile(resultDir, "change-lineage-", ".tmp");
        try {
            json.writerWithDefaultPrettyPrinter().writeValue(tmp.toFile(), result);
            Files.move(tmp, resultDir.resolve("change-lineage.json"));
        } finally {
            Files.deleteIfExists(tmp);
        }
        return result;
    }
}
