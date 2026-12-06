package demo.lineage.interfaces.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "${lineage.feignClient.custom.name}", contextId = "CustomFeignClient", url = "${lineage.feignClient.custom.url:http://127.0.0.1:19095}")
public interface CustomFeignClient {
    @PatchMapping(name = "E00303STOCK0.adjust", path = "${lineage.feignClient.custom.prefix}/${lineage.feignClient.custom.version}/adjust")
    String configured();

    @RequestMapping(name = "E00303STOCK0.query", path = "/query", method = RequestMethod.GET)
    String requestMapping();

    @GetMapping(name = "E00303STOCK0.alias", value = "/alias")
    String valueAlias();

}
