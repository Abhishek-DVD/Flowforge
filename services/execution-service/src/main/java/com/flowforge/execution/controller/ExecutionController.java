package com.flowforge.execution.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.flowforge.execution.dto.ExecutionResponse;
import com.flowforge.execution.dto.ExecutionTaskResponse;
import com.flowforge.execution.dto.StartExecutionRequest;
import com.flowforge.execution.service.ExecutionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/executions")
public class ExecutionController {

    private final ExecutionService executionService;

    public ExecutionController(ExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping
    public ResponseEntity<ExecutionResponse> startExecution(
            @Valid @RequestBody StartExecutionRequest request,
            Authentication authentication,
            HttpServletRequest httpRequest) {

        System.out.println("START EXECUTION CONTROLLER HIT");

        UUID userId = UUID.fromString(authentication.getName());

        String token = httpRequest.getHeader(HttpHeaders.AUTHORIZATION);

        ExecutionResponse response = executionService.startExecution(
                request.workflowId(), userId, token);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ExecutionResponse>> getMyExecutions(
            Authentication authentication) {

        UUID userId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                executionService.getMyExecutions(userId));
    }

    @GetMapping("/{executionId}")
    public ResponseEntity<ExecutionResponse> getExecution(
            @PathVariable UUID executionId,
            Authentication authentication) {

        UUID userId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                executionService.getExecution(executionId, userId));
    }

    @PatchMapping("/{executionId}/cancel")
    public ResponseEntity<Void> cancelExecution(
            @PathVariable UUID executionId,
            Authentication authentication) {

        UUID userId = UUID.fromString(authentication.getName());

        executionService.cancelExecution(executionId, userId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{executionId}/tasks")
    public ResponseEntity<List<ExecutionTaskResponse>> getExecutionTasks(
            @PathVariable UUID executionId,
            Authentication authentication) {

        UUID userId = UUID.fromString(authentication.getName());

        return ResponseEntity.ok(
                executionService.getExecutionTasks(executionId, userId));
    }
}
