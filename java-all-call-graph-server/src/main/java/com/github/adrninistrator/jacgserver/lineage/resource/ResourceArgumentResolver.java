package com.github.adrninistrator.jacgserver.lineage.resource;

import com.adrninistrator.jacg.handler.method.MethodArgReturnHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallInfoHandler;
import com.adrninistrator.jacg.dto.writedb.*;

import java.util.*;

/**
 * Resolves a string argument along one already-verified downstream call path.
 */
public final class ResourceArgumentResolver {
    private static final int MAX_CALL_PATH_LENGTH = 50;
    private static final int MAX_SOURCE_DEPTH = 10;
    private static final int MAX_SOURCE_NODES = 1000;
    private static final int MAX_RESOURCE_CANDIDATES = 64;
    private final MethodCallHandler calls;
    private final MethodCallInfoHandler info;
    private final MethodArgReturnHandler returns;

    public ResourceArgumentResolver(MethodCallHandler calls, MethodCallInfoHandler info, MethodArgReturnHandler returns) {
        this.calls = Objects.requireNonNull(calls);
        this.info = Objects.requireNonNull(info);
        this.returns = Objects.requireNonNull(returns);
    }

    public Resolution resolve(String rootMethodHash, List<Integer> path, int argumentSeq) {
        Resolution out = new Resolution();
        if (argumentSeq < 0) {
            out.warnings.add("INVALID_RESOURCE_ARGUMENT_POSITION");
            return out;
        }
        Frame frame = new Frame(rootMethodHash, null, null);
        if (path == null || path.isEmpty() || path.size() > MAX_CALL_PATH_LENGTH) {
            out.warnings.add("INVALID_CALL_PATH");
            return out;
        }
        for (Integer id : path) {
            if (id == null) {
                out.warnings.add("INVALID_CALL_PATH");
                return out;
            }
            WriteDbData4MethodCall call = verifiedCall(frame, id);
            if (call == null) {
                out.warnings.add("INVALID_SOURCE_CALL:" + id);
                return out;
            }
            frame = new Frame(call.getCalleeMethodHash(), frame, call);
        }
        // Interface-dispatch edges (_ITF) are synthetic graph edges. They do not
        // represent a bytecode invocation and therefore have no reliable argument
        // source rows. Walk back to the nearest concrete callsite before reading
        // MethodCallInfo; preserve the original path in the caller's evidence.
        Frame source = frame;
        while (source != null && source.entry != null && "_ITF".equals(source.entry.getCallType())) {
            source = source.parent;
        }
        if (source == null || source.entry == null || source.parent == null) {
            out.warnings.add("ARG_SOURCE_CALLSITE_NOT_FOUND");
            return out;
        }
        if (argumentSeq == 0) {
            bound(source.parent, source.entry, out);
        } else {
            arg(source.parent, source.entry.getCallId(), argumentSeq, out, 0, new HashSet<String>());
        }
        if (out.values.isEmpty() && out.warnings.isEmpty()) out.warnings.add("RESOURCE_ARGUMENT_UNRESOLVED");
        return out;
    }

    private void bound(Frame f, WriteDbData4MethodCall call, Resolution out) {
        List<WriteDbData4MethodCallInfo> rows = info.queryMethodCallInfo(call.getCallId());
        Set<Integer> origins = new LinkedHashSet<>();
        if (rows != null) for (WriteDbData4MethodCallInfo row : rows) {
            if (row.getObjArgsSeq() != 0) continue;
            if ("mcrci".equals(row.getType())) origins.add(Integer.parseInt(row.getTheValue()));
            else if (!"t".equals(row.getType()) && !"nov".equals(row.getType()))
                out.warnings.add("BOUND_RECEIVER_SOURCE_UNSUPPORTED:" + row.getType());
        }
        if (origins.size() != 1) { out.warnings.add("BOUND_RECEIVER_SOURCE_AMBIGUOUS"); return; }
        int id = origins.iterator().next();
        WriteDbData4MethodCall origin = verifiedCall(f, id);
        String signature = origin == null ? "" : origin.getCalleeFullMethod();
        if (!("org.springframework.data.redis.core.StringRedisTemplate:boundValueOps(java.lang.Object)".equals(signature)
                || "org.springframework.data.redis.core.RedisTemplate:boundValueOps(java.lang.Object)".equals(signature))) {
            out.warnings.add("BOUND_FACTORY_UNSUPPORTED"); return;
        }
        arg(f, id, 1, out, 0, new HashSet<String>());
    }

