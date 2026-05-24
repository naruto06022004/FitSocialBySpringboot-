package com.example.admin.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

@Configuration
@EnableConfigurationProperties(AppRetryProperties.class)
public class NonBlockingRetryConfig {

    @Bean(destroyMethod = "dispose")
    public Scheduler adminRetryScheduler() {
        return Schedulers.newBoundedElastic(
                Math.max(4, Runtime.getRuntime().availableProcessors()),
                10_000,
                "admin-retry");
    }

  /**
   * Manual ack: listener returns immediately; portfolio work acks in reactive callback.
   */
    @Bean
    @ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
    public ConcurrentKafkaListenerContainerFactory<String, String> kafkaListenerContainerFactory(
            ConsumerFactory<String, String> consumerFactory) {
        ConcurrentKafkaListenerContainerFactory<String, String> factory =
                new ConcurrentKafkaListenerContainerFactory<>();
        factory.setConsumerFactory(consumerFactory);
        factory.getContainerProperties().setAckMode(ContainerProperties.AckMode.MANUAL);
        return factory;
    }
}
