package com.flowforge.workflow.dto;

import java.util.List;
import java.util.UUID;

public record WorkflowGraphResponse(
        UUID workflowId,
        Integer versionNumber,
        List<NodeResponse> nodes,
        List<EdgeResponse> edges
) {}
