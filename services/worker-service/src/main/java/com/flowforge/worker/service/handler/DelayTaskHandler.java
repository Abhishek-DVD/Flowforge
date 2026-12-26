package com.flowforge.worker.service.handler;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.flowforge.worker.dto.TaskCommand;

// This handler pauses execution for a configured duration.
@Component
public class DelayTaskHandler implements TaskHandler {

    @Override
    public String getSupportedType() {
        return "DELAY";
    }

    @Override
    public Map<String, Object> execute(TaskCommand command)
            throws InterruptedException {

        Object durationValue = command.configuration().get("durationSeconds");

        if (!(durationValue instanceof Number duration)) {
            throw new IllegalArgumentException(
                    "Valid durationSeconds is required");
        }

        long seconds = duration.longValue();

        if (seconds < 0 || seconds > 300) {
            throw new IllegalArgumentException(
                    "Delay must be between 0 and 300 seconds");
        }

        try {
            Thread.sleep(seconds * 1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw e;
        }

        return Map.of(
                "status", "SUCCESS",
                "delayedSeconds", seconds);
    }

}

// This handler blocks the current worker thread during the delay.
