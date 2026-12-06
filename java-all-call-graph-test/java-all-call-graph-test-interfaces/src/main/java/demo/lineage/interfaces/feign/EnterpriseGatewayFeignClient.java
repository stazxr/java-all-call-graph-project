package demo.lineage.interfaces.feign;

import demo.lineage.interfaces.enterprise.*;

import java.util.List;

import org.springframework.web.bind.annotation.*;
import org.springframework.cloud.openfeign.FeignClient;

@FeignClient(name = "E00301GW0001", contextId = "EnterpriseGatewayFeignClient")
public interface EnterpriseGatewayFeignClient {
    @PostMapping(name = "E00302ORDER0.gatewayOrder", path = "/v1/gatewayOrder")
    Response<VoidVo> getOrder(@RequestBody Request<OrderBo> request);
}
