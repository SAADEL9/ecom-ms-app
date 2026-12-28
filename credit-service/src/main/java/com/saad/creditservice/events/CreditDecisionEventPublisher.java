package com.saad.creditservice.events;

import com.saad.creditservice.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class CreditDecisionEventPublisher {

    private final KafkaTemplate<String, CreditDecisionEvent> kafkaTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(CreditDecisionEvent event) {
        kafkaTemplate.send(KafkaConfig.CREDIT_DECISIONS_TOPIC, event.customerId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("Failed to publish credit decision {}: {}", event.eventId(), ex.getMessage());
                    }
                });
    }
}
