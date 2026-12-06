package demo.lineage.interfaces.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

/**
 * 内网格式的 FeignClient，走网关
 */
@FeignClient(name = "E00301GW0001", contextId = "UserFeignClient")
public interface UserFeignClient {
    @GetMapping(name = "E00302USER00.getUser", path = "/user/{id}")
    String getUser(@PathVariable("id") Long id);

    @PostMapping(name = "E00302USER00.createUser", path = "/user")
    String createUser(@RequestBody String body);

    @PutMapping(name = "E00302USER00.updateUser", path = "/user/{id}")
    String updateUser(@PathVariable("id") Long id, @RequestBody String body);

    @DeleteMapping(name = "E00302USER00.deleteUser", path = "/user/{id}")
    String deleteUser(@PathVariable("id") Long id);
}
