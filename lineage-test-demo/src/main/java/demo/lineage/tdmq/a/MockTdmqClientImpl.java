package demo.lineage.tdmq.a;

public class MockTdmqClientImpl implements MockTdmqClient {
    public void send(String topic, Object message) {
    }

    public void send(String topic, String key, Object message) {
    }

    public void send(byte[] data) {
    }

    public void sendAsync(String topic, Object message) {
    }
}
