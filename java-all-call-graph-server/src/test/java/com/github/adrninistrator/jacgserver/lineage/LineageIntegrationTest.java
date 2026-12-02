package com.github.adrninistrator.jacgserver.lineage;

import com.github.adrninistrator.jacgserver.lineage.sql.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

//-Dlineage.jar="D:\jacg\zblog.jar"
//-Dlineage.upDir="D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261201191603306\templates\default_template_4ee"
//-Dlineage.downDir="D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261201191603306\templates\default_template_4er"
//-Dlineage.method="com.github.stazxr.zblog.base.service.impl.UserServiceImpl:insertUserRoleData(java.lang.Long,java.util.List,boolean)"
//-Dlineage.sql.dialect=MYSQL
//-Dlineage.nested.prefix=zblog-
public class LineageIntegrationTest {
    @Test
    public void integration() throws Exception {
        String jar = Objects.requireNonNull(System.getProperty("lineage.jar"), "lineage.jar"), up = Objects.requireNonNull(System.getProperty("lineage.upDir"), "lineage.upDir"), down = Objects.requireNonNull(System.getProperty("lineage.downDir"), "lineage.downDir"), method = Objects.requireNonNull(System.getProperty("lineage.method"), "lineage.method");
        String prefix = System.getProperty("lineage.nested.prefix", "zblog-");
        ServiceLineageContext ctx = ServiceLineageContext.scan("zblog", Paths.get(jar), SqlDialect.valueOf(System.getProperty("lineage.sql.dialect", "MYSQL")), up, down, n -> n.substring(n.lastIndexOf('/') + 1).startsWith(prefix));
        Map<String, Object> result = new LineageService(null, null, null).query(ctx, method, 15);
        Path output = Paths.get("target", "lineage-integration.json");
        Files.createDirectories(output.getParent());
        ObjectMapper json = new ObjectMapper();
        json.writerWithDefaultPrettyPrinter().writeValue(output.toFile(), result);
        Map<?, ?> summary = (Map<?, ?>) result.get("impactSummary");
        System.out.println(json.writerWithDefaultPrettyPrinter().writeValueAsString(summary));
        System.out.println(result.get("sqlScan"));
        assertTrue(((Collection<?>) summary.get("apis")).containsAll(Arrays.asList("/api/users/addUser", "/api/users/editUser", "/api/users/deleteUser")));
        assertTrue(((List<?>) summary.get("tables")).stream().anyMatch(t -> "user_role_relation".equals(((Map<?, ?>) t).get("tableName")) && ((Collection<?>) ((Map<?, ?>) t).get("operations")).containsAll(Arrays.asList("UPDATE", "DELETE"))));
        assertTrue(((List<?>) summary.get("unresolvedResources")).stream().anyMatch(t -> "MYBATIS_PLUS".equals(((Map<?, ?>) t).get("type"))));
    }
}
