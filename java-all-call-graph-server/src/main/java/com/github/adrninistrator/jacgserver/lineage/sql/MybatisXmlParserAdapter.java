package com.github.adrninistrator.jacgserver.lineage.sql;

import com.adrninistrator.mybatismysqltableparser.dto.*;
import com.adrninistrator.mybatismysqltableparser.parser.MyBatisXmlSqlParser;

import java.io.InputStream;
import java.util.*;

public final class MybatisXmlParserAdapter {
    public Map<String, List<SqlLineageResult>> parse(InputStream in, String path, SqlDialect dialect) throws Exception {
        MyBatisMySqlInfo info = new MyBatisXmlSqlParser().parseMybatisXmlSql(in, path);
        if (info == null) throw new IllegalArgumentException("Cannot parse mapper: " + path);
        Map<String, List<SqlLineageResult>> out = new LinkedHashMap<>();
        DruidSqlDialectParser parser = new DruidSqlDialectParser();
        for (Map.Entry<String, MyBatisXmlElement4Statement> e : info.getStatementMap().entrySet()) {
            List<SqlLineageResult> results = new ArrayList<>();
            for (String sql : e.getValue().getFullSqlList()) results.add(parser.parseMapper(sql, dialect));
            out.put(info.getMapperInterfaceName() + ":" + e.getKey(), results);
        }
        return out;
    }
}
