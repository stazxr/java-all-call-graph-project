package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.zip.*;

import static org.junit.jupiter.api.Assertions.*;

class LiteFlowXmlScannerTest {
    @Test
    void parser() {
        LiteFlowElParser p = new LiteFlowElParser();
        LiteFlowElParser.Node n = p.parse("THEN(PRE(a), IF(b,c,d), FINALLY(e));");
        assertEquals("PRE", n.children.get(0).value);
        assertEquals("a", n.children.get(0).children.get(0).value);
        assertEquals("TO", p.parse("SWITCH(a).to(b,c)").children.get(1).value);
        assertTrue(p.parse("FOR(3).DO(a)").children.get(0).literal);
        assertThrows(IllegalArgumentException.class, () -> p.parse("THEN(3)"));
        assertThrows(IllegalArgumentException.class, () -> p.parse("THEN(a).unknown(b)"));
        assertThrows(IllegalArgumentException.class, () -> p.parse("THEN(a,"));
    }

    @Test
    void xml() throws Exception {
        Path p = Files.createTempFile("lf-test", ".jar");
        try {
            try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(p))) {
                z.putNextEntry(new ZipEntry("BOOT-INF/classes/arbitrary.xml"));
                z.write(("<!DOCTYPE flow SYSTEM 'https://invalid.example/flow.dtd'><flow><chain name='a'>THEN(b,c);</chain><chain name='b'>WHEN(c,d);</chain><chain name='a'>bad()</chain></flow>").getBytes(StandardCharsets.UTF_8));
                z.closeEntry();
            }
            LiteFlowXmlScanner.Result r = new LiteFlowXmlScanner().scan(p, n -> false);
            assertEquals(3, r.chains.size());
            assertEquals("b", r.chains.get(0).tree.children.get(0).value);
            assertNull(r.chains.get(2).tree);
            assertFalse(r.complete());
            assertTrue(r.diagnostics.stream().anyMatch(s -> s.contains("DUPLICATE_CHAIN")));
        } finally {
            Files.deleteIfExists(p);
        }
    }
}
