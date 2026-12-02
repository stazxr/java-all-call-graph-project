package com.github.adrninistrator.jacgserver.lineage.change;

import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.*;

/*
-Dlineage.change.input=target/changed-methods.json
-Dlineage.change.jacgDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261201191603306/templates/default_template_4ee"
-Dlineage.change.matchMode=FULL_SIGNATURE
-Dlineage.change.resolved=target/resolved-methods-full.json

-Dlineage.change.input=target/changed-methods.json
-Dlineage.change.jacgDir="D:/ProjectCode/workspace/thomas/java-all-call-graph-project/project_conf/20261201191603306/templates/default_template_4ee"
-Dlineage.change.matchMode=CLASS_METHOD
-Dlineage.change.resolved=target/resolved-methods-class.json
*/
public class JacgMethodResolverTest {
    @Test
    public void smoke() {
        MethodMatcherSmoke.main(new String[0]);
    }

    @Test
    public void integration() throws Exception {
        String dir = System.getProperty("lineage.change.jacgDir");
        assertNotNull(dir, "Specify lineage.change.jacgDir");
        MethodMatcher.Mode mode = MethodMatcher.Mode.valueOf(System.getProperty("lineage.change.matchMode", "FULL_SIGNATURE"));
        JacgMethodResolver resolver = new JacgMethodResolver();
        ObjectNode result = resolver.resolve(Paths.get(System.getProperty("lineage.change.input", "target/changed-methods.json")), dir, mode);
        resolver.write(Paths.get(System.getProperty("lineage.change.resolved", "target/resolved-methods.json")), result);
        assertEquals("SUCCESS", result.path("resolutionStatus").asText(), result.toPrettyString());
        assertTrue(result.path("queryTargets").size() > 0);
    }
}
