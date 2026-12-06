package demo.lineage.controller;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.service.HutoolCacheScenarioService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/enterprise/hutool-cache")
public class EnterpriseHutoolCacheController {
    private final HutoolCacheScenarioService service;

    public EnterpriseHutoolCacheController(HutoolCacheScenarioService service) {
        this.service = service;
    }

    @PostMapping(name = "E00301JACGDE.hutoolTimedPut", path = "/v1/timedPut")
    public Response<VoidVo> timedPut(@RequestBody Request<CacheBo> request) {
        service.timedPut(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolTimedGet", path = "/v1/timedGet")
    public Response<VoidVo> timedGet(@RequestBody Request<CacheBo> request) {
        service.timedGet(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolTimedTtl", path = "/v1/timedTtl")
    public Response<VoidVo> timedTtl(@RequestBody Request<CacheBo> request) {
        service.timedTtl(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolTimedRefresh", path = "/v1/timedRefresh")
    public Response<VoidVo> timedRefresh(@RequestBody Request<CacheBo> request) {
        service.timedRefresh(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolTimedRemove", path = "/v1/timedRemove")
    public Response<VoidVo> timedRemove(@RequestBody Request<CacheBo> request) {
        service.timedRemove(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolTimedContains", path = "/v1/timedContains")
    public Response<VoidVo> timedContains(@RequestBody Request<CacheBo> request) {
        service.timedContains(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolTimedClear", path = "/v1/timedClear")
    public Response<VoidVo> timedClear(@RequestBody Request<CacheBo> request) {
        service.timedClear(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolTimedPrune", path = "/v1/timedPrune")
    public Response<VoidVo> timedPrune(@RequestBody Request<CacheBo> request) {
        service.timedPrune(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolTimedSchedule", path = "/v1/timedSchedule")
    public Response<VoidVo> timedSchedule(@RequestBody Request<CacheBo> request) {
        service.timedSchedule(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolFifo", path = "/v1/fifo")
    public Response<VoidVo> fifo(@RequestBody Request<CacheBo> request) {
        service.fifo(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolLfu", path = "/v1/lfu")
    public Response<VoidVo> lfu(@RequestBody Request<CacheBo> request) {
        service.lfu(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolLru", path = "/v1/lru")
    public Response<VoidVo> lru(@RequestBody Request<CacheBo> request) {
        service.lru(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolWeak", path = "/v1/weak")
    public Response<VoidVo> weak(@RequestBody Request<CacheBo> request) {
        service.weak(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolInterfaceRef", path = "/v1/interfaceRef")
    public Response<VoidVo> interfaceRef(@RequestBody Request<CacheBo> request) {
        service.interfaceRef(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolDirectConstructor", path = "/v1/directConstructor")
    public Response<VoidVo> directConstructor(@RequestBody Request<CacheBo> request) {
        service.directConstructor(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolDynamicKey", path = "/v1/dynamicKey")
    public Response<VoidVo> dynamicKey(@RequestBody Request<CacheBo> request) {
        service.dynamicKey(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolConcatKey", path = "/v1/concatKey")
    public Response<VoidVo> concatKey(@RequestBody Request<CacheBo> request) {
        service.concatKey(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolParameterKey", path = "/v1/parameterKey")
    public Response<VoidVo> parameterKey(@RequestBody Request<CacheBo> request) {
        service.parameterKey(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolReturnKey", path = "/v1/returnKey")
    public Response<VoidVo> returnKey(@RequestBody Request<CacheBo> request) {
        service.returnKey(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolSupplierLoad", path = "/v1/supplierLoad")
    public Response<VoidVo> supplierLoad(@RequestBody Request<CacheBo> request) {
        service.supplierLoad(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolNegative", path = "/v1/negative")
    public Response<VoidVo> negative(@RequestBody Request<CacheBo> request) {
        service.negative(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolMixedRedis", path = "/v1/mixedRedis")
    public Response<VoidVo> mixedRedis(@RequestBody Request<CacheBo> request) {
        service.mixedRedis(request.getBody());
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.hutoolMixedAll", path = "/v1/mixedAll")
    public Response<VoidVo> mixedAll(@RequestBody Request<CacheBo> request) {
        service.mixedAll(request.getBody());
        return new Response<VoidVo>();
    }
}
