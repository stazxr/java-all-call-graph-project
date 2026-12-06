package demo.lineage.service;

import demo.lineage.interfaces.feign.*;
import org.springframework.stereotype.Service;

@Service
public class FeignScenarioService {
    private final UserFeignClient userClient;
    private final OrderFeignClient orderClient;
    private final FeignFallbackClient inventoryClient;

    private final DirectFeignClient directFeignClient;
    private final UrlFeignClient urlFeignClient;
    private final CustomFeignClient customFeignClient;
    private final BoundaryFeignClient boundaryFeignClient;
    private final DefaultFeignClient defaultFeignClient;

    public FeignScenarioService(UserFeignClient userClient, OrderFeignClient orderClient,
                                FeignFallbackClient inventoryClient,
                                DirectFeignClient directFeignClient,
                                UrlFeignClient urlFeignClient,
                                CustomFeignClient customFeignClient,
                                BoundaryFeignClient boundaryFeignClient,
                                DefaultFeignClient defaultFeignClient) {
        this.userClient = userClient;
        this.orderClient = orderClient;
        this.inventoryClient = inventoryClient;
        this.directFeignClient = directFeignClient;
        this.urlFeignClient = urlFeignClient;
        this.customFeignClient = customFeignClient;
        this.boundaryFeignClient = boundaryFeignClient;
        this.defaultFeignClient = defaultFeignClient;

    }

    public void feignRead(Long id) {
        userClient.getUser(id);
        orderClient.getOrder(String.valueOf(id));
    }

    public void feignWrite(String body) {
        userClient.createUser(body);
        orderClient.createOrder(body);
    }

    public void feignUpdate(Long id, String body) {
        userClient.updateUser(id, body);
    }

    public void feignDelete(Long id) {
        userClient.deleteUser(id);
    }

    public void feignHealth() {
        inventoryClient.health();
    }

    public String direct() {
        return directFeignClient.direct();
    }

    public String fixedUrl() {
        return urlFeignClient.fixedUrl();
    }

    public String configured() {
        return customFeignClient.configured();
    }

    public String requestMapping() {
        return customFeignClient.requestMapping();
    }

    public String valueAlias() {
        return customFeignClient.valueAlias();
    }

    public String unresolved() {
        return boundaryFeignClient.unresolved();
    }

    public String defaultValue() {
        return defaultFeignClient.defaultValue();
    }

    public String missingApi() {
        return defaultFeignClient.missingApi();
    }

    public String orderConfigured(String id) {
        return orderClient.getOrder(id);
    }

    public String gatewayUser(Long id) {
        return userClient.getUser(id);
    }

    public void multiClient(Long id) {
        gatewayUser(id);
        orderConfigured(String.valueOf(id));
        configured();
    }
}
