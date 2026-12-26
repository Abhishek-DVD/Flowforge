package com.flowforge.execution.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.flowforge.execution.client.WorkflowServiceClient;
import com.flowforge.execution.dto.ExecutionResponse;
import com.flowforge.execution.dto.ExecutionTaskResponse;
import com.flowforge.execution.dto.WorkflowDetailsResponse;
import com.flowforge.execution.dto.WorkflowGraphResponse;
import com.flowforge.execution.entity.ExecutionStatus;
import com.flowforge.execution.entity.WorkflowExecution;
import com.flowforge.execution.entity.WorkflowExecutionTask;
import com.flowforge.execution.repository.WorkflowExecutionRepository;

@Service
public class ExecutionService {

        private final WorkflowExecutionRepository executionRepository;
        private final WorkflowServiceClient workflowClient;
        private final ExecutionTaskService executionTaskService;
        private final ExecutionStatusService executionStatusService;

        public ExecutionService(
                        WorkflowExecutionRepository executionRepository,
                        WorkflowServiceClient workflowClient,
                        ExecutionTaskService executionTaskService,
                        ExecutionStatusService executionStatusService) {
                this.executionRepository = executionRepository;
                this.workflowClient = workflowClient;
                this.executionTaskService = executionTaskService;
                this.executionStatusService = executionStatusService;
        }

        @Transactional
        public ExecutionResponse startExecution(
                        UUID workflowId, UUID userId, String token) {

                // 1. Fetch workflow details
                WorkflowDetailsResponse workflow = workflowClient.getWorkflow(workflowId, token);

                // 2. Check workflow status
                if (!"ACTIVE".equals(workflow.status())) {
                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Only ACTIVE workflows can be executed");
                }

                // 3. Fetch workflow graph
                WorkflowGraphResponse graph = workflowClient.getWorkflowGraph(workflowId, token);

                // 4. Create immutable snapshot
                Map<String, Object> snapshot = Map.of(
                                "workflowId", graph.workflowId(),
                                "versionNumber", graph.versionNumber(),
                                "nodes", graph.nodes(),
                                "edges", graph.edges());

                // 5. Create execution record
                WorkflowExecution execution = new WorkflowExecution();

                execution.setId(UUID.randomUUID());
                execution.setWorkflowId(workflowId);
                execution.setWorkflowVersion(graph.versionNumber());
                execution.setUserId(userId);
                execution.setStatus(ExecutionStatus.PENDING);
                execution.setWorkflowSnapshot(snapshot);

                // we did this because we want to set the createdAt timestamp to the current
                // time
                execution = executionRepository.save(execution);

                executionTaskService.initializeTasks(execution);

                executionStatusService.updateStatus(
                                execution.getId(),
                                ExecutionStatus.RUNNING);

                execution.setStatus(ExecutionStatus.RUNNING);
                execution.setStartedAt(Instant.now());

                executionTaskService.startNextTask(execution);

                // 6. Return response
                return mapToResponse(execution);
        }

