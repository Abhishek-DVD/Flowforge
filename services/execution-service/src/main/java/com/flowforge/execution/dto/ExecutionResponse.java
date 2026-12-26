package com.flowforge.execution.dto;

import java.time.Instant;
import java.util.UUID;

import com.flowforge.execution.entity.ExecutionStatus;

public record ExecutionResponse(
        UUID id,
        UUID workflowId,
        Integer workflowVersion,
        ExecutionStatus status,
        Instant startedAt,
        Instant completedAt,
        String errorMessage,
        Instant createdAt
) {}
