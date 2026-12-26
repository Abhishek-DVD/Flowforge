
package com.flowforge.execution.client;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.flowforge.execution.dto.WorkflowDetailsResponse;
import com.flowforge.execution.dto.WorkflowGraphResponse;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;

@Component
public class WorkflowServiceClient {

    private final RestClient restClient;

    public WorkflowServiceClient(
            @Value("${workflow-service.base-url}") String baseUrl) {

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .build();
    }

    @CircuitBreaker(name = "workflowService", fallbackMethod = "getWorkflowFallback")
    public WorkflowDetailsResponse getWorkflow(
            UUID workflowId, String token) {

        return restClient.get()
                .uri("/api/workflows/{id}", workflowId)
                .header(HttpHeaders.AUTHORIZATION, token)
                .retrieve()
                .body(WorkflowDetailsResponse.class);
    }

    private WorkflowDetailsResponse getWorkflowFallback(
            UUID workflowId, String token, Throwable exception) {

        throw new IllegalStateException(
                "Workflow Service is temporarily unavailable. Please try again later.",
                exception);
    }

    @CircuitBreaker(name = "workflowService", fallbackMethod = "getWorkflowGraphFallback")
    public WorkflowGraphResponse getWorkflowGraph(
            UUID workflowId, String token) {

        return restClient.get()
                .uri("/api/workflows/{id}/graph", workflowId)
                .header(HttpHeaders.AUTHORIZATION, token)
                .retrieve()
                .body(WorkflowGraphResponse.class);
    }

    private WorkflowGraphResponse getWorkflowGraphFallback(
            UUID workflowId, String token, Throwable exception) {

        throw new IllegalStateException(
                "Workflow Service graph is temporarily unavailable. Please try again later.",
                exception);
    }
}
