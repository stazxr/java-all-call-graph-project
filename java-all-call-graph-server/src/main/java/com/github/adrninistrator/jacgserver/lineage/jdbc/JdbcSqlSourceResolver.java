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

    public JdbcExtractor.Result extract(String root, List<Integer> path, JacgJdbcReader reader, com.github.adrninistrator.jacgserver.lineage.sql.SqlDialect dialect) {
        Frame f = frame(root, path);
        return new JdbcExtractor(dialect).extract(reader.read(f.hash), id -> resolve(root, path, id));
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
