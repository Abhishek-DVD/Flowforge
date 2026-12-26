
package com.flowforge.worker.service;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.flowforge.worker.dto.TaskCommand;
import com.flowforge.worker.dto.TaskResult;
import com.flowforge.worker.entity.ProcessedTask;
import com.flowforge.worker.messaging.producer.TaskResultProducer;
import com.flowforge.worker.service.handler.TaskHandler;

@Service
public class TaskExecutionService {

    private final Duration leaseTimeout;

    private final TaskHandlerRegistry handlerRegistry;
    private final TaskResultProducer resultProducer;
    private final ProcessedTaskService processedTaskService;

    public TaskExecutionService(
            TaskHandlerRegistry handlerRegistry,
            TaskResultProducer resultProducer,
            ProcessedTaskService processedTaskService,
            @Value("${flowforge.worker.lease-timeout:5m}") Duration leaseTimeout) {

        this.handlerRegistry = handlerRegistry;
        this.resultProducer = resultProducer;
        this.processedTaskService = processedTaskService;
        this.leaseTimeout = leaseTimeout;
    }

    public void executeTask(TaskCommand command) {

        Optional<UUID> claimedLease = processedTaskService.claimTaskWithLease(
                command.taskId(),
                command.executionId(),
                command.attemptNumber());

        UUID leaseToken;

        if (claimedLease.isPresent()) {
            leaseToken = claimedLease.get();
        } else {
            Optional<UUID> reclaimedLease = processedTaskService.reclaimStaleTask(
                    command.taskId(),
                    command.attemptNumber(),
                    leaseTimeout);

            if (reclaimedLease.isPresent()) {
                leaseToken = reclaimedLease.get();
            } else {
                handleDuplicate(command);
                return;
            }
        }

        executeWithLease(command, leaseToken);
    }

    private void executeWithLease(
            TaskCommand command,
            UUID leaseToken) {

        TaskResult result;

        // Execute handler separately from database updates.
        try {
            TaskHandler handler = handlerRegistry.getHandler(command.nodeType());

            Map<String, Object> output = handler.execute(command);

            result = new TaskResult(
                    command.executionId(),
                    command.taskId(),
                    "COMPLETED",
                    output,
                    null,
                    command.attemptNumber());

        } catch (Exception e) {

            String errorMessage = e.getMessage() != null
                    ? e.getMessage()
                    : "Task execution failed";

            result = new TaskResult(
                    command.executionId(),
                    command.taskId(),
                    "FAILED",
                    null,
                    errorMessage,
                    command.attemptNumber());
        }

        // Persist result only if this worker still owns the lease.
        boolean saved;

        if ("COMPLETED".equals(result.status())) {

            saved = processedTaskService.completeTaskWithLease(
                    command.taskId(),
                    command.attemptNumber(),
                    leaseToken,
                    result.outputData());

        } else {

            saved = processedTaskService.failTaskWithLease(
                    command.taskId(),
                    command.attemptNumber(),
                    leaseToken,
                    result.errorMessage());
        }

        if (!saved) {
            throw new IllegalStateException(
                    "Task lease was lost. Result was not published.");
        }

        // Publish only after successfully persisting the result.
        resultProducer.publishResult(result);
    }

    private void handleDuplicate(TaskCommand command) {

        Optional<ProcessedTask> existing = processedTaskService.findTask(
                command.taskId(),
                command.attemptNumber());

        ProcessedTask task = existing.orElseThrow(() -> new IllegalStateException(
                "Task claim conflict but record was not found"));

        if ("PROCESSING".equals(task.getStatus())) {
            throw new IllegalStateException(
                    "Task attempt is already being processed");
        }

        TaskResult result = new TaskResult(
                command.executionId(),
                command.taskId(),
                task.getStatus(),
                task.getOutputData(),
                task.getErrorMessage(),
                command.attemptNumber());

        // Republish stored result without executing handler again.
        resultProducer.publishResult(result);
    }
}
