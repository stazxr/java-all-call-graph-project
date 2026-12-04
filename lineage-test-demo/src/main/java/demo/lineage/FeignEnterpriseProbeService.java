package demo.lineage;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

// Synthetic examples only; no enterprise classification is implemented here.
public class FeignEnterpriseProbeService {
    public String e01(DirectClient c) {
        return c.get(1L);
    }

    public String e02(GatewayClient c) {
        return c.get(1L);
    }

    public String e03(DefaultClient c) {
        return c.update(1L);
    }

    public String e04(UnresolvedClient c) {
        return c.ping();
    }

    public String e05(OrdinaryFeignClient c) {
        return c.get();
    }

    public String e06(OrdinaryFeignClient c) {
        return c.unnamed();
    }

    public String e07(NonFeignClient c) {
        return c.get();
    }

    public String e08(AliasClient c) {
        return c.search();
    }

    public String e09(GatewayClient c) {
        return relay(c);
    }

    public String relay(GatewayClient c) {
        return c.get(2L);
    }

    @FeignClient(name = "EXX901ABC002", contextId = "enterpriseDirect")
    public interface DirectClient {
        @PostMapping(name = "EXX901ABC002.QUERY_USER", value = "/v1/user/query")
        String get(Long id);

        @GetMapping(name = "EXX901ABC002.GET_USER", path = "/v1/user/{id}")
        String read(@PathVariable("id") Long id);
    }

    @FeignClient(name = "${enterprise.probe.gateway.name}", contextId = "enterpriseGateway", path = "${enterprise.probe.base}")
    public interface GatewayClient {
        @PostMapping(name = "EXX902ABC002.QUERY_USER", value = "${enterprise.probe.urlprefix}/v1/user/query")
        String get(Long id);
    }

    @FeignClient(name = "${enterprise.probe.missing.name:EXX902GW0001}", contextId = "enterpriseDefault")
    public interface DefaultClient {
        @PostMapping(name = "EXX902ABC002.UPDATE_USER", path = "${enterprise.probe.missing.prefix:/default-ctx}/v1/user/update")
        String update(Long id);
    }

    @FeignClient(name = "${enterprise.probe.unresolved.name}", contextId = "enterpriseUnresolved")
    public interface UnresolvedClient {
        @PostMapping(name = "EXX902ABC002.PING", value = "${enterprise.probe.unresolved.prefix}/v1/ping")
        String ping();
    }

    @FeignClient(name = "ordinary-service", contextId = "enterpriseOrdinary")
    public interface OrdinaryFeignClient {
        @PostMapping(name = "ordinary mapping", value = "/ordinary")
        String get();

        @GetMapping("/unnamed")
        String unnamed();
    }

    public interface NonFeignClient {
        @PostMapping(name = "EXX902ABC002.QUERY_USER", value = "/ordinary")
        String get();
    }

    @FeignClient(value = "${enterprise.probe.direct.name:EXX901ABC003}", contextId = "enterpriseAlias")
    public interface AliasClient {
        @RequestMapping(name = "EXX901ABC003.SEARCH", path = {"${enterprise.probe.urlprefix}/v1/search", "/search"}, method = {RequestMethod.GET, RequestMethod.POST})
        String search();
    }
}
