package com.github.adrninistrator.jacgserver.lineage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Assumptions;

import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 不启动 Spring、不继承 BaseTest、不删除项目。
 */
//-Dlineage.upDir="D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261201191603306\templates\default_template_4ee"
//-Dlineage.downDir="D:\ProjectCode\workspace\thomas\java-all-call-graph-project\project_conf\20261201191603306\templates\default_template_4er"
//-Dlineage.method="com.github.stazxr.zblog.base.service.impl.UserServiceImpl:insertUserRoleData"
public class LineageEngineTest {
    @Test
    public void demo() throws Exception {
        String up = System.getProperty("lineage.upDir"), down = System.getProperty("lineage.downDir"), method = System.getProperty("lineage.method");
        Assumptions.assumeTrue(up != null && down != null && method != null, "请设置 lineage.upDir/downDir/method");
        assertTrue(Files.isDirectory(Paths.get(up)));
        assertTrue(Files.isDirectory(Paths.get(down)));
        LineageService service = new LineageService(null, null, null);
        List<Map<String, Object>> candidates = service.searchDirectory(up, method);
        ObjectMapper json = new ObjectMapper();
        System.out.println(json.writerWithDefaultPrettyPrinter().writeValueAsString(candidates));
        assertEquals(1, candidates.size(), "请选择完整方法签名");
        Map<String, Object> result = service.queryDirectories(up, down, (String) candidates.get(0).get("signature"), 15);
        assertFalse(((List<?>) ((Map<?, ?>) result.get("upstream")).get("nodes")).isEmpty());
        assertFalse(((List<?>) ((Map<?, ?>) result.get("downstream")).get("nodes")).isEmpty());
        Path output = Paths.get("target", "lineage-demo.json");
        Files.createDirectories(output.getParent());
        json.writerWithDefaultPrettyPrinter().writeValue(output.toFile(), result);
        System.out.println(output.toAbsolutePath());
    }
}
