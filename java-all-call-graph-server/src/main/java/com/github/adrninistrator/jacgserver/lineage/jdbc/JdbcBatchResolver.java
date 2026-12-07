package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.handler.methodcall.*;
import com.adrninistrator.jacg.dto.writedb.*;
import org.apache.bcel.generic.*;

import java.util.*;
import java.util.function.IntFunction;

/**
 * Method-local batch state, normal completion only. No JVM stack simulation.
 */
public final class JdbcBatchResolver {
    private final JdbcBytecodeReader bytecode;
    private final MethodCallHandler calls;
    private final MethodCallInfoHandler info;

    public JdbcBatchResolver(JdbcBytecodeReader b, MethodCallHandler c, MethodCallInfoHandler i) {
        bytecode = b;
        calls = c;
        info = i;
    }

    static boolean jdbc(JdbcExtractor.Call c) {
        return c.method.startsWith("java.sql.Statement:") || c.method.startsWith("java.sql.PreparedStatement:") || c.method.startsWith("java.sql.CallableStatement:");
    }

    static String name(JdbcExtractor.Call c) {
        return c.method.substring(c.method.indexOf(':') + 1, c.method.indexOf('('));
    }

    static boolean batch(JdbcExtractor.Call c) {
        return jdbc(c) && Arrays.asList("addBatch", "clearBatch", "executeBatch", "executeLargeBatch").contains(name(c));
    }

    static boolean execution(JdbcExtractor.Call c) {
        return batch(c) && name(c).startsWith("execute");
    }

    static boolean creation(JdbcExtractor.Call c) {
        return c.method.startsWith("java.sql.Connection:createStatement(") || c.method.startsWith("java.sql.Connection:prepareStatement(") || c.method.startsWith("java.sql.Connection:prepareCall(");
    }

    private static void reject(List<JdbcExtractor.Call> input, JdbcExtractor.Result out, String why) {
        boolean found = false;
        for (JdbcExtractor.Call c : input)
            if (execution(c)) {
                out.warn(c, why);
                found = true;
            }
        if (!found) for (JdbcExtractor.Call c : input)
            if (batch(c)) {
                out.warn(c, why);
                break;
            }
    }

    private String receiver(JdbcExtractor.Call c) {
        Set<String> keys = new HashSet<>();
        for (WriteDbData4MethodCallInfo r : info.queryMethodCallInfo(c.id)) {
            if (r.getObjArgsSeq() != 0 || "nov".equals(r.getType())) continue;
            if (r.getArrayFlag() != 0) return null;
            if ("mas".equals(r.getType())) keys.add("A" + r.getTheValue());
            else if ("mcrci".equals(r.getType())) keys.add("R" + r.getTheValue());
            else return null;
        }
        return keys.size() == 1 ? keys.iterator().next() : null;
    }

