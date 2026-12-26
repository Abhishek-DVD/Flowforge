package com.flowforge.execution.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.execution.dto.TaskCommand;

import com.flowforge.execution.entity.OutboxEvent;
import com.flowforge.execution.repository.OutboxEventRepository;

@Service
public class OutboxService {

    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    public OutboxService(OutboxEventRepository outboxEventRepository, ObjectMapper objectMapper) {
        this.outboxEventRepository = outboxEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public List<UUID> claimPendingEvents(int batchSize) {

        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                    "Batch size must be greater than zero");
        }

        List<OutboxEvent> events = outboxEventRepository.findPendingForUpdate(batchSize);

        Instant now = Instant.now();

        for (OutboxEvent event : events) {
            event.setStatus("PUBLISHING");
            event.setLockedAt(now);
        }

        outboxEventRepository.saveAll(events);

        return events.stream()
                .map(OutboxEvent::getId)
                .toList();
    }

    @Transactional
    public void markPublished(UUID eventId) {

        OutboxEvent event = outboxEventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalStateException(
                        "Outbox event not found: " + eventId));

        event.setStatus("PUBLISHED");
        event.setPublishedAt(Instant.now());
        event.setLockedAt(null);

        outboxEventRepository.save(event);
    }

    @Transactional
    public void scheduleRetry(UUID eventId, String errorMessage) {

        OutboxEvent event = outboxEventRepository.findById(eventId)
                .orElseThrow(() -> new IllegalStateException(
                        "Outbox event not found: " + eventId));

        int retryCount = event.getRetryCount() + 1;
        long delaySeconds = Math.min(
                5L * (1L << Math.min(retryCount - 1, 10)),
                3600L);

        event.setRetryCount(retryCount);
        event.setLastError(errorMessage);
        event.setStatus("PENDING");
        event.setNextAttemptAt(
                Instant.now().plusSeconds(delaySeconds));
        event.setLockedAt(null);

        outboxEventRepository.save(event);
    }

    @Transactional
    public void enqueueTaskCommand(TaskCommand command) {

        String payload;

        try {
            payload = objectMapper.writeValueAsString(command);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to serialize task command", e);
        }

        OutboxEvent event = new OutboxEvent();

        event.setAggregateType("EXECUTION");
        event.setAggregateId(command.executionId());
        event.setEventType("TASK_COMMAND_CREATED");
        event.setTopic("workflow-task-commands");
        event.setMessageKey(command.executionId().toString());
        event.setPayload(payload);
        event.setStatus("PENDING");

        outboxEventRepository.save(event);
    }
}

// What happens here:
// 1. PostgreSQL locks the selected pending rows.
// 2. The service changes their status to PUBLISHING.
// 3. The transaction commits, releasing the locks.
// 4. The method returns the event IDs for publishing outside the transaction.
// This keeps Kafka network calls out of the database transaction.
