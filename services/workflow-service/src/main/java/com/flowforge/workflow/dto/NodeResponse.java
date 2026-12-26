package com.flowforge.workflow.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record NodeResponse(
    UUID id,
    UUID workflowId,
    String nodeKey,
    String name,
    String nodeType,
    Map<String, Object> configuration,
    Integer positionX,
    Integer positionY,
    Instant createdAt
) {}
