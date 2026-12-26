
CREATE TABLE processed_tasks (
    id UUID PRIMARY KEY,
    task_id UUID NOT NULL,
    execution_id UUID NOT NULL,
    attempt_number INTEGER NOT NULL,
    status VARCHAR(30) NOT NULL,
    output_data JSONB,
    error_message TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_processed_task_attempt
        UNIQUE (task_id, attempt_number)
);

CREATE INDEX idx_processed_tasks_execution_id
ON processed_tasks(execution_id);
