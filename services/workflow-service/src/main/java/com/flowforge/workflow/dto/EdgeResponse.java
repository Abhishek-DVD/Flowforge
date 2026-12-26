package com.flowforge.workflow.dto;

import java.util.UUID;

public record EdgeResponse(
    UUID id,
    UUID workflowId,
    UUID sourceNodeId,
    UUID targetNodeId,
    String conditionExpression
) {}
