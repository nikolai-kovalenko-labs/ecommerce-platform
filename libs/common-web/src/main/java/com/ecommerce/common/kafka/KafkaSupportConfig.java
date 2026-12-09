package com.ecommerce.common.kafka;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Active only in services that have spring-kafka on the classpath.
 * Failing records are retried 3 times (1s apart) and then parked on "<topic>.DLT".
 */
@Configuration
@ConditionalOnClass(KafkaTemplate.class)
public class KafkaSupportConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> template) {
        var recoverer = new DeadLetterPublishingRecoverer(template);
        return new DefaultErrorHandler(recoverer, new FixedBackOff(1_000L, 3L));
    }

    @Bean
    public EventPublisher eventPublisher(KafkaTemplate<String, Object> template) {
        return new EventPublisher(template);
    }
}
