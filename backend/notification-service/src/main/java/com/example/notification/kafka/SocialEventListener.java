package com.example.notification.kafka;

import com.example.notification.service.SocialNotificationIngestService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class SocialEventListener {

    private final SocialNotificationIngestService ingestService;

    @KafkaListener(topics = "${app.kafka.topic.social-events}")
    public void onSocialEvent(String json) {
        ingestService.handleSocialEvent(json);
    }
}

