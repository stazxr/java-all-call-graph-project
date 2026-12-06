package demo.lineage.interfaces.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "${lineage.feignClient.missing.name}", contextId = "BoundaryFeignClient")
public interface BoundaryFeignClient {
    @GetMapping(name = "E00301PAY000.unknown", path = "${lineage.feignClient.missing.path}/query")
    String unresolved();

}
