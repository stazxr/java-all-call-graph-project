package com.github.adrninistrator.jacgserver.lineage.resource;

import com.adrninistrator.jacg.dto.writedb.*;
import com.adrninistrator.jacg.handler.method.MethodArgReturnHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallInfoHandler;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResourceArgumentMetadataTest {
    private static final String OWNER = "org.springframework.data.redis.core.ValueOperations";
    private static final String METHOD = OWNER + ":set(java.lang.Object,java.lang.Object)";
    private final MethodCallHandler calls = mock(MethodCallHandler.class);
    private final MethodCallInfoHandler info = mock(MethodCallInfoHandler.class);
    private final MethodArgReturnHandler returns = mock(MethodArgReturnHandler.class);
    private final ResourceArgumentResolver resolver = new ResourceArgumentResolver(calls, info, returns);

    private WriteDbData4MethodCallInfo row(int position, int seq, String type, String valueType, String value) {
        WriteDbData4MethodCallInfo row = mock(WriteDbData4MethodCallInfo.class);
        when(row.getObjArgsSeq()).thenReturn(position);
        when(row.getSeq()).thenReturn(seq);
        when(row.getType()).thenReturn(type);
        when(row.getValueType()).thenReturn(valueType);
        when(row.getTheValue()).thenReturn(value);
        return row;
    }
    private WriteDbData4MethodCall call(int id, String caller, String callee) {
        WriteDbData4MethodCall c = mock(WriteDbData4MethodCall.class);
        when(c.getCallId()).thenReturn(id);
        when(c.getEnabled()).thenReturn(1);
        when(c.getCallerMethodHash()).thenReturn(caller);
        when(c.getCalleeMethodHash()).thenReturn(callee);
        when(calls.queryMethodCallByCallId(id)).thenReturn(c);
        return c;
    }
    private ResourceArgumentResolver.Resolution resolve(WriteDbData4MethodCallInfo... rows) {
        call(383, "root", "service");
        call(1470, "service", "redis");
        when(info.queryMethodCallInfo(1470)).thenReturn(Arrays.asList(rows));
        return resolver.resolve("root", Arrays.asList(383,1470), 1);
    }
    private WriteDbData4MethodCallInfo type(int seq) { return row(1,seq,"t","","java.lang.String"); }
    private WriteDbData4MethodCallInfo value(int seq, String value) { return row(1,seq,"v","java.lang.String",value); }
    private ResourceEvidence evidence(ResourceArgumentResolver.Resolution r) {
        ResourceRule rule = new ResourceRule("redis-ValueOperations-set", ResourceType.REDIS, OWNER, "set", METHOD, "WRITE", 1);
        ResourceCall c = new ResourceCall(ResourceCall.Direction.DOWNSTREAM,"demo.lineage.service.RedisScenarioService:stringReadWrite(demo.lineage.interfaces.enterprise.RedisBo)",METHOD,1470,106,Arrays.asList(383,1470));
        return new RuleResourceDetector(ResourceType.REDIS,Collections.singletonList(rule),(a,b)->r).detect(c).get(0);
    }
    @Test void actualRedisRows() {
        ResourceArgumentResolver.Resolution r = resolve(row(0,0,"mcrci","","1468"),type(0),value(0,"redis:string"),row(2,0,"t","","java.lang.String"),row(2,0,"mcrci","","1469"));
        assertEquals(Collections.singleton("redis:string"),r.values);
        assertTrue(r.warnings.isEmpty());
        assertEquals(ResourceEvidence.ResolveStatus.RESOLVED,evidence(r).resourceResolveStatus);
        assertEquals("redis:string",evidence(r).resourceName);
    }
    @Test void reversedRows() { assertTrue(resolve(value(0,"redis:string"),type(0)).warnings.isEmpty()); }
    @Test void typeOnly() { assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,evidence(resolve(type(0))).resourceResolveStatus); }
    @Test void unknownCandidate() {
        ResourceArgumentResolver.Resolution r=resolve(type(0),value(0,"redis:string"),type(1));
        assertFalse(r.warnings.isEmpty());
        assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,evidence(r).resourceResolveStatus);
    }
    @Test void unsupportedSource() { assertTrue(resolve(type(0),row(1,0,"unknown","","x")).warnings.contains("UNSUPPORTED_ARG_TYPE:unknown")); }
    @Test void multipleValues() {
        ResourceArgumentResolver.Resolution r=resolve(type(0),value(0,"a"),type(1),value(1,"b"));
        assertEquals(new LinkedHashSet<>(Arrays.asList("a","b")),r.values);
        assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,evidence(r).resourceResolveStatus);
    }
    @Test void argumentForwarding() {
        List<WriteDbData4MethodCallInfo> forwardedRows = Arrays.asList(type(0),value(0,"redis:forward"));
        when(info.queryMethodCallInfo(383)).thenReturn(forwardedRows);
        ResourceArgumentResolver.Resolution r=resolve(type(0),row(1,0,"mas","","1"));
        assertEquals(Collections.singleton("redis:forward"),r.values);
        assertTrue(r.warnings.isEmpty());
    }
    @Test void constantReturn() {
        call(1468,"service","constant");
        WriteDbData4MethodReturnConstValue v=mock(WriteDbData4MethodReturnConstValue.class);
        when(v.getConstType()).thenReturn("java.lang.String");
        when(v.getConstValue()).thenReturn("redis:return");
        when(returns.queryMethodReturnConstValue("constant")).thenReturn(Collections.singletonList(v));
        ResourceArgumentResolver.Resolution r=resolve(type(0),row(1,0,"mcrci","","1468"));
        assertEquals(Collections.singleton("redis:return"),r.values);
        assertTrue(r.warnings.isEmpty());
    }
    @Test void boundReceiver() {
        call(1493,"root","redis");
        WriteDbData4MethodCall factory = call(1491,"root","factory");
        when(factory.getCalleeFullMethod()).thenReturn("org.springframework.data.redis.core.StringRedisTemplate:boundValueOps(java.lang.Object)");
        List<WriteDbData4MethodCallInfo> receiverRows = Arrays.asList(row(0,0,"nov","","ops"),row(0,0,"mcrci","","1491"),value(0,"not-a-key"));
        when(info.queryMethodCallInfo(1493)).thenReturn(receiverRows);
        List<WriteDbData4MethodCallInfo> factoryRows = Collections.singletonList(value(0,"redis:bound"));
        when(info.queryMethodCallInfo(1491)).thenReturn(factoryRows);
        ResourceArgumentResolver.Resolution r = resolver.resolve("root",Collections.singletonList(1493),0);
        assertEquals(Collections.singleton("redis:bound"),r.values);
        assertTrue(r.warnings.isEmpty());
    }
    @Test void dynamicGetter() {
        WriteDbData4MethodCall getter = call(1474,"service","getter");
        when(getter.getCalleeFullMethod()).thenReturn("demo.lineage.interfaces.enterprise.RedisBo:getKey()");
        ResourceArgumentResolver.Resolution r = resolve(type(0),row(1,0,"mcrci","","1474"));
        assertTrue(r.values.isEmpty());
        assertEquals(ResourceEvidence.ResolveStatus.PARTIAL,evidence(r).resourceResolveStatus);
    }
    @Test void batchKeyNotExpanded() {
        for (String method : Arrays.asList("multiGet", "multiSet")) {
            String signature = OWNER + ":" + method + (method.equals("multiGet") ? "(java.util.Collection)" : "(java.util.Map)");
            ResourceRule rule = new ResourceRule("batch", ResourceType.REDIS, OWNER, method, signature, "CUSTOM", 1);
            ResourceCall c = new ResourceCall(ResourceCall.Direction.DOWNSTREAM, "caller", signature, 1414, 45, Collections.singletonList(1414));
            List<ResourceEvidence> result = new RuleResourceDetector(ResourceType.REDIS, Collections.singletonList(rule), (a,b) -> { throw new AssertionError("Batch must not expand"); }).detect(c);
            assertEquals(1, result.size());
            assertEquals(ResourceEvidence.ResolveStatus.PARTIAL, result.get(0).resourceResolveStatus);
            assertNull(result.get(0).resourceName);
            assertEquals("CUSTOM", result.get(0).operation);
            assertTrue(result.get(0).warnings.contains("BATCH_KEY_NOT_EXPANDED:" + signature));
        }
    }
    @Test void builderKeyNotExpanded() {
        WriteDbData4MethodCall builder = call(1481,"service","builder");
        when(builder.getCalleeFullMethod()).thenReturn("java.lang.StringBuilder:toString()");
        ResourceArgumentResolver.Resolution r = resolve(type(0),row(1,0,"mcrci","","1481"));
        assertTrue(r.values.isEmpty());
        assertEquals(ResourceEvidence.ResolveStatus.PARTIAL,evidence(r).resourceResolveStatus);
        assertNull(evidence(r).resourceName);
        assertTrue(r.warnings.contains("STRING_BUILDER_KEY_SOURCE:java.lang.StringBuilder:toString()"));
    }
    private List<Integer> longPath(int length) {
        List<Integer> path = new ArrayList<>();
        for (int i = 1; i <= length; i++) {
            call(i, "m" + (i - 1), "m" + i);
            path.add(i);
        }
        return path;
    }
    @Test void longPathConstant() {
        List<Integer> path = longPath(50);
        List<WriteDbData4MethodCallInfo> rows = Collections.singletonList(value(0,"topic-fixed"));
        when(info.queryMethodCallInfo(50)).thenReturn(rows);
        ResourceArgumentResolver.Resolution r = resolver.resolve("m0",path,1);
        assertEquals(Collections.singleton("topic-fixed"),r.values);
        assertTrue(r.warnings.isEmpty());
    }
    @Test void pathTooLong() {
        List<Integer> path = new ArrayList<>();
        for (int i = 1; i <= 51; i++) path.add(i);
        assertTrue(resolver.resolve("m0",path,1).warnings.contains("INVALID_CALL_PATH"));
    }
    @Test void longPathForwardingAndDepthLimit() {
        List<Integer> path = longPath(30);
        List<WriteDbData4MethodCallInfo> forward = Collections.singletonList(row(1,0,"mas","","1"));
        List<WriteDbData4MethodCallInfo> fixed = Collections.singletonList(value(0,"topic-fixed"));
        for (int i = 20; i <= 30; i++) when(info.queryMethodCallInfo(i)).thenReturn(forward);
        when(info.queryMethodCallInfo(20)).thenReturn(fixed);
        assertEquals(Collections.singleton("topic-fixed"),resolver.resolve("m0",path,1).values);
        when(info.queryMethodCallInfo(20)).thenReturn(forward);
        assertTrue(resolver.resolve("m0",path,1).warnings.contains("SOURCE_LIMIT"));
    }
    @Test void invalidLongPathStillRejected() {
        List<Integer> path = longPath(20);
        call(15,"wrong","m15");
        assertTrue(resolver.resolve("m0",path,1).warnings.contains("INVALID_SOURCE_CALL:15"));
    }
    @Test void rootArgumentPartial() {
        call(639,"root","cache");
        List<WriteDbData4MethodCallInfo> rows = Arrays.asList(type(0),row(1,0,"mas","","1"));
        when(info.queryMethodCallInfo(639)).thenReturn(rows);
        ResourceArgumentResolver.Resolution r = resolver.resolve("root",Collections.singletonList(639),1);
        assertTrue(r.values.isEmpty());
        assertTrue(r.warnings.contains("ROOT_ARG_UNRESOLVED:1"));
        assertEquals(ResourceEvidence.ResolveStatus.PARTIAL,evidence(r).resourceResolveStatus);
        assertNull(evidence(r).resourceName);
        r.warnings.add("SOURCE_LIMIT");
        assertEquals(ResourceEvidence.ResolveStatus.UNRESOLVED,evidence(r).resourceResolveStatus);
    }
    @Test void tdmqPartialOnlyForKnownSources() {
        String owner = "example.Sender", signature = owner + ":send(java.lang.String)";
        ResourceRule rule = new ResourceRule("topic",ResourceType.MQ,owner,"send",signature,"customSend",1);
        ResourceCall c = new ResourceCall(ResourceCall.Direction.DOWNSTREAM,"caller",signature,1,1,Collections.singletonList(1));
        for (String warning : Arrays.asList("DYNAMIC_KEY_SOURCE:example.Message:getTopicName()", "STRING_BUILDER_KEY_SOURCE:java.lang.StringBuilder:toString()", "ROOT_ARG_UNRESOLVED:1", "SOURCE_LIMIT")) {
            ResourceArgumentResolver.Resolution r = new ResourceArgumentResolver.Resolution();
            r.warnings.add(warning);
            ResourceEvidence e = new RuleResourceDetector(ResourceType.MQ,Collections.singletonList(rule),(a,b)->r).detect(c).get(0);
            assertEquals(warning.equals("SOURCE_LIMIT") ? ResourceEvidence.ResolveStatus.UNRESOLVED : ResourceEvidence.ResolveStatus.PARTIAL,e.resourceResolveStatus);
            assertNull(e.resourceName);
            assertEquals("customSend",e.operation);
        }
    }
}
