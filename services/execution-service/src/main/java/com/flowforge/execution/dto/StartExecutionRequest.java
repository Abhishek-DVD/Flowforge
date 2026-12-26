package com.flowforge.execution.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record StartExecutionRequest(
        @NotNull UUID workflowId
) {}
