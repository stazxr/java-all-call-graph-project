package com.github.adrninistrator.jacgserver.lineage.sql;

import java.io.*;
import java.util.*;
import javax.xml.parsers.*;

import org.w3c.dom.*;
import org.xml.sax.InputSource;

/**
 * Bounded static alternatives, not an OGNL evaluator.
 */
public final class DynamicSqlExtractor {
    private static final int MAX_TEXT = 1024 * 1024;
    private final Map<String, Element> fragments;
    private final int limit;
    private final Set<String> warnings = new LinkedHashSet<>();
    private final Set<String> active = new HashSet<>();
    private boolean enumerate;
    DynamicSqlExtractor(Map<String, Element> fragments) {
        this(fragments, SqlVariantLimit.DEFAULT);
    }

    DynamicSqlExtractor(Map<String, Element> fragments, int limit) {
        this.fragments = fragments;
        this.limit = SqlVariantLimit.validate(limit);
    }

    static Element root(byte[] bytes) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        f.setFeature("http://xml.org/sax/features/external-general-entities", false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        f.setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setExpandEntityReferences(false);
        f.setXIncludeAware(false);
        DocumentBuilder b = f.newDocumentBuilder();
        b.setEntityResolver((p, s) -> new InputSource(new StringReader("")));
        return b.parse(new ByteArrayInputStream(bytes)).getDocumentElement();
    }

