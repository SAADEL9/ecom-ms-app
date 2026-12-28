package com.saad.creditservice.events;

import com.saad.creditservice.config.KafkaConfig;
import com.saad.creditservice.service.CreditNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CreditDecisionListener {

    private final CreditNotificationService notifications;

    @KafkaListener(topics = KafkaConfig.CREDIT_DECISIONS_TOPIC, groupId = "credit-notifications")
    public void onCreditDecision(CreditDecisionEvent event) {
        notifications.handle(event);
    }
}
