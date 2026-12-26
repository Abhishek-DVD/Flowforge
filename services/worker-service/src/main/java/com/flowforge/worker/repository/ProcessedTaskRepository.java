
package com.flowforge.worker.repository;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.flowforge.worker.entity.ProcessedTask;

@Repository
public interface ProcessedTaskRepository
        extends JpaRepository<ProcessedTask, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO processed_tasks (
                id, task_id, execution_id, attempt_number,
                lease_token, status, created_at, updated_at
            )
            VALUES (
                :id, :taskId, :executionId, :attemptNumber,
                :leaseToken, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
            )
            ON CONFLICT (task_id, attempt_number) DO NOTHING
            """, nativeQuery = true)
    int claimTask(
            @Param("id") UUID id,
            @Param("taskId") UUID taskId,
            @Param("executionId") UUID executionId,
            @Param("attemptNumber") int attemptNumber,
            @Param("leaseToken") UUID leaseToken);

    @Modifying
    @Query("""
            UPDATE ProcessedTask p
            SET p.leaseToken = :newLeaseToken,
                p.updatedAt = CURRENT_TIMESTAMP
            WHERE p.taskId = :taskId
              AND p.attemptNumber = :attemptNumber
              AND p.status = 'PROCESSING'
              AND p.updatedAt < :staleBefore
            """)
    int reclaimStaleTask(
            @Param("taskId") UUID taskId,
            @Param("attemptNumber") int attemptNumber,
            @Param("staleBefore") Instant staleBefore,
            @Param("newLeaseToken") UUID newLeaseToken);

    @Modifying
    @Query("""
            UPDATE ProcessedTask p
            SET p.status = 'COMPLETED',
                p.outputData = :outputData,
                p.errorMessage = null,
                p.updatedAt = CURRENT_TIMESTAMP
            WHERE p.taskId = :taskId
              AND p.attemptNumber = :attemptNumber
              AND p.leaseToken = :leaseToken
              AND p.status = 'PROCESSING'
            """)
    int completeTaskWithLease(
            @Param("taskId") UUID taskId,
            @Param("attemptNumber") int attemptNumber,
            @Param("leaseToken") UUID leaseToken,
            @Param("outputData") Map<String, Object> outputData);

    @Modifying
    @Query("""
            UPDATE ProcessedTask p
            SET p.status = 'FAILED',
                p.errorMessage = :errorMessage,
                p.updatedAt = CURRENT_TIMESTAMP
            WHERE p.taskId = :taskId
              AND p.attemptNumber = :attemptNumber
              AND p.leaseToken = :leaseToken
              AND p.status = 'PROCESSING'
            """)
    int failTaskWithLease(
            @Param("taskId") UUID taskId,
            @Param("attemptNumber") int attemptNumber,
            @Param("leaseToken") UUID leaseToken,
            @Param("errorMessage") String errorMessage);

    Optional<ProcessedTask> findByTaskIdAndAttemptNumber(
            UUID taskId,
            int attemptNumber);

}

// How claimTask() works
// - Returns 1: This consumer successfully claimed the task attempt.
// - Returns 0: Another consumer already claimed or processed it.
// The unique database constraint ensures that concurrent consumers cannot both
// claim the same attempt.

// reclaimStaleTask
// This is an atomic database operation, so concurrent consumers cannot both
// successfully reclaim the same stale record.
// stale task means that the task is in processing state but not updated for a
// long time. It may be due to the worker crash or some other reason. So we can
// reclaim the stale task and process it again.
// This is a lease-expiry mechanism, not proof that the original worker has
// died. A paused worker could resume after expiry. We'll account for that
// limitation when integrating recovery.

// lease token
// We'll use this token to fence off old workers after a task is reclaimed.
