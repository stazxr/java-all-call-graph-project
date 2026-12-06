package demo.lineage.bootstrap;

import org.apache.pulsar.client.api.PulsarClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DemoInfrastructureConfig {
    @Bean
    @ConditionalOnProperty(name = "demo.pulsar.enabled", havingValue = "true")
    public PulsarClient pulsarClient() throws Exception {
        return PulsarClient.builder()
                .serviceUrl("pulsar://127.0.0.1:6650")
                .build();
    }
}
