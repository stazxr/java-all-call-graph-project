package demo.lineage.service.tdmq;

import java.util.*;

import org.springframework.stereotype.Component;
import demo.lineage.interfaces.enterprise.TdmqBo;
import demo.lineage.service.EnterpriseTdmqService;
import demo.lineage.mapper.UserMapper;

@Component
public class OrderConsumer extends AbstractConsumer<TdmqBo> {
    private final EnterpriseTdmqService service;
    private final UserMapper mapper;

    public OrderConsumer(EnterpriseTdmqService service, UserMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    public CopeResult onMessage(TopicMessage message) {
        mapper.selectById(1L);
        TdmqBo b = new TdmqBo();
        b.payload = message.payload;
        service.send01(b);
        return CopeResult.SUCCESS;
    }
}
