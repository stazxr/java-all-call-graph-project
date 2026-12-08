package com.github.adrninistrator.jacgserver.lineage.resource;
import com.github.adrninistrator.jacgserver.lineage.config.StaticPropertyResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.Collections;
import static org.junit.jupiter.api.Assertions.*;
public class FeignRequestPathTest {
    @TempDir Path resources;
    private EnterpriseFeignMetadata metadata(String name, String mapping, String path) {
        return new EnterpriseFeignMetadata(new StaticPropertyResolver(resources), name, mapping, "", Collections.singletonList(path), "", "OrderFeignClient");
    }
    @Test public void direct() {
        EnterpriseFeignMetadata m = metadata("${missing:AAAAAAORDER1}", "AAAAAAORDER0.getOrder", "${prefix:/EOO301CTX}/v1/getOrders");
        assertEquals("AAAAAAORDER1", m.resolvedServiceName);
        assertEquals("AAAAAAORDER0", m.targetServiceCode);
        assertEquals("getOrder", m.targetApiCode);
        assertEquals("/EOO301CTX", m.requestPaths.get(0).requestContext);
        assertEquals("/v1/getOrders", m.requestPaths.get(0).apiPath);
        assertEquals("http://AAAAAAORDER1/v1/getOrders", m.requestPaths.get(0).fullRequestPath);
    }
    @Test public void explicitUrl() {
        EnterpriseFeignMetadata m = new EnterpriseFeignMetadata(new StaticPropertyResolver(resources),
                "inventory-service", "", "/inventory", Collections.singletonList("/health"),
                "http://127.0.0.1:19093/", "InventoryClient");
        assertEquals("inventory-service", m.resolvedServiceName);
        assertEquals("http://127.0.0.1:19093/inventory/health", m.requestPaths.get(0).fullRequestPath);
        EnterpriseFeignMetadata gateway = new EnterpriseFeignMetadata(new StaticPropertyResolver(resources),
                "AAAAAAGW0001", "E00302USER00.getUser", "/base", Collections.singletonList("${prefix:/ctx}/user/{id}"),
                "${url:https://example.org/root}", "UserClient");
        assertEquals("https://example.org/root/base/ctx/user/{id}", gateway.requestPaths.get(0).fullRequestPath);
    }
    @Test public void unresolvedExplicitUrl() {
        EnterpriseFeignMetadata m = new EnterpriseFeignMetadata(new StaticPropertyResolver(resources),
                "inventory-service", "", "", Collections.singletonList("/health"), "${missingUrl}", "InventoryClient");
        assertNull(m.requestPaths.get(0).fullRequestPath);
    }
    @Test public void unresolved() {
        assertNull(metadata("${missing}", "", "/v1/getOrders").requestPaths.get(0).fullRequestPath);
        assertTrue(metadata("AAAAAAORDER1", "", "${missing}/v1/getOrders").requestPaths.isEmpty());
    }
}
