package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.conf.ConfigureWrapper;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallInfoHandler;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodInfo;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.adrninistrator.javacg2.handler.MethodCodeInstructionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.bcel.classfile.*;
import org.apache.bcel.generic.*;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.jar.*;
import java.util.stream.Collectors;

public class JdbcCallSiteAcceptanceTest {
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

    private static JavaClass load(JarFile jar, String cls) throws Exception {
        String path = cls.replace('.', '/') + ".class";
        List<JarEntry> matches = Collections.list(jar.entries()).stream().filter(e -> e.getName().equals(path) || e.getName().equals("BOOT-INF/classes/" + path) || e.getName().equals("WEB-INF/classes/" + path)).collect(Collectors.toList());
        if (matches.size() != 1)
            throw new IllegalStateException("Expected one class entry: " + cls + ", found " + matches.size());
        try (java.io.InputStream in = jar.getInputStream(matches.get(0))) {
            return new ClassParser(in, matches.get(0).getName()).parse();
        }
    }

    @Test
    public void acceptance() throws Exception {
        String dir = System.getProperty("lineage.jdbc.jacgDir");
        String jarPath = System.getProperty("lineage.jdbc.demoJar");
        if (dir == null || !Files.isDirectory(Paths.get(dir)))
            throw new IllegalArgumentException("Set lineage.jdbc.jacgDir");
        if (jarPath == null || !Files.isRegularFile(Paths.get(jarPath)))
            throw new IllegalArgumentException("Set lineage.jdbc.demoJar");
        Path out = Paths.get(System.getProperty("lineage.jdbc.callsite.result", "target/jdbc-callsite-acceptance.json"));
        List<Object> methods = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        Map<String, Object> report = map("jacgDirectory", dir, "demoJar", jarPath, "methods", methods, "failures", failures, "bcelLocation", String.valueOf(ClassParser.class.getProtectionDomain().getCodeSource()), "javacg2Location", String.valueOf(MethodCodeInstructionHandler.class.getProtectionDomain().getCodeSource()));
        try (JarFile jar = new JarFile(jarPath);
             MethodInfoHandler mh = new MethodInfoHandler(new ConfigureWrapper(false, dir));
             MethodCallHandler ch = new MethodCallHandler(new ConfigureWrapper(false, dir));
             MethodCallInfoHandler ih = new MethodCallInfoHandler(new ConfigureWrapper(false, dir))) {
            for (String cls : Arrays.asList("demo.lineage.JdbcBuilderProbeService", "demo.lineage.JdbcProbeService")) {
                List<String> names = new ArrayList<>();
                if (cls.endsWith("JdbcBuilderProbeService")) {
                    for (int i = 1; i <= 18; i++) names.add(String.format("b%02d", i));
                    names.addAll(Arrays.asList("appendSuffix", "build", "executeSql"));
                } else names.addAll(Arrays.asList("p05", "p06"));
                for (String name : names) {
                    Map<String, Object> result = map("className", cls, "methodName", name);
                    methods.add(result);
                    try {
                        JavaClass jc = load(jar, cls);
                        List<WriteDbData4MethodInfo> rows = mh.queryMethodInfoByClassMethod(cls, name);
                        if (rows == null || rows.size() != 1)
                            throw new IllegalStateException("Missing/ambiguous JACG method");
                        WriteDbData4MethodInfo row = rows.get(0);
                        result.put("method", row);
                        List<Method> ms = Arrays.stream(jc.getMethods()).filter(m -> signature(cls, m.getName(), m.getArgumentTypes()).equals(row.getFullMethod()) && m.getReturnType().toString().equals(row.getReturnType())).collect(Collectors.toList());
                        if (ms.size() != 1) throw new IllegalStateException("Missing/ambiguous bytecode method");
                        Method method = ms.get(0);
                        String nativeCode = MethodCodeInstructionHandler.getMethodCodeStr(method);
                        String hash = md5(nativeCode);
                        boolean hashMatch = hash.equals(row.getMethodInstructionsHash());
                        result.put("nativeCode", nativeCode);
                        result.put("computedInstructionsHash", hash);
                        result.put("hashMatch", hashMatch);
                        if (!hashMatch) failures.add(cls + ":" + name + ": instruction hash mismatch");
                        List<WriteDbData4MethodCall> calls = ch.queryMethodCallByCallerHash(row.getMethodHash());
                        if (calls == null) calls = Collections.emptyList();
                        calls = new ArrayList<>(calls);
                        calls.sort(Comparator.comparingInt(WriteDbData4MethodCall::getCallId));
                        List<Object> outgoing = new ArrayList<>();
                        for (WriteDbData4MethodCall c : calls)
                            outgoing.add(map("call", c, "rawInfo", ih.queryMethodCallInfo(c.getCallId())));
                        result.put("outgoing", outgoing);
                        ConstantPoolGen cp = new ConstantPoolGen(jc.getConstantPool());
                        InstructionList il = new InstructionList(method.getCode().getCode());
                        List<JdbcCallSiteMatcher.Site> sites = new ArrayList<>();
                        List<Map<String, Object>> invokes = new ArrayList<>();
                        List<Object> instructions = new ArrayList<>();
                        result.put("instructions", instructions);
                        result.put("invokes", invokes);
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
                                if (candidates.size() > 1 && v.getArgumentTypes(cp).length == 1 && "java.lang.String".equals(v.getArgumentTypes(cp)[0].toString()) && h.getPrev() != null && method.getCode().getExceptionTable().length == 0) {
                                    Instruction prev = h.getPrev().getInstruction();
                                    String kind = null, value = null;
                                    boolean straight = true;
                                    for (InstructionHandle q : il.getInstructionHandles())
                                        if (q.getInstruction() instanceof BranchInstruction) {
                                            straight = false;
                                            break;
                                        }
                                    if (straight && prev instanceof LDC && ((LDC) prev).getValue(cp) instanceof String) {
                                        kind = "v";
                                        value = (String) ((LDC) prev).getValue(cp);
                                    }
                                    if (straight && prev instanceof ALOAD) {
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
                        result.put("matchedOffsets", matched);
                        for (Map<String, Object> v : invokes) {
                            int pos = (Integer) v.get("offset");
                            if (matched.containsKey(pos)) {
                                v.put("status", "MATCHED");
                                v.put("callId", matched.get(pos));
                            } else if (v.containsKey("refinedCallIds"))
                                v.put("status", !hashMatch ? "HASH_MISMATCH" : ((List<?>) v.get("refinedCallIds")).isEmpty() ? "NO_CANDIDATE" : "AMBIGUOUS");
                        }
                        if (matched.size() != invokes.size() || matched.size() != calls.size())
                            failures.add(cls + ":" + name + ": incomplete mapping");
                        // Independent fixture expectations for the eight previously ambiguous sites.
                        int[][] expected = name.equals("b01") ? new int[][]{{10, 248}, {15, 249}} : name.equals("b05") ? new int[][]{{6, 264}, {16, 265}} : name.equals("b16") ? new int[][]{{10, 317}, {14, 318}} : name.equals("p05") ? new int[][]{{10, 354}, {14, 355}} : new int[0][];
                        for (int[] pair : expected)
                            if (!Objects.equals(matched.get(pair[0]), pair[1]))
                                failures.add(name + ": expected offset " + pair[0] + " -> " + pair[1]);
                        List<Object> handlers = new ArrayList<>();
                        for (CodeException e : method.getCode().getExceptionTable())
                            handlers.add(map("start", e.getStartPC(), "endExclusive", e.getEndPC(), "handler", e.getHandlerPC(), "catchTypeIndex", e.getCatchType()));
                        result.put("exceptionHandlers", handlers);
                        il.dispose();
                    } catch (Exception | LinkageError e) {
                        result.put("error", e.toString());
                        failures.add(cls + ":" + name + ": " + e);
                    }
                }
            }
        } catch (Exception | LinkageError e) {
            failures.add(e.toString());
        }
        report.put("methodCount", methods.size());
        Files.createDirectories(out.toAbsolutePath().getParent());
        new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(out.toFile(), report);
        System.out.println("JDBC BYTECODE PROBE: " + out.toAbsolutePath() + ", failures=" + failures);
        if (methods.size() != 23 || !failures.isEmpty()) throw new AssertionError("Probe incomplete: " + failures);
    }
}
