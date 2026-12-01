package com.github.adrninistrator.jacgserver.lineage;

import com.adrninistrator.mybatismysqltableparser.dto.*;
import com.adrninistrator.mybatismysqltableparser.parser.MyBatisXmlSqlParser;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class MybatisXmlParserTest {
    @Test
    public void testParseXml() throws Exception {
        String external = System.getProperty("mapper.xml");
        for (String resource : external == null ? Arrays.asList("mysql-mapper.xml", "gauss-mapper.xml") : Collections.singletonList(external)) {
            try (InputStream in = external == null ? getClass().getResourceAsStream("/lineage/sql/" + resource) : Files.newInputStream(Paths.get(resource))) {
                assertNotNull(in, resource);
                MyBatisMySqlInfo info = new MyBatisXmlSqlParser().parseMybatisXmlSql(in, resource);
                assertNotNull(info, resource);
                assertNotNull(info.getStatementMap());
                System.out.println("XML=" + resource + " namespace=" + info.getMapperInterfaceName());
                for (Map.Entry<String, MyBatisXmlElement4Statement> e : info.getStatementMap().entrySet()) {
                    System.out.println("ID=" + e.getKey() + " type=" + e.getValue().getXmlElementName());
                    for (String sql : e.getValue().getFullSqlList()) System.out.println("  SQL=" + sql);
                }
                if (external == null) {
                    List<String> expected = resource.startsWith("mysql") ? Arrays.asList("simple", "dynamic", "multi") : Arrays.asList("cte", "mergeUser", "updateFrom", "deleteUsing", "dynamicTable");
                    for (String id : expected) {
                        assertTrue(info.getStatementMap().containsKey(id), "Missing " + id);
                        assertFalse(info.getStatementMap().get(id).getFullSqlList().isEmpty(), id);
                    }
                }
            }
        }
    }
}
