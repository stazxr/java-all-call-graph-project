package demo.lineage;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

public class FeignProbeService {
    public String f01(UserClient c) {
        return c.get(1L);
    }

    public String f02(UserClient c) {
        return c.create("test");
    }

    public String f03(UserClient c) {
        return c.search();
    }

    public String f04(ConfigClient c) {
        return c.ping();
    }

    public String f05(OrdinaryClient c) {
        return c.get();
    }

    public String f06(UserClient c) {
        return relay(c);
    }

    public String relay(UserClient c) {
        return c.get(2L);
    }

    @FeignClient(name = "user-service", path = "/user", contextId = "userProbe")
    public interface UserClient {
        @GetMapping("/{id}")
        String get(Long id);

        @PostMapping(path = {"/create", "/new"})
        String create(String body);

        @RequestMapping(value = "/search", method = {RequestMethod.GET, RequestMethod.POST})
        String search();
    }

    @FeignClient(value = "${probe.service.name}", url = "${probe.service.url}")
    public interface ConfigClient {
        @GetMapping
        String ping();
    }

    public interface OrdinaryClient {
        @GetMapping("/ordinary")
        String get();
    }
}
