package demo.lineage.controller;

import demo.lineage.interfaces.enterprise.*;

import java.util.List;

import org.springframework.web.bind.annotation.*;
import demo.lineage.service.EnterpriseOrderService;

@RestController
@RequestMapping("/enterprise")
public class EnterpriseOrderController {
    private final EnterpriseOrderService service;

    public EnterpriseOrderController(EnterpriseOrderService service) {
        this.service = service;
    }

    @PostMapping(name = "E00301JACGDE.local", path = "/v1/local")
    public Response<VoidVo> local(@RequestBody Request<OrderBo> request) {
        return service.local(request);
    }

    @PostMapping(name = "E00301JACGDE.getOrder", path = "/v1/getOrder")
    public Response<VoidVo> getOrder(@RequestBody Request<OrderBo> request) {
        return service.getOrder(request);
    }

    @PostMapping(name = "E00301JACGDE.voidResponse", path = "/v1/voidResponse")
    public Response<VoidVo> voidResponse(@RequestBody Request<OrderBo> request) {
        return service.voidResponse(request);
    }

    @PostMapping(name = "E00301JACGDE.queryOrder", path = "/v1/queryOrder")
    public Response<OrderVo> queryOrder(@RequestBody Request<OrderBo> request) {
        return service.queryOrder(request);
    }

    @PostMapping(name = "E00301JACGDE.repack", path = "/v1/repack")
    public Response<VoidVo> repack(@RequestBody Request<OrderBo> request) {
        return service.repack(request);
    }

    @PostMapping(name = "E00301JACGDE.header", path = "/v1/header")
    public Response<VoidVo> header(@RequestBody Request<OrderBo> request) {
        return service.header(request);
    }

    @PostMapping(name = "E00301JACGDE.param", path = "/v1/param")
    public Response<VoidVo> param(@RequestBody Request<OrderBo> request) {
        return service.param(request);
    }

    @PostMapping(name = "E00301JACGDE.batchRequest", path = "/v1/batchRequest")
    public Response<VoidVo> batchRequest(@RequestBody Request<List<OrderBo>> request) {
        return service.batchRequest(request);
    }

    @PostMapping(name = "E00301JACGDE.batchResponse", path = "/v1/batchResponse")
    public Response<List<OrderVo>> batchResponse(@RequestBody Request<List<OrderBo>> request) {
        return service.batchResponse(request);
    }

    @PostMapping(name = "E00301JACGDE.forward", path = "/v1/forward")
    public Response<VoidVo> forward(@RequestBody Request<OrderBo> request) {
        return service.forward(request);
    }

    @PostMapping(name = "E00301JACGDE.overload", path = "/v1/overload")
    public Response<VoidVo> overload(@RequestBody Request<OrderBo> request) {
        return service.overload(request);
    }

    @PostMapping(name = "E00301JACGDE.gateway", path = "/v1/gateway")
    public Response<VoidVo> gateway(@RequestBody Request<OrderBo> request) {
        return service.gateway(request);
    }

    @PostMapping(name = "E00301JACGDE.configured", path = "/v1/configured")
    public Response<VoidVo> configured(@RequestBody Request<OrderBo> request) {
        return service.configured(request);
    }

    @PostMapping(name = "E00301JACGDE.multi", path = "/v1/multi")
    public Response<VoidVo> multi(@RequestBody Request<OrderBo> request) {
        return service.multi(request);
    }

    @PostMapping(name = "E00301JACGDE.withMybatis", path = "/v1/withMybatis")
    public Response<VoidVo> withMybatis(@RequestBody Request<OrderBo> request) {
        return service.withMybatis(request);
    }

    @PostMapping(name = "E00301JACGDE.withCacheCrs", path = "/v1/withCacheCrs")
    public Response<VoidVo> withCacheCrs(@RequestBody Request<OrderBo> request) {
        return service.withCacheCrs(request);
    }

    @PostMapping(name = "E00301JACGDE.allResources", path = "/v1/allResources")
    public Response<VoidVo> allResources(@RequestBody Request<OrderBo> request) {
        return service.allResources(request);
    }

    @PostMapping(name = "E00301JACGDE.implicitBody", path = "/v1/implicitBody")
    public Response<VoidVo> implicitBody(Request<OrderBo> request) {
        return service.implicitBody(request);
    }
}
