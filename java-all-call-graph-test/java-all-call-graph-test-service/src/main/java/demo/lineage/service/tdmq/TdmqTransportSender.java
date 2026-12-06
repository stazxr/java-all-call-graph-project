package demo.lineage.service.tdmq;

import java.util.function.Consumer;

import org.springframework.stereotype.Component;
import demo.lineage.mapper.TdmqSendFailMapper;

@Component
public class TdmqTransportSender {
    private final SendMessageService service;
    private final TdmqSendFailMapper mapper;

    public TdmqTransportSender(SendMessageService service, TdmqSendFailMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    public String syncSendMsg(String payload, Consumer<ReqHeader> header, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        header.accept(h);
        return syncSendMsg((Object) payload, h, topic, tag);
    }

    public String syncSendMsg(String payload, String traceId, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        h.traceId = traceId;
        return syncSendMsg((Object) payload, h, topic, tag);
    }

    @Deprecated
    public String syncSendMsg(String payload, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        return syncSendMsg((Object) payload, h, topic, tag);
    }

    public String syncSendMsg(byte[] payload, Consumer<ReqHeader> header, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        header.accept(h);
        return syncSendMsg((Object) payload, h, topic, tag);
    }

    public String syncSendMsg(byte[] payload, String traceId, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        h.traceId = traceId;
        return syncSendMsg((Object) payload, h, topic, tag);
    }

    @Deprecated
    public String syncSendMsg(byte[] payload, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        return syncSendMsg((Object) payload, h, topic, tag);
    }

    private String syncSendMsg(Object payload, ReqHeader h, String topic, String tag) {
        try {
            return service.send(payload, h, topic, tag);
        } catch (RuntimeException e) {
            throw e;
        }
    }

    public String asyncSendMsg(String payload, Consumer<ReqHeader> header, String topic, String tag, TdmqSenderOnSuccess success, TdmqSenderOnException failure) {
        ReqHeader h = new ReqHeader();
        header.accept(h);
        return asyncSendMsg((Object) payload, h, topic, tag, success, failure);
    }

    public String asyncSendMsg(String payload, String traceId, String topic, String tag, TdmqSenderOnSuccess success, TdmqSenderOnException failure) {
        ReqHeader h = new ReqHeader();
        h.traceId = traceId;
        return asyncSendMsg((Object) payload, h, topic, tag, success, failure);
    }

    @Deprecated
    public String asyncSendMsg(String payload, String topic, String tag, TdmqSenderOnSuccess success, TdmqSenderOnException failure) {
        ReqHeader h = new ReqHeader();
        return asyncSendMsg((Object) payload, h, topic, tag, success, failure);
    }

    public String asyncSendMsg(byte[] payload, Consumer<ReqHeader> header, String topic, String tag, TdmqSenderOnSuccess success, TdmqSenderOnException failure) {
        ReqHeader h = new ReqHeader();
        header.accept(h);
        return asyncSendMsg((Object) payload, h, topic, tag, success, failure);
    }

    public String asyncSendMsg(byte[] payload, String traceId, String topic, String tag, TdmqSenderOnSuccess success, TdmqSenderOnException failure) {
        ReqHeader h = new ReqHeader();
        h.traceId = traceId;
        return asyncSendMsg((Object) payload, h, topic, tag, success, failure);
    }

    @Deprecated
    public String asyncSendMsg(byte[] payload, String topic, String tag, TdmqSenderOnSuccess success, TdmqSenderOnException failure) {
        ReqHeader h = new ReqHeader();
        return asyncSendMsg((Object) payload, h, topic, tag, success, failure);
    }

    private String asyncSendMsg(Object payload, ReqHeader h, String topic, String tag, TdmqSenderOnSuccess success, TdmqSenderOnException failure) {
        try {
            String r = service.send(payload, h, topic, tag);
            success.accept(r);
            return r;
        } catch (RuntimeException e) {
            failure.accept(e);
            throw e;
        }
    }

    public String asyncSendMsgWithLogCallback(String payload, Consumer<ReqHeader> header, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        header.accept(h);
        return asyncSendMsgWithLogCallback((Object) payload, h, topic, tag);
    }

    public String asyncSendMsgWithLogCallback(String payload, String traceId, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        h.traceId = traceId;
        return asyncSendMsgWithLogCallback((Object) payload, h, topic, tag);
    }

    @Deprecated
    public String asyncSendMsgWithLogCallback(String payload, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        return asyncSendMsgWithLogCallback((Object) payload, h, topic, tag);
    }

    public String asyncSendMsgWithLogCallback(byte[] payload, Consumer<ReqHeader> header, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        header.accept(h);
        return asyncSendMsgWithLogCallback((Object) payload, h, topic, tag);
    }

    public String asyncSendMsgWithLogCallback(byte[] payload, String traceId, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        h.traceId = traceId;
        return asyncSendMsgWithLogCallback((Object) payload, h, topic, tag);
    }

    @Deprecated
    public String asyncSendMsgWithLogCallback(byte[] payload, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        return asyncSendMsgWithLogCallback((Object) payload, h, topic, tag);
    }

    private String asyncSendMsgWithLogCallback(Object payload, ReqHeader h, String topic, String tag) {
        try {
            return service.send(payload, h, topic, tag);
        } catch (RuntimeException e) {
            java.util.logging.Logger.getLogger("tdmq").warning(topic);
            throw e;
        }
    }

    public String asyncSendMsgWithDbCallback(String payload, Consumer<ReqHeader> header, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        header.accept(h);
        return asyncSendMsgWithDbCallback((Object) payload, h, topic, tag);
    }

    public String asyncSendMsgWithDbCallback(String payload, String traceId, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        h.traceId = traceId;
        return asyncSendMsgWithDbCallback((Object) payload, h, topic, tag);
    }

    @Deprecated
    public String asyncSendMsgWithDbCallback(String payload, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        return asyncSendMsgWithDbCallback((Object) payload, h, topic, tag);
    }

    public String asyncSendMsgWithDbCallback(byte[] payload, Consumer<ReqHeader> header, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        header.accept(h);
        return asyncSendMsgWithDbCallback((Object) payload, h, topic, tag);
    }

    public String asyncSendMsgWithDbCallback(byte[] payload, String traceId, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        h.traceId = traceId;
        return asyncSendMsgWithDbCallback((Object) payload, h, topic, tag);
    }

    @Deprecated
    public String asyncSendMsgWithDbCallback(byte[] payload, String topic, String tag) {
        ReqHeader h = new ReqHeader();
        return asyncSendMsgWithDbCallback((Object) payload, h, topic, tag);
    }

    private String asyncSendMsgWithDbCallback(Object payload, ReqHeader h, String topic, String tag) {
        try {
            return service.send(payload, h, topic, tag);
        } catch (RuntimeException e) {
            mapper.insertFailMessage(topic);
            throw e;
        }
    }
}
