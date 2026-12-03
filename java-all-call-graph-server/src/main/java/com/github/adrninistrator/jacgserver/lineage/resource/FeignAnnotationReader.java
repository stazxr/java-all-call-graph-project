package com.github.adrninistrator.jacgserver.lineage.resource;

import java.util.*;

import com.adrninistrator.jacg.dto.annotation.BaseAnnotationAttribute;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;

/**
 * Handlers owned and closed by caller; one reader per analysis task.
 */
public final class FeignAnnotationReader {
    private final AnnotationHandler annotations;
    private final MethodCallHandler calls;
    private final Map<Integer, WriteDbData4MethodCall> callCache = new HashMap<>();
    private final Map<String, Map<String, Map<String, BaseAnnotationAttribute>>> classes = new HashMap<>(), methods = new HashMap<>();

    public FeignAnnotationReader(AnnotationHandler a, MethodCallHandler c) {
        annotations = Objects.requireNonNull(a);
        calls = Objects.requireNonNull(c);
    }

    private WriteDbData4MethodCall nativeCall(ResourceCall c) {
        WriteDbData4MethodCall n = callCache.computeIfAbsent(c.callId, calls::queryMethodCallByCallId);
        if (n == null || n.getEnabled() != 1 || !c.callerMethod.equals(n.getCallerFullMethod()) || !c.calleeMethod.equals(n.getCalleeFullMethod()))
            throw new IllegalStateException("Call mismatch: " + c.callId);
        return n;
    }

    public Map<String, Map<String, BaseAnnotationAttribute>> client(ResourceCall c) {
        String m = nativeCall(c).getCalleeFullMethod();
        return classes.computeIfAbsent(m.substring(0, m.indexOf(':')), k -> Objects.requireNonNull(annotations.queryAnnotationMap4Class(k)));
    }

    public Map<String, Map<String, BaseAnnotationAttribute>> method(ResourceCall c) {
        WriteDbData4MethodCall n = nativeCall(c);
        String m = n.getCalleeFullMethod(), r = n.getRawReturnType();
        return methods.computeIfAbsent(m + "\n" + r, k -> Objects.requireNonNull(annotations.queryAnnotationMap4MethodWithReturnType(m, r)));
    }
}
