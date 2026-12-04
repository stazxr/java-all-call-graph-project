package com.github.adrninistrator.jacgserver.lineage;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import org.junit.jupiter.api.Test;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

public class ResourceRuleIntegrationAcceptanceTest {
    private final ObjectMapper json = new ObjectMapper();
    private static String prop(String key) { return Objects.requireNonNull(System.getProperty(key), key); }
    private static String signature(String side, int n) {
        String p = "demo.lineage.tdmq." + side + ".";
        String c = p + (side.equals("a") ? "MockTdmqClient" : "InternalMqClient");
        String args = n == 3 ? c + ",byte[]" : n == 4 ? c + ",java.lang.String,java.lang.Object" : n == 6 ? c + "Impl,java.lang.Object" : n == 8 ? p + "MockCrsClient" : n == 9 ? p + "MockCrsClient,java.lang.Object" : c + ",java.lang.Object";
        return p + "ProbeService:j0" + n + "(" + args + ")";
    }
    private ObjectNode run(String side, Path root, Path jar) throws Exception {
        ObjectNode report = json.createObjectNode().put("project", root.toString());
        ArrayNode cases = report.putArray("cases"), failures = report.putArray("failures");
        String up = root.resolve("templates/default_template_4ee").toString(), down = root.resolve("templates/default_template_4er").toString();
        ServiceLineageContext ctx = ServiceLineageContext.scan("probe-" + side, jar, SqlDialect.MYSQL, up, down, n -> false);
        LineageService svc = new LineageService(null,null,null);
        for (int i=1;i<=12;i++) {
            int n = i <= 9 ? i : i == 12 ? 5 : 1;
            String target = signature(i == 10 || i == 11 ? (side.equals("a") ? "b" : "a") : side, i == 11 ? 8 : n);
            String type = i == 8 || i == 9 || i == 11 ? "CRS" : "TDMQ";
            boolean hit = i != 3 && i < 10;
            int depth = i == 12 ? 1 : 15;
            ObjectNode row = cases.addObject().put("case", side + "-" + i).put("target",target).put("depth",depth);
            try {
                JsonNode r = json.valueToTree(svc.query(ctx,target,depth)); row.set("result",r);
                JsonNode m = r.at("/impactSummary/middleware");
                assertEquals(hit ? "INVOLVED" : "NOT_DETECTED",m.path("involvement").path(type).asText(),m.toString());
                boolean loaded = false;
                for (JsonNode d : m.path("diagnostics")) if (d.asText().startsWith("RESOURCE_RULE_CONFIG_PATH:")) {
                    assertEquals(root.resolve("lineage-resource-rules.json").toRealPath(),Paths.get(d.asText().substring("RESOURCE_RULE_CONFIG_PATH:".length())).toRealPath()); loaded = true;
                }
                assertTrue(loaded,"Missing config path diagnostic");
                int count=0;
                for (JsonNode item : m.path("evidence")) {
                    JsonNode e=item.path("detail");
                    if (!type.equals(e.path("resourceType").asText())) continue;
                    count++;
                    assertTrue(hit,"Unexpected resource evidence");
                    assertTrue(e.at("/evidence/calleeMethod").asText().startsWith("demo.lineage.tdmq."+side+"."));
                    assertEquals(n==4 ? "UNRESOLVED" : "RESOLVED",e.path("resourceResolveStatus").asText(),e.toString());
                    for (JsonNode warning : e.path("warnings")) {
                        assertFalse(warning.asText().startsWith("INVALID_SOURCE_CALL:"), e.toString());
                        assertFalse(warning.asText().startsWith("INVALID_RETURN_CALL:"), e.toString());
                    }
                    if(n==4) {
                        assertTrue(e.path("resourceName").isNull());
                        boolean rootArgument = false;
                        for (JsonNode warning : e.path("warnings"))
                            if (warning.asText().startsWith("ROOT_ARG_UNRESOLVED:")) rootArgument = true;
                        assertTrue(rootArgument, "Expected unresolved root argument: " + e);
                    }
                    else assertEquals(side+(n==5?".async":n==6?".impl":n==7?".returned":n>=8?":key":".orders"),e.path("resourceName").asText());
                    JsonNode path=e.at("/evidence/callPath");
                    assertTrue(path.isArray() && path.size()>0 && path.size()<=depth);
                    assertEquals(e.at("/evidence/callId").asInt(),path.get(path.size()-1).asInt());
                    assertTrue(e.at("/evidence/callId").asInt()>0);
                    if(n==5) {
                        assertEquals(2,path.size());
                        assertFalse(e.at("/evidence/calleeMethod").asText().contains("Impl:"),
                                "Synthetic _ITF implementation hop must not create duplicate resource evidence: " + e);
                    }
                    if(n==8 || n==9) assertEquals(n==8?"READ":"WRITE",e.path("operation").asText());
                }
                assertEquals(hit,count>0);
                row.put("status","PASS");
            } catch(Exception | AssertionError e) { row.put("status","FAIL").put("error",e.toString()); failures.add(side+"-"+i+": "+e); }
        }
        return report;
    }
    @Test public void acceptance() throws Exception {
        Path a=Paths.get(prop("lineage.rules.projectA")).toRealPath(), b=Paths.get(prop("lineage.rules.projectB")).toRealPath(), jar=Paths.get(prop("lineage.jdbc.demoJar")).toRealPath();
        assertNotEquals(a,b); assertTrue(Files.isRegularFile(a.resolve("lineage-resource-rules.json"))); assertTrue(Files.isRegularFile(b.resolve("lineage-resource-rules.json")));
        ObjectNode report=json.createObjectNode().put("revision","V0.7.3.0.3-FIX3");
        ExecutorService pool=Executors.newFixedThreadPool(2);
        try {
            Future<ObjectNode> fa=pool.submit(()->run("a",a,jar)), fb=pool.submit(()->run("b",b,jar));
            ArrayNode failures=report.putArray("failures");
            for(Future<ObjectNode> f:Arrays.asList(fa,fb)) {
                try { ObjectNode r=f.get(); report.withArray("projects").add(r); for(JsonNode x:r.path("failures")) failures.add(x); }
                catch(ExecutionException e) { failures.add(e.toString()); }
            }
            Path out=Paths.get(System.getProperty("lineage.rules.result","target/resource-rule-integration-acceptance.json")).toAbsolutePath();
            Files.createDirectories(out.getParent()); json.writerWithDefaultPrettyPrinter().writeValue(out.toFile(),report);
            assertEquals(0,failures.size(),failures.toString());
        } finally { pool.shutdownNow(); }
    }
}
