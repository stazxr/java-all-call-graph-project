package com.github.adrninistrator.jacgserver.lineage.sql;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.function.Predicate;
import java.util.zip.*;
import javax.xml.stream.*;

public final class MapperXmlScanner {
    private static final int XML_LIMIT = 8 * 1024 * 1024, JAR_LIMIT = 128 * 1024 * 1024, MAX_DEPTH = 3, MAX_ENTRIES = 200000;
    private final XmlReader reader;
    private final boolean dynamic;
    private final int limit;
    private final Predicate<String> nestedFilter;
    public MapperXmlScanner(XmlReader reader, Predicate<String> nestedFilter) {
        this.dynamic = false;
        this.limit = SqlVariantLimit.DEFAULT;
        this.reader = Objects.requireNonNull(reader);
        this.nestedFilter = Objects.requireNonNull(nestedFilter);
    }

    public MapperXmlScanner(Predicate<String> nestedFilter) {
        this(nestedFilter, SqlVariantLimit.DEFAULT);
    }

    public MapperXmlScanner(Predicate<String> nestedFilter, int limit) {
        this.limit = SqlVariantLimit.validate(limit);
        this.reader = null;
        this.dynamic = true;
        this.nestedFilter = Objects.requireNonNull(nestedFilter);
    }

    private static String mapperNamespace(byte[] bytes) throws XMLStreamException {
        XMLInputFactory f = XMLInputFactory.newFactory();
        f.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        f.setProperty("javax.xml.stream.isSupportingExternalEntities", false);
        f.setXMLResolver((a, b, c, d) -> {
            throw new XMLStreamException("External entity blocked");
        });
        XMLStreamReader x = f.createXMLStreamReader(new ByteArrayInputStream(bytes));
        try {
            while (x.hasNext()) {
                if (x.next() == XMLStreamConstants.START_ELEMENT) {
                    if (!"mapper".equals(x.getLocalName())) return null;
                    String ns = x.getAttributeValue(null, "namespace");
                    if (ns == null || ns.trim().isEmpty()) throw new XMLStreamException("Missing mapper namespace");
                    return ns;
                }
            }
            return null;
        } finally {
            x.close();
        }
    }

    private static byte[] read(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            if (out.size() > limit - n) throw new IOException("Entry size limit " + limit);
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private static void warn(MapperScanResult r, String path, Exception e) {
        r.warnings.add(path + ": " + e.getClass().getSimpleName() + ": " + e.getMessage());
    }

    public MapperScanResult scan(Path jar, SqlDialect dialect) throws IOException {
        MapperScanResult result = new MapperScanResult();
        Map<String, org.w3c.dom.Element> docs = new LinkedHashMap<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            result.archives++;
            Enumeration<? extends ZipEntry> es = zip.entries();
            int count = 0;
            while (es.hasMoreElements()) {
                ZipEntry e = es.nextElement();
                if (++count > MAX_ENTRIES) {
                    result.warnings.add("ENTRY_LIMIT: " + jar);
                    break;
                }
                if (e.isDirectory() || !wanted(e.getName(), jar.getFileName() + "!/" + e.getName(), result)) continue;
                String path = jar.getFileName() + "!/" + e.getName();
                try (InputStream in = zip.getInputStream(e)) {
                    entry(in, e.getName(), path, 0, dialect, result, docs);
                } catch (Exception ex) {
                    warn(result, path, ex);
                }
            }
        }
        if (dynamic) parseAll(docs, dialect, result);
        return result;
    }

