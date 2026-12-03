package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.handler.methodcall.*;
import com.adrninistrator.jacg.handler.dto.methodcall.MethodCallObjArgValueAndSource;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;

import java.util.*;

public final class JacgJdbcReader {
    private final MethodCallHandler calls;
    private final MethodCallInfoHandler info;

    public JacgJdbcReader(MethodCallHandler calls, MethodCallInfoHandler info) {
        this.calls = calls;
        this.info = info;
    }

    private JdbcExtractor.Source source(int id, int seq) {
        MethodCallObjArgValueAndSource s = info.queryMethodCallObjArgValueAndSource(id, seq);
        return new JdbcExtractor.Source(s.getConstantValueList(), s.getUseMethodCallReturnCallIdList(), s.getUseMethodArgSeqList());
    }

    public List<JdbcExtractor.Call> read(String hash) {
        List<JdbcExtractor.Call> out = new ArrayList<>();
        List<WriteDbData4MethodCall> rows = calls.queryMethodCallByCallerHash(hash);
        if (rows != null) for (WriteDbData4MethodCall c : rows) {
            if (c.getEnabled() != 1) continue;
            int id = c.getCallId();
            out.add(new JdbcExtractor.Call(id, c.getCallerLineNumber(), c.getCalleeFullMethod(), source(id, 0), source(id, 1)));
        }
        return out;
    }
}
