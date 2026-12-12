package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/**
 * Dependency evidence only: never changes project configuration.
 */
public final class LiteFlowDependencyDetector {
    private LiteFlowDependencyDetector() {
    }

    public static Map<String, Object> detect(List<String> paths) {
        Set<String> evidence = new LinkedHashSet<>();
        boolean incomplete = paths == null || paths.isEmpty();
        if (paths != null) for (String path : paths) {
            if (path == null || path.trim().isEmpty()) {
                incomplete = true;
                continue;
            }
            try {
                Path p = Paths.get(path);
                if (!Files.isRegularFile(p) || !path.toLowerCase(Locale.ROOT).endsWith(".jar")) {
                    incomplete = true;
                    continue;
                }
                try (ZipFile zip = new ZipFile(p.toFile())) {
                    Enumeration<? extends ZipEntry> entries = zip.entries();
                    int count = 0;
                    while (entries.hasMoreElements()) {
                        if (++count > 200000) {
                            incomplete = true;
                            break;
                        }
                        String name = entries.nextElement().getName();
                        if (name.equals("com/yomahub/liteflow/core/FlowExecutor.class") || name.equals("BOOT-INF/classes/com/yomahub/liteflow/core/FlowExecutor.class"))
                            evidence.add("FlowExecutor.class");
                        else if (name.startsWith("META-INF/maven/com.yomahub/liteflow-") && name.endsWith("/pom.properties"))
                            evidence.add(name);
                        else if (name.matches("(?:BOOT-INF/lib|WEB-INF/lib|lib)/liteflow-[^/]+\\.jar"))
                            evidence.add(name.substring(name.lastIndexOf('/') + 1));
                        if (evidence.size() >= 10) break;
                    }
                }
            } catch (Exception e) {
                incomplete = true;
            }
            if (evidence.size() >= 10) break;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", !evidence.isEmpty() ? "DETECTED" : incomplete ? "UNKNOWN" : "NOT_DETECTED");
        result.put("evidence", new ArrayList<>(evidence));
        result.put("reason", incomplete ? "部分或全部已保存 JAR 路径不可检测" : "仅检查已保存 JAR 的归档条目，不代表实际业务使用情况");
        return result;
    }
}
