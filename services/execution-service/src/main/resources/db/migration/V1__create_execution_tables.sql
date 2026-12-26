CREATE TABLE workflow_executions (
    id UUID PRIMARY KEY,
    workflow_id UUID NOT NULL,
    workflow_version INTEGER NOT NULL,
    user_id UUID NOT NULL,

    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',

    workflow_snapshot JSONB NOT NULL,

    started_at TIMESTAMP WITH TIME ZONE,
    completed_at TIMESTAMP WITH TIME ZONE,

    error_message TEXT,

    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT chk_execution_status
        CHECK (status IN (
            'PENDING',
            'RUNNING',
            'COMPLETED',
            'FAILED',
            'CANCELLED'
        ))
);

CREATE INDEX idx_execution_workflow_id
    ON workflow_executions(workflow_id);

CREATE INDEX idx_execution_user_id
    ON workflow_executions(user_id);

CREATE INDEX idx_execution_status
    ON workflow_executions(status);

CREATE INDEX idx_execution_created_at
    ON workflow_executions(created_at);
