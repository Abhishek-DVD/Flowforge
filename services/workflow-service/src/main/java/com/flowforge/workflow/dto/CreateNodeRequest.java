package com.flowforge.workflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record CreateNodeRequest(

    @NotBlank
    @Size(max = 100)
    String nodeKey,

    @NotBlank
    @Size(max = 150)
    String name,

    @NotBlank
    @Size(max = 50)
    String nodeType,

    Map<String, Object> configuration,

    Integer positionX,
    Integer positionY
) {}
