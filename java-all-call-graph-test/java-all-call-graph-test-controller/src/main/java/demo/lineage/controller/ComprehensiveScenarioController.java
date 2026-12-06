package demo.lineage.controller;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.service.ComprehensiveScenarioService;

import java.util.List;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/enterprise/comprehensive")
public class ComprehensiveScenarioController {
    private final ComprehensiveScenarioService service;

    public ComprehensiveScenarioController(ComprehensiveScenarioService service) {
        this.service = service;
    }

    @PostMapping(name = "E00301JACGDE.mixQuery", path = "/query")
    public Response<VoidVo> query(@RequestBody Request<OrderBo> request) throws Exception {
        service.query(request);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mixCreate", path = "/create")
    public Response<VoidVo> create(@RequestBody Request<OrderBo> request) throws Exception {
        service.create(request);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mixBatch", path = "/batch")
    public Response<VoidVo> batch(@RequestBody Request<List<OrderBo>> request) throws Exception {
        service.batch(request);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mixGateway", path = "/gateway")
    public Response<VoidVo> gateway(@RequestBody Request<OrderBo> request) throws Exception {
        service.gateway(request);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mixBranches", path = "/branches")
    public Response<VoidVo> branches(@RequestBody Request<OrderBo> request) throws Exception {
        service.branches(request);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mixDeep", path = "/deep")
    public Response<VoidVo> deep(@RequestBody Request<OrderBo> request) throws Exception {
        service.deep(request);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mixAll", path = "/all")
    public Response<VoidVo> all(@RequestBody Request<OrderBo> request) throws Exception {
        service.all(request);
        return new Response<VoidVo>();
    }
}
