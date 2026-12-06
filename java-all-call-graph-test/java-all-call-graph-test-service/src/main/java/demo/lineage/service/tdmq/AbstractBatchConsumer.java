package demo.lineage.service.tdmq;

import java.util.*;

public abstract class AbstractBatchConsumer<DTO> {
    public abstract Map<TopicMessage, CopeResult> onMesage(List<TopicMessage> messageList);
}
