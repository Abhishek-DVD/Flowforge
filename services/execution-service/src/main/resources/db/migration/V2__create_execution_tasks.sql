CREATE TABLE workflow_execution_tasks (
    id UUID PRIMARY KEY,

    execution_id UUID NOT NULL,
    node_id UUID NOT NULL,
    node_key VARCHAR(100) NOT NULL,
    node_type VARCHAR(50) NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    input_data JSONB,
    output_data JSONB,

    attempt_count INTEGER NOT NULL DEFAULT 0,
    error_message TEXT,

    started_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_execution_task
        FOREIGN KEY (execution_id)
        REFERENCES workflow_executions(id)
        ON DELETE CASCADE,

    CONSTRAINT chk_task_status
        CHECK (status IN (
            'PENDING',
            'RUNNING',
            'COMPLETED',
            'FAILED',
            'SKIPPED'
        ))
);

CREATE INDEX idx_execution_tasks_execution_id
    ON workflow_execution_tasks(execution_id);

CREATE INDEX idx_execution_tasks_status
    ON workflow_execution_tasks(status);