        @Transactional(readOnly = true)
        public ExecutionResponse getExecution(UUID executionId, UUID userId) {

                WorkflowExecution execution = executionRepository
                                .findByIdAndUserId(executionId, userId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Execution not found"));

                return mapToResponse(execution);
        }

        @Transactional(readOnly = true)
        public List<ExecutionResponse> getMyExecutions(UUID userId) {

                return executionRepository.findByUserId(userId)
                                .stream()
                                .map(this::mapToResponse)
                                .toList();
        }

        @Transactional
        public WorkflowExecutionTask completeTask(
                        UUID executionId,
                        UUID taskId,
                        Map<String, Object> outputData,
                        int attemptNumber) {

                // Lock parent execution first.
                WorkflowExecution execution = executionRepository
                                .findByIdForUpdate(executionId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Execution not found"));

                // Ignore results for executions that are no longer running.
                if (execution.getStatus() != ExecutionStatus.RUNNING) {
                        return null;
                }

                // Complete task with atomic attempt validation.
                WorkflowExecutionTask completedTask = executionTaskService.completeTask(
                                executionId, taskId, outputData, attemptNumber);

                if (completedTask == null) {
                        return null;
                }

                executionStatusService.updateExecutionStatus(executionId);

                if (execution.getStatus() == ExecutionStatus.RUNNING) {
                        executionTaskService.startNextTask(execution);
                }

                return completedTask;
        }

        @Transactional
        public WorkflowExecutionTask failTask(
                        UUID executionId,
                        UUID taskId,
                        String errorMessage) {

                WorkflowExecution execution = executionRepository
                                .findByIdForUpdate(executionId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Execution not found"));

                if (execution.getStatus() != ExecutionStatus.RUNNING) {
                        return null;
                }

                WorkflowExecutionTask failedTask = executionTaskService.failTask(
                                executionId, taskId, errorMessage);

                executionStatusService.updateExecutionStatus(executionId);

                return failedTask;
        }

        @Transactional
        public void handleTaskFailure(
                        UUID executionId,
                        UUID taskId,
                        String errorMessage,
                        int attemptNumber) {

                // Lock parent execution first.
                WorkflowExecution execution = executionRepository
                                .findByIdForUpdate(executionId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Execution not found"));

                // Ignore failures for terminal executions.
                if (execution.getStatus() != ExecutionStatus.RUNNING) {
                        return;
                }

                // Validate that this is the current running attempt.
                if (!executionTaskService.isCurrentRunningAttempt(
                                executionId, taskId, attemptNumber)) {
                        return;
                }

                boolean retryScheduled = executionTaskService.retryTask(
                                executionId, taskId);

                if (retryScheduled) {
                        // Redispatch the task as the next attempt.
                        executionTaskService.startNextTask(execution);
                } else {
                        // Maximum attempts exhausted.
                        executionTaskService.failTask(
                                        executionId, taskId, errorMessage);

                        execution.setErrorMessage(
                                        errorMessage != null && !errorMessage.isBlank()
                                                        ? errorMessage
                                                        : "Task execution failed");

                        executionRepository.save(execution);

                        executionStatusService.updateExecutionStatus(executionId);
                }
        }

        @Transactional
        public void cancelExecution(UUID executionId, UUID userId) {

                // Lock parent execution first.
                WorkflowExecution execution = executionRepository
                                .findByIdForUpdate(executionId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Execution not found"));

                // Verify ownership.
                if (!execution.getUserId().equals(userId)) {
                        throw new ResponseStatusException(
                                        HttpStatus.NOT_FOUND, "Execution not found");
                }

                if (execution.getStatus() != ExecutionStatus.PENDING &&
                                execution.getStatus() != ExecutionStatus.RUNNING) {

                        throw new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "Only pending or running executions can be cancelled");
                }

                executionStatusService.updateStatus(
                                executionId, ExecutionStatus.CANCELLED);

                executionTaskService.cancelPendingTasks(executionId);
        }

        @Transactional(readOnly = true)
        public List<ExecutionTaskResponse> getExecutionTasks(
                        UUID executionId, UUID userId) {

                // Verify that this execution belongs to the authenticated user.
                executionRepository.findByIdAndUserId(executionId, userId)
                                .orElseThrow(() -> new ResponseStatusException(
                                                HttpStatus.NOT_FOUND, "Execution not found"));

                return executionTaskService.getExecutionTasks(executionId)
                                .stream()
                                .map(task -> new ExecutionTaskResponse(
                                                task.getId(),
                                                task.getNodeId(),
                                                task.getNodeKey(),
                                                task.getNodeType(),
                                                task.getStatus(),
                                                task.getOutputData(),
                                                task.getAttemptCount(),
                                                task.getErrorMessage(),
                                                task.getStartedAt(),
                                                task.getCompletedAt(),
                                                task.getCreatedAt()))
                                .toList();
        }

        private ExecutionResponse mapToResponse(
                        WorkflowExecution execution) {

                return new ExecutionResponse(
                                execution.getId(),
                                execution.getWorkflowId(),
                                execution.getWorkflowVersion(),
                                execution.getStatus(),
                                execution.getStartedAt(),
                                execution.getCompletedAt(),
                                execution.getErrorMessage(),
                                execution.getCreatedAt());
        }
}

// PENDING: Execution record is created but tasks haven't started.
// workflowSnapshot: Stores the exact graph version being executed.
// userId: Comes from the authenticated JWT, not the request body.
// @Transactional: Ensures the execution record is saved atomically.
// Workflow Service checks ownership using the forwarded JWT.
// We don't trust a workflow ID alone.

// Because Spring Data JPA may use merge() for our manually assigned UUID. The
// returned object can be different from the original object,
// and the @PrePersist callback populates timestamps on the managed object.

// completeTask
// Marks the current task as COMPLETED.
// Checks the status of all tasks.
// Marks the overall execution COMPLETED if all tasks are finished.

// cancelExecution
// his does not stop a task already executing inside a Worker. It prevents
// further tasks from starting.

// 1. Parent execution is locked first.
// 2. Terminal executions cannot accept late task results.
// 3. Task-level locking and attempt validation remain unchanged.
// 4. The next task starts within the same transaction.
// The parent lock remains held until the transaction commits.

// Parent execution lock is acquired first.
// Late failure results cannot retry tasks after cancellation or completion.
// Existing attempt validation remains intact.
// Retry and terminal failure behavior stays unchanged.
