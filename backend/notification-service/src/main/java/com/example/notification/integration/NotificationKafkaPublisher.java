package com.example.notification.integration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationKafkaPublisher {
    private final KafkaTemplate<Object, Object> kafka;
    @Value("${app.kafka.topic.notification-events}") private String topic;

    public void send(NotificationEvent e) {
        try {
            kafka.send(topic, String.valueOf(e.getNotificationId()), e);
        } catch (Exception ex) {
            log.warn("Kafka publish skipped: {}", ex.getMessage());
        }
    }
}
