package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallInfoHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.adrninistrator.javacg2.handler.MethodCodeInstructionHandler;

import org.apache.bcel.classfile.*;
import org.apache.bcel.generic.*;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.jar.*;
import java.util.stream.Collectors;

public final class JdbcBytecodeReader {
    private final Path jarPath;
    private final MethodInfoHandler mh;
    private final MethodCallHandler ch;
    private final MethodCallInfoHandler ih;

    public JdbcBytecodeReader(Path p, MethodInfoHandler m, MethodCallHandler c, MethodCallInfoHandler i) {
        jarPath = p;
        mh = m;
        ch = c;
        ih = i;
    }

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private static String signature(String cls, String name, Type[] args) {
        return cls + ":" + name + "(" + Arrays.stream(args).map(Type::toString).collect(Collectors.joining(",")) + ")";
    }

    private static String md5(String text) throws Exception {
        StringBuilder b = new StringBuilder();
        for (byte x : MessageDigest.getInstance("MD5").digest(text.getBytes(StandardCharsets.UTF_8)))
            b.append(String.format("%02x", x & 255));
        return b.toString();
    }

    // Search the executable archive and its standard nested dependency archives.
    // Keep ambiguity checks across all locations, not just within one archive.
    static JavaClass load(JarFile jar, String cls) throws Exception {
        String path = cls.replace('.', '/') + ".class";
        List<String> locations = new ArrayList<>();
        JavaClass found = null;
        Enumeration<JarEntry> entries = jar.entries();
        while (entries.hasMoreElements()) {
            JarEntry entry = entries.nextElement();
            if (entry.isDirectory()) continue;
            String name = entry.getName();
            if (name.equals(path) || name.equals("BOOT-INF/classes/" + path)
                    || name.equals("WEB-INF/classes/" + path)) {
                locations.add(name);
                if (found == null) {
                    try (java.io.InputStream in = jar.getInputStream(entry)) {
                        found = new ClassParser(in, name).parse();
                    }
                }
            } else if ((name.startsWith("BOOT-INF/lib/") || name.startsWith("WEB-INF/lib/"))
                    && name.endsWith(".jar")) {
                try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(jar.getInputStream(entry))) {
                    java.util.zip.ZipEntry nested;
                    while ((nested = in.getNextEntry()) != null) {
                        if (!nested.isDirectory() && path.equals(nested.getName())) {
                            String location = name + "!/" + path;
                            locations.add(location);
                            if (found == null) {
                                // ClassParser may buffer the stream; isolate the class entry.
                                java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
                                byte[] buffer = new byte[8192];
                                int count;
                                while ((count = in.read(buffer)) != -1) bytes.write(buffer, 0, count);
                                found = new ClassParser(new java.io.ByteArrayInputStream(bytes.toByteArray()), location).parse();
                            }
                        }
                        in.closeEntry();
                    }
                }
            }
        }
        if (locations.size() != 1)
            throw new IllegalStateException("Expected one class entry: " + cls + ", found " + locations.size() + "; locations=" + locations);
        if (!cls.equals(found.getClassName()))
            throw new IllegalStateException("Class name mismatch: " + cls + " != " + found.getClassName());
        return found;
    }

    Body read(WriteDbData4MethodCall target) throws Exception {
        String cls = target.getCallerFullMethod().split(":", 2)[0];
        List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod(cls, target.getCallerMethodName());
        List<WriteDbData4MethodInfo> selected = rows.stream().filter(r -> r.getMethodHash().equals(target.getCallerMethodHash())).collect(Collectors.toList());
        if (selected.size() != 1) throw new IllegalStateException("BUILDER_METHOD_UNRESOLVED");
        WriteDbData4MethodInfo row = selected.get(0);
        JavaClass jc;
        try (JarFile jar = new JarFile(jarPath.toFile())) {
            jc = load(jar, cls);
        }
        List<Method> ms = Arrays.stream(jc.getMethods()).filter(m -> signature(cls, m.getName(), m.getArgumentTypes()).equals(row.getFullMethod()) && m.getReturnType().toString().equals(row.getReturnType())).collect(Collectors.toList());
        if (ms.size() != 1) throw new IllegalStateException("BUILDER_METHOD_UNRESOLVED");
        Method method = ms.get(0);
        boolean hashMatch = md5(MethodCodeInstructionHandler.getMethodCodeStr(method)).equals(row.getMethodInstructionsHash());
        if (!hashMatch) throw new IllegalStateException("BUILDER_HASH_MISMATCH");
        List<WriteDbData4MethodCall> calls = ch.queryMethodCallByCallerHash(row.getMethodHash());
        ConstantPoolGen cp = new ConstantPoolGen(jc.getConstantPool());
        InstructionList il = new InstructionList(method.getCode().getCode());
        try {
            List<JdbcCallSiteMatcher.Site> sites = new ArrayList<>();
            List<Map<String, Object>> invokes = new ArrayList<>();
            List<Object> instructions = new ArrayList<>();
            LineNumberTable lines = method.getLineNumberTable();
            for (InstructionHandle h : il.getInstructionHandles()) {
                Instruction ins = h.getInstruction();
                int pos = h.getPosition();
                int line = lines == null ? -1 : lines.getSourceLine(pos);
                Map<String, Object> item = map("offset", pos, "line", line, "opcode", ins.getName(), "detail", ins.toString(jc.getConstantPool()));
                instructions.add(item);
                if (ins instanceof BranchInstruction) {
                    BranchInstruction b = (BranchInstruction) ins;
                    List<Integer> targets = new ArrayList<>();
                    targets.add(b.getTarget().getPosition());
                    if (b instanceof Select)
                        for (InstructionHandle t : ((Select) b).getTargets()) targets.add(t.getPosition());
                    item.put("targets", targets);
                    item.put("backwardOrSelf", targets.stream().anyMatch(t -> t <= pos));
                }
                if (ins instanceof InvokeInstruction) {
                    InvokeInstruction v = (InvokeInstruction) ins;
                    Map<String, Object> invoke = map("offset", pos, "line", line, "opcode", ins.getName());
                    invokes.add(invoke);
                    if (ins instanceof INVOKEDYNAMIC) {
                        invoke.put("status", "INVOKEDYNAMIC_NOT_MATCHED");
                        continue;
                    }
                    String sig = signature(v.getClassName(cp), v.getMethodName(cp), v.getArgumentTypes(cp));
                    String ret = v.getReturnType(cp).toString();
                    invoke.put("calleeFullMethod", sig);
                    invoke.put("returnType", ret);
                    List<Integer> candidates = new ArrayList<>();
                    for (WriteDbData4MethodCall c : calls)
                        if (c.getEnabled() == 1 && line > 0 && c.getCallerLineNumber() == line && sig.equals(c.getCalleeFullMethod()) && ret.equals(c.getRawReturnType()))
                            candidates.add(c.getCallId());
                    invoke.put("candidateCallIds", new ArrayList<>(candidates));
                    String evidence = "SIGNATURE_LINE";
                    if (candidates.size() > 1 && v.getArgumentTypes(cp).length == 1 && "java.lang.String".equals(v.getArgumentTypes(cp)[0].toString()) && h.getPrev() != null) {
                        Instruction prev = h.getPrev().getInstruction();
                        String kind = null, value = null;
                        boolean straight = true;
                        for (InstructionHandle q : il.getInstructionHandles())
                            if (q.getInstruction() instanceof BranchInstruction) {
                                straight = false;
                                break;
                            }
                        if (prev instanceof LDC && ((LDC) prev).getValue(cp) instanceof String) {
                            kind = "v";
                            value = (String) ((LDC) prev).getValue(cp);
                        }
                        if (straight && method.getCode().getExceptionTable().length == 0 && prev instanceof ALOAD) {
                            int slot = ((ALOAD) prev).getIndex(), next = method.isStatic() ? 0 : 1, seq = 0;
                            for (Type t : method.getArgumentTypes()) {
                                seq++;
                                if (next == slot && "java.lang.String".equals(t.toString())) {
                                    kind = "mas";
                                    value = String.valueOf(seq);
                                    break;
                                }
                                next += t.getSize();
                            }
                            for (InstructionHandle q = il.getStart(); q != h; q = q.getNext())
                                if (q.getInstruction() instanceof StoreInstruction) {
                                    StoreInstruction st = (StoreInstruction) q.getInstruction();
                                    if (st.getIndex() == slot || (st.getType(cp).getSize() == 2 && st.getIndex() + 1 == slot)) {
                                        kind = null;
                                        break;
                                    }
                                }
                        }
                        if (kind != null) {
                            List<Integer> filtered = new ArrayList<>();
                            for (Integer id : candidates) {
                                boolean exact = false, other = false;
                                for (com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCallInfo r : ih.queryMethodCallInfo(id))
                                    if (r.getObjArgsSeq() == 1 && !"nov".equals(r.getType())) {
                                        if (kind.equals(r.getType()) && value.equals(r.getTheValue()) && r.getArrayFlag() == 0 && (!"v".equals(kind) || "java.lang.String".equals(r.getValueType())))
                                            exact = true;
                                        else other = true;
                                    }
                                if (exact && !other) filtered.add(id);
                            }
                            // No positive evidence: retain ambiguity, not a guessed mapping.
                            if (!filtered.isEmpty()) {
                                candidates = filtered;
                                evidence = "DIRECT_" + kind;
                            }
                        }
                    }
                    invoke.put("refinedCallIds", candidates);
                    invoke.put("evidence", evidence);
                    sites.add(new JdbcCallSiteMatcher.Site(pos, candidates, evidence));
                }
            }
            Map<Integer, Integer> matched = JdbcCallSiteMatcher.match(hashMatch, sites);
            if (!matched.containsValue(target.getCallId()))
                throw new IllegalStateException("BUILDER_CALLSITE_UNRESOLVED: target=" + target.getCallId() + "; invokes=" + invokes);
            return new Body(method, cp, il, matched);
        } catch (Exception | LinkageError e) {
            il.dispose();
            throw e;
        }
    }

    public static final class Body implements AutoCloseable {
        final Method method;
        final ConstantPoolGen cp;
        final InstructionList il;
        final Map<Integer, Integer> matched;

        Body(Method m, ConstantPoolGen c, InstructionList l, Map<Integer, Integer> a) {
            method = m;
            cp = c;
            il = l;
            matched = a;
        }

        public void close() {
            il.dispose();
        }
    }
}
