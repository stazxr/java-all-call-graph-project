package demo.lineage.service.tdmq;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.service.ComprehensiveScenarioService;

import java.util.*;

import org.springframework.stereotype.Component;

@Component
public class ComprehensiveConsumer extends AbstractConsumer<OrderBo> {
    private final ComprehensiveScenarioService service;

    public ComprehensiveConsumer(ComprehensiveScenarioService service) {
        this.service = service;
    }

    @Override
    public CopeResult onMessage(TopicMessage message) {
        service.consume(request(message));
        return CopeResult.SUCCESS;
    }

    private Request<OrderBo> request(TopicMessage message) {
        OrderBo b = new OrderBo();
        b.setId(1L);
        b.setPayload(message.payload);
        Request<OrderBo> r = new Request<>();
        r.setBody(b);
        return r;
    }
}
