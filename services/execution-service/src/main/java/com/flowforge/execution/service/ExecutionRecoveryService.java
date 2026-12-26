package com.flowforge.execution.service;

import java.util.List;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;

import com.flowforge.execution.entity.ExecutionStatus;
import com.flowforge.execution.entity.TaskStatus;
import com.flowforge.execution.entity.WorkflowExecution;
import com.flowforge.execution.entity.WorkflowExecutionTask;
import com.flowforge.execution.repository.WorkflowExecutionRepository;
import com.flowforge.execution.repository.WorkflowExecutionTaskRepository;

@Service
public class ExecutionRecoveryService {

    private final ExecutionStatusService executionStatusService;

    @Value("${execution.task.max-attempts:3}")
    private int maxAttempts;

    private final WorkflowExecutionRepository executionRepository;
    private final WorkflowExecutionTaskRepository taskRepository;
    private final ExecutionTaskService executionTaskService;

    public ExecutionRecoveryService(
            WorkflowExecutionRepository executionRepository,
            WorkflowExecutionTaskRepository taskRepository,
            ExecutionTaskService executionTaskService,
            ExecutionStatusService executionStatusService) {
        this.executionRepository = executionRepository;
        this.taskRepository = taskRepository;
        this.executionTaskService = executionTaskService;
        this.executionStatusService = executionStatusService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void recoverInterruptedExecutions() {

        List<WorkflowExecution> executions = executionRepository.findByStatus(ExecutionStatus.RUNNING);

        for (WorkflowExecution candidate : executions) {

            WorkflowExecution execution = executionRepository
                    .findByIdForUpdate(candidate.getId())
                    .orElse(null);

            if (execution == null ||
                    execution.getStatus() != ExecutionStatus.RUNNING) {
                continue;
            }

            List<WorkflowExecutionTask> tasks = taskRepository.findByExecutionId(execution.getId());

            boolean attemptsExhausted = false;

            for (WorkflowExecutionTask task : tasks) {

                if (task.getStatus() != TaskStatus.RUNNING) {
                    continue;
                }

                if (task.getAttemptCount() >= maxAttempts) {

                    task.setStatus(TaskStatus.FAILED);
                    task.setCompletedAt(Instant.now());
                    task.setErrorMessage(
                            "Maximum attempts reached during execution recovery");

                    taskRepository.save(task);
                    attemptsExhausted = true;

                } else {

                    task.setStatus(TaskStatus.PENDING);
                    task.setStartedAt(null);

                    taskRepository.save(task);
                }
            }

            if (attemptsExhausted) {
                executionStatusService.updateExecutionStatus(execution.getId());
                continue;
            }

            executionTaskService.startNextTask(execution);
        }
    }
}

// Recovery locks the parent execution before modifying tasks.
// It rechecks the latest execution status after acquiring the lock.
// A concurrent cancellation or result-processing transaction must finish before
// recovery proceeds.
