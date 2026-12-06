package demo.lineage.service;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.interfaces.feign.EnterpriseOrderFeignClient;
import org.springframework.stereotype.Service;

@Service
public class EnterpriseOrderRelayService {
    private final EnterpriseOrderFeignClient order;

    public EnterpriseOrderRelayService(EnterpriseOrderFeignClient order) {
        this.order = order;
    }

    public Response<VoidVo> forward(Request<OrderBo> request) {
        return order.getOrder(request);
    }
}
