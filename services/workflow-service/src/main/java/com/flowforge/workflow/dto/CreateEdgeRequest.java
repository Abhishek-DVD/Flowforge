package com.flowforge.workflow.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateEdgeRequest(

    @NotNull
    UUID sourceNodeId,

    @NotNull
    UUID targetNodeId,

    String conditionExpression
) {}
