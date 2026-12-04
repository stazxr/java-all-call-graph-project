package com.github.adrninistrator.jacgserver.lineage.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static com.github.adrninistrator.jacgserver.lineage.config.StaticPropertyResolver.Status.*;

public class StaticPropertyResolverAcceptanceTest {
    @TempDir
    Path temp;

    private void write(Path root, String file, String value) throws Exception {
        Path p = root.resolve(file);
        Files.createDirectories(p.getParent());
        Files.write(p, value.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void acceptance() throws Exception {
        Path a = temp.resolve("a/src/main/resources"), b = temp.resolve("b/src/main/resources");
        write(a, "application.yml", "spring:\n  application:\n    name: EXX901ABC001\nremote:\n  name: EXX902GWG001\n  prefix: /ctx\n");
        write(a, "sub/config.properties", "plain=hello\nref=${plain}\ncycle=${cycle2}\ncycle2=${cycle}\nsame=x\nconflict=a\n");
        write(a, "other.properties", "same=x\nconflict=b\n");
        write(a, "application-dev.yml", "remote:\n  name: bad\n");
        write(a, "sub/application-unit.yml", "remote:\n  name: bad2\n");
        write(a, "application-dev.yaml", "bad: [\n");
        write(b, "application.yml", "spring:\n  application:\n    name: EXX999ABC001\n");
        StaticPropertyResolver r = new StaticPropertyResolver(a);
        assertTrue(r.getDiagnostics().isEmpty());
        assertEquals(3, r.getLoadedFileCount());
        assertEquals("hello", r.property("plain").value); // P01/P03
        assertEquals("EXX902GWG001", r.property("remote.name").value); // P02/P04
        assertEquals("fallback", r.resolve("${absent:fallback}").value);
        assertEquals(DEFAULT_USED, r.resolve("${absent:fallback}").status); // P05
        assertEquals("hello", r.resolve("${plain:fallback}").value); // P06
        assertEquals("/ctx/hello", r.resolve("${remote.prefix}/${plain}").value); // P07
        assertEquals("hello", r.property("ref").value); // P08
        assertEquals(UNRESOLVED, r.property("cycle").status); // P09
        assertEquals(UNRESOLVED, r.property("absent").status); // P10
        assertEquals("x", r.property("same").value);
        assertEquals(2, r.property("same").sources.size()); // P11
        assertEquals(CONFLICT, r.resolve("${conflict:default}").status);
        assertNull(r.property("conflict").value); // P12
        assertEquals("EXX999ABC001", new StaticPropertyResolver(b).property("spring.application.name").value); // P13
        assertTrue(r.property("plain").sources.contains("sub/config.properties#1")); // P14
        assertEquals("EXX901ABC001", r.property("spring.application.name").value); // P15
        assertSame(r.property("plain"), r.property("plain"));
        write(a, "sub/config.properties", "plain=changed\n");
        assertEquals("hello", r.property("plain").value); // P16
        assertEquals(INCOMPLETE, new StaticPropertyResolver(temp.resolve("missing")).resolve("${absent:fallback}").status);
        assertEquals("literal", new StaticPropertyResolver(null).resolve("literal").value);
        assertEquals("/ctx", r.resolve("${absent:${remote.prefix}}").value);
        assertEquals(UNRESOLVED, r.resolve("#{1+1}").status);
        Path broken = temp.resolve("broken");
        write(broken, "application.yml", "bad: [\n");
        assertEquals(INCOMPLETE, new StaticPropertyResolver(broken).property("bad").status);
        System.out.println("StaticPropertyResolver P01-P16 PASS; exclusions and failure boundaries PASS");
    }
}
