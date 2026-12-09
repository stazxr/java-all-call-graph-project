package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Predicate;
import java.util.zip.*;
import javax.xml.stream.*;

/**
 * Read-only, bounded scanner. Caller supplies the nested archive selection policy.
 */
public final class LiteFlowXmlScanner {
    private static final int XML_LIMIT = 8 * 1024 * 1024, ENTRY_LIMIT = 200000;
    private static final long BYTE_LIMIT = 512L * 1024 * 1024;

    private static void charge(Result r, int n) throws IOException {
        r.bytes += n;
        if (r.bytes > BYTE_LIMIT) throw new IOException("SCAN_BYTE_LIMIT");
    }

    private static byte[] read(InputStream in, Result r) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) != -1) {
            charge(r, n);
            if (out.size() > XML_LIMIT - n) throw new IOException("XML_SIZE_LIMIT");
            out.write(b, 0, n);
        }
        return out.toByteArray();
    }

    private static void xml(byte[] bytes, String source, Result r) throws XMLStreamException {
        r.xmlFiles++;
        XMLInputFactory f = XMLInputFactory.newFactory();
        f.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        f.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        f.setXMLResolver((a, b, c, d) -> {
            throw new XMLStreamException("EXTERNAL_ENTITY_BLOCKED");
        });
        XMLStreamReader x = f.createXMLStreamReader(new ByteArrayInputStream(bytes));
        List<Chain> local = new ArrayList<>();
        try {
            while (x.hasNext() && x.next() != XMLStreamConstants.START_ELEMENT) {
            }
            if (x.getEventType() != XMLStreamConstants.START_ELEMENT || !"flow".equals(x.getLocalName())) return;
            int depth = 1;
            while (x.hasNext()) {
                int e = x.next();
                if (e == XMLStreamConstants.START_ELEMENT) {
                    depth++;
                    if (depth == 2 && "chain".equals(x.getLocalName())) {
                        String id = x.getAttributeValue(null, "name");
                        String el = x.getElementText().trim();
                        depth--;
                        LiteFlowElParser.Node tree = null;
                        if (id == null || id.trim().isEmpty()) {
                            r.diagnostics.add("MISSING_CHAIN_NAME: " + source);
                            continue;
                        }
                        try {
                            tree = new LiteFlowElParser().parse(el);
                        } catch (IllegalArgumentException ex) {
                            r.diagnostics.add(id + " @ " + source + ": " + ex.getMessage());
                        }
                        local.add(new Chain(id, source, el, tree));
                    } else if (depth == 2) {
                        r.diagnostics.add("UNSUPPORTED_FLOW_ELEMENT: " + x.getLocalName() + " @ " + source);
                    }
                } else if (e == XMLStreamConstants.END_ELEMENT) {
                    depth--;
                } else if (e == XMLStreamConstants.ENTITY_REFERENCE) throw new XMLStreamException("ENTITY_BLOCKED");
            }
            r.chains.addAll(local);
        } finally {
            x.close();
        }
    }

    public Result scan(Path jar, Predicate<String> nestedFilter) throws IOException {
        Objects.requireNonNull(nestedFilter);
        Result r = new Result();
        try (ZipFile z = new ZipFile(jar.toFile())) {
            Enumeration<? extends ZipEntry> es = z.entries();
            while (es.hasMoreElements()) {
                ZipEntry e = es.nextElement();
                if (++r.entries > ENTRY_LIMIT) {
                    r.diagnostics.add("ENTRY_LIMIT");
                    break;
                }
                if (e.isDirectory()) continue;
                String name = e.getName(), source = jar.toAbsolutePath() + "!/" + name;
                try (InputStream in = z.getInputStream(e)) {
                    if (name.endsWith(".xml")) xml(read(in, r), source, r);
                    else if (name.endsWith(".jar") && nestedFilter.test(name)) {
                        // Spool bounded archive to disk so skipped entries need not be inflated.
                        Path tmp = Files.createTempFile("lineage-lf-", ".jar");
                        try {
                            try (OutputStream out = Files.newOutputStream(tmp)) {
                                byte[] b = new byte[8192];
                                int n;
                                while ((n = in.read(b)) != -1) {
                                    charge(r, n);
                                    out.write(b, 0, n);
                                }
                            }
                            try (ZipFile nested = new ZipFile(tmp.toFile())) {
                                Enumeration<? extends ZipEntry> ns = nested.entries();
                                while (ns.hasMoreElements()) {
                                    ZipEntry ne = ns.nextElement();
                                    if (++r.entries > ENTRY_LIMIT) throw new IOException("ENTRY_LIMIT");
                                    if (!ne.isDirectory() && ne.getName().endsWith(".xml"))
                                        try (InputStream ni = nested.getInputStream(ne)) {
                                            xml(read(ni, r), source + "!/" + ne.getName(), r);
                                        } catch (Exception ex) {
                                            r.diagnostics.add(source + "!/" + ne.getName() + ": " + ex.getMessage());
                                        }
                                }
                            }
                        } finally {
                            Files.deleteIfExists(tmp);
                        }
                    }
                } catch (Exception ex) {
                    r.diagnostics.add(source + ": " + ex.getMessage());
                }
                if (r.bytes > BYTE_LIMIT || r.entries > ENTRY_LIMIT) break;
            }
        }
        Set<String> ids = new HashSet<>();
        for (Chain c : r.chains) if (!ids.add(c.id)) r.diagnostics.add("DUPLICATE_CHAIN: " + c.id + " @ " + c.source);
        return r;
    }

    public static final class Chain {
        public final String id, source, expression;
        public final LiteFlowElParser.Node tree;

        Chain(String id, String source, String expression, LiteFlowElParser.Node tree) {
            this.id = id;
            this.source = source;
            this.expression = expression;
            this.tree = tree;
        }
    }

    public static final class Result {
        public final List<Chain> chains = new ArrayList<>();
        public final List<String> diagnostics = new ArrayList<>();
        public int xmlFiles, entries;
        private long bytes;

        public boolean complete() {
            return diagnostics.isEmpty();
        }
    }
}
