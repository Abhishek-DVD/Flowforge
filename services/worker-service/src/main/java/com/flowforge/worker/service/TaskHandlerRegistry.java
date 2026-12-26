package com.flowforge.worker.service;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.flowforge.worker.service.handler.TaskHandler;

@Component
public class TaskHandlerRegistry {

    private final Map<String, TaskHandler> handlers;

    public TaskHandlerRegistry(java.util.List<TaskHandler> handlerList) {
        this.handlers = handlerList.stream()
                .collect(Collectors.toMap(
                        TaskHandler::getSupportedType,
                        Function.identity()
                ));
    }

    public TaskHandler getHandler(String nodeType) {

        TaskHandler handler = handlers.get(nodeType.toUpperCase());

        if (handler == null) {
            throw new IllegalArgumentException(
                    "Unsupported node type: " + nodeType
            );
        }

        return handler;
    }
}

// We need a central class that selects the correct handler based on nodeType.
// Spring automatically injects all TaskHandler implementations. The
// registry stores them by type, allowing us to retrieve the appropriate handler dynamically.
// Function.identity() returns the input object as-is, which is a method reference that returns the input argument as is.
