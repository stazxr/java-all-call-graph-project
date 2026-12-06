package demo.lineage.interfaces.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "E00302INV000", url = "http://127.0.0.1:19094")
public interface UrlFeignClient {
    @PostMapping(name = "E00302INV000.reserve", path = "/reserve")
    String fixedUrl();

}
