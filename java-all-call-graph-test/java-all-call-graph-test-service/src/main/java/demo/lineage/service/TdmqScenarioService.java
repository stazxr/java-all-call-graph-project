package demo.lineage.service;

import org.apache.pulsar.client.api.*;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.concurrent.TimeUnit;

@Service
public class TdmqScenarioService {
    @Autowired(required = false)
    private PulsarClient pulsarClient;

    // Static topic: expected L1 hit and L2 topic extraction when rule/data-flow supports it.
    public void sendStatic(String payload) throws Exception {
        Producer<String> producer = pulsarClient.newProducer(Schema.STRING)
                .topic("persistent://public/default/order-created").create();
        producer.send(payload);
    }

    // Dynamic topic: expected L1 hit; topic value may remain unresolved (L2).
    public void sendDynamic(String topic, String payload) {
        try {
            Producer<String> producer = pulsarClient.newProducer(Schema.STRING).topic(topic).create();
            producer.send(payload);
        } catch (Exception ignored) {
        }
    }

    public void sendAsync(String payload) throws Exception {
        Producer<String> producer = pulsarClient.newProducer(Schema.STRING)
                .topic("persistent://public/default/order-async").create();
        producer.sendAsync(payload);
    }

    public void consumeStatic() throws Exception {
        Consumer<String> consumer = pulsarClient.newConsumer(Schema.STRING)
                .topic("persistent://public/default/order-created")
                .subscriptionName("lineage-demo-subscription")
                .subscribe();
        consumer.acknowledgeCumulative(consumer.receive(1, TimeUnit.MILLISECONDS));
    }

    public void consumeDynamic(String topic, String subscription) {
        try {
            pulsarClient.newConsumer(Schema.STRING).topic(topic)
                    .subscriptionName(subscription).subscribe();
        } catch (Exception ignored) {
        }
    }
}
