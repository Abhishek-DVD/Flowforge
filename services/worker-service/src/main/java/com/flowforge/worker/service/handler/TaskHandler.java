package com.flowforge.worker.service.handler;

import java.util.Map;

import com.flowforge.worker.dto.TaskCommand;

public interface TaskHandler {

    String getSupportedType();

    Map<String, Object> execute(TaskCommand command) throws Exception;
}

// We'll use the Strategy Design Pattern so each node type has its own execution logic.
// Each handler implements this interface:
// Handler	Responsibility
// StartTaskHandler	No-op; starts workflow
// HttpTaskHandler	Makes HTTP requests
// EmailTaskHandler	Sends emails
// DelayTaskHandler	Waits for configured duration
// The Worker Service will select the correct handler based on nodeType.
