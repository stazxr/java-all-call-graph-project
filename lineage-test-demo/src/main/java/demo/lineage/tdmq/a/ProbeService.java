package demo.lineage.tdmq.a;

public class ProbeService {
    public void j01(MockTdmqClient c, Object m) {
        c.send("a.orders", m);
    }

    public void j02(MockTdmqClient c, Object m) {
        c.send("a.orders", "key", m);
    }

    public void j03(MockTdmqClient c, byte[] data) {
        c.send(data);
    }

    public void j04(MockTdmqClient c, String topic, Object m) {
        c.send(topic, m);
    }

    public void j05(MockTdmqClient c, Object m) {
        relay(c, m);
    }

    public void relay(MockTdmqClient c, Object m) {
        c.sendAsync("a.async", m);
    }

    public void j06(MockTdmqClientImpl c, Object m) {
        c.send("a.impl", m);
    }

    public void j07(MockTdmqClient c, Object m) {
        c.send(topic(), m);
    }

    public String topic() {
        return "a.returned";
    }

    public Object j08(MockCrsClient c) {
        return c.get("a:key");
    }

    public void j09(MockCrsClient c, Object m) {
        c.put("a:key", m);
    }

    public void consume(Object message) {
        handle(message);
    }

    public void handle(Object message) {
    }
}
