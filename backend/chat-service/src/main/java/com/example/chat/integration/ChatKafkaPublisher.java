package com.example.chat.integration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChatKafkaPublisher {
    private final KafkaTemplate<Object, Object> kafka;
    @Value("${app.kafka.topic.chat-events}") private String topic;

    public void send(ChatEvent e) {
        try {
            kafka.send(topic, String.valueOf(e.getMessageId()), e);
        } catch (Exception ex) {
            log.warn("Kafka publish skipped: {}", ex.getMessage());
        }
    }
}
