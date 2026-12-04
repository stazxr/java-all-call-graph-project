package com.github.adrninistrator.jacgserver.lineage;

import com.fasterxml.jackson.databind.*;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/*
-Dlineage.upDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4ee"
-Dlineage.downDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261202095856874/templates/default_template_4er"
-Dlineage.jdbc.demoJar="D:/jacg/lineage-test-demo-1.0.0.jar"
-Dlineage.mixed.result=target/lineage-mixed-acceptance.json
 */
public class MixedLineageAcceptanceTest {
    private static final String PREFIX = "demo.lineage.MixedLineageService:";
    private final ObjectMapper json = new ObjectMapper();

    private static Set<String> strings(JsonNode n) {
        Set<String> out = new TreeSet<>();
        n.forEach(v -> out.add(v.asText()));
        return out;
    }

    private static void pairs(JsonNode s, String... expected) {
        Set<String> actual = new TreeSet<>();
        Set<String> tables = new HashSet<>();
        for (JsonNode t : s.path("tables")) {
            String name = t.path("tableName").asText();
            assertTrue(tables.add(name), "duplicate table " + name);
            for (JsonNode op : t.path("operations")) actual.add(op.asText() + ":" + name);
        }
        assertEquals(new TreeSet<>(Arrays.asList(expected)), actual);
    }

    private static List<JsonNode> evidence(JsonNode s, String type) {
        List<JsonNode> out = new ArrayList<>();
        for (JsonNode e : s.path("sqlEvidence")) {
            JsonNode d = e.path("detail");
            if (type.equals(d.path("type").asText())) out.add(d);
        }
        return out;
    }

    private static boolean hasJdbcDiagnostic(JsonNode s) {
        for (JsonNode d : s.path("unresolvedResources")) if ("JDBC".equals(d.path("type").asText())) return true;
        return false;
    }

    private static void clean(JsonNode s) {
        assertFalse(hasJdbcDiagnostic(s), s.toString());
    }

    @Test
    public void acceptance() throws Exception {
        String up = Objects.requireNonNull(System.getProperty("lineage.upDir"), "lineage.upDir");
        String down = Objects.requireNonNull(System.getProperty("lineage.downDir"), "lineage.downDir");
        Path jar = Paths.get(Objects.requireNonNull(System.getProperty("lineage.jdbc.demoJar"), "lineage.jdbc.demoJar"));
        Path output = Paths.get(System.getProperty("lineage.mixed.result", "target/lineage-mixed-acceptance.json")).toAbsolutePath();
        Files.createDirectories(output.getParent());
        Map<String, Object> report = new LinkedHashMap<>(), cases = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        report.put("cases", cases);
        report.put("failures", failures);
        ServiceLineageContext ctx = ServiceLineageContext.scan("demo", jar, SqlDialect.MYSQL, up, down, n -> false);
        LineageService service = new LineageService(null, null, null);
        run(cases, failures, service, ctx, "M01", "mixed(demo.lineage.MysqlMapper,demo.lineage.AnnotationMapper,java.sql.Statement)", 15, s -> {
            pairs(s, "SELECT:x_user", "SELECT:a_user", "DELETE:a_user");
            assertEquals(2, evidence(s, "JDBC").size());
            assertEquals(2, evidence(s, "MYBATIS").size());
            assertTrue(evidence(s, "MYBATIS").stream().anyMatch(e -> e.path("source").asText().equals("MAPPER_XML")));
            assertTrue(evidence(s, "MYBATIS").stream().anyMatch(e -> e.path("source").asText().equals("MAPPER_ANNOTATION")));
            clean(s);
        });
        run(cases, failures, service, ctx, "M02", "contexts(java.sql.Statement)", 15, s -> {
            pairs(s, "DELETE:mixed_a", "DELETE:mixed_b");
            List<JsonNode> e = evidence(s, "JDBC");
            assertEquals(2, e.size());
            assertEquals(e.get(0).path("executionCallId"), e.get(1).path("executionCallId"));
            assertEquals(1, e.get(0).path("callPath").size());
            assertEquals(1, e.get(1).path("callPath").size());
            assertNotEquals(e.get(0).path("callPath"), e.get(1).path("callPath"));
            clean(s);
        });
        run(cases, failures, service, ctx, "M03", "procedure(java.sql.Connection)", 15, s -> {
            pairs(s);
            assertEquals(1, evidence(s, "JDBC").size());
            assertEquals(Collections.singleton("mixed_schema.sync_data"), strings(s.path("procedures")));
            clean(s);
        });
        run(cases, failures, service, ctx, "M04", "partial(java.sql.Statement,java.lang.String)", 15, s -> {
            pairs(s, "DELETE:mixed_known");
            assertEquals(1, evidence(s, "JDBC").size());
            assertTrue(hasJdbcDiagnostic(s));
        });
        run(cases, failures, service, ctx, "M05", "batch(java.sql.Connection)", 15, s -> {
            pairs(s, "UPDATE:mixed_batch");
            assertEquals(1, evidence(s, "JDBC").size());
            clean(s);
        });
        run(cases, failures, service, ctx, "M06", "contexts(java.sql.Statement)", 1, s -> {
            pairs(s);
            assertTrue(evidence(s, "JDBC").isEmpty());
        });
        json.writerWithDefaultPrettyPrinter().writeValue(output.toFile(), report);
        assertTrue(failures.isEmpty(), failures.toString());
    }

    private void run(Map<String, Object> cases, List<String> failures, LineageService service, ServiceLineageContext ctx, String id, String method, int depth, Check check) {
        Map<String, Object> row = new LinkedHashMap<>();
        cases.put(id, row);
        row.put("method", PREFIX + method);
        row.put("depth", depth);
        try {
            Map<String, Object> result = service.query(ctx, PREFIX + method, depth);
            row.put("result", result);
            JsonNode s = json.valueToTree(result.get("impactSummary"));
            assertTrue(s.isObject());
            check.accept(s);
            row.put("passed", true);
        } catch (Exception | AssertionError | LinkageError e) {
            row.put("passed", false);
            failures.add(id + ": " + e);
        }
    }

    private interface Check {
        void accept(JsonNode summary);
    }
}
