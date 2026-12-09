package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.writedb.*;
import com.adrninistrator.jacg.handler.method.MethodArgReturnHandler;
import com.adrninistrator.jacg.handler.methodcall.*;
import com.github.adrninistrator.jacgserver.lineage.resource.ResourceArgumentResolver;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LiteFlowJacgEntryAdapterTest {
    private final MethodCallHandler calls = mock(MethodCallHandler.class);
    private final MethodCallInfoHandler info = mock(MethodCallInfoHandler.class);
    private final String target = "demo.Base:execute(java.lang.String)";
    private final LiteFlowJacgEntryAdapter adapter = new LiteFlowJacgEntryAdapter(calls,
            new ResourceArgumentResolver(calls, info, mock(MethodArgReturnHandler.class)),
            new LiteFlowEntryResolver(Collections.singletonList(new LiteFlowEntryResolver.Rule("demo.Base", "execute", target, 1)),
                    Arrays.asList(new LiteFlowXmlScanner.Chain("lfNested", "test", "", null), new LiteFlowXmlScanner.Chain("lfDirect", "test", "", null))));

    private void call(int id, String from, String to, String type, String full) {
        WriteDbData4MethodCall c = mock(WriteDbData4MethodCall.class);
        when(c.getCallId()).thenReturn(id);
        when(c.getEnabled()).thenReturn(1);
        when(c.getCallerMethodHash()).thenReturn(from);
        when(c.getCalleeMethodHash()).thenReturn(to);
        when(c.getCallType()).thenReturn(type);
        when(c.getCalleeFullMethod()).thenReturn(full);
        when(calls.queryMethodCallByCallId(id)).thenReturn(c);
    }

    private void arg(int id, String type, String value) {
        WriteDbData4MethodCallInfo r = mock(WriteDbData4MethodCallInfo.class);
        when(r.getObjArgsSeq()).thenReturn(1);
        when(r.getType()).thenReturn(type);
        when(r.getValueType()).thenReturn("v".equals(type) ? "java.lang.String" : "");
        when(r.getTheValue()).thenReturn(value);
        when(info.queryMethodCallInfo(id)).thenReturn(Collections.singletonList(r));
    }

    @Test
    void actualSuperCallAndForwarding() {
        call(501, "nested", "base", "_CCS_SPE", target);
        arg(501, "v", "lfNested");
        call(508, "forwarded", "relay", "SPE", "demo.Controller:relay(java.lang.String)");
        arg(508, "v", "lfDirect");
        call(509, "relay", "base", "_CCS_SPE", target);
        arg(509, "mas", "1");
        assertEquals(Collections.singleton("lfNested"), adapter.resolve("nested", Collections.singletonList(501)).chains);
        assertEquals(Collections.singleton("lfDirect"), adapter.resolve("forwarded", Arrays.asList(508, 509)).chains);
        assertTrue(adapter.resolve("relay", Collections.singletonList(509)).chains.isEmpty());
    }

    @Test
    void rejectSyntheticAndWrongContext() {
        call(501, "nested", "base", "_CCS_SPE", target);
        arg(501, "v", "lfNested");
        call(600, "other", "nested", "_ITF", "demo.Controller:nested()");
        List<String> warnings = new ArrayList<>();
        assertNull(adapter.resolve("other", Arrays.asList(600, 501), warnings));
        assertTrue(warnings.get(0).startsWith("ENTRY_CALL_TYPE_UNSUPPORTED"));
        assertNull(adapter.resolve("wrong", Collections.singletonList(501)));
    }
}
