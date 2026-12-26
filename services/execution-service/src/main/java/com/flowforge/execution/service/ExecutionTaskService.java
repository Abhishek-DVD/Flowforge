package com.flowforge.execution.service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;

import com.flowforge.execution.dto.TaskCommand;
import com.flowforge.execution.entity.ExecutionStatus;
import com.flowforge.execution.entity.TaskStatus;
import com.flowforge.execution.entity.WorkflowExecution;
import com.flowforge.execution.entity.WorkflowExecutionTask;
import com.flowforge.execution.messaging.TaskCommandProducer;
import com.flowforge.execution.service.OutboxService;
import com.flowforge.execution.repository.WorkflowExecutionTaskRepository;

@Service
public class ExecutionTaskService {

    private final WorkflowExecutionTaskRepository taskRepository;
    private final OutboxService outboxService;

    @Value("${execution.task.max-attempts:3}")
    private int maxAttempts;

    public ExecutionTaskService(
            WorkflowExecutionTaskRepository taskRepository,
            OutboxService outboxService) {
        this.taskRepository = taskRepository;
        this.outboxService = outboxService;
    }

    @Transactional
    public void initializeTasks(WorkflowExecution execution) {

        Map<String, Object> snapshot = execution.getWorkflowSnapshot();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> nodes = (List<Map<String, Object>>) snapshot.get("nodes");

        for (Map<String, Object> node : nodes) {

            WorkflowExecutionTask task = new WorkflowExecutionTask();

            task.setId(UUID.randomUUID());
            task.setExecutionId(execution.getId());

            task.setNodeId(UUID.fromString(node.get("id").toString()));
            task.setNodeKey(node.get("nodeKey").toString());
            task.setNodeType(node.get("nodeType").toString());

            task.setStatus(TaskStatus.PENDING);
            task.setAttemptCount(0);

            taskRepository.save(task);
        }
    }

    @Transactional
    public WorkflowExecutionTask startNextTask(WorkflowExecution execution) {

        // Tasks should only be dispatched when the overall execution is RUNNING
        // This also protects against accidentally restarting completed or failed
        // executions during recovery.
        if (execution.getStatus() != ExecutionStatus.RUNNING) {
            return null;
        }

        List<UUID> executionOrder = getExecutionOrder(execution);

        List<WorkflowExecutionTask> tasks = taskRepository.findByExecutionId(execution.getId());

        Map<UUID, WorkflowExecutionTask> taskMap = tasks.stream()
                .collect(Collectors.toMap(
                        WorkflowExecutionTask::getNodeId,
                        Function.identity()));

        for (UUID nodeId : executionOrder) {

            WorkflowExecutionTask task = taskMap.get(nodeId);

            if (task == null) {
                throw new IllegalStateException("Task not found: " + nodeId);
            }

            if (task.getStatus() == TaskStatus.COMPLETED ||
                    task.getStatus() == TaskStatus.SKIPPED) {
                continue;
            }

            if (task.getStatus() != TaskStatus.PENDING) {
                return null;
            }

            task.setStatus(TaskStatus.RUNNING);
            task.setStartedAt(Instant.now());
            task.setAttemptCount(task.getAttemptCount() + 1);

            WorkflowExecutionTask savedTask = taskRepository.save(task);

            publishTaskCommand(execution, savedTask);

            return savedTask;
        }

        return null;
    }

