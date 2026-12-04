package com.github.adrninistrator.jacgserver.lineage.config;

import java.nio.file.*;
import java.io.IOException;
import java.util.*;

/**
 * Locate one service's resources, never merge sibling modules.
 */
public final class ServiceResourcesLocator {
    private static Result result(Status s, Mode m, Path p, List<String> c, String d) {
        return new Result(s, m, p, c, d);
    }

    public static Result explicit(Path path) {
        try {
            if (path != null && Files.isDirectory(path)) {
                Path real = path.toRealPath();
                return result(Status.RESOLVED, Mode.CUSTOM, real, Collections.singletonList(real.toString()), null);
            }
        } catch (IOException | SecurityException e) {
            return result(Status.ERROR, Mode.CUSTOM, null, Collections.emptyList(), e.getClass().getSimpleName());
        }
        return result(Status.INVALID, Mode.CUSTOM, null, Collections.emptyList(), "CUSTOM_RESOURCES_INVALID");
    }

    public static Result locate(Path root, String custom) {
        boolean manual = custom != null;
        List<String> c = new ArrayList<>();
        try {
            if (root == null || !Files.isDirectory(root))
                return result(manual ? Status.INVALID : Status.NOT_FOUND, manual ? Mode.CUSTOM : Mode.AUTO, null, c, "SOURCE_ROOT_UNAVAILABLE");
            Path real = root.toRealPath();
            if (manual) {
                Path rel = Paths.get(custom);
                if (custom.trim().isEmpty() || rel.isAbsolute() || !real.resolve(rel).normalize().startsWith(real))
                    return result(Status.INVALID, Mode.CUSTOM, null, c, "CUSTOM_PATH_INVALID");
                Path target = real.resolve(rel).normalize();
                if (!Files.isDirectory(target) || !target.toRealPath().startsWith(real))
                    return result(Status.INVALID, Mode.CUSTOM, null, c, "CUSTOM_PATH_INVALID");
                return explicit(target);
            }
            try (DirectoryStream<Path> ds = Files.newDirectoryStream(real, "*-bootstrap")) {
                for (Path module : ds) {
                    Path candidate = module.resolve("src/main/resources");
                    if (Files.isDirectory(module, LinkOption.NOFOLLOW_LINKS) && Files.isDirectory(candidate) && candidate.toRealPath().startsWith(real))
                        c.add(candidate.toRealPath().toString());
                }
            }
            Collections.sort(c);
            if (c.size() > 1) return result(Status.AMBIGUOUS, Mode.BOOTSTRAP, null, c, "MULTIPLE_BOOTSTRAP_RESOURCES");
            if (c.size() == 1) return result(Status.RESOLVED, Mode.BOOTSTRAP, Paths.get(c.get(0)), c, null);
            Path fallback = real.resolve("src/main/resources");
            if (Files.isDirectory(fallback) && fallback.toRealPath().startsWith(real)) {
                Path path = fallback.toRealPath();
                return result(Status.RESOLVED, Mode.ROOT, path, Collections.singletonList(path.toString()), null);
            }
            return result(Status.NOT_FOUND, Mode.AUTO, null, c, "RESOURCES_NOT_FOUND");
        } catch (InvalidPathException e) {
            return result(Status.INVALID, manual ? Mode.CUSTOM : Mode.AUTO, null, c, "INVALID_PATH");
        } catch (IOException | SecurityException | DirectoryIteratorException e) {
            return result(Status.ERROR, manual ? Mode.CUSTOM : Mode.AUTO, null, c, e.getClass().getSimpleName());
        }
    }

    public enum Status {RESOLVED, NOT_FOUND, AMBIGUOUS, INVALID, ERROR}

    public enum Mode {AUTO, BOOTSTRAP, ROOT, CUSTOM}

    public static final class Result {
        public final Status status;
        public final Mode locationMode;
        public final String resourcesPath;
        public final List<String> candidates, diagnostics;

        private Result(Status s, Mode m, Path path, List<String> c, String d) {
            status = s;
            locationMode = m;
            resourcesPath = path == null ? null : path.toString();
            candidates = Collections.unmodifiableList(new ArrayList<>(c));
            diagnostics = d == null ? Collections.emptyList() : Collections.singletonList(d);
        }

        public Path path() {
            return resourcesPath == null ? null : Paths.get(resourcesPath);
        }
    }
}
