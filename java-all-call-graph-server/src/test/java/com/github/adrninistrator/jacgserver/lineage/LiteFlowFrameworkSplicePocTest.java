package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect;
import org.junit.jupiter.api.Test;

import java.nio.file.Paths;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/*
-Dlineage.splicePoc=true
-Dlineage.upDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4ee
-Dlineage.downDir=D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261206234859331\templates\default_template_4er
-Dlineage.jar=D:\jacg\java-all-call-graph-test.jar
 */
/**
 * Test-only prototype. Framework links are deliberately fictional, not discovered from Java.
 */
public class LiteFlowFrameworkSplicePocTest {
    private static final String C = "demo.lineage.controller.ScenarioController:";
    private static final String S = "demo.lineage.service.";
    private static final String ARG = "(java.lang.Long)";
    private static final String A = C + "apiOnly" + ARG, B = C + "apiJdbc" + ARG;
    private static final String X = S + "MybatisScenarioService:mybatisRead" + ARG;
    private static final String Y = S + "ApiScenarioService:apiToFeign" + ARG;
    private static final String M = "demo.lineage.mapper.UserMapper:selectById" + ARG;
    private final LineageEngineAdapter engine = new LineageEngineAdapter();
    private final Map<String, List<List<Step>>> cache = new HashMap<>();
    private int runs;

    private static String req(String key) {
        return Objects.requireNonNull(System.getProperty(key), key);
    }

    private static boolean ends(List<Step> p, String method) {
        return method.equals(p.get(p.size() - 1).method);
    }

    private static boolean has(List<Step> p, String chain) {
        return p.stream().anyMatch(s -> chain.equals(s.chain));
    }

    private static void verify(List<List<Step>> paths, int depth) {
        assertFalse(paths.isEmpty());
        for (List<Step> p : paths) {
            assertTrue(p.size() - 1 <= depth);
            assertEquals(1, p.stream().filter(s -> s.chain != null).count());
            for (int i = 0; i < p.size(); i++) {
                Step s = p.get(i);
                if (s.chain != null) {
                    assertNull(s.row);
                    continue;
                }
                assertNotNull(s.row.getActualMethodHash());
                if (i > 0 && p.get(i - 1).chain == null) {
                    assertNotNull(s.row.getMethodCallId());
                    assertEquals(p.get(i - 1).row.getMethodCallLevel() + 1, s.row.getMethodCallLevel());
                }
            }
        }
    }

    private List<List<Step>> paths(String dir, String root, boolean up, int depth) {
        String key = dir + "|" + root + "|" + up + "|" + depth;
        if (cache.containsKey(key)) return cache.get(key);
        runs++;
        Map<String, ? extends List<? extends MethodCallLineData>> graphs = engine.run(dir, root, up, depth);
        assertEquals(1, graphs.size(), root);
        List<List<Step>> out = new ArrayList<>();
        List<Step> stack = new ArrayList<>();
        for (MethodCallLineData row : graphs.values().iterator().next()) {
            int level = row.getMethodCallLevel();
            while (stack.size() > level) stack.remove(stack.size() - 1);
            assertEquals(level, stack.size(), root);
            if (level == 0) assertEquals(root, row.getActualFullMethod());
            stack.add(new Step(row));
            out.add(new ArrayList<>(stack));
        }
        assertFalse(out.isEmpty(), root);
        cache.put(key, out);
        return out;
    }

    private Link link(String dir, String caller, String callee, String action, String chain) {
        List<Step> site = paths(dir, caller, false, 1).stream().filter(p -> p.size() == 2 && callee.equals(p.get(1).method))
                .findFirst().orElseThrow(() -> new AssertionError("Missing fixture call site: " + caller));
        return new Link(caller, action, chain, site.get(0), site.get(1));
    }

    // The original call site is evidence for the configured dispatch, not an edge to the Action.
    private List<List<Step>> down(String dir, String root, List<Link> links, int depth) {
        List<List<Step>> out = new ArrayList<>();
        for (List<Step> p : paths(dir, root, false, depth)) {
            if (p.size() < 2) continue;
            Step site = p.get(p.size() - 1), caller = p.get(p.size() - 2);
            for (Link l : links) {
                if (!l.caller.equals(caller.method) || !Objects.equals(l.callerHash, caller.row.getActualMethodHash()) ||
                        !Objects.equals(l.callId, site.row.getMethodCallId())) continue;
                int remaining = depth - (p.size() - 2) - 2;
                if (remaining < 0) continue;
                for (List<Step> tail : paths(dir, l.action, false, Math.max(1, remaining))) {
                    if (tail.size() - 1 > remaining) continue;
                    List<Step> joined = new ArrayList<>(p.subList(0, p.size() - 1));
                    joined.add(new Step(l.chain));
                    joined.addAll(tail);
                    out.add(joined);
                }
            }
        }
        return out;
    }

