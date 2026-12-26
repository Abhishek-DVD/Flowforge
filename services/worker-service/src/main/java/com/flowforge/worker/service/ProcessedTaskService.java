
package com.flowforge.worker.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.flowforge.worker.entity.ProcessedTask;
import com.flowforge.worker.repository.ProcessedTaskRepository;

@Service
public class ProcessedTaskService {

    private final ProcessedTaskRepository repository;

    public ProcessedTaskService(ProcessedTaskRepository repository) {
        this.repository = repository;
    }

    // Initial atomic claim with a new lease token
    @Transactional
    public Optional<UUID> claimTaskWithLease(
            UUID taskId,
            UUID executionId,
            int attemptNumber) {

        UUID leaseToken = UUID.randomUUID();

        int inserted = repository.claimTask(
                UUID.randomUUID(),
                taskId,
                executionId,
                attemptNumber,
                leaseToken
        );

        return inserted == 1
                ? Optional.of(leaseToken)
                : Optional.empty();
    }

    // Reclaim an expired PROCESSING attempt
    @Transactional
    public Optional<UUID> reclaimStaleTask(
            UUID taskId,
            int attemptNumber,
            Duration leaseTimeout) {

        if (leaseTimeout == null || leaseTimeout.isZero()
                || leaseTimeout.isNegative()) {
            throw new IllegalArgumentException(
                    "Lease timeout must be positive");
        }

        UUID newLeaseToken = UUID.randomUUID();
        Instant staleBefore = Instant.now().minus(leaseTimeout);

        int updated = repository.reclaimStaleTask(
                taskId,
                attemptNumber,
                staleBefore,
                newLeaseToken
        );

        return updated == 1
                ? Optional.of(newLeaseToken)
                : Optional.empty();
    }

    // Find an existing task attempt
    @Transactional(readOnly = true)
    public Optional<ProcessedTask> findTask(
            UUID taskId,
            int attemptNumber) {

        return repository.findByTaskIdAndAttemptNumber(
                taskId,
                attemptNumber
        );
    }

    // Complete only if this worker still owns the lease
    @Transactional
    public boolean completeTaskWithLease(
            UUID taskId,
            int attemptNumber,
            UUID leaseToken,
            Map<String, Object> outputData) {

        int updated = repository.completeTaskWithLease(
                taskId,
                attemptNumber,
                leaseToken,
                outputData
        );

        return updated == 1;
    }

    // Fail only if this worker still owns the lease
    @Transactional
    public boolean failTaskWithLease(
            UUID taskId,
            int attemptNumber,
            UUID leaseToken,
            String errorMessage) {

        int updated = repository.failTaskWithLease(
                taskId,
                attemptNumber,
                leaseToken,
                errorMessage
        );

        return updated == 1;
    }
}
