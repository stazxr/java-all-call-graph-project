package demo.lineage.tdmq.b;

public interface InternalMqClient {
    void publish(String topic, Object message);

    void publish(String topic, String key, Object message);

    void publish(byte[] data);

    void publishAsync(String topic, Object message);
}
