package demo.lineage.service.tdmq;

public interface TdmqSenderOnException {
    void accept(Throwable error);
}
