package com.flowforge.execution.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import com.flowforge.execution.entity.TaskStatus;

public record ExecutionTaskResponse(
        UUID id,
        UUID nodeId,
        String nodeKey,
        String nodeType,
        TaskStatus status,
        Map<String, Object> outputData,
        Integer attemptCount,
        String errorMessage,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt
) {}
