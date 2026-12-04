package com.github.adrninistrator.jacgserver.lineage.config;

import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.boot.env.PropertiesPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.EnumerablePropertySource;
import org.springframework.core.io.FileSystemResource;

import java.nio.file.*;
import java.io.IOException;
import java.util.*;
import java.util.stream.Stream;
import java.util.stream.Collectors;

/**
 * Task-local snapshot. Pass exactly one service's source resources directory.
 */
public final class StaticPropertyResolver {
    private final Map<String, Map<String, Set<String>>> index = new HashMap<>();
    private final Map<String, Result> cache = new HashMap<>();
    private final List<String> diagnostics = new ArrayList<>();
    private int loadedFileCount;
    public StaticPropertyResolver(Path resources) {
        if (resources == null || !Files.isDirectory(resources, LinkOption.NOFOLLOW_LINKS)) {
            diagnostics.add("RESOURCES_UNAVAILABLE");
            return;
        }
        try (Stream<Path> walk = Files.walk(resources)) {
            List<Path> files = walk.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
                    .filter(StaticPropertyResolver::included).sorted().collect(Collectors.toList());
            for (Path p : files) load(resources, p);
        } catch (IOException | RuntimeException e) {
            diagnostics.add("SCAN_FAILED:" + e.getClass().getSimpleName());
        }
    }

    private static boolean included(Path p) {
        String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
        if (n.equals("application-dev.yml") || n.equals("application-unit.yml") || n.equals("application-dev.yaml") || n.equals("application-unit.yaml"))
            return false;
        return n.endsWith(".yml") || n.endsWith(".yaml") || n.endsWith(".properties");
    }

    private void load(Path root, Path p) {
        String source = root.relativize(p).toString().replace('\\', '/');
        try {
            List<PropertySource<?>> docs = p.toString().toLowerCase(Locale.ROOT).endsWith(".properties")
                    ? new PropertiesPropertySourceLoader().load(source, new FileSystemResource(p.toFile()))
                    : new YamlPropertySourceLoader().load(source, new FileSystemResource(p.toFile()));
            int i = 0;
            for (PropertySource<?> doc : docs) {
                String origin = source + "#" + (++i);
                if (!(doc instanceof EnumerablePropertySource))
                    throw new IllegalStateException("Non enumerable source");
                for (String key : ((EnumerablePropertySource<?>) doc).getPropertyNames()) {
                    Object v = doc.getProperty(key);
                    if (v != null)
                        index.computeIfAbsent(key, k -> new LinkedHashMap<>()).computeIfAbsent(String.valueOf(v), k -> new LinkedHashSet<>()).add(origin);
                }
            }
            loadedFileCount++;
        } catch (IOException | RuntimeException e) {
            diagnostics.add("LOAD_FAILED:" + source + ":" + e.getClass().getSimpleName());
        }
    }

    public int getLoadedFileCount() {
        return loadedFileCount;
    }

    public List<String> getDiagnostics() {
        return Collections.unmodifiableList(diagnostics);
    }

    public Result property(String key) {
        return resolve("${" + key + "}");
    }

    public synchronized Result resolve(String raw) {
        if (raw == null)
            return new Result(null, null, Status.UNRESOLVED, Collections.emptyList(), Collections.singletonList("NULL_INPUT"));
        Result old = cache.get(raw);
        if (old != null) return old;
        Work w = new Work();
        String value = null;
        try {
            value = expand(raw, w, new HashSet<>(), 0);
        } catch (Failure e) {
            w.status = e.status;
            w.notes.add(e.getMessage());
        }
        Result r = new Result(raw, value, w.status, w.sources, w.notes);
        if (cache.size() < 4096 && raw.length() <= 65536) cache.put(raw, r);
        return r;
    }

    private String expand(String text, Work w, Set<String> active, int depth) {
        if (depth > 32 || text.length() > 65536 || ++w.steps > 1024)
            throw new Failure(Status.UNRESOLVED, "LIMIT_EXCEEDED");
        if (text.contains("#{")) throw new Failure(Status.UNRESOLVED, "SPEL_UNSUPPORTED");
        StringBuilder out = new StringBuilder();
        int pos = 0;
        while (true) {
            int start = text.indexOf("${", pos);
            if (start < 0) {
                out.append(text.substring(pos));
                break;
            }
            out.append(text.substring(pos, start));
            int level = 1, end = start + 2, colon = -1;
            for (; end < text.length(); end++) {
                if (text.startsWith("${", end)) {
                    level++;
                    end++;
                } else if (text.charAt(end) == '}') {
                    if (--level == 0) break;
                } else if (text.charAt(end) == ':' && level == 1 && colon < 0) colon = end;
            }
            if (level != 0) throw new Failure(Status.UNRESOLVED, "MALFORMED_PLACEHOLDER");
            String key = text.substring(start + 2, colon < 0 ? end : colon);
            if (key.isEmpty() || key.contains("${")) throw new Failure(Status.UNRESOLVED, "UNSUPPORTED_KEY");
            if (!diagnostics.isEmpty()) throw new Failure(Status.INCOMPLETE, "CONFIG_INDEX_INCOMPLETE");
            Map<String, Set<String>> values = index.get(key);
            if (values != null) for (Set<String> origins : values.values()) w.sources.addAll(origins);
            if (values != null && values.size() > 1) throw new Failure(Status.CONFLICT, "CONFLICT:" + key);
            if (!active.add(key)) throw new Failure(Status.UNRESOLVED, "CYCLE:" + key);
            try {
                if (values == null) {
                    if (colon < 0) throw new Failure(Status.UNRESOLVED, "MISSING:" + key);
                    w.status = Status.DEFAULT_USED;
                    w.notes.add("DEFAULT:" + key);
                    out.append(expand(text.substring(colon + 1, end), w, active, depth + 1));
                } else out.append(expand(values.keySet().iterator().next(), w, active, depth + 1));
            } finally {
                active.remove(key);
            }
            if (out.length() > 65536) throw new Failure(Status.UNRESOLVED, "LIMIT_EXCEEDED");
            pos = end + 1;
        }
        if (out.length() > 65536) throw new Failure(Status.UNRESOLVED, "LIMIT_EXCEEDED");
        return out.toString();
    }

    public enum Status {RESOLVED, DEFAULT_USED, UNRESOLVED, CONFLICT, INCOMPLETE}

    public static final class Result {
        public final String raw, value;
        public final Status status;
        public final List<String> sources, diagnostics;

        private Result(String raw, String value, Status status, Collection<String> sources, Collection<String> diagnostics) {
            this.raw = raw;
            this.value = value;
            this.status = status;
            this.sources = Collections.unmodifiableList(new ArrayList<>(sources));
            this.diagnostics = Collections.unmodifiableList(new ArrayList<>(diagnostics));
        }
    }

    private static final class Work {
        Status status = Status.RESOLVED;
        int steps;
        Set<String> sources = new LinkedHashSet<>(), notes = new LinkedHashSet<>();
    }

    private static final class Failure extends RuntimeException {
        final Status status;

        Failure(Status s, String m) {
            super(m);
            status = s;
        }
    }
}
