package com.flowforge.worker.messaging.producer;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flowforge.worker.dto.TaskResult;

@Component
public class TaskResultProducer {

    private static final String TOPIC = "workflow-task-results";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public TaskResultProducer(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publishResult(TaskResult result) {
        try {
            String message = objectMapper.writeValueAsString(result);

            kafkaTemplate.send(
                    TOPIC,
                    result.executionId().toString(),
                    message).get();

        } catch (JsonProcessingException e) {

            throw new IllegalStateException(
                    "Failed to serialize task result", e);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Interrupted while publishing task result", e);

        } catch (java.util.concurrent.ExecutionException e) {

            throw new IllegalStateException(
                    "Failed to publish task result to Kafka", e);
        }
    }

}
