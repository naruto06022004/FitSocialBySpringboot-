package com.example.socialfeed.integration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class SocialKafkaPublisher {

    private final KafkaTemplate<Object, Object> kafkaTemplate;

    @Value("${app.kafka.topic.social-events}")
    private String topic;

    public void publish(SocialFeedEvent event) {
        try {
            String key = event.getPostId() != null ? event.getPostId().toString() : event.getActorExternalId();
            kafkaTemplate.send(topic, key, event);
        } catch (Exception e) {
            log.warn("Kafka publish skipped: {}", e.getMessage());
        }
    }
}
