package demo.lineage.tdmq.a;

public interface MockTdmqClient {
    void send(String topic, Object message);

    void send(String topic, String key, Object message);

    void send(byte[] data);

    void sendAsync(String topic, Object message);
}
