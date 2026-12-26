package com.flowforge.execution.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flowforge.execution.entity.ExecutionStatus;
import com.flowforge.execution.entity.TaskStatus;
import com.flowforge.execution.entity.WorkflowExecution;
import com.flowforge.execution.entity.WorkflowExecutionTask;
import com.flowforge.execution.repository.WorkflowExecutionRepository;
import com.flowforge.execution.repository.WorkflowExecutionTaskRepository;

@Service
public class ExecutionStatusService {

    private final WorkflowExecutionRepository repository;
    private final WorkflowExecutionTaskRepository taskRepository;

    public ExecutionStatusService(WorkflowExecutionRepository repository,
            WorkflowExecutionTaskRepository taskRepository) {
        this.repository = repository;
        this.taskRepository = taskRepository;
    }

    @Transactional
    public void updateStatus(UUID executionId, ExecutionStatus newStatus) {

        WorkflowExecution execution = repository.findById(executionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Execution not found"));

        ExecutionStatus currentStatus = execution.getStatus();

        boolean validTransition = switch (currentStatus) {
            case PENDING -> newStatus == ExecutionStatus.RUNNING
                    || newStatus == ExecutionStatus.CANCELLED;

            case RUNNING -> newStatus == ExecutionStatus.COMPLETED
                    || newStatus == ExecutionStatus.FAILED
                    || newStatus == ExecutionStatus.CANCELLED;

            default -> false;
        };

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid execution status transition");
        }

        execution.setStatus(newStatus);

        if (newStatus == ExecutionStatus.RUNNING) {
            execution.setStartedAt(Instant.now());
        }

        if (newStatus == ExecutionStatus.COMPLETED
                || newStatus == ExecutionStatus.FAILED
                || newStatus == ExecutionStatus.CANCELLED) {
            execution.setCompletedAt(Instant.now());
        }
    }

    @Transactional
    public void updateExecutionStatus(UUID executionId) {

        WorkflowExecution execution = repository.findById(executionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Execution not found"));

        //This prevents an already completed or cancelled execution from being modified again.
        if (execution.getStatus() == ExecutionStatus.COMPLETED ||
                execution.getStatus() == ExecutionStatus.FAILED ||
                execution.getStatus() == ExecutionStatus.CANCELLED) {
            return;
        }

        List<WorkflowExecutionTask> tasks = taskRepository.findByExecutionId(executionId);

        if (tasks.isEmpty()) {
            return;
        }

        boolean hasFailed = tasks.stream()
                .anyMatch(task -> task.getStatus() == TaskStatus.FAILED);

        boolean allFinished = tasks.stream()
                .allMatch(task -> task.getStatus() == TaskStatus.COMPLETED ||
                        task.getStatus() == TaskStatus.SKIPPED);

        if (hasFailed) {
            execution.setStatus(ExecutionStatus.FAILED);
            execution.setCompletedAt(Instant.now());

        } else if (allFinished) {
            execution.setStatus(ExecutionStatus.COMPLETED);
            execution.setCompletedAt(Instant.now());

        } else {
            execution.setStatus(ExecutionStatus.RUNNING);

            if (execution.getStartedAt() == null) {
                execution.setStartedAt(Instant.now());
            }
        }
    }

}

// PENDING → RUNNING: Execution begins.
// RUNNING → COMPLETED: All tasks succeed.
// RUNNING → FAILED: A task fails.
// PENDING/RUNNING → CANCELLED: Execution is cancelled.
// Terminal states cannot transition again.
