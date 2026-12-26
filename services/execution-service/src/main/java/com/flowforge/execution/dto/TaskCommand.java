package com.flowforge.execution.dto;

import java.util.Map;
import java.util.UUID;

public record TaskCommand(
        UUID executionId,
        UUID taskId,
        UUID workflowId,
        UUID nodeId,
        String nodeKey,
        String nodeType,
        Map<String, Object> configuration,
        Map<String, Object> inputData,
        int attemptNumber
) {}
