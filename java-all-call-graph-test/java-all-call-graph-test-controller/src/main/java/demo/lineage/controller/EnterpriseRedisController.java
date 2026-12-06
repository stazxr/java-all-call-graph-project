package demo.lineage.controller;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.service.RedisScenarioService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/enterprise/redis")
public class EnterpriseRedisController {
    private final RedisScenarioService service;

    public EnterpriseRedisController(RedisScenarioService service) {
        this.service = service;
    }

    @PostMapping(name = "E00301JACGDE.redisValueRead", path = "/v1/valueRead")
    public Response<VoidVo> valueRead(@RequestBody Request<RedisBo> request) {
        service.valueRead(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisValueWrite", path = "/v1/valueWrite")
    public Response<VoidVo> valueWrite(@RequestBody Request<RedisBo> request) {
        service.valueWrite(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisValueConditional", path = "/v1/valueConditional")
    public Response<VoidVo> valueConditional(@RequestBody Request<RedisBo> request) {
        service.valueConditional(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisValueBatch", path = "/v1/valueBatch")
    public Response<VoidVo> valueBatch(@RequestBody Request<RedisBo> request) {
        service.valueBatch(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisCounter", path = "/v1/counter")
    public Response<VoidVo> counter(@RequestBody Request<RedisBo> request) {
        service.counter(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisHashRead", path = "/v1/hashRead")
    public Response<VoidVo> hashRead(@RequestBody Request<RedisBo> request) {
        service.hashRead(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisHashWrite", path = "/v1/hashWrite")
    public Response<VoidVo> hashWrite(@RequestBody Request<RedisBo> request) {
        service.hashWrite(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisHashDelete", path = "/v1/hashDelete")
    public Response<VoidVo> hashDelete(@RequestBody Request<RedisBo> request) {
        service.hashDelete(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisListWrite", path = "/v1/listWrite")
    public Response<VoidVo> listWrite(@RequestBody Request<RedisBo> request) {
        service.listWrite(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisListRead", path = "/v1/listRead")
    public Response<VoidVo> listRead(@RequestBody Request<RedisBo> request) {
        service.listRead(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisListPop", path = "/v1/listPop")
    public Response<VoidVo> listPop(@RequestBody Request<RedisBo> request) {
        service.listPop(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisSetOps", path = "/v1/setOps")
    public Response<VoidVo> setOps(@RequestBody Request<RedisBo> request) {
        service.setOps(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisZsetOps", path = "/v1/zsetOps")
    public Response<VoidVo> zsetOps(@RequestBody Request<RedisBo> request) {
        service.zsetOps(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisKeyDelete", path = "/v1/keyDelete")
    public Response<VoidVo> keyDelete(@RequestBody Request<RedisBo> request) {
        service.keyDelete(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisKeyTtl", path = "/v1/keyTtl")
    public Response<VoidVo> keyTtl(@RequestBody Request<RedisBo> request) {
        service.keyTtl(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisStringReadWrite", path = "/v1/stringReadWrite")
    public Response<VoidVo> stringReadWrite(@RequestBody Request<RedisBo> request) {
        service.stringReadWrite(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisDynamicKey", path = "/v1/dynamicKey")
    public Response<VoidVo> dynamicKey(@RequestBody Request<RedisBo> request) {
        service.dynamicKey(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisConcatKey", path = "/v1/concatKey")
    public Response<VoidVo> concatKey(@RequestBody Request<RedisBo> request) {
        service.concatKey(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisParameterKey", path = "/v1/parameterKey")
    public Response<VoidVo> parameterKey(@RequestBody Request<RedisBo> request) {
        service.parameterKey(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisReturnKey", path = "/v1/returnKey")
    public Response<VoidVo> returnKey(@RequestBody Request<RedisBo> request) {
        service.returnKey(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisSplitChain", path = "/v1/splitChain")
    public Response<VoidVo> splitChain(@RequestBody Request<RedisBo> request) {
        service.splitChain(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisBoundKey", path = "/v1/boundKey")
    public Response<VoidVo> boundKey(@RequestBody Request<RedisBo> request) {
        service.boundKey(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisNegative", path = "/v1/negative")
    public Response<VoidVo> negative(@RequestBody Request<RedisBo> request) {
        service.negative(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisMixedClients", path = "/v1/mixedClients")
    public Response<VoidVo> mixedClients(@RequestBody Request<RedisBo> request) {
        service.mixedClients(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.redisMixedAll", path = "/v1/mixedAll")
    public Response<VoidVo> mixedAll(@RequestBody Request<RedisBo> request) {
        service.mixedAll(request.getBody());
        return new Response<VoidVo>();
    }
}
