package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import org.apache.bcel.generic.*;

import java.util.*;
import java.util.function.IntFunction;

/**
 * Bounded forward-path interpretation; unsupported instructions fail closed.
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

    public Set<String> resolve(WriteDbData4MethodCall target, IntFunction<String> parameter, Set<Integer> sources) throws Exception {
        try (JdbcBytecodeReader.Body b = reader.read(target)) {
            if (b.method.getCode().getExceptionTable().length != 0) throw fail("CONTROL_FLOW_UNRESOLVED");
            InstructionHandle[] hs = b.il.getInstructionHandles();
            if (hs.length > 1000) throw fail("LIMIT");
            int conditionals = 0;
            for (InstructionHandle h : hs)
                if (h.getInstruction() instanceof BranchInstruction) {
                    BranchInstruction br = (BranchInstruction) h.getInstruction();
                    if (br instanceof IfInstruction && ++conditionals > 6) throw fail("CONTROL_FLOW_UNRESOLVED");
                    if (!(br instanceof IfInstruction || br instanceof GotoInstruction) || br.getTarget().getPosition() <= h.getPosition())
                        throw fail("CONTROL_FLOW_UNRESOLVED");
                }
            // Replay each forward path from entry: mutable objects never cross paths.
            Deque<List<Boolean>> pending = new ArrayDeque<>();
            pending.add(Collections.emptyList());
            Set<String> values = new LinkedHashSet<>();
            int runs = 0, steps = 0;
            Map<Integer, String> parameters = new HashMap<>();
            while (!pending.isEmpty()) {
                if (++runs > 127) throw fail("LIMIT");
                List<Boolean> choices = pending.removeFirst();
                int choice = 0;
                boolean fork = false, reached = false;
                List<Object> stack = new ArrayList<>();
                Map<Integer, Object> locals = new HashMap<>();
                int slot = b.method.isStatic() ? 0 : 1, seq = 0;
                for (Type t : b.method.getArgumentTypes()) {
                    seq++;
                    if ("java.lang.String".equals(t.toString())) {
                        if (!parameters.containsKey(seq)) parameters.put(seq, parameter.apply(seq));
                        String v = parameters.get(seq);
                        locals.put(slot, v == null ? UNKNOWN : v);
                    } else locals.put(slot, UNKNOWN);
                    slot += t.getSize();
                }
                for (InstructionHandle h = b.il.getStart(); h != null; ) {
                    if (++steps > 64000) throw fail("LIMIT");
                    Instruction i = h.getInstruction();
                    InstructionHandle next = h.getNext();
                    if (i instanceof IfInstruction) {
                        if (!(i instanceof IFEQ || i instanceof IFNE || i instanceof IFNULL || i instanceof IFNONNULL)) throw fail("CONTROL_FLOW_UNRESOLVED");
                        Object condition = pop(stack);
                        if ((i instanceof IFNULL || i instanceof IFNONNULL) && condition != UNKNOWN) {
                            boolean isNull = condition == null;
                            h = (isNull == (i instanceof IFNULL)) ? ((IfInstruction) i).getTarget() : next;
                            continue;
                        }
                        if (condition instanceof Number) {
                            boolean zero = ((Number) condition).intValue() == 0;
                            h = (zero == (i instanceof IFEQ)) ? ((IfInstruction) i).getTarget() : next;
                            continue;
                        }
                        if (condition != UNKNOWN) throw fail("CONTROL_FLOW_UNRESOLVED");
                        if (choice == choices.size()) {
                            if (pending.size() + runs >= 127) throw fail("LIMIT");
                            List<Boolean> a = new ArrayList<>(choices), c = new ArrayList<>(choices);
                            a.add(false);
                            c.add(true);
                            pending.add(a);
                            pending.add(c);
                            fork = true;
                            break;
                        }
                        if (choices.get(choice++)) next = ((IfInstruction) i).getTarget();
                    } else if (i instanceof GotoInstruction) {
                        next = ((GotoInstruction) i).getTarget();
                    } else if (i instanceof ReturnInstruction) {
                        break;
                    } else if (i instanceof NEW) {
                        String t = ((NEW) i).getLoadClassType(b.cp).getClassName();
                        if (!builder(t)) throw fail("OPERATION_UNSUPPORTED");
                        stack.add(new Builder(t));
                    } else if (i instanceof DUP) {
                        stack.add(stack.get(stack.size() - 1));
                    } else if (i instanceof POP) {
                        pop(stack);
                    } else if (i instanceof ACONST_NULL) {
                        stack.add(null);
                    } else if (i instanceof LDC) {
                        stack.add(((LDC) i).getValue(b.cp));
                    } else if (i instanceof ConstantPushInstruction) {
                        stack.add(((ConstantPushInstruction) i).getValue());
                    } else if (i instanceof ALOAD || i instanceof ILOAD) {
                        stack.add(locals.getOrDefault(((LocalVariableInstruction) i).getIndex(), UNKNOWN));
                    } else if (i instanceof ASTORE || i instanceof ISTORE) {
                        locals.put(((LocalVariableInstruction) i).getIndex(), pop(stack));
                    } else if (i instanceof GETFIELD) {
                        GETFIELD field = (GETFIELD) i;
                        Object receiver = pop(stack);
                        // Preserve stack shape without inventing a field value or builder alias.
                        if (receiver == null || receiver instanceof Builder || field.getFieldType(b.cp).getSize() != 1)
                            throw fail("FIELD_UNRESOLVED:offset=" + h.getPosition());
                        stack.add(UNKNOWN);
                    } else if (i instanceof InvokeInstruction) {
                        InvokeInstruction v = (InvokeInstruction) i;
                        Integer id = b.matched.get(h.getPosition());
                        if (id == null) throw fail("CALLSITE_UNRESOLVED:offset=" + h.getPosition());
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
                                    values.add(x.value);
                                    if (values.size() > 64) throw fail("LIMIT");
                                    reached = true;
                                    break;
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
                    h = next;
                }
                // Paths ending normally before the target do not execute that call.
                if (!fork && !reached && choice != choices.size()) throw fail("CONTROL_FLOW_UNRESOLVED");
            }
            if (values.isEmpty()) throw fail("TARGET_UNRESOLVED");
            return values;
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
