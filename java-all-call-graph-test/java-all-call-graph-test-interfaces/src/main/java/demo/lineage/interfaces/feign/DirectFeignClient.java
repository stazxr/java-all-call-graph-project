package demo.lineage.interfaces.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "E00301PAY000")
public interface DirectFeignClient {
    @GetMapping(name = "E00301PAY000.query", path = "/pay/query")
    String direct();

}
