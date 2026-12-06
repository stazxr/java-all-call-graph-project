package demo.lineage.service.tdmq;

import demo.lineage.interfaces.enterprise.*;
import demo.lineage.service.ComprehensiveScenarioService;

import java.util.*;

import org.springframework.stereotype.Component;

@Component
public class ComprehensiveBatchConsumer extends AbstractBatchConsumer<OrderBo> {
    private final ComprehensiveScenarioService service;

    public ComprehensiveBatchConsumer(ComprehensiveScenarioService service) {
        this.service = service;
    }

    @Override
    public Map<TopicMessage, CopeResult> onMesage(List<TopicMessage> messages) {
        Map<TopicMessage, CopeResult> result = new LinkedHashMap<>();
        for (TopicMessage message : messages) {
            service.consume(request(message));
            result.put(message, CopeResult.SUCCESS);
        }
        return result;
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
