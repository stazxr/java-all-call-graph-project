package demo.lineage.service;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.interfaces.feign.*;

import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class EnterpriseOrderService {
    private final EnterpriseOrderFeignClient order;
    private final EnterpriseGatewayFeignClient gateway;
    private final EnterpriseOrderRelayService relay;
    private final MybatisScenarioService mybatis;
    private final JdbcScenarioService jdbc;
    private final TdmqScenarioService tdmq;
    private final CacheScenarioService cache;
    private final CrsScenarioService crs;

    public EnterpriseOrderService(EnterpriseOrderFeignClient order, EnterpriseGatewayFeignClient gateway, EnterpriseOrderRelayService relay, MybatisScenarioService mybatis, JdbcScenarioService jdbc, TdmqScenarioService tdmq, CacheScenarioService cache, CrsScenarioService crs) {
        this.order = order;
        this.gateway = gateway;
        this.relay = relay;
        this.mybatis = mybatis;
        this.jdbc = jdbc;
        this.tdmq = tdmq;
        this.cache = cache;
        this.crs = crs;
    }

    public Response<VoidVo> local(Request<OrderBo> request) {
        return new Response<VoidVo>();
    }

    public Response<VoidVo> getOrder(Request<OrderBo> request) {
        return order.getOrder(request);
    }

    public Response<VoidVo> voidResponse(Request<OrderBo> request) {
        Response<VoidVo> response = order.getOrder(request);
        return response;
    }

    public Response<OrderVo> queryOrder(Request<OrderBo> request) {
        return order.queryOrder(request);
    }

    public Response<VoidVo> repack(Request<OrderBo> request) {
        Request<OrderBo> next = new Request<OrderBo>();
        OrderBo body = new OrderBo();
        body.setId(request.getBody().getId());
        body.setPayload(request.getBody().getPayload());
        next.setBody(body);
        return order.getOrder(next);
    }

    public Response<VoidVo> header(Request<OrderBo> request) {
        Request<OrderBo> next = new Request<OrderBo>();
        next.setRequestHeader(request.getRequestHeader());
        next.setBody(request.getBody());
        return order.getOrder(next);
    }

    public Response<VoidVo> param(Request<OrderBo> request) {
        Request<OrderBo> next = new Request<OrderBo>();
        next.setParam(request.getParam());
        next.setBody(request.getBody());
        return order.getOrder(next);
    }

    public Response<VoidVo> batchRequest(Request<List<OrderBo>> request) {
        order.batchOrder(request);
        return new Response<VoidVo>();
    }

    public Response<List<OrderVo>> batchResponse(Request<List<OrderBo>> request) {
        return order.batchOrder(request);
    }

    public Response<VoidVo> forward(Request<OrderBo> request) {
        return relay.forward(request);
    }

    public Response<VoidVo> overload(Request<OrderBo> request) {
        return dispatch(request, "enterprise");
    }

    public Response<VoidVo> gateway(Request<OrderBo> request) {
        return gateway.getOrder(request);
    }

    public Response<VoidVo> configured(Request<OrderBo> request) {
        return order.getOrder(request);
    }

    public Response<VoidVo> multi(Request<OrderBo> request) {
        order.queryOrder(request);
        return gateway.getOrder(request);
    }

    public Response<VoidVo> withMybatis(Request<OrderBo> request) {
        mybatis.mybatisRead(request.getBody().getId());
        return order.getOrder(request);
    }

    public Response<VoidVo> withCacheCrs(Request<OrderBo> request) {
        cache.cacheWrite("enterprise-order", request.getBody().getPayload());
        crs.crsRead("enterprise-order");
        return order.getOrder(request);
    }

    public Response<VoidVo> allResources(Request<OrderBo> request) {
        Long id = request.getBody().getId();
        String payload = request.getBody().getPayload();
        mybatis.mybatisRead(id);
        jdbc.jdbcRead(id);
        tdmq.sendDynamic("enterprise-order-topic", payload);
        cache.cacheWrite("enterprise-order", payload);
        crs.crsWrite("enterprise-order", payload);
        return order.getOrder(request);
    }

    public Response<VoidVo> implicitBody(Request<OrderBo> request) {
        return order.implicitBody(request);
    }

    public Response<VoidVo> dispatch(Request<OrderBo> request, String marker) {
        return order.getOrder(request);
    }

    public Response<VoidVo> dispatch(Request<OrderBo> request) {
        return gateway.getOrder(request);
    }
}
