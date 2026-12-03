package com.github.adrninistrator.jacgserver.lineage.change;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import static com.github.adrninistrator.jacgserver.lineage.change.ChangeLineageBatch.map;

public final class ChangeLineageBatchSmoke {
    static void check(boolean b) {
        if (!b) throw new AssertionError();
    }

    static Map<String, Object> target(String s) {
        return map("fullMethod", s, "methodHash", s, "returnType", "void");
    }

    static Map<String, Object> input(Object... targets) {
        return map("status", "SUCCESS", "resolutionStatus", "SUCCESS", "queryTargets", Arrays.asList(targets));
    }

    static Map<String, Object> result(String s, String op) {
        return map("target", s, "warnings", Collections.singletonList("static"), "sqlScan", map("xmlFiles", 1), "impactSummary", map("apis", Arrays.asList("/a"), "procedures", Arrays.asList("p"), "tables", Arrays.asList(map("tableName", "t", "operations", Arrays.asList(op))), "unresolvedResources", Arrays.asList(map("nodeId", "d1"))));
    }

    public static void main(String[] args) {
        AtomicInteger calls = new AtomicInteger();
        Map<String, Object> r = ChangeLineageBatch.execute(input(target("a"), target("a"), target("b"), target("c")), t -> {
            calls.incrementAndGet();
            String s = (String) t.get("fullMethod");
            if (s.equals("b")) throw new IllegalStateException("test");
            return result(s, s.equals("a") ? "UPDATE" : "DELETE");
        });
        check(calls.get() == 3);
        check("PARTIAL".equals(r.get("status")));
        Map<String, Object> summary = ChangeLineageBatch.object(r.get("impactSummary"));
        check(summary.get("apis").equals(Arrays.asList("/a")));
        Map<String, Object> table = ChangeLineageBatch.object(((List<?>) summary.get("tables")).get(0));
        check(table.get("operations").equals(Arrays.asList("DELETE", "UPDATE")));
        check(ChangeLineageBatch.object(table.get("operationTargets")).get("UPDATE").equals(Collections.singleton("a")));
        check(((List<?>) summary.get("unresolvedResources")).size() == 2);
        check("NO_TARGETS".equals(ChangeLineageBatch.execute(input(), t -> {
            throw new AssertionError();
        }).get("status")));
        check("FAILED".equals(ChangeLineageBatch.execute(input(target("a")), t -> {
            throw new IllegalStateException();
        }).get("status")));
        Map<String, Object> partial = input(target("a"));
        partial.put("resolutionStatus", "PARTIAL");
        check("PARTIAL".equals(ChangeLineageBatch.execute(partial, t -> result("a", "SELECT")).get("status")));
        System.out.println("PASS 9 batch checks");
    }
}
