package com.flowforge.worker.service.handler;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.flowforge.worker.dto.TaskCommand;

@Component
public class StartTaskHandler implements TaskHandler {

    @Override
    public String getSupportedType() {
        return "START";
    }

    @Override
    public Map<String, Object> execute(TaskCommand command) {

        return Map.of(
            "message", "Workflow started successfully",
            "nodeKey", command.nodeKey()
        );
    }
}

// The START node doesn't perform any external operation.
// It simply marks the beginning of workflow execution.