    void apply(List<JdbcExtractor.Call> input, JdbcExtractor extractor, JdbcExtractor.Result out, IntFunction<JdbcSqlSourceResolver.Resolution> sql) {
        if (input.stream().noneMatch(JdbcBatchResolver::batch)) return;
        Map<Integer, JdbcExtractor.Call> byId = new HashMap<>();
        for (JdbcExtractor.Call c : input) byId.put(c.id, c);
        JdbcExtractor.Call anchor = input.stream().filter(JdbcBatchResolver::batch).findFirst().get();
        try (JdbcBytecodeReader.Body body = bytecode.read(calls.queryMethodCallByCallId(anchor.id))) {
            // For exception-bearing methods only analyze the straight normal prefix through
            // the last batch operation. Never replay compiler-generated cleanup handlers.
            boolean exceptionFlow = body.method.getCode().getExceptionTable().length != 0;
            int lastBatch = -1;
            Set<Integer> batchIds = new HashSet<>();
            for (InstructionHandle h : body.il.getInstructionHandles()) {
                Integer id = body.matched.get(h.getPosition());
                JdbcExtractor.Call c = id == null ? null : byId.get(id);
                if (h.getInstruction() instanceof InvokeInstruction && !(h.getInstruction() instanceof INVOKEDYNAMIC)) {
                    InvokeInstruction v = (InvokeInstruction) h.getInstruction();
                    String owner = v.getClassName(body.cp), n = v.getMethodName(body.cp);
                    if (Arrays.asList("java.sql.Statement", "java.sql.PreparedStatement", "java.sql.CallableStatement").contains(owner)
                            && Arrays.asList("addBatch", "clearBatch", "executeBatch", "executeLargeBatch").contains(n)) {
                        if (c == null || !batch(c)) throw new IllegalStateException("CALLSITE:offset=" + h.getPosition());
                        batchIds.add(id);
                        lastBatch = h.getPosition();
                    }
                }
            }
            for (JdbcExtractor.Call c : input)
                if (batch(c) && !batchIds.contains(c.id)) throw new IllegalStateException("CALLSITE:id=" + c.id);
            if (exceptionFlow) {
                if (lastBatch < 0) throw new IllegalStateException("EXCEPTION_FLOW");
                for (org.apache.bcel.classfile.CodeException e : body.method.getCode().getExceptionTable())
                    if (e.getHandlerPC() <= lastBatch) throw new IllegalStateException("EXCEPTION_FLOW:handler=" + e.getHandlerPC());
            }
            InstructionHandle conditional = null;
            int steps = 0;
            for (InstructionHandle h : body.il.getInstructionHandles()) {
                if (exceptionFlow && h.getPosition() > lastBatch) break;
                if (++steps > 1000) throw new IllegalStateException("LIMIT");
                Instruction ins = h.getInstruction();
                if (ins instanceof PUTFIELD || ins instanceof PUTSTATIC || ins instanceof AASTORE || ins instanceof ARETURN || ins instanceof ATHROW || ins instanceof RET)
                    throw new IllegalStateException("ESCAPE_OR_FLOW");
                if (ins instanceof BranchInstruction) {
                    if (exceptionFlow) throw new IllegalStateException("EXCEPTION_FLOW:branch=" + h.getPosition());
                    BranchInstruction b = (BranchInstruction) ins;
                    if (b.getTarget().getPosition() <= h.getPosition()) throw new IllegalStateException("LOOP");
                    if (ins instanceof IFEQ || ins instanceof IFNE) {
                        if (conditional != null) throw new IllegalStateException("MULTIPLE_BRANCHES");
                        conditional = h;
                    } else if (!(ins instanceof GotoInstruction)) throw new IllegalStateException("CONTROL_FLOW");
                }
            }
            List<List<JdbcExtractor.Call>> paths = new ArrayList<>();
            for (int choice = 0; choice < (conditional == null ? 1 : 2); choice++) {
                List<JdbcExtractor.Call> path = new ArrayList<>();
                for (InstructionHandle h = body.il.getStart(); h != null; ) {
                    if (exceptionFlow && h.getPosition() > lastBatch) break;
                    Instruction ins = h.getInstruction();
                    Integer id = body.matched.get(h.getPosition());
                    if (id == null && ins instanceof InvokeInstruction)
                        throw new IllegalStateException("CALLSITE:offset=" + h.getPosition());
                    if (id != null) {
                        JdbcExtractor.Call c = byId.get(id);
                        if (c == null) throw new IllegalStateException("CALLSITE");
                        path.add(c);
                    }
                    if (ins instanceof ReturnInstruction) break;
                    if (ins instanceof GotoInstruction || h == conditional && choice == 1)
                        h = ((BranchInstruction) ins).getTarget();
                    else h = h.getNext();
                }
                paths.add(path);
            }
            // Stage results: a rejected path must not leave evidence from a different path.
            JdbcExtractor.Result staged = new JdbcExtractor.Result();
            for (List<JdbcExtractor.Call> path : paths) replay(path, extractor, staged, sql);
            for (JdbcExtractor.Evidence e : staged.evidence) {
                boolean duplicate = out.evidence.stream().anyMatch(v -> v.executionCallId == e.executionCallId && v.sqlCallId == e.sqlCallId && Objects.equals(v.parsed.originalSql, e.parsed.originalSql));
                if (!duplicate) out.evidence.add(e);
            }
            out.pairs.addAll(staged.pairs);
            out.procedures.addAll(staged.procedures);
            out.sourceResolutions.putAll(staged.sourceResolutions);
            staged.unresolved.forEach((id, w) -> out.unresolved.computeIfAbsent(id, k -> new TreeSet<>()).addAll(w));
        } catch (Exception | LinkageError e) {
            reject(input, out, "BATCH_UNRESOLVED:" + e.getMessage());
        }
    }

