package demo.lineage.service.tdmq;

import org.springframework.stereotype.Service;

@Service
public class SendMessageService {
    public String send(Object payload, ReqHeader header, String topic, String tag) {
        return topic;
    }
}
