
import api from "./axios";

import type {
  WorkflowResponse,
  WorkflowGraphResponse,
  CreateWorkflowRequest,
  CreateNodeRequest,
  CreateEdgeRequest,
  UpdateNodeRequest,
  NodeResponse,
  EdgeResponse,
  UpdateWorkflowRequest,
} from "../types/workflow";

export const getWorkflows = async () => {
  const response = await api.get<WorkflowResponse[]>("/api/workflows");
  return response.data;
};

export const getWorkflow = async (id: string) => {
  const response = await api.get<WorkflowResponse>(`/api/workflows/${id}`);
  return response.data;
};

export const createWorkflow = async (request: CreateWorkflowRequest) => {
  const response = await api.post<WorkflowResponse>(
    "/api/workflows",
    request
  );
  return response.data;
};

export const activateWorkflow = async (id: string) => {
  const response = await api.post<WorkflowResponse>(
    `/api/workflows/${id}/activate`
  );
  return response.data;
};

export const deactivateWorkflow = async (id: string) => {
  const response = await api.post<WorkflowResponse>(
    `/api/workflows/${id}/deactivate`
  );
  return response.data;
};

export const archiveWorkflow = async (id: string) => {
  const response = await api.post<WorkflowResponse>(
    `/api/workflows/${id}/archive`
  );
  return response.data;
};

export const getWorkflowGraph = async (workflowId: string) => {
  const response = await api.get<WorkflowGraphResponse>(
    `/api/workflows/${workflowId}/graph`
  );
  return response.data;
};

export const createNode = async (
  workflowId: string,
  request: CreateNodeRequest
) => {
  const response = await api.post<NodeResponse>(
    `/api/workflows/${workflowId}/nodes`,
    request
  );
  return response.data;
};

export const updateNode = async (
  workflowId: string,
  nodeId: string,
  request: UpdateNodeRequest
) => {
  const response = await api.put<NodeResponse>(
    `/api/workflows/${workflowId}/nodes/${nodeId}`,
    request
  );
  return response.data;
};

export const createEdge = async (
  workflowId: string,
  request: CreateEdgeRequest
) => {
  const response = await api.post<EdgeResponse>(
    `/api/workflows/${workflowId}/edges`,
    request
  );
  return response.data;
};

export const deleteNode = async (
  workflowId: string,
  nodeId: string
) => {
  await api.delete(`/api/workflows/${workflowId}/nodes/${nodeId}`);
};

export const deleteEdge = async (
  workflowId: string,
  edgeId: string
) => {
  await api.delete(`/api/workflows/${workflowId}/edges/${edgeId}`);
};

export const updateWorkflow = async (
  id: string,
  request: UpdateWorkflowRequest
) => {
  const response = await api.put<WorkflowResponse>(
    `/api/workflows/${id}`,
    request
  );

  return response.data;
};
