package demo.lineage.controller;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.service.ComplexSqlScenarioService;

import java.util.Collections;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/enterprise/complex-sql")
public class ComplexSqlScenarioController {
    private final ComplexSqlScenarioService service;

    public ComplexSqlScenarioController(ComplexSqlScenarioService service) {
        this.service = service;
    }

    @PostMapping(name = "E00301JACGDE.sqljoin", path = "/join")
    public Response<VoidVo> join(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.join(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlsubquery", path = "/subquery")
    public Response<VoidVo> subquery(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.subquery(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlunion", path = "/union")
    public Response<VoidVo> union(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.union(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlcte", path = "/cte")
    public Response<VoidVo> cte(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.cte(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlderived", path = "/derived")
    public Response<VoidVo> derived(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.derived(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlinsertSelect", path = "/insertSelect")
    public Response<VoidVo> insertSelect(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.insertSelect(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlupdateJoin", path = "/updateJoin")
    public Response<VoidVo> updateJoin(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.updateJoin(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqldeleteExists", path = "/deleteExists")
    public Response<VoidVo> deleteExists(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.deleteExists(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlupsert", path = "/upsert")
    public Response<VoidVo> upsert(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.upsert(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqldynamic", path = "/dynamic")
    public Response<VoidVo> dynamic(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.dynamic(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqldynamicUpdate", path = "/dynamicUpdate")
    public Response<VoidVo> dynamicUpdate(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.dynamicUpdate(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqldynamicTable", path = "/dynamicTable")
    public Response<VoidVo> dynamicTable(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.dynamicTable(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlwindow", path = "/window")
    public Response<VoidVo> window(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.window(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlannotationJoin", path = "/annotationJoin")
    public Response<VoidVo> annotationJoin(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.annotationJoin(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlannotationInsert", path = "/annotationInsert")
    public Response<VoidVo> annotationInsert(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.annotationInsert(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlannotationUpdate", path = "/annotationUpdate")
    public Response<VoidVo> annotationUpdate(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.annotationUpdate(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlannotationDelete", path = "/annotationDelete")
    public Response<VoidVo> annotationDelete(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.annotationDelete(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlannotationScript", path = "/annotationScript")
    public Response<VoidVo> annotationScript(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.annotationScript(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlannotationProvider", path = "/annotationProvider")
    public Response<VoidVo> annotationProvider(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.annotationProvider(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcJoin", path = "/jdbcJoin")
    public Response<VoidVo> jdbcJoin(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcJoin(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcInsertSelect", path = "/jdbcInsertSelect")
    public Response<VoidVo> jdbcInsertSelect(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcInsertSelect(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcNamed", path = "/jdbcNamed")
    public Response<VoidVo> jdbcNamed(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcNamed(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcBuilder", path = "/jdbcBuilder")
    public Response<VoidVo> jdbcBuilder(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcBuilder(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcCrossMethod", path = "/jdbcCrossMethod")
    public Response<VoidVo> jdbcCrossMethod(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcCrossMethod(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcPrepared", path = "/jdbcPrepared")
    public Response<VoidVo> jdbcPrepared(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcPrepared(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcStatementBatch", path = "/jdbcStatementBatch")
    public Response<VoidVo> jdbcStatementBatch(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcStatementBatch(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcTemplateBatch", path = "/jdbcTemplateBatch")
    public Response<VoidVo> jdbcTemplateBatch(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcTemplateBatch(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcCallable", path = "/jdbcCallable")
    public Response<VoidVo> jdbcCallable(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcCallable(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcDynamicTable", path = "/jdbcDynamicTable")
    public Response<VoidVo> jdbcDynamicTable(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcDynamicTable(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcCte", path = "/jdbcCte")
    public Response<VoidVo> jdbcCte(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcCte(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqljdbcNegative", path = "/jdbcNegative")
    public Response<VoidVo> jdbcNegative(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.jdbcNegative(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }

    @PostMapping(name = "E00301JACGDE.sqlall", path = "/all")
    public Response<VoidVo> all(@RequestBody Request<OrderBo> request) throws Exception {
        Long id = request.getBody().getId();
        String value = request.getBody().getPayload();
        service.all(id, value, Collections.singletonList(id), value);
        return new Response<VoidVo>();
    }
}
