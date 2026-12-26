package com.flowforge.execution.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.flowforge.execution.entity.WorkflowExecutionTask;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WorkflowExecutionTaskRepository
                extends JpaRepository<WorkflowExecutionTask, UUID> {

        List<WorkflowExecutionTask> findByExecutionId(UUID executionId);

        Optional<WorkflowExecutionTask> findByIdAndExecutionId(
                        UUID id, UUID executionId);

        boolean existsByExecutionIdAndNodeId(
                        UUID executionId, UUID nodeId);

        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        SELECT t FROM WorkflowExecutionTask t
                        WHERE t.id = :taskId
                        AND t.executionId = :executionId
                        """)
        Optional<WorkflowExecutionTask> findByIdAndExecutionIdForUpdate(
                        @Param("taskId") UUID taskId,
                        @Param("executionId") UUID executionId);

        List<WorkflowExecutionTask> findByExecutionIdOrderByCreatedAtAsc(
                        UUID executionId);
}
