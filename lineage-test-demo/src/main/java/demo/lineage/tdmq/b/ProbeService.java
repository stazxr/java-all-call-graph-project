package demo.lineage.tdmq.b;

public class ProbeService {
    public void j01(InternalMqClient c, Object m) {
        c.publish("b.orders", m);
    }

    public void j02(InternalMqClient c, Object m) {
        c.publish("b.orders", "key", m);
    }

    public void j03(InternalMqClient c, byte[] data) {
        c.publish(data);
    }

    public void j04(InternalMqClient c, String topic, Object m) {
        c.publish(topic, m);
    }

    public void j05(InternalMqClient c, Object m) {
        relay(c, m);
    }

    public void relay(InternalMqClient c, Object m) {
        c.publishAsync("b.async", m);
    }

    public void j06(InternalMqClientImpl c, Object m) {
        c.publish("b.impl", m);
    }

    public void j07(InternalMqClient c, Object m) {
        c.publish(topic(), m);
    }

    public String topic() {
        return "b.returned";
    }

    public Object j08(MockCrsClient c) {
        return c.get("b:key");
    }

    public void j09(MockCrsClient c, Object m) {
        c.put("b:key", m);
    }

    public void consume(Object message) {
        handle(message);
    }

    public void handle(Object message) {
    }
}
