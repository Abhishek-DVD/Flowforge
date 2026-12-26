
export type WorkflowStatus = "DRAFT" | "ACTIVE" | "INACTIVE" | "ARCHIVED";

export interface WorkflowResponse {
  id: string;
  name: string;
  description: string | null;
  status: WorkflowStatus;
  ownerId: string;
  versionNumber: number;
  createdAt: string;
  updatedAt: string;
}

export interface NodeConfiguration {
  url?: string;
  method?: string;
  delaySeconds?: number;
  to?: string;
  subject?: string;
  body?: string;
  [key: string]: unknown;
}

export interface NodeResponse {
  id: string;
  workflowId: string;
  nodeKey: string;
  name: string;
  nodeType: string;
  configuration: NodeConfiguration | null;
  positionX: number | null;
  positionY: number | null;
  createdAt: string;
}

export interface EdgeResponse {
  id: string;
  workflowId: string;
  sourceNodeId: string;
  targetNodeId: string;
  conditionExpression: string | null;
}

export interface WorkflowGraphResponse {
  workflowId: string;
  versionNumber: number;
  nodes: NodeResponse[];
  edges: EdgeResponse[];
}

export interface CreateWorkflowRequest {
  name: string;
  description?: string;
}

export interface CreateNodeRequest {
  nodeKey: string;
  name: string;
  nodeType: string;
  configuration: NodeConfiguration;
  positionX: number;
  positionY: number;
}

export interface CreateEdgeRequest {
  sourceNodeId: string;
  targetNodeId: string;
  conditionExpression?: string;
}

export interface UpdateNodeRequest {
  name: string;
  nodeType: string;
  configuration: NodeConfiguration;
  positionX: number;
  positionY: number;
}

export interface UpdateEdgeRequest {
  conditionExpression?: string;
}

export interface UpdateWorkflowRequest {
  name: string;
  description: string;
}
