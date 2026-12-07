package demo.lineage.controller;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.service.SpecialDmlScenarioService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/enterprise/special-dml")
public class SpecialDmlScenarioController {
    private final SpecialDmlScenarioService service;

    public SpecialDmlScenarioController(SpecialDmlScenarioService service) {
        this.service = service;
    }

    @PostMapping(name = "E00301JACGDE.mysqlUpsertXml", path = "/mysqlUpsertXml")
    public Response<VoidVo> mysqlUpsertXml(@RequestBody Request<OrderBo> request) {
        service.mysqlUpsertXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlUpsertAnnotation", path = "/mysqlUpsertAnnotation")
    public Response<VoidVo> mysqlUpsertAnnotation(@RequestBody Request<OrderBo> request) {
        service.mysqlUpsertAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlUpsertJdbc", path = "/mysqlUpsertJdbc")
    public Response<VoidVo> mysqlUpsertJdbc(@RequestBody Request<OrderBo> request) {
        service.mysqlUpsertJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlReplaceXml", path = "/mysqlReplaceXml")
    public Response<VoidVo> mysqlReplaceXml(@RequestBody Request<OrderBo> request) {
        service.mysqlReplaceXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlReplaceAnnotation", path = "/mysqlReplaceAnnotation")
    public Response<VoidVo> mysqlReplaceAnnotation(@RequestBody Request<OrderBo> request) {
        service.mysqlReplaceAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlReplaceJdbc", path = "/mysqlReplaceJdbc")
    public Response<VoidVo> mysqlReplaceJdbc(@RequestBody Request<OrderBo> request) {
        service.mysqlReplaceJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlIgnoreXml", path = "/mysqlIgnoreXml")
    public Response<VoidVo> mysqlIgnoreXml(@RequestBody Request<OrderBo> request) {
        service.mysqlIgnoreXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlIgnoreAnnotation", path = "/mysqlIgnoreAnnotation")
    public Response<VoidVo> mysqlIgnoreAnnotation(@RequestBody Request<OrderBo> request) {
        service.mysqlIgnoreAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlIgnoreJdbc", path = "/mysqlIgnoreJdbc")
    public Response<VoidVo> mysqlIgnoreJdbc(@RequestBody Request<OrderBo> request) {
        service.mysqlIgnoreJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlNegativeXml", path = "/mysqlNegativeXml")
    public Response<VoidVo> mysqlNegativeXml(@RequestBody Request<OrderBo> request) {
        service.mysqlNegativeXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlNegativeAnnotation", path = "/mysqlNegativeAnnotation")
    public Response<VoidVo> mysqlNegativeAnnotation(@RequestBody Request<OrderBo> request) {
        service.mysqlNegativeAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.mysqlNegativeJdbc", path = "/mysqlNegativeJdbc")
    public Response<VoidVo> mysqlNegativeJdbc(@RequestBody Request<OrderBo> request) {
        service.mysqlNegativeJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeBothXml", path = "/gaussMergeBothXml")
    public Response<VoidVo> gaussMergeBothXml(@RequestBody Request<OrderBo> request) {
        service.gaussMergeBothXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeBothAnnotation", path = "/gaussMergeBothAnnotation")
    public Response<VoidVo> gaussMergeBothAnnotation(@RequestBody Request<OrderBo> request) {
        service.gaussMergeBothAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeBothJdbc", path = "/gaussMergeBothJdbc")
    public Response<VoidVo> gaussMergeBothJdbc(@RequestBody Request<OrderBo> request) {
        service.gaussMergeBothJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeUpdateXml", path = "/gaussMergeUpdateXml")
    public Response<VoidVo> gaussMergeUpdateXml(@RequestBody Request<OrderBo> request) {
        service.gaussMergeUpdateXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeUpdateAnnotation", path = "/gaussMergeUpdateAnnotation")
    public Response<VoidVo> gaussMergeUpdateAnnotation(@RequestBody Request<OrderBo> request) {
        service.gaussMergeUpdateAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeUpdateJdbc", path = "/gaussMergeUpdateJdbc")
    public Response<VoidVo> gaussMergeUpdateJdbc(@RequestBody Request<OrderBo> request) {
        service.gaussMergeUpdateJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeInsertXml", path = "/gaussMergeInsertXml")
    public Response<VoidVo> gaussMergeInsertXml(@RequestBody Request<OrderBo> request) {
        service.gaussMergeInsertXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeInsertAnnotation", path = "/gaussMergeInsertAnnotation")
    public Response<VoidVo> gaussMergeInsertAnnotation(@RequestBody Request<OrderBo> request) {
        service.gaussMergeInsertAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeInsertJdbc", path = "/gaussMergeInsertJdbc")
    public Response<VoidVo> gaussMergeInsertJdbc(@RequestBody Request<OrderBo> request) {
        service.gaussMergeInsertJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeSubqueryXml", path = "/gaussMergeSubqueryXml")
    public Response<VoidVo> gaussMergeSubqueryXml(@RequestBody Request<OrderBo> request) {
        service.gaussMergeSubqueryXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeSubqueryAnnotation", path = "/gaussMergeSubqueryAnnotation")
    public Response<VoidVo> gaussMergeSubqueryAnnotation(@RequestBody Request<OrderBo> request) {
        service.gaussMergeSubqueryAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeSubqueryJdbc", path = "/gaussMergeSubqueryJdbc")
    public Response<VoidVo> gaussMergeSubqueryJdbc(@RequestBody Request<OrderBo> request) {
        service.gaussMergeSubqueryJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeDeleteXml", path = "/gaussMergeDeleteXml")
    public Response<VoidVo> gaussMergeDeleteXml(@RequestBody Request<OrderBo> request) {
        service.gaussMergeDeleteXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeDeleteAnnotation", path = "/gaussMergeDeleteAnnotation")
    public Response<VoidVo> gaussMergeDeleteAnnotation(@RequestBody Request<OrderBo> request) {
        service.gaussMergeDeleteAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussMergeDeleteJdbc", path = "/gaussMergeDeleteJdbc")
    public Response<VoidVo> gaussMergeDeleteJdbc(@RequestBody Request<OrderBo> request) {
        service.gaussMergeDeleteJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussConflictUpdateXml", path = "/gaussConflictUpdateXml")
    public Response<VoidVo> gaussConflictUpdateXml(@RequestBody Request<OrderBo> request) {
        service.gaussConflictUpdateXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussConflictUpdateAnnotation", path = "/gaussConflictUpdateAnnotation")
    public Response<VoidVo> gaussConflictUpdateAnnotation(@RequestBody Request<OrderBo> request) {
        service.gaussConflictUpdateAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussConflictUpdateJdbc", path = "/gaussConflictUpdateJdbc")
    public Response<VoidVo> gaussConflictUpdateJdbc(@RequestBody Request<OrderBo> request) {
        service.gaussConflictUpdateJdbc();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussConflictNothingXml", path = "/gaussConflictNothingXml")
    public Response<VoidVo> gaussConflictNothingXml(@RequestBody Request<OrderBo> request) {
        service.gaussConflictNothingXml();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussConflictNothingAnnotation", path = "/gaussConflictNothingAnnotation")
    public Response<VoidVo> gaussConflictNothingAnnotation(@RequestBody Request<OrderBo> request) {
        service.gaussConflictNothingAnnotation();
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.gaussConflictNothingJdbc", path = "/gaussConflictNothingJdbc")
    public Response<VoidVo> gaussConflictNothingJdbc(@RequestBody Request<OrderBo> request) {
        service.gaussConflictNothingJdbc();
        return new Response<VoidVo>();
    }
}
