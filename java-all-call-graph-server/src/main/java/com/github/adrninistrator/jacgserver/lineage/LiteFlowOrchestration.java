package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.framework.liteflow.*;

import java.util.*;

/**
 * Static syntax tree, independent of resource dependency edges.
 */
final class LiteFlowOrchestration {
    static List<Map<String, Object>> forQuery(LiteFlowIndex index, Map<String, Object> result) {
        Set<String> selected = new LinkedHashSet<>();
        for (String direction : Arrays.asList("upstream", "downstream")) {
            Object graph = result.get(direction);
            if (!(graph instanceof Map)) continue;
            Object nodes = ((Map<?, ?>) graph).get("nodes");
            if (!(nodes instanceof List)) continue;
            for (Object node : (List<?>) nodes) {
                if (!(node instanceof Map)) continue;
                Map<?, ?> m = (Map<?, ?>) node;
                Object method = m.get("method");
                if (Boolean.TRUE.equals(m.get("frameworkNode")) && method instanceof String && ((String) method).startsWith("chain:"))
                    selected.add((String) method);
            }
        }
        Map<String, List<LiteFlowIndex.Row>> definitions = new LinkedHashMap<>();
        if (selected.isEmpty()) return Collections.emptyList();
        for (LiteFlowIndex.Row row : index.rowsOfKind(LiteFlowIndex.Kind.CHAIN))
            if (selected.contains(row.from))
                definitions.computeIfAbsent(row.from, k -> new ArrayList<>()).add(row);
        List<Map<String, Object>> output = new ArrayList<>();
        for (Map.Entry<String, List<LiteFlowIndex.Row>> entry : definitions.entrySet()) {
            String id = entry.getKey();
            if (entry.getValue().size() != 1) {
                output.add(LineageService.map("chainId", id.substring(6), "status", "AMBIGUOUS"));
                continue;
            }
            LiteFlowIndex.Row row = entry.getValue().get(0);
            Map<String, Object> item = LineageService.map("chainId", id.substring(6), "source", row.to, "expression", row.evidence);
            Map<String, LiteFlowIndex.Row> refs = new HashMap<>();
            for (LiteFlowIndex.Row ref : index.forward(id))
                if (ref.kind == LiteFlowIndex.Kind.CHAIN_REF || ref.kind == LiteFlowIndex.Kind.COMPONENT_REF)
                    refs.put(ref.evidence, ref);
            try {
                item.put("root", tree(index.parseExpression(row.evidence), "0", row.to, refs));
                item.put("status", "PARSED");
            } catch (IllegalArgumentException ex) {
                item.put("status", "UNSUPPORTED");
                item.put("diagnostic", ex.getMessage());
            }
            output.add(item);
        }
        return output;
    }

    private static Map<String, Object> tree(LiteFlowElParser.Node n, String path, String source, Map<String, LiteFlowIndex.Row> refs) {
        List<Map<String, Object>> children = new ArrayList<>();
        Map<String, Object> result = LineageService.map("position", path, "value", n.value,
                "kind", n.literal ? "LITERAL" : n.operator ? "OPERATOR" : "REFERENCE", "children", children);
        if (n.literal) return result;
        if (n.operator) {
            for (int i = 0; i < n.children.size(); i++) {
                Map<String, Object> child = tree(n.children.get(i), path + "/" + n.value + ":" + i, source, refs);
                child.put("order", i);
                if ("IF".equals(n.value) && i < 3)
                    child.put("role", Arrays.asList("CONDITION", "TRUE", "FALSE").get(i));
                if ("SWITCH".equals(n.value) && i == 0) child.put("role", "SELECTOR");
                if ("FOR".equals(n.value) && i == 0) child.put("role", "COUNT");
                if ("WHILE".equals(n.value) && i == 0) child.put("role", "CONDITION");
                if ("ITERATOR".equals(n.value) && i == 0) child.put("role", "ITERATOR");
                if ("TO".equals(n.value)) child.put("role", "CANDIDATE");
                if ("DO".equals(n.value)) child.put("role", "BODY");
                if ("BREAK".equals(n.value)) child.put("role", "BREAK_CONDITION");
                children.add(child);
            }
        } else {
            LiteFlowIndex.Row ref = refs.get(source + " | " + path);
            result.put("referenceKind", ref == null ? "UNRESOLVED" : ref.kind.name());
            if (ref != null) result.put("target", ref.to);
        }
        return result;
    }
}
