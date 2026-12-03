package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.handler.method.MethodArgReturnHandler;
import com.adrninistrator.jacg.handler.methodcall.*;
import com.adrninistrator.jacg.dto.writedb.*;

import java.util.*;

/**
 * Resolves SQL in one explicit call path; never expands incoming callers.
 */
public final class JdbcSqlSourceResolver {
    private final MethodCallHandler calls;
    private final MethodCallInfoHandler info;
    private final MethodArgReturnHandler returns;
    private JdbcBuilderResolver builder;
    private JdbcBatchResolver batch;

    public JdbcSqlSourceResolver(MethodCallHandler c, MethodCallInfoHandler i, MethodArgReturnHandler r, JdbcBuilderResolver b, JdbcBatchResolver batch) {
        this(c, i, r, b);
        this.batch = Objects.requireNonNull(batch);
    }

    public JdbcSqlSourceResolver(MethodCallHandler c, MethodCallInfoHandler i, MethodArgReturnHandler r, JdbcBuilderResolver b) {
        this(c, i, r);
        builder = b;
    }

    public JdbcSqlSourceResolver(MethodCallHandler c, MethodCallInfoHandler i, MethodArgReturnHandler r) {
        calls = c;
        info = i;
        returns = r;
    }

    private Frame frame(String root, List<Integer> path) {
        Frame f = new Frame(root, null, null);
        if (path.size() > 10) throw new IllegalArgumentException("Path depth exceeds 10");
        for (int id : path) {
            WriteDbData4MethodCall c = call(f, id);
            if (c == null) throw new IllegalArgumentException("Invalid path call " + id);
            f = new Frame(c.getCalleeMethodHash(), f, c);
        }
        return f;
    }

    private WriteDbData4MethodCall call(Frame f, int id) {
        WriteDbData4MethodCall c = calls.queryMethodCallByCallId(id);
        return c != null && c.getEnabled() == 1 && f.hash.equals(c.getCallerMethodHash()) ? c : null;
    }

    public Resolution resolve(String root, List<Integer> path, int sqlCallId) {
        Frame f = frame(root, path);
        Resolution r = new Resolution();
        arg(f, sqlCallId, 1, r, 0, new HashSet<String>());
        return r;
    }

    private boolean limit(Resolution r, int depth) {
        if (depth > 10 || ++r.nodes > 1000) {
            r.warnings.add("SOURCE_LIMIT");
            return true;
        }
        return false;
    }

    private void add(Resolution r, String s) {
        if (s == null || s.trim().isEmpty()) {
            r.warnings.add("EMPTY_SQL");
            return;
        }
        if (r.sql.size() >= 64 && !r.sql.contains(s)) {
            r.warnings.add("CANDIDATE_LIMIT");
            return;
        }
        r.sql.add(s);
    }

    private void arg(Frame f, int id, int seq, Resolution r, int depth, Set<String> active) {
        if (limit(r, depth)) return;
        if (call(f, id) == null) {
            r.warnings.add("INVALID_SOURCE_CALL:" + id);
            return;
        }
        r.sourceCallIds.add(id);
        Map<Integer, List<WriteDbData4MethodCallInfo>> groups = new TreeMap<>();
        List<WriteDbData4MethodCallInfo> rows = info.queryMethodCallInfo(id);
        if (rows != null) for (WriteDbData4MethodCallInfo x : rows)
            if (x.getObjArgsSeq() == seq) groups.computeIfAbsent(x.getSeq(), k -> new ArrayList<>()).add(x);
        if (groups.isEmpty()) r.warnings.add("ARG_SOURCE_MISSING:" + id + ":" + seq);
        for (List<WriteDbData4MethodCallInfo> group : groups.values()) {
            boolean found = false;
            for (WriteDbData4MethodCallInfo x : group) {
                String t = x.getType();
                if ("v".equals(t) && "java.lang.String".equals(x.getValueType()) && x.getArrayFlag() == 0) {
                    found = true;
                    add(r, x.getTheValue());
                } else if ("mas".equals(t)) {
                    found = true;
                    int n = Integer.parseInt(x.getTheValue());
                    if (f.parent == null) r.warnings.add("ROOT_ARG_UNRESOLVED:" + n);
                    else arg(f.parent, f.entry.getCallId(), n, r, depth + 1, active);
                } else if ("mcrci".equals(t)) {
                    found = true;
                    ret(f, Integer.parseInt(x.getTheValue()), r, depth + 1, active);
                } else if (!"nov".equals(t)) {
                    r.warnings.add("UNSUPPORTED_ARG_TYPE:" + t);
                }
            }
            if (!found) r.warnings.add("ARG_SOURCE_UNRESOLVED:" + id + ":" + seq);
        }
    }

