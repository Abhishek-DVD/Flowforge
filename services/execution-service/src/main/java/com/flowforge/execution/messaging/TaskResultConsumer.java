
package com.flowforge.execution.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.execution.dto.TaskResult;
import com.flowforge.execution.service.ExecutionService;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TaskResultConsumer {

    private final ObjectMapper objectMapper;
    private final ExecutionService executionService;

    public TaskResultConsumer(
            ObjectMapper objectMapper,
            ExecutionService executionService) {
        this.objectMapper = objectMapper;
        this.executionService = executionService;
    }

    @KafkaListener(
            topics = "workflow-task-results",
            groupId = "execution-service-group")
    public void consume(String message) {

        try {
            TaskResult result =
                    objectMapper.readValue(message, TaskResult.class);

            if ("COMPLETED".equals(result.status())) {

                executionService.completeTask(
                        result.executionId(),
                        result.taskId(),
                        result.outputData(),
                        result.attemptNumber());

            } else if ("FAILED".equals(result.status())) {

                executionService.handleTaskFailure(
                        result.executionId(),
                        result.taskId(),
                        result.errorMessage(),
                        result.attemptNumber());

            } else {
                throw new IllegalArgumentException(
                        "Unsupported task result status: "
                                + result.status());
            }

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to process worker task result", e);
        }
    }
}
