package com.flowforge.workflow.dto;

import java.util.Map;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateNodeRequest(
        @NotBlank @Size (max = 150) String name,
        @NotBlank @Size(max = 50) String nodeType,
        Map<String, Object> configuration,
        Integer positionX,
        Integer positionY
) {}
