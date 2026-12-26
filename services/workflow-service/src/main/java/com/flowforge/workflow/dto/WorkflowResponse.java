package com.flowforge.workflow.dto;

import com.flowforge.workflow.entity.WorkflowStatus;
import java.time.Instant;
import java.util.UUID;

public record WorkflowResponse(
    UUID id,
    String name,
    String description,
    WorkflowStatus status,
    UUID ownerId,
    Integer versionNumber,
    Instant createdAt,
    Instant updatedAt
) {}