    private boolean wanted(String name, String path, MapperScanResult r) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.endsWith(".xml")) return true;
        if (!n.endsWith(".jar")) return false;
        boolean selected = nestedFilter.test(name);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("path", path);
        row.put("selected", selected);
        r.nestedScanDetails.add(row);
        return selected;
    }

    private void entry(InputStream in, String name, String path, int depth, SqlDialect dialect, MapperScanResult r, Map<String, org.w3c.dom.Element> docs) throws Exception {
        if (name.toLowerCase(Locale.ROOT).endsWith(".jar")) {
            if (depth >= MAX_DEPTH) {
                r.warnings.add("DEPTH_LIMIT: " + path);
                return;
            }
            byte[] bytes = read(in, JAR_LIMIT);
            if (bytes.length < 4 || bytes[0] != 80 || bytes[1] != 75) throw new IOException("Invalid nested ZIP");
            r.archives++;
            try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
                ZipEntry e;
                int count = 0;
                while ((e = zip.getNextEntry()) != null) {
                    if (++count > MAX_ENTRIES) {
                        r.warnings.add("ENTRY_LIMIT: " + path);
                        break;
                    }
                    if (!e.isDirectory() && wanted(e.getName(), path + "!/" + e.getName(), r)) {
                        String child = path + "!/" + e.getName();
                        try {
                            entry(zip, e.getName(), child, depth + 1, dialect, r, docs);
                        } catch (Exception ex) {
                            warn(r, child, ex);
                            break;
                        }
                    }
                    zip.closeEntry();
                }
            }
            return;
        }
        r.xmlFiles++;
        byte[] bytes = read(in, XML_LIMIT);
        String namespace = mapperNamespace(bytes);
        if (namespace == null) return;
        r.mapperFiles++;
        if (dynamic) {
            docs.put(path, DynamicSqlExtractor.root(bytes));
            return;
        }
        Map<String, List<SqlLineageResult>> parsed = reader.parse(new ByteArrayInputStream(bytes), path, dialect);
        if (parsed.isEmpty()) r.warnings.add("NO_SQL: " + path);
        for (Map.Entry<String, List<SqlLineageResult>> e : parsed.entrySet()) {
            String prefix = namespace + ":";
            if (!e.getKey().startsWith(prefix)) throw new IOException("Namespace mismatch: " + e.getKey());
            String id = e.getKey().substring(prefix.length());
            int seq = 0;
            if (e.getValue().isEmpty()) r.warnings.add("EMPTY_SQL: " + path + ":" + id);
            for (SqlLineageResult sql : e.getValue()) {
                if (!r.index.find(namespace, id).isEmpty() && seq == 0)
                    r.warnings.add("DUPLICATE_MAPPER_ID: " + path + ":" + id);
                r.index.add(new MapperSqlInfo(namespace, id, path, ++seq, sql));
                r.sqlCount++;
            }
        }
    }

    private void parseAll(Map<String, org.w3c.dom.Element> docs, SqlDialect d, MapperScanResult r) {
        Map<String, org.w3c.dom.Element> fragments = new HashMap<>();
        Set<String> duplicates = new HashSet<>();
        for (org.w3c.dom.Element root : docs.values())
            for (org.w3c.dom.Element e : DynamicSqlExtractor.children(root))
                if ("sql".equals(e.getTagName())) {
                    String k = root.getAttribute("namespace") + "." + e.getAttribute("id");
                    if (fragments.put(k, e) != null) duplicates.add(k);
                }
        for (String k : duplicates) {
            fragments.remove(k);
            r.warnings.add("DUPLICATE_FRAGMENT: " + k);
        }
        for (Map.Entry<String, org.w3c.dom.Element> doc : docs.entrySet()) {
            String ns = doc.getValue().getAttribute("namespace");
            boolean found = false, fragment = false, resultMap = false;
            for (org.w3c.dom.Element e : DynamicSqlExtractor.children(doc.getValue())) {
                fragment |= "sql".equals(e.getTagName());
                resultMap |= "resultMap".equals(e.getTagName());
                if (!DynamicSqlExtractor.statement(e)) continue;
                String db = e.getAttribute("databaseId");
                if (!db.isEmpty() && !db.equalsIgnoreCase(d.name()) && !(d == SqlDialect.GAUSS && db.equalsIgnoreCase("postgresql")))
                    continue;
                found = true;
                String id = e.getAttribute("id");
                if (!r.index.find(ns, id).isEmpty()) r.warnings.add("DUPLICATE_MAPPER_ID: " + doc.getKey() + ":" + id);
                int seq = 0;
                for (SqlLineageResult sql : new DynamicSqlExtractor(fragments, limit).parse(e, ns, d)) {
                    r.index.add(new MapperSqlInfo(ns, id, doc.getKey(), ++seq, sql));
                    r.sqlCount++;
                }
            }
            if (!found)
                r.warnings.add((fragment ? "SQL_FRAGMENT_ONLY" : resultMap ? "RESULT_MAP_ONLY" : "NO_MATCHING_STATEMENT") + ": " + doc.getKey());
        }
    }

    @FunctionalInterface
    public interface XmlReader {
        Map<String, List<SqlLineageResult>> parse(InputStream in, String path, SqlDialect dialect) throws Exception;
    }
}