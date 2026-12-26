package com.flowforge.worker.messaging.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.worker.dto.TaskCommand;
import com.flowforge.worker.service.TaskExecutionService;

@Component
public class TaskCommandConsumer {

    private final ObjectMapper objectMapper;
    private final TaskExecutionService taskExecutionService;

    public TaskCommandConsumer(
            ObjectMapper objectMapper,
            TaskExecutionService taskExecutionService) {
        this.objectMapper = objectMapper;
        this.taskExecutionService = taskExecutionService;
    }

    @KafkaListener(topics = "workflow-task-commands", groupId = "worker-service-group")
    public void consume(
            String message,
            Acknowledgment acknowledgment) {

        try {
            TaskCommand command = objectMapper.readValue(message, TaskCommand.class);

            taskExecutionService.executeTask(command);

            acknowledgment.acknowledge();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "Failed to process task command", e);
        }
    }
}
