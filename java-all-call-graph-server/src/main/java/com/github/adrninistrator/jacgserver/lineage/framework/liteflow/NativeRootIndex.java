package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import java.util.*;

/** Query-batch local lookup; duplicate roots remain ambiguous. */
final class NativeRootIndex {
    private final Map<String, List<? extends MethodCallLineData>> unique = new HashMap<>();
    private final Set<String> ambiguous = new HashSet<>();

    NativeRootIndex(Collection<? extends List<? extends MethodCallLineData>> graphs) {
        for (List<? extends MethodCallLineData> rows : graphs) {
            if (rows.isEmpty()) continue;
            String method = rows.get(0).getActualFullMethod();
            if (method == null || ambiguous.contains(method)) continue;
            if (unique.putIfAbsent(method, rows) != null) {
                unique.remove(method);
                ambiguous.add(method);
            }
        }
    }

    List<? extends MethodCallLineData> unique(String method) { return unique.get(method); }
}
