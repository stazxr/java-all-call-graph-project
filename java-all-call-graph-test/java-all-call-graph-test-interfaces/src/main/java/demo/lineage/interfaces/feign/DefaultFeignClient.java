package demo.lineage.interfaces.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "${lineage.feignClient.default.name:E00301PAY000}", contextId = "DefaultFeignClient")
public interface DefaultFeignClient {
    @GetMapping(name = "E00301PAY000.defaultQuery", path = "${lineage.feignClient.default.prefix:}/default")
    String defaultValue();

    @GetMapping(path = "/no-api-name")
    String missingApi();

}
