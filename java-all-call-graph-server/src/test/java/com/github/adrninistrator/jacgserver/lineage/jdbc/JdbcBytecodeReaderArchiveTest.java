package com.github.adrninistrator.jacgserver.lineage.jdbc;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.*;
import java.nio.file.*;
import java.util.jar.*;

import static org.junit.jupiter.api.Assertions.*;

class JdbcBytecodeReaderArchiveTest {
    private static final String CLS = JdbcBytecodeReaderArchiveTest.class.getName();
    private static final String ENTRY = CLS.replace('.', '/') + ".class";
    @TempDir
    Path dir;

    private static void put(JarOutputStream out, String name, byte[] bytes) throws IOException {
        out.putNextEntry(new JarEntry(name));
        out.write(bytes);
        out.closeEntry();
    }

    private byte[] classBytes() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/" + ENTRY)) {
            assertNotNull(in);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    private byte[] nested() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (JarOutputStream out = new JarOutputStream(bytes)) {
            put(out, ENTRY, classBytes());
        }
        return bytes.toByteArray();
    }

    private void verify(String direct, String... libs) throws Exception {
        Path file = dir.resolve("test.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(file))) {
            if (direct != null) put(out, direct + ENTRY, classBytes());
            for (String lib : libs) put(out, lib, nested());
        }
        try (JarFile jar = new JarFile(file.toFile())) {
            assertEquals(CLS, JdbcBytecodeReader.load(jar, CLS).getClassName());
        }
    }

    @Test
    void plain() throws Exception {
        verify("");
    }

    @Test
    void bootClasses() throws Exception {
        verify("BOOT-INF/classes/");
    }

    @Test
    void warClasses() throws Exception {
        verify("WEB-INF/classes/");
    }

    @Test
    void bootNested() throws Exception {
        verify(null, "BOOT-INF/lib/service.jar");
    }

    @Test
    void warNested() throws Exception {
        verify(null, "WEB-INF/lib/service.jar");
    }

    @Test
    void missing() {
        assertTrue(assertThrows(IllegalStateException.class, () -> verify(null)).getMessage().contains("found 0"));
    }

    @Test
    void duplicateNested() {
        assertTrue(assertThrows(IllegalStateException.class, () -> verify(null, "BOOT-INF/lib/a.jar", "BOOT-INF/lib/b.jar")).getMessage().contains("found 2"));
    }

    @Test
    void duplicateAcrossLocations() {
        assertTrue(assertThrows(IllegalStateException.class, () -> verify("BOOT-INF/classes/", "BOOT-INF/lib/a.jar")).getMessage().contains("found 2"));
    }
}
