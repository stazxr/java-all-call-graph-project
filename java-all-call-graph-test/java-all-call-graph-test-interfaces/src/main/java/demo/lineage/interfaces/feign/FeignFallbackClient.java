package demo.lineage.interfaces.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 普通 FeignClient
 */
@FeignClient(name = "inventory-service", url = "${demo.feign.inventory-url:http://127.0.0.1:19093}")
public interface FeignFallbackClient {
    @GetMapping("/inventory/health")
    String health();
}
