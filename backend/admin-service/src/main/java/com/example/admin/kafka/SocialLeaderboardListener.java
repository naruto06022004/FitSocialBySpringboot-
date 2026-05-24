package com.example.admin.kafka;

import com.example.admin.service.SocialLeaderboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class SocialLeaderboardListener {

    private final SocialLeaderboardService leaderboardService;

    @KafkaListener(
            topics = "${app.kafka.topic.social-events}",
            containerFactory = "kafkaListenerContainerFactory")
    public void onSocialEvent(String json, Acknowledgment acknowledgment) {
        leaderboardService.handleSocialEventAsync(json, acknowledgment);
    }
}

