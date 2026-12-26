package com.flowforge.execution.dto;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkflowGraphResponse(
        UUID workflowId,
        Integer versionNumber,
        List<Map<String, Object>> nodes,
        List<Map<String, Object>> edges
) {}
