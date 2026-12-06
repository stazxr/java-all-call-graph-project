package demo.lineage.service.tdmq;

import java.util.*;

import org.springframework.stereotype.Component;
import demo.lineage.interfaces.enterprise.TdmqBo;
import demo.lineage.service.EnterpriseTdmqService;
import demo.lineage.mapper.UserMapper;

@Component
public class OrderBatchConsumer extends AbstractBatchConsumer<TdmqBo> {
    private final EnterpriseTdmqService service;
    private final UserMapper mapper;

    public OrderBatchConsumer(EnterpriseTdmqService service, UserMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    public Map<TopicMessage, CopeResult> onMesage(List<TopicMessage> messageList) {
        Map<TopicMessage, CopeResult> result = new LinkedHashMap<>();
        for (TopicMessage message : messageList) {
            mapper.selectById(1L);
            TdmqBo b = new TdmqBo();
            b.payload = message.payload;
            service.send01(b);
            result.put(message, CopeResult.SUCCESS);
        }
        return result;
    }
}
