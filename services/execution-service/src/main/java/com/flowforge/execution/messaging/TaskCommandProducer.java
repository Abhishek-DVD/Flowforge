package com.flowforge.execution.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.execution.dto.TaskCommand;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class TaskCommandProducer {

    private static final String TOPIC = "workflow-task-commands";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public TaskCommandProducer(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void sendTaskCommand(TaskCommand command) {

        try {
            String message = objectMapper.writeValueAsString(command);

            kafkaTemplate.send(
                    TOPIC,
                    command.executionId().toString(),
                    message
            );

        } catch (JsonProcessingException e) {
            throw new IllegalStateException(
                    "Failed to serialize task command", e);
        }
    }
}

//execution id is being used here as kafka key bevause
//Kafka sends messages with the same key to the same partition.
// This helps preserve message ordering for tasks belonging to one execution.