    private void ret(Frame f, int id, Resolution r, int depth, Set<String> active) {
        if (limit(r, depth)) return;
        WriteDbData4MethodCall c = call(f, id);
        if (c == null) {
            r.warnings.add("INVALID_RETURN_CALL:" + id);
            return;
        }
        r.sourceCallIds.add(id);
        if (builder != null && (c.getCalleeFullMethod().equals("java.lang.StringBuilder:toString()") || c.getCalleeFullMethod().equals("java.lang.StringBuffer:toString()"))) {
            try {
                Set<String> values = builder.resolve(c, n -> {
                    if (f.parent == null) return null;
                    Resolution p = new Resolution();
                    arg(f.parent, f.entry.getCallId(), n, p, depth + 1, active);
                    r.sourceCallIds.addAll(p.sourceCallIds);
                    return p.warnings.isEmpty() && p.sql.size() == 1 ? p.sql.iterator().next() : null;
                }, r.sourceCallIds);
                for (String value : values) add(r, value);
            } catch (Exception | LinkageError e) {
                r.warnings.add("BUILDER_UNRESOLVED:" + e.getMessage());
            }
            return;
        }
        String h = c.getCalleeMethodHash();
        if (!active.add(h)) {
            r.warnings.add("RETURN_CYCLE:" + h);
            return;
        }
        try {
            Frame child = new Frame(h, f, c);
            boolean found = false;
            for (WriteDbData4MethodReturnConstValue v : returns.queryMethodReturnConstValue(h)) {
                found = true;
                if ("java.lang.String".equals(v.getConstType())) add(r, v.getConstValue());
                else r.warnings.add("NON_STRING_RETURN");
            }
            for (WriteDbData4MethodReturnArgSeq a : returns.queryMethodReturnArgSeq(c.getCalleeFullMethod(), c.getRawReturnType())) {
                found = true;
                if (a.getEquivalentConversion() != 0) r.warnings.add("RETURN_CONVERSION_UNSUPPORTED");
                else arg(f, id, a.getReturnArgSeq(), r, depth + 1, active);
            }
            for (WriteDbData4MethodReturnCallId a : returns.queryMethodReturnCallId(h)) {
                found = true;
                if (a.getEquivalentConversion() != 0) r.warnings.add("RETURN_CONVERSION_UNSUPPORTED");
                else ret(child, a.getReturnCallId(), r, depth + 1, active);
            }
            if (!returns.queryMethodReturnFieldInfo(c.getCalleeFullMethod(), c.getRawReturnType()).isEmpty())
                r.warnings.add("RETURN_FIELD_UNSUPPORTED");
            if (!found) r.warnings.add("RETURN_SOURCE_UNRESOLVED:" + id);
        } finally {
            active.remove(h);
        }
    }

    /**
     * Receiver resolution is separate from string resolution; each creation retains its frame.
     */
    private void objectArg(Frame f, int id, int seq, Resolution out, Set<String> active, int depth, JdbcExtractor.Call execution, JdbcExtractor.Result result, JdbcExtractor extractor) {
        if (limit(out, depth)) return;
        if (call(f, id) == null) {
            out.warnings.add("INVALID_OBJECT_CALL:" + id);
            return;
        }
        out.sourceCallIds.add(id);
        Map<Integer, List<WriteDbData4MethodCallInfo>> groups = new TreeMap<>();
        List<WriteDbData4MethodCallInfo> rows = info.queryMethodCallInfo(id);
        if (rows != null) for (WriteDbData4MethodCallInfo x : rows)
            if (x.getObjArgsSeq() == seq) groups.computeIfAbsent(x.getSeq(), k -> new ArrayList<>()).add(x);
        if (groups.isEmpty()) out.warnings.add("OBJECT_SOURCE_MISSING:" + id + ":" + seq);
        for (List<WriteDbData4MethodCallInfo> group : groups.values()) {
            boolean found = false;
            for (WriteDbData4MethodCallInfo x : group) {
                String t = x.getType();
                if ("mas".equals(t)) {
                    found = true;
                    int n = Integer.parseInt(x.getTheValue());
                    if (f.parent == null) out.warnings.add("ROOT_OBJECT_ARG_UNRESOLVED:" + n);
                    else
                        objectArg(f.parent, f.entry.getCallId(), n, out, active, depth + 1, execution, result, extractor);
                } else if ("mcrci".equals(t)) {
                    found = true;
                    objectReturn(f, Integer.parseInt(x.getTheValue()), out, active, depth + 1, execution, result, extractor);
                } else if (!"nov".equals(t)) out.warnings.add("UNSUPPORTED_OBJECT_TYPE:" + t);
            }
            if (!found) out.warnings.add("OBJECT_SOURCE_UNRESOLVED:" + id + ":" + seq);
        }
    }

