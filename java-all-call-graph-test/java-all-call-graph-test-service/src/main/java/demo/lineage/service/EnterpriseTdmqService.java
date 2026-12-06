package demo.lineage.service;

import demo.lineage.service.tdmq.*;
import demo.lineage.interfaces.enterprise.*;
import org.springframework.stereotype.Service;

@Service
public class EnterpriseTdmqService {
    private final TdmqTransportSender sender;
    private final MixedScenarioService mixed;

    public EnterpriseTdmqService(TdmqTransportSender sender, MixedScenarioService mixed) {
        this.sender = sender;
        this.mixed = mixed;
    }

    public void send01(TdmqBo b) {
        sender.syncSendMsg(b.payload, h -> h.traceId = "demo", "demo-tdmq-01", "tag");
    }

    public void send02(TdmqBo b) {
        sender.syncSendMsg(b.payload, "trace", "demo-tdmq-02", "tag");
    }

    public void send03(TdmqBo b) {
        sender.syncSendMsg(b.payload, "demo-tdmq-03", "tag");
    }

    public void send04(TdmqBo b) {
        sender.syncSendMsg(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), h -> h.traceId = "demo", "demo-tdmq-04", "tag");
    }

    public void send05(TdmqBo b) {
        sender.syncSendMsg(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), "trace", "demo-tdmq-05", "tag");
    }

    public void send06(TdmqBo b) {
        sender.syncSendMsg(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), "demo-tdmq-06", "tag");
    }

    public void send07(TdmqBo b) {
        sender.asyncSendMsg(b.payload, h -> h.traceId = "demo", "demo-tdmq-07", "tag", r -> {
        }, e -> {
        });
    }

    public void send08(TdmqBo b) {
        sender.asyncSendMsg(b.payload, "trace", "demo-tdmq-08", "tag", r -> {
        }, e -> {
        });
    }

    public void send09(TdmqBo b) {
        sender.asyncSendMsg(b.payload, "demo-tdmq-09", "tag", r -> {
        }, e -> {
        });
    }

    public void send10(TdmqBo b) {
        sender.asyncSendMsg(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), h -> h.traceId = "demo", "demo-tdmq-10", "tag", r -> {
        }, e -> {
        });
    }

    public void send11(TdmqBo b) {
        sender.asyncSendMsg(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), "trace", "demo-tdmq-11", "tag", r -> {
        }, e -> {
        });
    }

    public void send12(TdmqBo b) {
        sender.asyncSendMsg(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), "demo-tdmq-12", "tag", r -> {
        }, e -> {
        });
    }

    public void send13(TdmqBo b) {
        sender.asyncSendMsgWithLogCallback(b.payload, h -> h.traceId = "demo", "demo-tdmq-13", "tag");
    }

    public void send14(TdmqBo b) {
        sender.asyncSendMsgWithLogCallback(b.payload, "trace", "demo-tdmq-14", "tag");
    }

    public void send15(TdmqBo b) {
        sender.asyncSendMsgWithLogCallback(b.payload, "demo-tdmq-15", "tag");
    }

    public void send16(TdmqBo b) {
        sender.asyncSendMsgWithLogCallback(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), h -> h.traceId = "demo", "demo-tdmq-16", "tag");
    }

    public void send17(TdmqBo b) {
        sender.asyncSendMsgWithLogCallback(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), "trace", "demo-tdmq-17", "tag");
    }

    public void send18(TdmqBo b) {
        sender.asyncSendMsgWithLogCallback(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), "demo-tdmq-18", "tag");
    }

    public void send19(TdmqBo b) {
        sender.asyncSendMsgWithDbCallback(b.payload, h -> h.traceId = "demo", "demo-tdmq-19", "tag");
    }

    public void send20(TdmqBo b) {
        sender.asyncSendMsgWithDbCallback(b.payload, "trace", "demo-tdmq-20", "tag");
    }

    public void send21(TdmqBo b) {
        sender.asyncSendMsgWithDbCallback(b.payload, "demo-tdmq-21", "tag");
    }

    public void send22(TdmqBo b) {
        sender.asyncSendMsgWithDbCallback(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), h -> h.traceId = "demo", "demo-tdmq-22", "tag");
    }

    public void send23(TdmqBo b) {
        sender.asyncSendMsgWithDbCallback(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), "trace", "demo-tdmq-23", "tag");
    }

    public void send24(TdmqBo b) {
        sender.asyncSendMsgWithDbCallback(b.payload.getBytes(java.nio.charset.StandardCharsets.UTF_8), "demo-tdmq-24", "tag");
    }

    public void dynamic(TdmqBo b) {
        sender.syncSendMsg(b.payload, "trace", b.topic, "tag");
    }

    public void relay(TdmqBo b) {
        forward(b, "demo-relay");
    }

    private void forward(TdmqBo b, String topic) {
        sender.syncSendMsg(b.payload, "trace", topic, "tag");
    }

    public void returned(TdmqBo b) {
        sender.syncSendMsg(b.payload, "trace", topic(), "tag");
    }

    private String topic() {
        return "demo-return";
    }

    public void mixed(TdmqBo b) {
        send01(b);
        mixed.mixedAll(b.id, b.topic, "tdmq:key", b.payload);
    }
}
