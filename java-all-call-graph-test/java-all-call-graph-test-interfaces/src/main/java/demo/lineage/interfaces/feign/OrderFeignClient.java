package demo.lineage.interfaces.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * 内网格式的 FeignClient，不走网关
 */
@FeignClient(name = "${lineage.feignClient.order.name:E00301ORDER0}", contextId = "OrderFeignClient")
public interface OrderFeignClient {
    @PostMapping(name = "E00301ORDER0.getOrder", path = "${lineage.feignClient.order.urlPrefix:}/v1/getOrders")
    String getOrder(String id);

    @PostMapping(name = "E00301ORDER0.createOrder", path = "/getOrders")
    String createOrder(@RequestBody String payload);
}