    private WriteDbData4MethodCall verifiedCall(Frame frame, int id) {
        WriteDbData4MethodCall c = calls.queryMethodCallByCallId(id);
        return c != null && c.getEnabled() == 1 && Objects.equals(frame.hash, c.getCallerMethodHash()) ? c : null;
    }

    private boolean limit(Resolution r, int depth) {
        if (depth > MAX_SOURCE_DEPTH || ++r.nodes > MAX_SOURCE_NODES) {
            r.warnings.add("SOURCE_LIMIT");
            return true;
        }
        return false;
    }

    private void arg(Frame f, int id, int seq, Resolution r, int depth, Set<String> active) {
        if (limit(r, depth)) return;
        if (verifiedCall(f, id) == null) {
            r.warnings.add("INVALID_SOURCE_CALL:" + id);
            return;
        }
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
                // Type metadata describes the same candidate as its value/source row.
                // It is not a competing value and must not invalidate a constant.
                } else if (!"nov".equals(t) && !"t".equals(t)) r.warnings.add("UNSUPPORTED_ARG_TYPE:" + t);
            }
            if (!found) r.warnings.add("ARG_SOURCE_UNRESOLVED:" + id + ":" + seq);
        }
    }

    private void add(Resolution r, String value) {
        if (value == null || value.trim().isEmpty()) {
            r.warnings.add("EMPTY_RESOURCE_VALUE");
            return;
        }
        if (r.values.size() >= MAX_RESOURCE_CANDIDATES && !r.values.contains(value)) {
            r.warnings.add("CANDIDATE_LIMIT");
            return;
        }
        r.values.add(value);
    }

    private void ret(Frame f, int id, Resolution r, int depth, Set<String> active) {
        if (limit(r, depth)) return;
        WriteDbData4MethodCall c = verifiedCall(f, id);
        if (c == null) {
            r.warnings.add("INVALID_RETURN_CALL:" + id);
            return;
        }
        if ("java.lang.StringBuilder:toString()".equals(c.getCalleeFullMethod())) {
            r.warnings.add("STRING_BUILDER_KEY_SOURCE:" + c.getCalleeFullMethod());
            return;
        }
        String hash = c.getCalleeMethodHash();
        if (!active.add(hash)) {
            r.warnings.add("RETURN_CYCLE:" + hash);
            return;
        }
        try {
            Frame child = new Frame(hash, f, c);
            boolean found = false;
            List<WriteDbData4MethodReturnConstValue> constants = returns.queryMethodReturnConstValue(hash);
            if (constants != null) for (WriteDbData4MethodReturnConstValue v : constants) {
                found = true;
                if ("java.lang.String".equals(v.getConstType())) add(r, v.getConstValue());
                else r.warnings.add("NON_STRING_RETURN");
            }
            List<WriteDbData4MethodReturnArgSeq> args = returns.queryMethodReturnArgSeq(c.getCalleeFullMethod(), c.getRawReturnType());
            if (args != null) for (WriteDbData4MethodReturnArgSeq a : args) {
                found = true;
                if (a.getEquivalentConversion() != 0) r.warnings.add("RETURN_CONVERSION_UNSUPPORTED");
                else arg(f, id, a.getReturnArgSeq(), r, depth + 1, active);
            }
            List<WriteDbData4MethodReturnCallId> nested = returns.queryMethodReturnCallId(hash);
            if (nested != null) for (WriteDbData4MethodReturnCallId a : nested) {
                found = true;
                if (a.getEquivalentConversion() != 0) r.warnings.add("RETURN_CONVERSION_UNSUPPORTED");
                else ret(child, a.getReturnCallId(), r, depth + 1, active);
            }
            List<WriteDbData4MethodReturnFieldInfo> fields = returns.queryMethodReturnFieldInfo(c.getCalleeFullMethod(), c.getRawReturnType());
            if (found && fields != null && !fields.isEmpty()) r.warnings.add("RETURN_FIELD_UNSUPPORTED");
            if (!found && c.getCalleeFullMethod() != null
                    && c.getCalleeFullMethod().matches(".+:get[A-Z][^()]*\\(\\)")) {
                r.warnings.add("DYNAMIC_KEY_SOURCE:" + c.getCalleeFullMethod());
            } else if (!found) r.warnings.add("RETURN_SOURCE_UNRESOLVED:" + id);
        } finally {
            active.remove(hash);
        }
    }

    private static final class Frame {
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
        public final Set<String> values = new LinkedHashSet<>();
        public final List<String> warnings = new ArrayList<>();
        int nodes;
    }
}
