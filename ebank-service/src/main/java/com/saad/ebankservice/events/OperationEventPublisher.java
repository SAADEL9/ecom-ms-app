package com.saad.ebankservice.events;

import com.saad.ebankservice.config.KafkaConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class OperationEventPublisher {

    private final KafkaTemplate<String, OperationEvent> kafkaTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(OperationEvent event) {
        kafkaTemplate.send(KafkaConfig.TOPIC, event.accountId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.warn("Failed to publish operation {}: {}", event.eventId(), ex.getMessage());
                    }
                });
    }
}