    private void replay(List<JdbcExtractor.Call> path, JdbcExtractor extractor, JdbcExtractor.Result out, IntFunction<JdbcSqlSourceResolver.Resolution> sql) {
        Map<String, State> states = new HashMap<>();
        Map<String, JdbcExtractor.Call> origins = new HashMap<>();
        Set<String> external = new HashSet<>();
        for (JdbcExtractor.Call c : path)
            if (jdbc(c)) {
                String k = receiver(c);
                if (k != null && k.startsWith("A")) external.add(k);
            }
        if (external.size() > 1) throw new IllegalStateException("PARAMETER_ALIAS");
        for (JdbcExtractor.Call c : path) {
            if (creation(c)) {
                String k = "R" + c.id;
                states.put(k, new State(false));
                origins.put(k, c);
                continue;
            }
            if (!jdbc(c)) {
                for (WriteDbData4MethodCallInfo r : info.queryMethodCallInfo(c.id)) {
                    String k = "mcrci".equals(r.getType()) ? "R" + r.getTheValue() : "mas".equals(r.getType()) ? "A" + r.getTheValue() : null;
                    if (k != null && (states.containsKey(k) || external.contains(k)))
                        throw new IllegalStateException("CROSS_METHOD_ESCAPE:" + c.id);
                }
                // Unknown methods taking JDBC objects may hide batch execution even without local execution.
                if (c.method.contains("java.sql.Statement") || c.method.contains("java.sql.PreparedStatement") || c.method.contains("java.sql.CallableStatement"))
                    throw new IllegalStateException("CROSS_METHOD_ESCAPE:" + c.id);
                continue;
            }
            String n = name(c), k = receiver(c);
            if (k == null) throw new IllegalStateException("RECEIVER");
            if (k.startsWith("A")) states.computeIfAbsent(k, v -> new State(true));
            State s = states.get(k);
            if (s == null) throw new IllegalStateException("OBJECT_ORIGIN");
            if (s.closed) throw new IllegalStateException("CLOSED");
            if (n.equals("close")) {
                s.closed = true;
                s.pending.clear();
                continue;
            }
            if (n.equals("clearBatch")) {
                s.pending.clear();
                s.unknown = false;
                continue;
            }
            if (n.equals("addBatch")) {
                if (c.method.endsWith("(java.lang.String)")) s.pending.add(c);
                else if (c.method.endsWith("()") && origins.containsKey(k) && !origins.get(k).method.contains(":createStatement("))
                    s.pending.add(origins.get(k));
                else throw new IllegalStateException("PREPARED_SOURCE");
                continue;
            }
            if (execution(c)) {
                if (s.unknown) out.warn(c, "BATCH_INITIAL_STATE_UNKNOWN");
                for (JdbcExtractor.Call source : s.pending) extractor.emit(out, c, source, sql);
                s.pending.clear();
                s.unknown = false;
                continue;
            }
            // Only known parameter setters are transparent in this limited model.
            if (!Arrays.asList("setInt", "setLong", "setString", "setNull", "setBoolean", "setDouble", "setFloat", "setShort", "setByte", "setBigDecimal", "setDate", "setTime", "setTimestamp", "setObject", "clearParameters").contains(n))
                throw new IllegalStateException("UNSUPPORTED_JDBC_OPERATION:" + n);
        }
    }

    private static final class State {
        final List<JdbcExtractor.Call> pending = new ArrayList<>();
        boolean unknown, closed;

        State(boolean u) {
            unknown = u;
        }
    }
}
