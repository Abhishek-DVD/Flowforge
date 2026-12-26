package com.flowforge.execution.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.flowforge.execution.entity.ExecutionStatus;
import com.flowforge.execution.entity.WorkflowExecution;

import jakarta.persistence.LockModeType;

public interface WorkflowExecutionRepository
        extends JpaRepository<WorkflowExecution, UUID> {

    List<WorkflowExecution> findByUserId(UUID userId);


    Optional<WorkflowExecution> findByIdAndUserId(
            UUID id, UUID userId);

    List<WorkflowExecution> findByWorkflowIdAndUserId(
            UUID workflowId, UUID userId);

    List<WorkflowExecution> findByStatus(ExecutionStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("""
        SELECT e FROM WorkflowExecution e
        WHERE e.id = :executionId
        """)
Optional<WorkflowExecution> findByIdForUpdate(
        @Param("executionId") UUID executionId);
}
