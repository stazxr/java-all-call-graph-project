package demo.lineage.interfaces.feign;

import demo.lineage.interfaces.enterprise.*;

import java.util.List;

import org.springframework.web.bind.annotation.*;
import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(name = "${lineage.feignClient.order.name:E00301ORDER0}", contextId = "EnterpriseOrderFeignClient")
public interface EnterpriseOrderFeignClient {
    @PostMapping(name = "E00301ORDER0.getOrder", path = "${lineage.feignClient.order.urlPrefix:}/v1/getOrders")
    Response<VoidVo> getOrder(@RequestBody Request<OrderBo> request);

    @PostMapping(name = "E00301ORDER0.queryOrder", path = "/v1/queryOrder")
    Response<OrderVo> queryOrder(@RequestBody Request<OrderBo> request);

    @PostMapping(name = "E00301ORDER0.batchOrder", path = "/v1/batchOrder")
    Response<List<OrderVo>> batchOrder(@RequestBody Request<List<OrderBo>> request);

    @PostMapping(name = "E00301ORDER0.implicitBody", path = "/v1/implicitBody")
    Response<VoidVo> implicitBody(Request<OrderBo> request);
}
