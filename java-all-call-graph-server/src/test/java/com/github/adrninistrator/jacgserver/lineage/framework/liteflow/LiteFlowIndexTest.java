package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import org.junit.jupiter.api.Test;
import org.h2.jdbcx.JdbcDataSource;

import java.util.*;
import java.io.*;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowIndexTest {
    static LiteFlowIndex fixture() {
        LiteFlowXmlScanner.Result scan = new LiteFlowXmlScanner.Result();
        LiteFlowElParser p = new LiteFlowElParser();
        scan.chains.add(new LiteFlowXmlScanner.Chain("a", "demo.xml", "THEN(b,n)", p.parse("THEN(b,n)")));
        scan.chains.add(new LiteFlowXmlScanner.Chain("b", "demo.xml", "THEN(n)", p.parse("THEN(n)")));
        LiteFlowComponentResolver c = new LiteFlowComponentResolver(Collections.singletonList(new LiteFlowComponentResolver.Type("demo.Node", LiteFlowComponentResolver.NODE, true, "n", true, Collections.singleton("process()"))), Collections.emptyList());
        LiteFlowEntryResolver.Result r = new LiteFlowEntryResolver.Result(12, "wrapper", "demo.W:execute(java.lang.String)");
        r.chains.add("a");
        return new LiteFlowIndexBuilder().build(scan, c, Collections.singletonList(new LiteFlowIndexBuilder.Entry("root", Arrays.asList(11, 12), r)), Collections.emptyList());
    }

    private static LiteFlowIndexBuilder.Entry entry(String root, List<Integer> path, boolean standard, String... chains) {
        LiteFlowEntryResolver.Result r = new LiteFlowEntryResolver.Result(path.get(path.size() - 1), "caller", standard ? "com.yomahub.liteflow.core.FlowExecutor:execute2Resp(java.lang.String,java.lang.Object)" : "demo.W:execute(java.lang.String)");
        r.chains.addAll(Arrays.asList(chains));
        return new LiteFlowIndexBuilder.Entry(root, path, r);
    }

    @Test
    void delegatedEntryKeepsIndependentCalls() {
        LiteFlowXmlScanner.Result scan = new LiteFlowXmlScanner.Result();
        for (String chain : Arrays.asList("a", "b"))
            scan.chains.add(new LiteFlowXmlScanner.Chain(chain, "x", "THEN(n)", new LiteFlowElParser().parse("THEN(n)")));
        List<LiteFlowIndexBuilder.Entry> entries = Arrays.asList(
                entry("root", Arrays.asList(11), false, "a", "b"),
                entry("root", Arrays.asList(11, 12), true, "a"),
                entry("root", Arrays.asList(11, 13), true, "a"),
                entry("root", Arrays.asList(21), false, "a"),
                entry("other", Arrays.asList(11), false, "a"));
        LiteFlowIndex index = new LiteFlowIndexBuilder().build(scan,
                new LiteFlowComponentResolver(Collections.emptyList(), Collections.emptyList()), entries, Collections.emptyList());
        assertEquals(3, index.reverse("chain:a").stream().filter(r -> r.kind == LiteFlowIndex.Kind.ENTRY && r.from.equals("methodHash:root")).count());
        assertEquals(1, index.forward("methodHash:other").size());
        assertEquals(1, index.reverse("chain:b").stream().filter(r -> r.kind == LiteFlowIndex.Kind.ENTRY).count());
        assertFalse(index.forward("methodHash:root").stream().anyMatch(r -> r.to.equals("chain:a") && r.evidence.startsWith("[11] |")));
    }

    @Test
    void graphAndCodec() throws Exception {
        LiteFlowIndex i = fixture();
        assertTrue(i.complete());
        assertEquals(2, i.forward("chain:a").size());
        assertEquals(2, i.reverse("component:n").size());
        assertEquals(1, i.reverse("method:demo.Node:process()").size());
        assertTrue(i.forward("methodHash:root").get(0).evidence.contains("[11, 12]"));
        assertEquals(i.rows, LiteFlowIndexRepository.decode(new ByteArrayInputStream(LiteFlowIndexRepository.encode(i))).rows);
        assertThrows(IOException.class, () -> LiteFlowIndexRepository.decode(new ByteArrayInputStream(new byte[]{0, 0, 0, 2})));
    }

    @Test
    void persistence() throws Exception {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:lf03_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1");
        LiteFlowIndexRepository r = new LiteFlowIndexRepository(ds);
        r.initialize();
        LiteFlowIndex i = fixture();
        r.save("p", "b", "f", i);
        r.save("q", "b", "f", i);
        assertEquals(i.rows, new LiteFlowIndexRepository(ds).load("p", "b", "f").get().rows);
        assertFalse(r.load("p", "other", "f").isPresent());
        assertFalse(r.load("p", "b", "other").isPresent());
        assertThrows(java.sql.SQLException.class, () -> r.save("p", "b", "f", i));
        r.deleteProject("p");
        assertFalse(r.load("p", "b", "f").isPresent());
        assertTrue(r.load("q", "b", "f").isPresent());
    }

    @Test
    void cycleAndMissing() {
        LiteFlowXmlScanner.Result s = new LiteFlowXmlScanner.Result();
        s.chains.add(new LiteFlowXmlScanner.Chain("a", "x", "THEN(a,missing)", new LiteFlowElParser().parse("THEN(a,missing)")));
        LiteFlowIndex i = new LiteFlowIndexBuilder().build(s, new LiteFlowComponentResolver(Collections.emptyList(), Collections.emptyList()), Collections.emptyList(), Collections.emptyList());
        assertFalse(i.complete());
        assertTrue(i.rows.stream().anyMatch(r -> r.evidence.contains("CHAIN_CYCLE")));
        assertTrue(i.rows.stream().anyMatch(r -> r.evidence.contains("COMPONENT_NOT_FOUND")));
    }
}
