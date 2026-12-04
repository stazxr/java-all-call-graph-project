package com.github.adrninistrator.jacgserver.lineage.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

public class ServiceResourcesLocatorAcceptanceTest {
    @TempDir
    Path temp;

    private Path dir(String name) throws Exception {
        return Files.createDirectories(temp.resolve(name));
    }

    private void write(Path p, String file, String value) throws Exception {
        Files.write(p.resolve(file), Collections.singletonList(value), StandardCharsets.UTF_8);
    }

    private void expect(Path root, String custom, ServiceResourcesLocator.Status status, Path path) {
        ServiceResourcesLocator.Result r = ServiceResourcesLocator.locate(root, custom);
        assertEquals(status, r.status);
        assertEquals(path, r.path());
    }

    @Test
    public void acceptance() throws Exception {
        Path root = dir("single"), a = dir("single/src/main/resources");
        expect(root, null, ServiceResourcesLocator.Status.RESOLVED, a.toRealPath()); // R01
        Path multi = dir("multi"), b = dir("multi/a-bootstrap/src/main/resources");
        expect(multi, null, ServiceResourcesLocator.Status.RESOLVED, b.toRealPath()); // R02
        Path fallback = dir("multi/src/main/resources");
        expect(multi, null, ServiceResourcesLocator.Status.RESOLVED, b.toRealPath()); // R03
        dir("multi/b-bootstrap/src/main/resources");
        expect(multi, null, ServiceResourcesLocator.Status.AMBIGUOUS, null); // R04
        dir("single/empty-bootstrap");
        expect(root, null, ServiceResourcesLocator.Status.RESOLVED, a.toRealPath()); // R05
        expect(multi, "src/main/resources", ServiceResourcesLocator.Status.RESOLVED, fallback.toRealPath()); // R06
        expect(multi, "missing", ServiceResourcesLocator.Status.INVALID, null);
        expect(multi, "../single/src/main/resources", ServiceResourcesLocator.Status.INVALID, null); // R07
        expect(temp.resolve("missing"), null, ServiceResourcesLocator.Status.NOT_FOUND, null); // R08
        expect(dir("empty"), null, ServiceResourcesLocator.Status.NOT_FOUND, null); // R09
        Path sibling = dir("single/other/src/main/resources");
        write(sibling, "application.properties", "key=wrong");
        write(a, "application.properties", "key=one");
        StaticPropertyResolver one = new StaticPropertyResolver(ServiceResourcesLocator.locate(root, null).path());
        assertEquals("one", one.property("key").value); // R10
        write(a, "application-dev.yml", "key: wrong");
        write(a, "application-unit.yml", "key: wrong");
        assertEquals("one", new StaticPropertyResolver(ServiceResourcesLocator.locate(root, null).path()).property("key").value); // R11
        write(b, "application.properties", "key=two");
        StaticPropertyResolver two = new StaticPropertyResolver(ServiceResourcesLocator.locate(multi, "a-bootstrap/src/main/resources").path());
        assertEquals("two", two.property("key").value);
        assertEquals("one", one.property("key").value); // R12
        System.out.println("ServiceResourcesLocator R01-R12 PASS");
    }
}