    private List<List<Step>> up(String dir, String root, List<Link> links, int depth) {
        List<List<Step>> out = new ArrayList<>();
        for (List<Step> p : paths(dir, root, true, depth)) {
            Step action = p.get(p.size() - 1);
            for (Link l : links) {
                if (!l.action.equals(action.method)) continue;
                int remaining = depth - (p.size() - 1) - 2;
                if (remaining < 0) continue;
                for (List<Step> tail : paths(dir, l.caller, true, Math.max(1, remaining))) {
                    if (tail.size() - 1 > remaining || !Objects.equals(l.callerHash, tail.get(0).row.getActualMethodHash()))
                        continue;
                    List<Step> joined = new ArrayList<>(p);
                    joined.add(new Step(l.chain));
                    joined.addAll(tail);
                    out.add(joined);
                }
            }
        }
        return out;
    }

    @Test
    void spliceRealRunnerFragments() {
        assumeTrue(Boolean.getBoolean("lineage.splicePoc"));
        String down = req("lineage.downDir"), up = req("lineage.upDir");
        List<Link> links = Arrays.asList(
                link(down, A, S + "ApiScenarioService:apiOnly" + ARG, X, "pocChainA"),
                link(down, B, S + "ApiScenarioService:apiToJdbc" + ARG, X, "pocChainB"),
                link(down, B, S + "ApiScenarioService:apiToJdbc" + ARG, Y, "pocChainB"));
        long start = System.nanoTime();
        List<List<Step>> a = down(down, A, links, 15), b = down(down, B, links, 15);
        verify(a, 15);
        verify(b, 15);
        assertTrue(a.stream().anyMatch(p -> ends(p, M)));
        assertTrue(b.stream().anyMatch(p -> ends(p, M)));
        assertTrue(b.stream().anyMatch(p -> ends(p, Y)));
        assertFalse(a.stream().anyMatch(p -> has(p, "pocChainB") || ends(p, Y)));
        List<List<Step>> reverse = up(up, M, links, 15);
        verify(reverse, 15);
        assertTrue(reverse.stream().anyMatch(p -> ends(p, A) && has(p, "pocChainA")));
        assertTrue(reverse.stream().anyMatch(p -> ends(p, B) && has(p, "pocChainB")));
        assertTrue(down(down, A, links, 1).isEmpty());
        List<List<Step>> shallow = down(down, A, links, 2);
        verify(shallow, 2);
        assertTrue(shallow.stream().allMatch(p -> ends(p, X)));
        int before = runs;
        down(down, A, links, 15);
        down(down, B, links, 15);
        up(up, M, links, 15);
        assertEquals(before, runs, "Repeated fragment lookup must reuse cache");
        System.out.printf(Locale.ROOT, "LF-POC-02 splice PASS downA=%d downB=%d up=%d runnerRuns=%d elapsedMs=%.3f%n", a.size(), b.size(), reverse.size(), runs, (System.nanoTime() - start) / 1e6);
    }

    @Test
    void nativeResourceAndApiBaseline() throws Exception {
        assumeTrue(Boolean.getBoolean("lineage.splicePoc"));
        ServiceLineageContext ctx = ServiceLineageContext.scan("poc-demo", Paths.get(req("lineage.jar")), SqlDialect.MYSQL, req("lineage.upDir"), req("lineage.downDir"), n -> true);
        LineageService service = new LineageService(null, null, null);
        Map<?, ?> sql = (Map<?, ?>) service.query(ctx, X, 15).get("impactSummary");
        assertNotNull(sql);
        assertTrue(((Collection<?>) sql.get("tables")).stream().anyMatch(t -> "demo_user".equalsIgnoreCase(String.valueOf(((Map<?, ?>) t).get("tableName")))), "Expected demo_user");
        assertFalse(((Collection<?>) sql.get("sqlEvidence")).isEmpty());
        Map<?, ?> api = (Map<?, ?>) service.query(ctx, A, 15).get("impactSummary");
        assertNotNull(api);
        assertTrue(((Collection<?>) api.get("apis")).stream().anyMatch(v -> String.valueOf(v).contains("/api-only/")), "Expected API baseline");
        System.out.println("LF-POC-02 native resource/API baseline PASS");
    }

    private static final class Step {
        final String method, chain;
        final MethodCallLineData row;

        Step(MethodCallLineData row) {
            this.row = row;
            method = row.getActualFullMethod();
            chain = null;
        }

        Step(String chain) {
            this.chain = chain;
            method = null;
            row = null;
        }
    }

    private static final class Link {
        final String caller, action, chain, callerHash;
        final Object callId;

        Link(String caller, String action, String chain, Step root, Step site) {
            this.caller = caller;
            this.action = action;
            this.chain = chain;
            callerHash = root.row.getActualMethodHash();
            callId = site.row.getMethodCallId();
            assertNotNull(callerHash);
            assertNotNull(callId);
        }
    }
}
