package com.github.adrninistrator.jacgserver.lineage.resource;

import java.nio.file.*;

/**
 * Resolves only the supplied project or its two standard lineage templates.
 */
public final class ResourceRuleConfigPath {
    private ResourceRuleConfigPath() {
    }

    public static Path resolve(String directory) {
        if (directory == null || directory.trim().isEmpty())
            throw new IllegalArgumentException("Missing project configuration directory");
        Path dir = Paths.get(directory).toAbsolutePath().normalize();
        Path parent = dir.getParent();
        String name = dir.getFileName() == null ? "" : dir.getFileName().toString();
        if ("default_template_4ee".equals(name) || "default_template_4er".equals(name)) {
            if (parent == null || parent.getFileName() == null ||
                    !"templates".equals(parent.getFileName().toString()) || parent.getParent() == null)
                throw new IllegalArgumentException("Invalid lineage template directory: " + dir);
            dir = parent.getParent();
        } else if (parent != null && parent.getFileName() != null &&
                "templates".equals(parent.getFileName().toString())) {
            throw new IllegalArgumentException("Unsupported lineage template directory: " + dir);
        } else if ("templates".equals(name)) {
            throw new IllegalArgumentException("Expected project or lineage template directory: " + dir);
        }
        if (!Files.isDirectory(dir)) throw new IllegalArgumentException("Missing project directory: " + dir);
        return dir.resolve("lineage-resource-rules.json");
    }
}
