package com.flowforge.execution.dto;

import java.util.UUID;

public record WorkflowDetailsResponse(
        UUID id,
        String name,
        String description,
        String status,
        UUID ownerId,
        Integer versionNumber
) {}