    static List<Element> children(Element e) {
        List<Element> a = new ArrayList<>();
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling())
            if (n instanceof Element) a.add((Element) n);
        return a;
    }

    static boolean statement(Element e) {
        return Arrays.asList("select", "insert", "update", "delete").contains(e.getTagName());
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;");
    }

    public static List<SqlLineageResult> script(String sql, SqlDialect d) {
        return script(sql, d, SqlVariantLimit.DEFAULT);
    }

    public static List<SqlLineageResult> script(String sql, SqlDialect d, int limit) {
        SqlVariantLimit.validate(limit);
        try {
            return new DynamicSqlExtractor(Collections.emptyMap(), limit).parse(root(sql.getBytes(java.nio.charset.StandardCharsets.UTF_8)), "", d);
        } catch (Exception e) {
            SqlLineageResult r = new SqlLineageResult(sql, d);
            r.partial("SCRIPT_XML_ERROR: " + e.getMessage());
            return Collections.singletonList(r);
        }
    }

    private List<String> single(String s) {
        return Collections.singletonList(s);
    }

    private void add(Set<String> a, String s) {
        if (s.length() > MAX_TEXT) {
            warnings.add("DYNAMIC_SQL_SIZE_LIMIT");
            return;
        }
        if (a.size() >= limit && !a.contains(s)) {
            warnings.add("DYNAMIC_VARIANT_LIMIT: " + limit);
            return;
        }
        a.add(s);
    }

    private List<String> combine(List<String> a, List<String> b) {
        Set<String> out = new LinkedHashSet<>();
        outer: for (String x : a) for (String y : b) {
            String value = x + " " + y;
            if (out.size() >= limit && !out.contains(value)) {
                warnings.add("DYNAMIC_VARIANT_LIMIT: " + limit);
                break outer;
            }
            add(out, value);
        }
        return new ArrayList<>(out);
    }

    private List<String> append(List<String> a, String text) {
        Set<String> out = new LinkedHashSet<>();
        for (String x : a) add(out, x + text);
        return new ArrayList<>(out);
    }

    private List<String> body(Element e, String ns, int depth) {
        List<String> out = single("");
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element) out = combine(out, expand((Element) n, ns, depth + 1));
            else if (n.getNodeType() == Node.TEXT_NODE || n.getNodeType() == Node.CDATA_SECTION_NODE)
                out = append(out, n.getNodeValue());
            else if (n.getNodeType() == Node.ENTITY_REFERENCE_NODE) warnings.add("ENTITY_UNRESOLVED");
        }
        return out;
    }

    private List<String> expand(Element e, String ns, int depth) {
        if (depth > 64) {
            warnings.add("DYNAMIC_DEPTH_LIMIT");
            return single("");
        }
        String tag = e.getTagName();
        switch (tag) {
            case "bind":
            case "selectKey":
                return single("");
            case "if": {
                Set<String> a = new LinkedHashSet<>();
                for (String s : body(e, ns, depth)) add(a, s);
                if (enumerate) add(a, "");
                return new ArrayList<>(a);
            }
            case "choose": {
                Set<String> a = new LinkedHashSet<>();
                boolean otherwise = false;
                for (Element c : children(e)) {
                    otherwise |= "otherwise".equals(c.getTagName());
                    for (String s : body(c, ns, depth)) add(a, s);
                }
                if (!otherwise) add(a, "");
                return new ArrayList<>(a);
            }
            case "include": {
                String id = e.getAttribute("refid");
                if (!id.contains(".")) id = ns + "." + id;
                Element f = fragments.get(id);
                if (f == null || !active.add(id)) {
                    warnings.add("INCLUDE_UNRESOLVED: " + id);
                    return single("");
                }
                try {
                    if (!children(e).isEmpty()) warnings.add("INCLUDE_PROPERTIES_UNRESOLVED: " + id);
                    return body(f, id.substring(0, id.lastIndexOf('.')), depth);
                } finally {
                    active.remove(id);
                }
            }
            case "foreach": {
                List<String> a = new ArrayList<>();
                for (String s : body(e, ns, depth))
                    if (!s.trim().isEmpty()) a.add(e.getAttribute("open") + s + e.getAttribute("close"));
                return a;
            }
            case "where":
            case "set":
            case "trim": {
                List<String> a = new ArrayList<>();
                for (String s : body(e, ns, depth)) {
                    s = s.trim();
                    String pre = "where".equals(tag) ? "WHERE" : "set".equals(tag) ? "SET" : e.getAttribute("prefix");
                    String post = e.getAttribute("suffix");
                    String po = "where".equals(tag) ? "AND |OR " : e.getAttribute("prefixOverrides");
                    String so = "set".equals(tag) ? "," : e.getAttribute("suffixOverrides");
                    for (String p : po.split("\\|"))
                        if (!p.isEmpty() && s.toUpperCase(Locale.ROOT).startsWith(p.toUpperCase(Locale.ROOT))) {
                            s = s.substring(p.length()).trim();
                            break;
                        }
                    for (String p : so.split("\\|"))
                        if (!p.isEmpty() && s.toUpperCase(Locale.ROOT).endsWith(p.toUpperCase(Locale.ROOT))) {
                            s = s.substring(0, s.length() - p.length()).trim();
                            break;
                        }
                    a.add(s.isEmpty() ? "" : pre + " " + s + " " + post);
                }
                return a;
            }
            default:
                warnings.add("UNSUPPORTED_DYNAMIC_TAG: " + tag);
                return single("");
        }
    }

    private String original(Element e, String ns, Set<String> seen, int depth) {
        if (depth > 64) {
            warnings.add("ORIGINAL_SQL_DEPTH_LIMIT");
            return "";
        }
        StringBuilder b = new StringBuilder();
        for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element) {
                Element c = (Element) n;
                String tag = c.getTagName();
                if ("include".equals(tag)) {
                    String id = c.getAttribute("refid");
                    if (!id.contains(".")) id = ns + "." + id;
                    Element fragment = fragments.get(id);
                    if (fragment != null && seen.add(id) && children(c).isEmpty()) {
                        b.append(original(fragment, id.substring(0, id.lastIndexOf('.')), seen, depth + 1));
                        seen.remove(id);
                        continue;
                    }
                }
                b.append('<').append(tag);
                NamedNodeMap attrs = c.getAttributes();
                for (int i = 0; i < attrs.getLength(); i++) {
                    Node attr = attrs.item(i);
                    b.append(' ').append(attr.getNodeName()).append("=\"").append(escape(attr.getNodeValue())).append('"');
                }
                b.append('>').append(original(c, ns, seen, depth + 1)).append("</").append(tag).append('>');
            } else if (n.getNodeType() == Node.TEXT_NODE || n.getNodeType() == Node.CDATA_SECTION_NODE)
                b.append(escape(n.getNodeValue()));
            if (b.length() > MAX_TEXT) {
                warnings.add("ORIGINAL_SQL_SIZE_LIMIT");
                return b.substring(0, MAX_TEXT);
            }
        }
        return b.toString();
    }

    private boolean risky(Element e, String ns, Set<String> seen, int depth) {
        if (depth > 64) return true;
        for (Element c : children(e)) {
            if ("if".equals(c.getTagName())) {
                String t = c.getTextContent().trim();
                if (!t.matches("(?is)^(AND|OR)\\b.*") && !t.matches("(?is)^[\\w.`\"]+\\s*=.*")) return true;
            }
            if ("include".equals(c.getTagName())) {
                String id = c.getAttribute("refid");
                if (!id.contains(".")) id = ns + "." + id;
                Element f = fragments.get(id);
                if (f != null && seen.add(id)) {
                    boolean r = risky(f, id.substring(0, id.lastIndexOf('.')), seen, depth + 1);
                    seen.remove(id);
                    if (r) return true;
                }
            }
            if (risky(c, ns, seen, depth + 1)) return true;
        }
        return false;
    }

    List<SqlLineageResult> parse(Element e, String ns, SqlDialect d) {
        warnings.clear();
        enumerate = false;
        String original = original(e, ns, new HashSet<>(), 0);
        List<SqlLineageResult> out = new ArrayList<>();
        Set<String> unique = new LinkedHashSet<>();
        collect(body(e, ns, 0), d, unique, out);
        boolean fallback = out.isEmpty() || out.stream().anyMatch(r -> r.status == SqlParseStatus.FAILED) || risky(e, ns, new HashSet<>(), 0);
        if (fallback) {
            enumerate = true;
            collect(body(e, ns, 0), d, unique, out);
        }
        if (out.isEmpty()) {
            SqlLineageResult r = new SqlLineageResult("", d);
            r.partial("EMPTY_DYNAMIC_SQL");
            out.add(r);
        }
        for (SqlLineageResult r : out) {
            r.originalSql = original;
            r.coverageComplete = warnings.isEmpty();
            for (String w : warnings) r.partial(w);
        }
        for (Element c : children(e))
            if ("selectKey".equals(c.getTagName())) {
                for (SqlLineageResult r : new DynamicSqlExtractor(fragments, limit).parse(c, ns, d)) {
                    r.originalSql = original;
                    out.add(r);
                }
            }
        return out;
    }

    private void collect(List<String> variants, SqlDialect d, Set<String> unique, List<SqlLineageResult> out) {
        for (String v : variants) {
            String sql = v.trim();
            if (sql.isEmpty() || unique.contains(sql)) continue;
            if (unique.size() >= limit) {
                warnings.add("DYNAMIC_VARIANT_LIMIT: " + limit);
                break;
            }
            unique.add(sql);
            out.add(new DruidSqlDialectParser().parseMapper(sql, d));
        }
    }
}
