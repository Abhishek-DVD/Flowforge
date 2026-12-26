package com.flowforge.execution.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.flowforge.execution.entity.OutboxEvent;

import org.springframework.transaction.annotation.Transactional;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, UUID> {

    @Query(value = """
            SELECT *
            FROM outbox_events
            WHERE status = 'PENDING'
              AND next_attempt_at <= CURRENT_TIMESTAMP
            ORDER BY created_at
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEvent> findPendingForUpdate(
            @Param("batchSize") int batchSize);

    @Modifying
    @Transactional
    @Query(value = """
            UPDATE outbox_events
            SET status = 'PENDING',
                locked_at = NULL,
                next_attempt_at = CURRENT_TIMESTAMP
            WHERE status = 'PUBLISHING'
              AND locked_at < CURRENT_TIMESTAMP - INTERVAL '2 minutes'
            """, nativeQuery = true)
    int recoverStaleEvents();

}

// Why FOR UPDATE SKIP LOCKED?
// - FOR UPDATE locks the selected rows while the transaction is active.
// - SKIP LOCKED lets another publisher skip rows already claimed by the first.
// - This supports multiple publisher instances without competing over the same
// pending events.
