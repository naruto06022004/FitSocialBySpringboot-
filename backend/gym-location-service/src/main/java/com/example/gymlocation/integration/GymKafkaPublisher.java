package com.example.gymlocation.integration;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GymKafkaPublisher {
    private final KafkaTemplate<Object, Object> kafka;
    @Value("${app.kafka.topic.gym-events}") private String topic;
    public void send(GymEvent e) {
        try { kafka.send(topic, String.valueOf(e.getGymId()), e); }
        catch (Exception ex) { log.warn("kafka: {}", ex.getMessage()); }
    }
}
