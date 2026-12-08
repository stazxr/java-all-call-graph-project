package com.github.adrninistrator.jacgserver.lineage.resource;

import com.adrninistrator.jacg.dto.annotation.BaseAnnotationAttribute;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;
import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class FeignMethodReferenceTest {
    private static final String OWNER = "demo.Client";
    private static final String CALLER = "demo.Service:run()";
    @Test public void helperDoesNotProduceFeignEvidence() {
        AnnotationHandler annotations = mock(AnnotationHandler.class);
        MethodCallHandler calls = mock(MethodCallHandler.class);
        FeignDetector detector = new FeignDetector(new FeignAnnotationReader(annotations, calls));
        ResourceCall helper = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, CALLER,
                OWNER + ":getClass()", 1, 10, Collections.singletonList(1));
        assertFalse(detector.matches(helper));
        assertTrue(detector.detect(helper).isEmpty());
        verifyNoInteractions(annotations, calls);
    }
    @Test public void actualInterfaceMethodStillMatches() {
        AnnotationHandler annotations = mock(AnnotationHandler.class);
        MethodCallHandler calls = mock(MethodCallHandler.class);
        String method = OWNER + ":getToken(java.lang.String)";
        WriteDbData4MethodCall nativeCall = mock(WriteDbData4MethodCall.class);
        when(nativeCall.getEnabled()).thenReturn(1);
        when(nativeCall.getCallerFullMethod()).thenReturn(CALLER);
        when(nativeCall.getCalleeFullMethod()).thenReturn(method);
        when(calls.queryMethodCallByCallId(2)).thenReturn(nativeCall);
        Map<String, Map<String, BaseAnnotationAttribute>> client = new HashMap<>();
        client.put(FeignDetector.FEIGN, Collections.emptyMap());
        when(annotations.queryAnnotationMap4Class(OWNER)).thenReturn(client);
        FeignDetector detector = new FeignDetector(new FeignAnnotationReader(annotations, calls));
        ResourceCall real = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, CALLER,
                method, 2, 10, Collections.singletonList(2));
        assertTrue(detector.matches(real));
    }
}
