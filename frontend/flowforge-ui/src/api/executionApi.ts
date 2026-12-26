
import api from "./axios";

export type ExecutionStatus =
  | "PENDING"
  | "RUNNING"
  | "COMPLETED"
  | "FAILED"
  | "CANCELLED";

export interface ExecutionResponse {
  id: string;
  workflowId: string;
  workflowVersion: number;
  status: ExecutionStatus;
  startedAt: string | null;
  completedAt: string | null;
  errorMessage: string | null;
  createdAt: string;
}

export interface StartExecutionRequest {
  workflowId: string;
}

export const startExecution = async (
  request: StartExecutionRequest
) => {
  const response = await api.post<ExecutionResponse>(
    "/api/executions",
    request
  );

  return response.data;
};

export const getExecution = async (executionId: string) => {
  const response = await api.get<ExecutionResponse>(
    `/api/executions/${executionId}`
  );

  return response.data;
};

export const getExecutions = async () => {
  const response = await api.get<ExecutionResponse[]>(
    "/api/executions"
  );

  return response.data;
};

export const cancelExecution = async (executionId: string) => {
  await api.patch(`/api/executions/${executionId}/cancel`);
};


export interface ExecutionTaskResponse {
  id: string;
  nodeId: string;
  nodeKey: string;
  nodeType: string;
  status: "PENDING" | "RUNNING" | "COMPLETED" | "FAILED" | "SKIPPED";
  outputData: Record<string, unknown> | null;
  attemptCount: number;
  errorMessage: string | null;
  startedAt: string | null;
  completedAt: string | null;
  createdAt: string;
}

export const getExecutionTasks = async (executionId: string) => {
  const response = await api.get<ExecutionTaskResponse[]>(
    `/api/executions/${executionId}/tasks`
  );
  return response.data;
};
