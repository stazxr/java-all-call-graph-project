package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class JdbcFullAcceptanceTest {
    @Test
    public void acceptance() throws Exception {
        Path out = Paths.get(System.getProperty("lineage.jdbc.full.result", "target/jdbc-full-acceptance.json")).toAbsolutePath();
        Files.createDirectories(out.getParent());
        Path work = Files.createTempDirectory(out.getParent(), "jdbc-full-");
        ObjectMapper mapper = new ObjectMapper();
        Map<String, Object> report = new LinkedHashMap<>(), suites = new LinkedHashMap<>(), summary = new LinkedHashMap<>();
        List<String> failures = new ArrayList<>();
        report.put("version", "V0.6.2.5.3");
        report.put("summary", summary);
        report.put("suites", suites);
        report.put("failures", failures);
        String[] names = {"basic", "boundary", "crossMethod", "preparedCross", "builder", "batch"};
        int[] counts = {15, 10, 12, 9, 20, 20};
        Suite[] runners = {new JdbcAcceptanceTest()::run, new JdbcBoundaryAcceptanceTest()::run, new JdbcCrossMethodAcceptanceTest()::run, new JdbcPreparedCrossAcceptanceTest()::run, new JdbcBuilderAcceptanceTest()::run, new JdbcBatchAcceptanceTest()::run};
        int passed = 0, executed = 0;
        Map<String, Integer> statuses = new TreeMap<>();
        for (int i = 0; i < names.length; i++) {
            String name = names[i];
            Path file = work.resolve(name + ".json");
            Map<String, Object> row = new LinkedHashMap<>();
            suites.put(name, row);
            row.put("expected", counts[i]);
            boolean ok = true;
            try {
                runners[i].run(file);
            } catch (Exception | AssertionError | LinkageError e) {
                ok = false;
                failures.add(name + ": " + e);
            }
            int count = 0;
            try {
                JsonNode data = mapper.readTree(file.toFile());
                row.put("report", data);
                Iterator<Map.Entry<String, JsonNode>> it = data.fields();
                while (it.hasNext()) {
                    Map.Entry<String, JsonNode> e = it.next();
                    if (e.getKey().equals("failures")) continue;
                    JsonNode r = e.getValue().has("result") ? e.getValue().get("result") : e.getValue();
                    if (!r.has("status")) throw new IllegalStateException("Missing status: " + e.getKey());
                    count++;
                    statuses.merge(r.get("status").asText(), 1, Integer::sum);
                }
                if (count != counts[i] || !data.path("failures").isArray() || data.path("failures").size() != 0)
                    throw new IllegalStateException("Incomplete or failed suite");
            } catch (Exception e) {
                ok = false;
                failures.add(name + ": " + e);
            }
            executed += count;
            if (ok) passed += count;
            row.put("passed", ok);
            row.put("reported", count);
        }
        summary.put("total", 86);
        summary.put("reported", executed);
        summary.put("passed", passed);
        summary.put("failedOrUnverified", 86 - passed);
        summary.put("statuses", statuses);
        report.put("suiteReportDirectory", work.toString());
        mapper.writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        assertTrue(failures.isEmpty() && passed == 86, failures.toString());
    }

    interface Suite {
        void run(Path p) throws Exception;
    }
}
