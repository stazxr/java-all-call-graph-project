package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import org.apache.bcel.generic.*;

import java.util.*;
import java.util.function.IntFunction;

/**
 * Straight-line, bounded interpretation; unsupported instructions fail closed.
 */
public final class JdbcBuilderResolver {
    private static final Object UNKNOWN = new Object();
    private final JdbcBytecodeReader reader;

    public JdbcBuilderResolver(JdbcBytecodeReader r) {
        reader = r;
    }

    private static boolean builder(String t) {
        return "java.lang.StringBuilder".equals(t) || "java.lang.StringBuffer".equals(t);
    }

    private static Object pop(List<Object> s) {
        return s.remove(s.size() - 1);
    }

    private static IllegalStateException fail(String s) {
        return new IllegalStateException("BUILDER_" + s);
    }

    public String resolve(WriteDbData4MethodCall target, IntFunction<String> parameter, Set<Integer> sources) throws Exception {
        try (JdbcBytecodeReader.Body b = reader.read(target)) {
            if (b.method.getCode().getExceptionTable().length != 0) throw fail("CONTROL_FLOW_UNRESOLVED");
            InstructionHandle[] hs = b.il.getInstructionHandles();
            if (hs.length > 1000) throw fail("LIMIT");
            for (InstructionHandle h : hs)
                if (h.getInstruction() instanceof BranchInstruction) throw fail("CONTROL_FLOW_UNRESOLVED");
            List<Object> stack = new ArrayList<>();
            Map<Integer, Object> locals = new HashMap<>();
            int slot = b.method.isStatic() ? 0 : 1, seq = 0;
            for (Type t : b.method.getArgumentTypes()) {
                seq++;
                if ("java.lang.String".equals(t.toString())) {
                    String v = parameter.apply(seq);
                    locals.put(slot, v == null ? UNKNOWN : v);
                } else locals.put(slot, UNKNOWN);
                slot += t.getSize();
            }
            for (InstructionHandle h : hs) {
                Instruction i = h.getInstruction();
                if (i instanceof NEW) {
                    String t = ((NEW) i).getLoadClassType(b.cp).getClassName();
                    if (!builder(t)) throw fail("OPERATION_UNSUPPORTED");
                    stack.add(new Builder(t));
                } else if (i instanceof DUP) {
                    stack.add(stack.get(stack.size() - 1));
                } else if (i instanceof POP) {
                    pop(stack);
                } else if (i instanceof LDC) {
                    stack.add(((LDC) i).getValue(b.cp));
                } else if (i instanceof ConstantPushInstruction) {
                    stack.add(((ConstantPushInstruction) i).getValue());
                } else if (i instanceof ALOAD || i instanceof ILOAD) {
                    stack.add(locals.getOrDefault(((LocalVariableInstruction) i).getIndex(), UNKNOWN));
                } else if (i instanceof ASTORE || i instanceof ISTORE) {
                    locals.put(((LocalVariableInstruction) i).getIndex(), pop(stack));
                } else if (i instanceof InvokeInstruction) {
                    InvokeInstruction v = (InvokeInstruction) i;
                    Integer id = b.matched.get(h.getPosition());
                    if (id == null) throw fail("CALLSITE_UNRESOLVED");
                    Type[] types = v.getArgumentTypes(b.cp);
                    Object[] args = new Object[types.length];
                    for (int n = types.length - 1; n >= 0; n--) {
                        if (types[n].getSize() != 1) throw fail("OPERATION_UNSUPPORTED");
                        args[n] = pop(stack);
                    }
                    Object recv = i instanceof INVOKESTATIC ? UNKNOWN : pop(stack);
                    String cls = v.getClassName(b.cp), name = v.getMethodName(b.cp);
                    String ret = v.getReturnType(b.cp).toString();
                    if (builder(cls) && recv instanceof Builder) {
                        Builder x = (Builder) recv;
                        if (!cls.equals(x.type)) throw fail("OBJECT_UNRESOLVED");
                        sources.add(id);
                        if (name.equals("<init>") && !x.initialized) {
                            x.initialized = true;
                            if (args.length == 0) x.value = "";
                            else if (args.length == 1 && "java.lang.String".equals(types[0].toString()))
                                x.value = args[0] instanceof String ? (String) args[0] : null;
                            else throw fail("OPERATION_UNSUPPORTED");
                        } else if (!x.initialized) throw fail("OBJECT_UNRESOLVED");
                        else if (name.equals("append") && args.length == 1 && builder(ret)) {
                            String a = null;
                            String t = types[0].toString();
                            if (t.equals("java.lang.String") && args[0] instanceof String) a = (String) args[0];
                            else if (t.equals("int") && args[0] instanceof Number)
                                a = String.valueOf(((Number) args[0]).intValue());
                            else if (t.equals("char") && args[0] instanceof Number)
                                a = String.valueOf((char) ((Number) args[0]).intValue());
                            x.value = x.value == null || a == null ? null : x.value + a;
                            if (x.value != null && x.value.length() > 65536) throw fail("LIMIT");
                            stack.add(x);
                        } else if (name.equals("setLength") && args.length == 1 && args[0] instanceof Number && ((Number) args[0]).intValue() == 0) {
                            x.value = "";
                        } else if (name.equals("toString") && args.length == 0) {
                            if (id == target.getCallId()) {
                                if (x.value == null) throw fail("DYNAMIC_ARGUMENT");
                                return x.value;
                            }
                            stack.add(x.value == null ? UNKNOWN : x.value);
                        } else throw fail("OPERATION_UNSUPPORTED");
                    } else {
                        if (recv instanceof Builder) throw fail("ESCAPE_UNRESOLVED");
                        for (Object a : args) if (a instanceof Builder) throw fail("ESCAPE_UNRESOLVED");
                        if (!ret.equals("void")) {
                            if (v.getReturnType(b.cp).getSize() != 1) throw fail("OPERATION_UNSUPPORTED");
                            stack.add(UNKNOWN);
                        }
                    }
                } else throw fail("OPERATION_UNSUPPORTED:" + i.getName());
            }
            throw fail("TARGET_UNRESOLVED");
        }
    }

    private static final class Builder {
        final String type;
        String value;
        boolean initialized;

        Builder(String t) {
            type = t;
        }
    }
}