    private void objectReturn(Frame f, int id, Resolution out, Set<String> active, int depth, JdbcExtractor.Call execution, JdbcExtractor.Result result, JdbcExtractor extractor) {
        if (limit(out, depth)) return;
        WriteDbData4MethodCall c = call(f, id);
        if (c == null) {
            out.warnings.add("INVALID_OBJECT_RETURN:" + id);
            return;
        }
        out.sourceCallIds.add(id);
        String m = c.getCalleeFullMethod();
        if (m.startsWith("java.sql.Connection:prepareStatement(java.lang.String,") || m.equals("java.sql.Connection:prepareStatement(java.lang.String)") || m.startsWith("java.sql.Connection:prepareCall(java.lang.String,") || m.equals("java.sql.Connection:prepareCall(java.lang.String)")) {
            Resolution sql = new Resolution();
            arg(f, id, 1, sql, 0, new HashSet<String>());
            out.sourceCallIds.addAll(sql.sourceCallIds);
            out.warnings.addAll(sql.warnings);
            JdbcExtractor.Call source = new JdbcExtractor.Call(id, c.getCallerLineNumber(), m, null, null);
            // Do not merge different creation contexts before parsing; deduplicate identical evidence only.
            for (String value : sql.sql) {
                if (out.sql.size() >= 64 && !out.sql.contains(value)) {
                    out.warnings.add("CANDIDATE_LIMIT");
                    continue;
                }
                out.sql.add(value);
                boolean duplicate = false;
                for (JdbcExtractor.Evidence ev : result.evidence)
                    if (ev.executionCallId == execution.id && ev.sqlCallId == id && value.equals(ev.parsed.originalSql)) {
                        duplicate = true;
                        break;
                    }
                if (!duplicate) extractor.parse(result, execution, source, value);
            }
            return;
        }
        String h = c.getCalleeMethodHash();
        if (!active.add(h)) {
            out.warnings.add("OBJECT_RETURN_CYCLE:" + h);
            return;
        }
        try {
            Frame child = new Frame(h, f, c);
            boolean found = false;
            for (WriteDbData4MethodReturnArgSeq a : returns.queryMethodReturnArgSeq(m, c.getRawReturnType())) {
                found = true;
                if (a.getEquivalentConversion() != 0) out.warnings.add("OBJECT_RETURN_CONVERSION_UNSUPPORTED");
                else objectArg(f, id, a.getReturnArgSeq(), out, active, depth + 1, execution, result, extractor);
            }
            for (WriteDbData4MethodReturnCallId a : returns.queryMethodReturnCallId(h)) {
                found = true;
                if (a.getEquivalentConversion() != 0) out.warnings.add("OBJECT_RETURN_CONVERSION_UNSUPPORTED");
                else objectReturn(child, a.getReturnCallId(), out, active, depth + 1, execution, result, extractor);
            }
            if (!returns.queryMethodReturnConstValue(h).isEmpty())
                out.warnings.add("OBJECT_RETURN_CONSTANT_UNSUPPORTED");
            if (!returns.queryMethodReturnFieldInfo(m, c.getRawReturnType()).isEmpty())
                out.warnings.add("OBJECT_RETURN_FIELD_UNSUPPORTED");
            if (!found) out.warnings.add("OBJECT_RETURN_UNRESOLVED:" + id);
        } finally {
            active.remove(h);
        }
    }

    public JdbcExtractor.Result extract(String root, List<Integer> path, JacgJdbcReader reader, com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect dialect) {
        Frame f = frame(root, path);
        JdbcExtractor extractor = new JdbcExtractor(dialect);
        List<JdbcExtractor.Call> all = reader.read(f.hash);
        List<JdbcExtractor.Call> ordinary = new ArrayList<>(all);
        if (batch != null) ordinary.removeIf(JdbcBatchResolver::batch);
        JdbcExtractor.Result resultOut = extractor.extract(ordinary, id -> resolve(root, path, id), (execution, result) -> {
            Resolution out = new Resolution();
            objectArg(f, execution.id, 0, out, new HashSet<String>(), 0, execution, result, extractor);
            result.receiverResolutions.put(execution.id, out);
            for (String w : out.warnings) result.warn(execution, w);
            if (out.sql.isEmpty()) result.warn(execution, "PREPARED_RECEIVER_UNRESOLVED");
        });
        if (batch != null) batch.apply(all, extractor, resultOut, id -> resolve(root, path, id));
        return resultOut;
    }

    static final class Frame {
        final String hash;
        final Frame parent;
        final WriteDbData4MethodCall entry;

        Frame(String h, Frame p, WriteDbData4MethodCall e) {
            hash = h;
            parent = p;
            entry = e;
        }
    }

    public static final class Resolution {
        public final Set<String> sql = new LinkedHashSet<>(), warnings = new TreeSet<>();
        public final Set<Integer> sourceCallIds = new TreeSet<>();
        private int nodes;
    }
}
