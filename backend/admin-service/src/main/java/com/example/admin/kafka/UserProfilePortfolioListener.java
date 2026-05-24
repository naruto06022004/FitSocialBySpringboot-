package com.example.admin.kafka;

import com.example.admin.service.PortfolioProvisioningService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
@RequiredArgsConstructor
public class UserProfilePortfolioListener {

    private final PortfolioProvisioningService portfolioProvisioningService;

    @KafkaListener(
            topics = "${app.kafka.topic.user-profile-events}",
            containerFactory = "kafkaListenerContainerFactory")
    public void onUserProfileEvent(String json, Acknowledgment acknowledgment) {
        portfolioProvisioningService.handleEventAsync(json, acknowledgment);
    }
}
