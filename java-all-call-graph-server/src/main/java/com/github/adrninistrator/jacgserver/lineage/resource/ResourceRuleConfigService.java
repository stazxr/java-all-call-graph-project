package com.github.adrninistrator.jacgserver.lineage.resource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/**
 * Project-scoped editing; validation shares the runtime loader.
 */
public final class ResourceRuleConfigService {
    public static final String DEFAULT_JSON = "{\n  \"version\": \"1\",\n  \"rules\": []\n}\n";
    private final ResourceRuleConfigLoader loader = new ResourceRuleConfigLoader();

    public void validate(String content) {
        loader.parse(content);
    }

    private Path file(String directory) {
        Path dir = Paths.get(directory).toAbsolutePath().normalize();
        if (Files.isSymbolicLink(dir))
            throw new IllegalArgumentException("Symbolic project directory is not supported");
        Path file = dir.resolve(ResourceRuleConfigLoader.FILE_NAME);
        if (Files.isSymbolicLink(file)) throw new IllegalArgumentException("Symbolic rule file is not supported");
        return file;
    }

    public String read(String directory) throws IOException {
        Path file = file(directory);
        return Files.notExists(file) ? DEFAULT_JSON : new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    public void save(String directory, String content) throws IOException {
        validate(content);
        Path file = file(directory);
        Path temp = Files.createTempFile(file.getParent(), ".lineage-rules-", ".tmp");
        try {
            Files.write(temp, content.getBytes(StandardCharsets.UTF_8));
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
