package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.sql.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class LineageAcceptanceTest {
    private static String req(String k) {
        return Objects.requireNonNull(System.getProperty(k), k);
    }

    private static String s(Map<?, ?> m, String k) {
        return String.valueOf(m.get(k));
    }

    @Test
    public void acceptance() throws Exception {
        ObjectMapper json = new ObjectMapper();
        Path jar = Paths.get(req("lineage.jar")), out = Paths.get("target", "lineage-acceptance");
        Files.createDirectories(out);
        String up = req("lineage.upDir"), down = req("lineage.downDir"), selected = System.getProperty("lineage.case", "t01");
        List<?> cases = json.readValue(Paths.get(req("lineage.cases")).toFile(), List.class);
        Map<SqlDialect, ServiceLineageContext> contexts = new EnumMap<>(SqlDialect.class);
        List<Map<String, Object>> report = new ArrayList<>();
        int failures = 0;
        for (Object item : cases) {
            Map<?, ?> c = (Map<?, ?>) item;
            String id = s(c, "id");
            if (!"all".equals(selected) && !Arrays.asList(selected.split(",")).contains(id)) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", id);
            row.put("expected", c);
            report.add(row);
            try {
                SqlDialect dialect = SqlDialect.valueOf(s(c, "dialect"));
                ServiceLineageContext ctx = contexts.get(dialect);
                if (ctx == null) {
                    ctx = ServiceLineageContext.scan("lineage-test-demo", jar, dialect, up, down, n -> true);
                    contexts.put(dialect, ctx);
                }
                Map<String, Object> result = new LineageService(null, null, null).query(ctx, s(c, "method"), 15);
                json.writerWithDefaultPrettyPrinter().writeValue(out.resolve(id + ".json").toFile(), result);
                Map<?, ?> summary = (Map<?, ?>) result.get("impactSummary");
                Set<String> actual = new TreeSet<>();
                for (Object t : (Collection<?>) summary.get("tables")) {
                    Map<?, ?> m = (Map<?, ?>) t;
                    for (Object op : (Collection<?>) m.get("operations")) actual.add(s(m, "tableName") + ":" + op);
                }
                Set<String> expected = new TreeSet<>();
                if (!s(c, "expected").isEmpty()) expected.addAll(Arrays.asList(s(c, "expected").split(",")));
                Set<String> procs = new TreeSet<>();
                for (Object v : (Collection<?>) summary.get("procedures")) procs.add(String.valueOf(v));
                Set<String> ep = new TreeSet<>();
                if (!s(c, "procedure").isEmpty()) ep.add(s(c, "procedure"));
                boolean api = ((Collection<?>) summary.get("apis")).contains(s(c, "api"));
                boolean found = false, success = true, failed = false;
                Set<String> sources = new HashSet<>();
                for (Object e : (Collection<?>) summary.get("sqlEvidence")) {
                    Map<?, ?> d = (Map<?, ?>) ((Map<?, ?>) e).get("detail");
                    if (!s(c, "mapper").isEmpty() && !s(d, "method").startsWith(s(c, "mapper") + "(")) continue;
                    found = true;
                    sources.add(s(d, "source"));
                    success &= "SUCCESS".equals(s(d, "parseStatus"));
                    failed |= "FAILED".equals(s(d, "parseStatus"));
                }
                boolean source = "MIXED".equals(s(c, "source")) ? sources.containsAll(Arrays.asList("MAPPER_XML", "MAPPER_ANNOTATION")) : sources.contains(s(c, "source"));
                boolean unresolved = false;
                for (Object u : (Collection<?>) summary.get("unresolvedResources")) {
                    Map<?, ?> m = (Map<?, ?>) u;
                    if (s(m, "method").startsWith(s(c, "mapper") + "(")) unresolved = true;
                }
                boolean exact = actual.equals(expected) && procs.equals(ep);
                String status = s(c, "status");
                String verdict = api && found && source && exact && success && !unresolved ? "PASS" : "FAIL";
                if ("FAILED".equals(status))
                    verdict = api && found && source && failed && unresolved && exact ? "PASS" : "FAIL";
                if ("GAP".equals(status) && !"PASS".equals(verdict) && api && found && source && unresolved && expected.containsAll(actual) && ep.containsAll(procs))
                    verdict = "KNOWN_GAP";
                row.put("actualTables", actual);
                row.put("actualProcedures", procs);
                row.put("apiFound", api);
                row.put("evidenceFound", found);
                row.put("sources", sources);
                row.put("unresolved", unresolved);
                row.put("verdict", verdict);
                if ("FAIL".equals(verdict)) failures++;
            } catch (Exception e) {
                row.put("verdict", "FAIL");
                row.put("error", e.toString());
                failures++;
            }
        }
        json.writerWithDefaultPrettyPrinter().writeValue(out.resolve("report.json").toFile(), report);
        assertFalse(report.isEmpty(), "No matching cases");
        assertEquals(0, failures, "See " + out.resolve("report.json"));
    }
}
