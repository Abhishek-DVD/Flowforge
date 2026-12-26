package com.flowforge.execution.dto;

import java.util.Map;
import java.util.UUID;

public record TaskResult(
        UUID executionId,
        UUID taskId,
        String status,
        Map<String, Object> outputData,
        String errorMessage,
        int attemptNumber
) {}
