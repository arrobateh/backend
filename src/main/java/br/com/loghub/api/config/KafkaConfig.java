package br.com.loghub.api.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    public static final String EVENT_SYSTEM = "EVENT_SYSTEM"; // Nome do tópico para eventos do sistema;

    public static final String TOPIC_SERVICES = "LOGHUB.SERVICES";
    public static final String TOPIC_SERVICES_DLQ = "LOGHUB.SERVICES.DLQ";

    @Bean
    public NewTopic eventSystemTopic() {
        return TopicBuilder.name(EVENT_SYSTEM)
                .partitions(1)
                .build();
    }

    @Bean
    public NewTopic servicesTopic() {
        return TopicBuilder.name(TOPIC_SERVICES)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public NewTopic servicesDlqTopic() {
        return TopicBuilder.name(TOPIC_SERVICES_DLQ)
                .partitions(3)
                .replicas(1)
                .build();
    }
}