    @Transactional
    public WorkflowExecutionTask completeTask(
            UUID executionId,
            UUID taskId,
            Map<String, Object> outputData, int attemptNumber) {

        WorkflowExecutionTask task = taskRepository
                .findByIdAndExecutionIdForUpdate(taskId, executionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Task not found"));

        if (task.getStatus() != TaskStatus.RUNNING
                || task.getAttemptCount() != attemptNumber) {
            return null;
        }

        task.setOutputData(outputData);
        task.setStatus(TaskStatus.COMPLETED);
        task.setCompletedAt(Instant.now());

        return taskRepository.save(task);
    }

    @Transactional
    public WorkflowExecutionTask failTask(
            UUID executionId,
            UUID taskId,
            String errorMessage) {

        WorkflowExecutionTask task = taskRepository
                .findByIdAndExecutionId(taskId, executionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Task not found"));

        if (task.getStatus() != TaskStatus.RUNNING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only running tasks can be failed");
        }

        task.setStatus(TaskStatus.FAILED);
        task.setErrorMessage(errorMessage);
        task.setCompletedAt(Instant.now());

        return taskRepository.save(task);
    }

    @SuppressWarnings("unchecked")
    public List<UUID> getExecutionOrder(WorkflowExecution execution) {

        Map<String, Object> snapshot = execution.getWorkflowSnapshot();

        List<Map<String, Object>> nodes = (List<Map<String, Object>>) snapshot.get("nodes");

        List<Map<String, Object>> edges = (List<Map<String, Object>>) snapshot.get("edges");

        Map<UUID, List<UUID>> adjacency = new LinkedHashMap<>();
        Map<UUID, Integer> indegree = new LinkedHashMap<>();

        // Initialize nodes
        for (Map<String, Object> node : nodes) {
            UUID nodeId = UUID.fromString(node.get("id").toString());

            adjacency.put(nodeId, new ArrayList<>());
            indegree.put(nodeId, 0);
        }

        // Build graph
        for (Map<String, Object> edge : edges) {
            UUID source = UUID.fromString(edge.get("sourceNodeId").toString());
            UUID target = UUID.fromString(edge.get("targetNodeId").toString());

            if (!adjacency.containsKey(source) || !adjacency.containsKey(target)) {
                throw new IllegalStateException("Invalid workflow edge");
            }

            adjacency.get(source).add(target);
            indegree.put(target, indegree.get(target) + 1);
        }

        // Find nodes with no dependencies
        Queue<UUID> queue = new ArrayDeque<>();

        indegree.forEach((id, count) -> {
            if (count == 0) {
                queue.add(id);
            }
        });

        List<UUID> executionOrder = new ArrayList<>();

        // Topological sort
        while (!queue.isEmpty()) {
            UUID current = queue.poll();
            executionOrder.add(current);

            for (UUID neighbor : adjacency.get(current)) {
                int remaining = indegree.merge(neighbor, -1, Integer::sum);

                if (remaining == 0) {
                    queue.add(neighbor);
                }
            }
        }

        if (executionOrder.size() != nodes.size()) {
            throw new IllegalStateException("Workflow contains a cycle");
        }

        return executionOrder;
    }

    @SuppressWarnings("unchecked")
    private void publishTaskCommand(
            WorkflowExecution execution,
            WorkflowExecutionTask task) {

        List<Map<String, Object>> nodes = (List<Map<String, Object>>) execution
                .getWorkflowSnapshot().get("nodes");

        Map<String, Object> node = nodes.stream()
                .filter(n -> n.get("id").toString()
                        .equals(task.getNodeId().toString()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Node not found"));

        Map<String, Object> configuration = (Map<String, Object>) node.get("configuration");

        TaskCommand command = new TaskCommand(
                execution.getId(),
                task.getId(),
                execution.getWorkflowId(),
                task.getNodeId(),
                task.getNodeKey(),
                task.getNodeType(),
                configuration,
                task.getInputData(),
                task.getAttemptCount());

        // The task's RUNNING status update and its Outbox event insertion now
        // participate in the same database transaction.
        // Kafka publishing happens asynchronously through OutboxPublisher
        outboxService.enqueueTaskCommand(command);
    }

    @Transactional
    public void cancelPendingTasks(UUID executionId) {

        List<WorkflowExecutionTask> tasks = taskRepository.findByExecutionId(executionId);

        for (WorkflowExecutionTask task : tasks) {

            if (task.getStatus() == TaskStatus.PENDING ||
                    task.getStatus() == TaskStatus.RUNNING) {

                task.setStatus(TaskStatus.SKIPPED);
                task.setCompletedAt(Instant.now());
                task.setErrorMessage("Execution cancelled");

                taskRepository.save(task);
            }
        }
    }

    @Transactional
    public boolean retryTask(UUID executionId, UUID taskId) {

        WorkflowExecutionTask task = taskRepository
                .findByIdAndExecutionIdForUpdate(taskId, executionId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Task not found"));

        if (task.getStatus() != TaskStatus.RUNNING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Only running tasks can be retried");
        }

        if (task.getAttemptCount() >= maxAttempts) {
            return false;
        }

        task.setStatus(TaskStatus.PENDING);
        task.setStartedAt(null);
        task.setCompletedAt(null);
        task.setErrorMessage(null);

        taskRepository.save(task);

        return true;
    }

    // This checks the database rather than trusting the Kafka message.
    @Transactional
    public boolean isCurrentRunningAttempt(
            UUID executionId,
            UUID taskId,
            int attemptNumber) {

        return taskRepository
                .findByIdAndExecutionIdForUpdate(taskId, executionId)
                .map(task -> task.getStatus() == TaskStatus.RUNNING
                        && task.getAttemptCount() == attemptNumber)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public List<WorkflowExecutionTask> getExecutionTasks(UUID executionId) {
        return taskRepository.findByExecutionIdOrderByCreatedAtAsc(executionId);
    }

}

// When an execution starts:
// 1. We read the saved workflow snapshot.
// 2. Extract its nodes.
// 3. Create one task record per node.
// 4. Associate each task with the execution ID.
// 5. Initially mark every task as PENDING.

// What this does:(startNextTask)
// 1. Calculates the topological execution order.
// 2. Finds the first pending task.
// 3. Marks it RUNNING and records its start time.
// 4. Returns the task so the orchestrator can dispatch it later.

// getExecutionOrder
// Skips completed or skipped tasks.
// Stops if a task has failed.
// Returns an already-running task.
// Otherwise marks the next pending task as RUNNING.

// completeTask()
// A task is marked RUNNING.
// Worker executes it.
// Worker returns its output.
// This method marks it COMPLETED.
