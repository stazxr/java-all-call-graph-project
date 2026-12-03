package com.github.adrninistrator.jacgserver.lineage.jdbc;

import com.adrninistrator.jacg.handler.method.*;
import com.adrninistrator.jacg.handler.methodcall.*;

import java.nio.file.*;

final class JdbcAcceptanceSupport {
    static JdbcSqlSourceResolver resolver(MethodInfoHandler mh, MethodCallHandler ch, MethodCallInfoHandler ih, MethodArgReturnHandler rh) {
        String jar = System.getProperty("lineage.jdbc.demoJar");
        if (jar == null || !Files.isRegularFile(Paths.get(jar)))
            throw new IllegalArgumentException("Set lineage.jdbc.demoJar");
        JdbcBytecodeReader b = new JdbcBytecodeReader(Paths.get(jar), mh, ch, ih);
        return new JdbcSqlSourceResolver(ch, ih, rh, new JdbcBuilderResolver(b), new JdbcBatchResolver(b, ch, ih));
    }
}
