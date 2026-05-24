package com.example.userprofile.integration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserProfileKafkaPublisher {

    private final KafkaTemplate<Object, Object> kafkaTemplate;

    @Value("${app.kafka.topic.user-profile-events}")
    private String topic;

    public void publish(UserProfileEvent event) {
        try {
            kafkaTemplate.send(topic, event.getExternalId(), event);
        } catch (Exception e) {
            log.warn("Kafka publish skipped (topic={}): {}", topic, e.getMessage());
        }
    }
}
