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
        ResourceRule rule = new ResourceRule("redis-ValueOperations-set", ResourceType.CRS, OWNER, "set", METHOD, "WRITE", 1);
        ResourceCall c = new ResourceCall(ResourceCall.Direction.DOWNSTREAM,"demo.lineage.service.RedisScenarioService:stringReadWrite(demo.lineage.interfaces.enterprise.RedisBo)",METHOD,1470,106,Arrays.asList(383,1470));
        return new RuleResourceDetector(ResourceType.CRS,Collections.singletonList(rule),(a,b)->r).detect(c).get(0);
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
        when(info.queryMethodCallInfo(383)).thenReturn(Arrays.asList(type(0),value(0,"redis:forward")));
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
}
