package com.flowforge.execution.messaging;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.flowforge.execution.entity.OutboxEvent;
import com.flowforge.execution.repository.OutboxEventRepository;
import com.flowforge.execution.service.OutboxService;

@Component
public class OutboxPublisher {

    private static final int BATCH_SIZE = 50;

    private final OutboxService outboxService;
    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxPublisher(
            OutboxService outboxService,
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxService = outboxService;
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelay = 1000)
    public void publishPendingEvents() {

        List<UUID> eventIds = outboxService.claimPendingEvents(BATCH_SIZE);

        for (UUID eventId : eventIds) {
            publishEvent(eventId);
        }
    }

    private void publishEvent(UUID eventId) {

        try {
            OutboxEvent event = outboxEventRepository.findById(eventId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Outbox event not found: " + eventId));

            kafkaTemplate.send(
                    event.getTopic(),
                    event.getMessageKey(),
                    event.getPayload()).get(10, TimeUnit.SECONDS);

            outboxService.markPublished(eventId);

        } catch (Exception exception) {

            String errorMessage = exception.getMessage();

            if (errorMessage == null || errorMessage.isBlank()) {
                errorMessage = exception.getClass().getSimpleName();
            }

            try {
                outboxService.scheduleRetry(eventId, errorMessage);
            } catch (Exception retryException) {
                // Leave the event in PUBLISHING.
                // A later recovery mechanism will reclaim stale events.
            }
        }
    }

    @Scheduled(fixedDelay = 60000)
    public void recoverStaleEvents() {
        int recovered = outboxEventRepository.recoverStaleEvents();

        if (recovered > 0) {
            System.out.println(
                    "Recovered " + recovered + " stale outbox events");
        }
    }
}

// The Kafka send waits for broker acknowledgement before marking the event
// PUBLISHED. This avoids treating an unconfirmed send as successful.
