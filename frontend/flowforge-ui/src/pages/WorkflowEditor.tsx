
import { useCallback, useEffect, useState } from "react";
import { useLocation } from "react-router-dom";

import {
  ReactFlow,
  Background,
  Controls,
  MiniMap,
  addEdge,
  useNodesState,
  useEdgesState,
  type Connection,
  type Node,
  type Edge,
} from "@xyflow/react";

import {
  Play,
  Save,
  Globe,
  Clock,
  Mail,
  CirclePlay,
  X,
  Trash2,
} from "lucide-react";

import {
  createWorkflow,
  updateWorkflow,
  createNode,
  updateNode,
  createEdge,
  deleteNode as deleteWorkflowNode,
  deleteEdge as deleteWorkflowEdge,
  getWorkflow,
  getWorkflowGraph,
  activateWorkflow,
  deactivateWorkflow,
} from "../api/workflowApi";

import type { WorkflowStatus } from "../types/workflow";

import {
  startExecution,
  getExecution,
  cancelExecution,
  type ExecutionResponse,
} from "../api/executionApi";

const getApiErrorMessage = (error: unknown, fallback: string) => {
  if (typeof error === "object" && error !== null && "response" in error) {
    const response = (
      error as {
        response?: {
          data?: {
            message?: string;
            error?: string;
          };
        };
      }
    ).response;

    return response?.data?.message ?? response?.data?.error ?? fallback;
  }

  return error instanceof Error ? error.message : fallback;
};

const getNodeConfiguration = (
  nodeType: string,
  data: Record<string, unknown>,
): Record<string, unknown> => {
  const configuration: Record<string, unknown> = {};

  if (nodeType === "http") {
    configuration.url = data.url ?? "";
    configuration.method = data.method ?? "GET";
  }

  if (nodeType === "delay") {
    const durationSeconds = Number(
      data.durationSeconds ?? data.delaySeconds ?? 5,
    );

    if (!Number.isFinite(durationSeconds) || durationSeconds <= 0) {
      throw new Error("Delay duration must be greater than 0.");
    }

    configuration.durationSeconds = durationSeconds;
  }

  if (nodeType === "email") {
    configuration.to = data.to ?? "";
    configuration.subject = data.subject ?? "";
    configuration.body = data.body ?? "";
  }

  return configuration;
};

const initialNodes: Node[] = [];
const initialEdges: Edge[] = [];

const nodeStyle = {
  background: "#1e293b",
  color: "#ffffff",
  border: "1px solid #475569",
  borderRadius: "10px",
  padding: "14px 20px",
  width: 160,
};

export default function WorkflowEditor() {
  const location = useLocation();

  const selectedWorkflowId =
    (location.state as { workflowId?: string } | null)?.workflowId ?? null;

  const [backendNodeIds, setBackendNodeIds] = useState<Record<string, string>>(
    {},
  );

  const [backendEdgeIds, setBackendEdgeIds] = useState<Record<string, string>>(
    {},
  );

  const [nodes, setNodes, onNodesChange] = useNodesState(initialNodes);
  const [edges, setEdges, onEdgesChange] = useEdgesState(initialEdges);

  const [selectedNodeId, setSelectedNodeId] = useState<string | null>(null);
  const [selectedEdgeId, setSelectedEdgeId] = useState<string | null>(null);

  const [workflowId, setWorkflowId] = useState<string | null>(null);
  const [workflowName, setWorkflowName] = useState("");
  const [workflowDescription, setWorkflowDescription] = useState("");

  const [workflowStatus, setWorkflowStatus] = useState<WorkflowStatus>("DRAFT");

  const [updatingStatus, setUpdatingStatus] = useState(false);

  const isReadOnly =
    workflowStatus === "ACTIVE" || workflowStatus === "ARCHIVED";

  const [saving, setSaving] = useState(false);
  const [deleting, setDeleting] = useState(false);
  const [saveMessage, setSaveMessage] = useState("");

  const [loadingWorkflow, setLoadingWorkflow] = useState(
    Boolean(selectedWorkflowId),
  );

  const [workflowLoadError, setWorkflowLoadError] = useState("");
  const [loadAttempt, setLoadAttempt] = useState(0);

  const [execution, setExecution] = useState<ExecutionResponse | null>(null);
  const [startingExecution, setStartingExecution] = useState(false);
  const [cancellingExecution, setCancellingExecution] = useState(false);
  const [executionMessage, setExecutionMessage] = useState("");

  // Load an existing workflow.
  useEffect(() => {
    let cancelled = false;

    const loadWorkflow = async () => {
      if (!selectedWorkflowId) {
        setWorkflowId(null);
        setWorkflowName("");
        setWorkflowDescription("");
        setWorkflowStatus("DRAFT");

        setNodes([]);
        setEdges([]);

        setBackendNodeIds({});
        setBackendEdgeIds({});

        setSelectedNodeId(null);
        setSelectedEdgeId(null);

        setSaveMessage("");
        setExecution(null);
        setExecutionMessage("");

        setWorkflowLoadError("");
        setLoadingWorkflow(false);

        return;
      }

      try {
        setLoadingWorkflow(true);
        setWorkflowLoadError("");

        setWorkflowId(null);
        setWorkflowName("");
        setWorkflowDescription("");
        setWorkflowStatus("DRAFT");

        setNodes([]);
        setEdges([]);

        setBackendNodeIds({});
        setBackendEdgeIds({});

        setSelectedNodeId(null);
        setSelectedEdgeId(null);

        setExecution(null);
        setExecutionMessage("");
        setSaveMessage("");

        const [workflow, graph] = await Promise.all([
          getWorkflow(selectedWorkflowId),
          getWorkflowGraph(selectedWorkflowId),
        ]);

        if (cancelled) return;

        setWorkflowId(workflow.id);
        setWorkflowName(workflow.name);
        setWorkflowDescription(workflow.description ?? "");
        setWorkflowStatus(workflow.status);

        const backendIdToNodeKey = new Map<string, string>();

        graph.nodes.forEach((node) => {
          backendIdToNodeKey.set(node.id, node.nodeKey);
        });

        setBackendNodeIds(
          Object.fromEntries(
            graph.nodes.map((node) => [node.nodeKey, node.id]),
          ),
        );

        const occupiedPositions: { x: number; y: number }[] = [];

        const overlapsExistingNode = (x: number, y: number) => {
          return occupiedPositions.some(
            (position) =>
              Math.abs(position.x - x) < 200 &&
              Math.abs(position.y - y) < 110,
          );
        };

        const loadedNodes: Node[] = graph.nodes.map((node) => {
          let x = node.positionX ?? 250;
          let y = node.positionY ?? 150;

          if (overlapsExistingNode(x, y)) {
            let slot = 0;

            do {
              x = 200 + (slot % 3) * 260;
              y = 100 + Math.floor(slot / 3) * 180;
              slot++;
            } while (overlapsExistingNode(x, y));
          }

          occupiedPositions.push({ x, y });

          const nodeType = String(node.nodeType || "START").toLowerCase();

          const configuration = {
            ...(node.configuration ?? {}),
          } as Record<string, unknown>;

          if (nodeType === "delay") {
            configuration.durationSeconds = Number(
              configuration.durationSeconds ??
                configuration.delaySeconds ??
                5,
            );

            configuration.delaySeconds = configuration.durationSeconds;
          }

          return {
            id: node.nodeKey,
            type: nodeType === "start" ? "input" : "default",
            position: { x, y },
            data: {
              ...configuration,
              label: node.name,
              nodeType,
            },
            style: nodeStyle,
          };
        });

        const loadedEdges: Edge[] = [];

        for (const edge of graph.edges) {
          const source = backendIdToNodeKey.get(edge.sourceNodeId);
          const target = backendIdToNodeKey.get(edge.targetNodeId);

          if (!source || !target) continue;

          loadedEdges.push({
            id: edge.id,
            source,
            target,
            animated: true,
            data: {
              conditionExpression: edge.conditionExpression,
            },
          });
        }

        setNodes(loadedNodes);
        setEdges(loadedEdges);

        setBackendEdgeIds(
          Object.fromEntries(graph.edges.map((edge) => [edge.id, edge.id])),
        );

        setSelectedNodeId(null);
        setSelectedEdgeId(null);

        setSaveMessage(
          `Workflow loaded successfully. ${loadedNodes.length} nodes and ${loadedEdges.length} connections.`,
        );
      } catch (error) {
        if (!cancelled) {
          console.error("Failed to load workflow:", error);

          const message = getApiErrorMessage(
            error,
            "Unable to load workflow. Please try again.",
          );

          setWorkflowId(null);
          setWorkflowName("");
          setWorkflowDescription("");
          setWorkflowStatus("DRAFT");

          setNodes([]);
          setEdges([]);

          setBackendNodeIds({});
          setBackendEdgeIds({});

          setSelectedNodeId(null);
          setSelectedEdgeId(null);

          setExecution(null);
          setExecutionMessage("");

          setWorkflowLoadError(message);
          setSaveMessage("");
        }
      } finally {
        if (!cancelled) {
          setLoadingWorkflow(false);
        }
      }
    };

    loadWorkflow();

    return () => {
      cancelled = true;
    };
  }, [selectedWorkflowId, loadAttempt, setNodes, setEdges]);

  // Poll execution status.
  useEffect(() => {
    if (!execution?.id) return;

    if (execution.status !== "PENDING" && execution.status !== "RUNNING") {
      return;
    }

    let cancelled = false;

    const pollExecution = async () => {
      try {
        const updatedExecution = await getExecution(execution.id);

        if (!cancelled) {
          setExecution(updatedExecution);
        }
      } catch (error) {
        console.error("Failed to fetch execution status:", error);
      }
    };

    const intervalId = window.setInterval(pollExecution, 2000);

    return () => {
      cancelled = true;
      window.clearInterval(intervalId);
    };
  }, [execution?.id, execution?.status]);

  const selectedNode = nodes.find((node) => node.id === selectedNodeId);
  const selectedEdge = edges.find((edge) => edge.id === selectedEdgeId);

  const onConnect = useCallback(
    (connection: Connection) => {
      if (isReadOnly || saving || deleting) return;

      setEdges((currentEdges) =>
        addEdge({ ...connection, animated: true }, currentEdges),
      );

      setSelectedNodeId(null);
      setSelectedEdgeId(null);
    },
    [setEdges, isReadOnly, saving, deleting],
  );

  // Add a node to the canvas.
  const addNode = (type: string, label: string) => {
    if (
      isReadOnly ||
      loadingWorkflow ||
      workflowLoadError ||
      saving ||
      deleting
    ) {
      return;
    }

    if (
      type === "start" &&
      nodes.some((node) => node.data.nodeType === "start")
    ) {
      setSaveMessage("This workflow already has a START node.");
      return;
    }

    const id = `node-${Date.now()}`;

    const NODE_GAP_X = 260;
    const NODE_GAP_Y = 180;
    const START_X = 200;
    const START_Y = 100;
    const COLUMNS = 3;

    const findAvailablePosition = () => {
      let slot = 0;

      while (true) {
        const x = START_X + (slot % COLUMNS) * NODE_GAP_X;
        const y = START_Y + Math.floor(slot / COLUMNS) * NODE_GAP_Y;

        const overlaps = nodes.some(
          (node) =>
            Math.abs(node.position.x - x) < 200 &&
            Math.abs(node.position.y - y) < 110,
        );

        if (!overlaps) return { x, y };

        slot++;
      }
    };

    const newNode: Node = {
      id,
      position: findAvailablePosition(),
      data: {
        label,
        nodeType: type,
        url: "",
        method: "GET",
        delaySeconds: 5,
        durationSeconds: 5,
        to: "",
        subject: "",
        body: "",
      },
      style: nodeStyle,
    };

    setNodes((currentNodes) => [...currentNodes, newNode]);

    setSelectedNodeId(id);
    setSelectedEdgeId(null);

    setSaveMessage("Node added. Save the workflow to persist it.");
  };

  // Persist node position after dragging.
  const handleNodeDragStop = async (
    _event: MouseEvent | TouchEvent,
    node: Node,
  ) => {
    if (isReadOnly || saving || deleting) return;

    if (!workflowId) {
      setSaveMessage(
        "Position changed locally. Save the workflow to persist it.",
      );
      return;
    }

    const backendId = backendNodeIds[node.id];

    if (!backendId) {
      setSaveMessage("Position changed locally. Save to persist it.");
      return;
    }

    const data = node.data as Record<string, unknown>;
    const nodeType = String(data.nodeType ?? "start").toLowerCase();

    try {
      const configuration = getNodeConfiguration(nodeType, data);

      setSaveMessage(`Saving position of ${String(data.label ?? node.id)}...`);

      await updateNode(workflowId, backendId, {
        name: String(data.label ?? node.id),
        nodeType: nodeType.toUpperCase(),
        configuration,
        positionX: Math.round(node.position.x),
        positionY: Math.round(node.position.y),
      });

      setSaveMessage(`Position saved for ${String(data.label ?? node.id)}.`);
    } catch (error) {
      console.error("Failed to save node position:", error);

      setSaveMessage(
        getApiErrorMessage(error, "Failed to save node position."),
      );
    }
  };

  const updateNodeData = (key: string, value: string | number) => {
    if (isReadOnly || !selectedNodeId) return;

    setNodes((currentNodes) =>
      currentNodes.map((node) =>
        node.id === selectedNodeId
          ? {
              ...node,
              data: {
                ...node.data,
                [key]: value,
                ...(key === "delaySeconds" ? { durationSeconds: value } : {}),
              },
            }
          : node,
      ),
    );
  };

  // Delete the selected node and all its connected edges.
  const handleDeleteNode = async () => {
    if (isReadOnly || !selectedNode || deleting) return;

    if (selectedNode.data.nodeType === "start") {
      setSaveMessage("The START node cannot be deleted.");
      return;
    }

    const confirmed = window.confirm(
      `Delete "${String(selectedNode.data.label ?? selectedNode.id)}" and all its connected connections?`,
    );

    if (!confirmed) return;

    setDeleting(true);
    setSaveMessage("");

    try {
      const nodeId = selectedNode.id;
      const backendNodeId = backendNodeIds[nodeId];

      if (workflowId && backendNodeId) {
        await deleteWorkflowNode(workflowId, backendNodeId);
      }

      const connectedEdges = edges.filter(
        (edge) => edge.source === nodeId || edge.target === nodeId,
      );

      setNodes((currentNodes) =>
        currentNodes.filter((node) => node.id !== nodeId),
      );

      setEdges((currentEdges) =>
        currentEdges.filter(
          (edge) => edge.source !== nodeId && edge.target !== nodeId,
        ),
      );

      setBackendNodeIds((current) => {
        const updated = { ...current };
        delete updated[nodeId];
        return updated;
      });

      setBackendEdgeIds((current) => {
        const updated = { ...current };

        connectedEdges.forEach((edge) => {
          delete updated[edge.id];
        });

        return updated;
      });

      setSelectedNodeId(null);
      setSelectedEdgeId(null);

      setSaveMessage(
        `"${String(selectedNode.data.label ?? nodeId)}" and ${connectedEdges.length} connected connection(s) deleted.`,
      );
    } catch (error) {
      console.error("Failed to delete node:", error);

      setSaveMessage(
        getApiErrorMessage(error, "Failed to delete node. Please try again."),
      );
    } finally {
      setDeleting(false);
    }
  };

  const handleDeleteEdge = async () => {
    if (isReadOnly || !selectedEdge || deleting) return;

    setDeleting(true);
    setSaveMessage("");

    try {
      const backendEdgeId = backendEdgeIds[selectedEdge.id];

      if (workflowId && backendEdgeId) {
        await deleteWorkflowEdge(workflowId, backendEdgeId);
      }

      setEdges((currentEdges) =>
        currentEdges.filter((edge) => edge.id !== selectedEdge.id),
      );

      setBackendEdgeIds((current) => {
        const updated = { ...current };
        delete updated[selectedEdge.id];
        return updated;
      });

      setSelectedEdgeId(null);

      setSaveMessage("Connection deleted successfully.");
    } catch (error) {
      console.error("Failed to delete connection:", error);

      setSaveMessage(
        getApiErrorMessage(
          error,
          "Failed to delete connection. Please try again.",
        ),
      );
    } finally {
      setDeleting(false);
    }
  };

  const renderInput = (
    label: string,
    key: string,
    value: string | number,
    type = "text",
  ) => (
    <div className="space-y-2 min-w-0">
      <label className="text-xs text-slate-400">{label}</label>

      <input
        type={type}
        value={value}
        disabled={isReadOnly || saving || deleting}
        min={type === "number" ? 1 : undefined}
        onChange={(e) =>
          updateNodeData(
            key,
            type === "number" ? Number(e.target.value) : e.target.value,
          )
        }
        className="w-full min-w-0 bg-slate-950 border border-slate-700 rounded-lg px-3 py-2 text-sm text-white outline-none focus:border-blue-500 disabled:opacity-50"
      />
    </div>
  );

  // Activate workflow.
  const handleActivateWorkflow = async () => {
    if (!workflowId || updatingStatus || isReadOnly || saving || deleting) {
      return;
    }

    setUpdatingStatus(true);
    setSaveMessage("");

    try {
      const updatedWorkflow = await activateWorkflow(workflowId);

      setWorkflowStatus(updatedWorkflow.status);
      setWorkflowName(updatedWorkflow.name);
      setWorkflowDescription(updatedWorkflow.description ?? "");

      setSaveMessage("Workflow activated successfully. Editing is now locked.");
    } catch (error) {
      console.error("Failed to activate workflow:", error);

      setSaveMessage(
        getApiErrorMessage(
          error,
          "Unable to activate workflow. Check the workflow configuration.",
        ),
      );
    } finally {
      setUpdatingStatus(false);
    }
  };

  // Deactivate workflow.
  const handleDeactivateWorkflow = async () => {
    if (!workflowId || updatingStatus || workflowStatus !== "ACTIVE") {
      return;
    }

    setUpdatingStatus(true);
    setSaveMessage("");

    try {
      const updatedWorkflow = await deactivateWorkflow(workflowId);

      setWorkflowStatus(updatedWorkflow.status);
      setWorkflowName(updatedWorkflow.name);
      setWorkflowDescription(updatedWorkflow.description ?? "");

      setSaveMessage("Workflow deactivated. You can now edit and save it.");
    } catch (error) {
      console.error("Failed to deactivate workflow:", error);

      setSaveMessage(
        getApiErrorMessage(error, "Unable to deactivate workflow."),
      );
    } finally {
      setUpdatingStatus(false);
    }
  };

  // Start workflow execution.
  const handleRunWorkflow = async () => {
    if (!workflowId) {
      setExecutionMessage("Save the workflow before running it.");
      return;
    }

    if (workflowStatus !== "ACTIVE") {
      setExecutionMessage(
        "Only ACTIVE workflows can be executed. Activate this workflow first.",
      );
      return;
    }

    if (startingExecution || updatingStatus || saving || loadingWorkflow) {
      return;
    }

    setStartingExecution(true);
    setExecutionMessage("");
    setExecution(null);

    try {
      const result = await startExecution({ workflowId });

      setExecution(result);
      setExecutionMessage("Execution started successfully.");
    } catch (error) {
      console.error("Failed to start execution:", error);

      setExecutionMessage(
        getApiErrorMessage(error, "Failed to start execution."),
      );
    } finally {
      setStartingExecution(false);
    }
  };

  // Cancel workflow execution.
  const handleCancelExecution = async () => {
    if (!execution?.id || cancellingExecution) return;

    setCancellingExecution(true);

    try {
      await cancelExecution(execution.id);

      const updatedExecution = await getExecution(execution.id);

      setExecution(updatedExecution);
      setExecutionMessage("Cancellation request submitted.");
    } catch (error) {
      console.error("Failed to cancel execution:", error);

      setExecutionMessage(
        getApiErrorMessage(error, "Unable to cancel execution."),
      );
    } finally {
      setCancellingExecution(false);
    }
  };

  // Save workflow and synchronize backend nodes and edges.
  const saveWorkflow = async () => {
    if (isReadOnly) {
      setSaveMessage(
        "This workflow is read-only. Deactivate it before editing.",
      );
      return;
    }

    if (
      saving ||
      loadingWorkflow ||
      workflowLoadError ||
      deleting ||
      updatingStatus
    ) {
      return;
    }

    if (!workflowName.trim()) {
      setSaveMessage("Workflow name cannot be empty.");
      return;
    }

    if (nodes.length === 0) {
      setSaveMessage("Add at least one node before saving.");
      return;
    }

    setSaving(true);
    setSaveMessage("");

    try {
      let currentWorkflowId = workflowId;

      if (!currentWorkflowId) {
        const workflow = await createWorkflow({
          name: workflowName.trim(),
          description:
            workflowDescription.trim() ||
            "Created using FlowForge workflow editor",
        });

        currentWorkflowId = workflow.id;

        setWorkflowStatus(workflow.status);
        setWorkflowDescription(workflow.description ?? "");
      } else {
        const updatedWorkflow = await updateWorkflow(currentWorkflowId, {
          name: workflowName.trim(),
          description: workflowDescription,
        });

        setWorkflowName(updatedWorkflow.name);
        setWorkflowDescription(updatedWorkflow.description ?? "");
        setWorkflowStatus(updatedWorkflow.status);
      }

      const updatedBackendNodeIds = { ...backendNodeIds };

      for (const node of nodes) {
        const data = node.data as Record<string, unknown>;
        const nodeType = String(data.nodeType ?? "start").toLowerCase();

        const configuration = getNodeConfiguration(nodeType, data);

        const request = {
          name: String(data.label ?? node.id),
          nodeType: nodeType.toUpperCase(),
          configuration,
          positionX: Math.round(node.position.x),
          positionY: Math.round(node.position.y),
        };

        const backendId = updatedBackendNodeIds[node.id];

        if (backendId) {
          await updateNode(currentWorkflowId, backendId, request);
        } else {
          const createdNode = await createNode(currentWorkflowId, {
            nodeKey: node.id,
            ...request,
          });

          updatedBackendNodeIds[node.id] = createdNode.id;
        }
      }

      const updatedBackendEdgeIds = { ...backendEdgeIds };

      for (const edge of edges) {
        if (updatedBackendEdgeIds[edge.id]) continue;

        const sourceNodeId = updatedBackendNodeIds[edge.source];
        const targetNodeId = updatedBackendNodeIds[edge.target];

        if (!sourceNodeId || !targetNodeId) {
          throw new Error(`Invalid connection: ${edge.id}`);
        }

        const createdEdge = await createEdge(currentWorkflowId, {
          sourceNodeId,
          targetNodeId,
          conditionExpression:
            typeof edge.data?.conditionExpression === "string"
              ? edge.data.conditionExpression
              : undefined,
        });

        updatedBackendEdgeIds[edge.id] = createdEdge.id;
      }

      setBackendNodeIds(updatedBackendNodeIds);
      setBackendEdgeIds(updatedBackendEdgeIds);
      setWorkflowId(currentWorkflowId);

      setSaveMessage(
        `Workflow saved successfully! ${nodes.length} nodes and ${edges.length} connections persisted.`,
      );
    } catch (error) {
      console.error("Workflow save failed:", error);

      setSaveMessage(
        getApiErrorMessage(
          error,
          "Save failed. Check the browser console and backend logs.",
        ),
      );
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="w-full min-w-0 space-y-5">
      {/* Page heading and workflow controls */}
      <div className="flex flex-col gap-4 xl:flex-row xl:items-start xl:justify-between">
        <div className="min-w-0">
          <h1 className="text-xl sm:text-2xl font-bold">Workflow Editor</h1>

          <p className="text-sm text-slate-400 mt-1">
            Design and configure your automation steps.
          </p>
        </div>

        <div className="w-full xl:w-72 min-w-0">
          <input
            value={workflowName}
            onChange={(e) => setWorkflowName(e.target.value)}
            disabled={
              saving || loadingWorkflow || isReadOnly || updatingStatus
            }
            className="w-full bg-slate-900 border border-slate-700 rounded-lg px-3 py-2.5 text-sm text-white disabled:opacity-50"
            placeholder="Workflow name"
          />

          {workflowId && (
            <p className="text-xs text-slate-400 mt-2">
              Status: <span className="font-semibold">{workflowStatus}</span>
            </p>
          )}

          {loadingWorkflow && (
            <p className="text-sm text-blue-400 mt-2">
              Loading workflow details...
            </p>
          )}
        </div>

        <div className="grid grid-cols-2 sm:flex sm:flex-wrap gap-2 sm:gap-3 w-full xl:w-auto">
          {workflowId &&
            workflowStatus !== "ARCHIVED" &&
            (workflowStatus === "ACTIVE" ? (
              <button
                onClick={handleDeactivateWorkflow}
                disabled={updatingStatus || loadingWorkflow}
                className="w-full sm:w-auto px-3 sm:px-4 py-2.5 rounded-lg border border-amber-500/40 text-amber-400 text-sm hover:bg-amber-500/10 disabled:opacity-50"
              >
                {updatingStatus ? "Deactivating..." : "Deactivate"}
              </button>
            ) : (
              <button
                onClick={handleActivateWorkflow}
                disabled={
                  updatingStatus || loadingWorkflow || saving || deleting
                }
                className="w-full sm:w-auto px-3 sm:px-4 py-2.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-sm font-medium disabled:opacity-50"
              >
                {updatingStatus ? "Activating..." : "Activate"}
              </button>
            ))}

          <button
            onClick={saveWorkflow}
            disabled={
              saving ||
              loadingWorkflow ||
              Boolean(workflowLoadError) ||
              deleting ||
              isReadOnly ||
              updatingStatus
            }
            className="w-full sm:w-auto flex items-center justify-center gap-2 px-3 sm:px-4 py-2.5 rounded-lg border border-slate-700 text-sm hover:bg-slate-800 disabled:opacity-50"
          >
            <Save size={16} />
            {saving ? "Saving..." : "Save"}
          </button>

          <button
            onClick={handleRunWorkflow}
            disabled={
              loadingWorkflow ||
              Boolean(workflowLoadError) ||
              startingExecution ||
              saving ||
              deleting ||
              !workflowId ||
              workflowStatus !== "ACTIVE" ||
              updatingStatus
            }
            title={
              workflowStatus !== "ACTIVE"
                ? "Activate the workflow before running it"
                : "Run this workflow"
            }
            className="col-span-2 sm:col-span-1 w-full sm:w-auto flex items-center justify-center gap-2 px-3 sm:px-4 py-2.5 rounded-lg bg-blue-600 hover:bg-blue-500 text-sm font-medium disabled:opacity-50"
          >
            <Play size={16} />
            {startingExecution ? "Starting..." : "Run Workflow"}
          </button>
        </div>

        {saveMessage && (
          <p className="text-sm text-slate-400 break-words w-full">
            {saveMessage}
          </p>
        )}
      </div>

      {isReadOnly && (
        <div className="rounded-lg border border-amber-500/30 bg-amber-500/10 px-4 py-3 text-sm text-amber-300 break-words">
          {workflowStatus === "ACTIVE"
            ? "This workflow is active and read-only. Deactivate it to make changes."
            : "This workflow is archived and permanently read-only."}
        </div>
      )}

      {(execution || executionMessage) && (
        <div className="bg-slate-900 border border-slate-800 rounded-xl p-4 sm:p-5 space-y-3 min-w-0">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="min-w-0">
              <h2 className="font-semibold">Execution Monitor</h2>

              {execution && (
                <p className="text-xs text-slate-500 mt-1 break-all">
                  Execution ID: {execution.id}
                </p>
              )}
            </div>

            {execution && (
              <span
                className={`shrink-0 px-3 py-1 rounded-full text-xs font-medium ${
                  execution.status === "COMPLETED"
                    ? "bg-emerald-500/10 text-emerald-400"
                    : execution.status === "FAILED"
                      ? "bg-red-500/10 text-red-400"
                      : execution.status === "CANCELLED"
                        ? "bg-slate-700 text-slate-300"
                        : "bg-blue-500/10 text-blue-400"
                }`}
              >
                {execution.status}
              </span>
            )}
          </div>

          {execution && (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3 text-sm">
              <div className="min-w-0">
                <p className="text-xs text-slate-500">Workflow Version</p>
                <p className="mt-1">{execution.workflowVersion}</p>
              </div>

              <div className="min-w-0">
                <p className="text-xs text-slate-500">Started At</p>
                <p className="mt-1 break-words">
                  {execution.startedAt
                    ? new Date(execution.startedAt).toLocaleString()
                    : "Not started"}
                </p>
              </div>

              <div className="min-w-0">
                <p className="text-xs text-slate-500">Completed At</p>
                <p className="mt-1 break-words">
                  {execution.completedAt
                    ? new Date(execution.completedAt).toLocaleString()
                    : "In progress"}
                </p>
              </div>
            </div>
          )}

          {execution?.errorMessage && (
            <p className="text-sm text-red-400 break-words">
              Error: {execution.errorMessage}
            </p>
          )}

          {executionMessage && (
            <p className="text-sm text-slate-400 break-words">
              {executionMessage}
            </p>
          )}

          {execution &&
            (execution.status === "PENDING" ||
              execution.status === "RUNNING") && (
              <button
                onClick={handleCancelExecution}
                disabled={cancellingExecution}
                className="w-full sm:w-auto px-3 py-2 rounded-lg border border-red-500/40 text-red-400 text-sm hover:bg-red-500/10 disabled:opacity-50"
              >
                {cancellingExecution ? "Cancelling..." : "Cancel Execution"}
              </button>
            )}
        </div>
      )}

      {/* Node toolbar */}
      <div className="grid grid-cols-2 sm:flex sm:flex-wrap gap-2 sm:gap-3">
        <button
          onClick={() => addNode("start", "START")}
          disabled={
            isReadOnly ||
            saving ||
            deleting ||
            loadingWorkflow ||
            Boolean(workflowLoadError) ||
            updatingStatus
          }
          className="flex items-center justify-center sm:justify-start gap-2 bg-slate-900 border border-slate-700 rounded-lg px-3 sm:px-4 py-3 sm:py-2 text-sm hover:border-blue-500 disabled:opacity-50"
        >
          <CirclePlay size={16} className="text-emerald-400 shrink-0" />
          Start
        </button>

        <button
          onClick={() => addNode("http", "HTTP Request")}
          disabled={
            isReadOnly ||
            saving ||
            deleting ||
            loadingWorkflow ||
            Boolean(workflowLoadError) ||
            updatingStatus
          }
          className="flex items-center justify-center sm:justify-start gap-2 bg-slate-900 border border-slate-700 rounded-lg px-3 sm:px-4 py-3 sm:py-2 text-sm hover:border-blue-500 disabled:opacity-50"
        >
          <Globe size={16} className="text-blue-400 shrink-0" />
          HTTP
        </button>

        <button
          onClick={() => addNode("delay", "Delay")}
          disabled={
            isReadOnly ||
            saving ||
            deleting ||
            loadingWorkflow ||
            Boolean(workflowLoadError) ||
            updatingStatus
          }
          className="flex items-center justify-center sm:justify-start gap-2 bg-slate-900 border border-slate-700 rounded-lg px-3 sm:px-4 py-3 sm:py-2 text-sm hover:border-blue-500 disabled:opacity-50"
        >
          <Clock size={16} className="text-amber-400 shrink-0" />
          Delay
        </button>

        <button
          onClick={() => addNode("email", "Email")}
          disabled={
            isReadOnly ||
            saving ||
            deleting ||
            loadingWorkflow ||
            Boolean(workflowLoadError) ||
            updatingStatus
          }
          className="flex items-center justify-center sm:justify-start gap-2 bg-slate-900 border border-slate-700 rounded-lg px-3 sm:px-4 py-3 sm:py-2 text-sm hover:border-blue-500 disabled:opacity-50"
        >
          <Mail size={16} className="text-violet-400 shrink-0" />
          Email
        </button>
      </div>

      {loadingWorkflow ? (
        <div className="h-[min(65vh,600px)] min-h-[380px] rounded-xl border border-slate-800 bg-slate-950 flex items-center justify-center">
          <div className="text-center px-4">
            <div className="w-8 h-8 border-4 border-blue-500 border-t-transparent rounded-full animate-spin mx-auto mb-4" />
            <p className="text-sm text-slate-400">
              Loading workflow canvas...
            </p>
          </div>
        </div>
      ) : workflowLoadError ? (
        <div className="h-[min(65vh,600px)] min-h-[380px] rounded-xl border border-red-500/20 bg-slate-950 flex items-center justify-center">
          <div className="text-center max-w-md px-6">
            <div className="w-12 h-12 rounded-full bg-red-500/10 flex items-center justify-center mx-auto mb-4">
              <X size={24} className="text-red-400" />
            </div>

            <h2 className="text-lg font-semibold text-white">
              Unable to load workflow
            </h2>

            <p className="text-sm text-red-300 mt-2 break-words">
              {workflowLoadError}
            </p>

            <button
              onClick={() => setLoadAttempt((current) => current + 1)}
              className="mt-5 px-4 py-2 rounded-lg bg-blue-600 hover:bg-blue-500 text-sm font-medium"
            >
              Try Again
            </button>
          </div>
        </div>
      ) : (
        <div className="flex flex-col xl:flex-row gap-4 min-w-0">
          {/* Workflow canvas */}
          <div className="flex-1 min-w-0 h-[min(65vh,600px)] min-h-[380px] sm:h-[600px] rounded-xl overflow-hidden border border-slate-800 bg-slate-950 relative">
            {nodes.length === 0 && (
              <div className="absolute inset-0 flex items-center justify-center pointer-events-none z-10 px-4">
                <div className="text-center">
                  <CirclePlay
                    size={40}
                    className="mx-auto mb-3 text-slate-600"
                  />
                  <p className="text-slate-300 font-medium">
                    Your canvas is empty
                  </p>
                  <p className="text-sm text-slate-500 mt-2">
                    Add a START node or another step to begin building.
                  </p>
                </div>
              </div>
            )}

            <ReactFlow
              nodes={nodes}
              edges={edges}
              onNodesChange={onNodesChange}
              onEdgesChange={onEdgesChange}
              onConnect={onConnect}
              onNodeClick={(_, node) => {
                setSelectedNodeId(node.id);
                setSelectedEdgeId(null);
              }}
              onEdgeClick={(_, edge) => {
                setSelectedEdgeId(edge.id);
                setSelectedNodeId(null);
              }}
              onPaneClick={() => {
                setSelectedNodeId(null);
                setSelectedEdgeId(null);
              }}
              nodesDraggable={!isReadOnly && !saving && !deleting}
              nodesConnectable={!isReadOnly && !saving && !deleting}
              elementsSelectable={true}
              onNodeDragStop={handleNodeDragStop}
              deleteKeyCode={null}
              fitView
            >
              <Background color="#334155" gap={20} />
              <Controls />
              <MiniMap
                nodeColor="#2563eb"
                maskColor="rgba(15, 23, 42, 0.7)"
                className="hidden sm:block"
              />
            </ReactFlow>
          </div>

          {/* Configuration panel */}
          <aside className="w-full xl:w-80 xl:shrink-0 min-w-0 bg-slate-900 border border-slate-800 rounded-xl p-4 sm:p-5">
            <div className="flex items-center justify-between gap-3 mb-6">
              <h2 className="font-semibold min-w-0">
                {selectedEdge ? "Connection Details" : "Node Configuration"}
              </h2>

              {(selectedNode || selectedEdge) && (
                <button
                  onClick={() => {
                    setSelectedNodeId(null);
                    setSelectedEdgeId(null);
                  }}
                  aria-label="Close configuration panel selection"
                  className="text-slate-500 hover:text-white shrink-0"
                >
                  <X size={18} />
                </button>
              )}
            </div>

            {!selectedNode && !selectedEdge && (
              <p className="text-sm text-slate-500">
                Select a node or connection on the canvas to configure or
                inspect it.
              </p>
            )}

            {selectedEdge && (
              <div className="space-y-5 min-w-0">
                <div>
                  <p className="text-xs text-slate-500">
                    Selected connection
                  </p>
                  <p className="text-sm mt-2 break-all">
                    {selectedEdge.source} → {selectedEdge.target}
                  </p>
                </div>

                {!isReadOnly && (
                  <button
                    onClick={handleDeleteEdge}
                    disabled={deleting || saving || updatingStatus}
                    className="w-full flex items-center justify-center gap-2 px-3 py-3 rounded-lg bg-red-500/10 border border-red-500/30 text-red-400 text-sm hover:bg-red-500/20 disabled:opacity-50"
                  >
                    <Trash2 size={16} />
                    {deleting ? "Deleting..." : "Delete Connection"}
                  </button>
                )}
              </div>
            )}

            {selectedNode && (
              <div className="space-y-5 min-w-0">
                <div>
                  <p className="text-xs text-slate-500">Selected node</p>
                  <p className="text-sm font-semibold mt-1 break-words">
                    {String(selectedNode.data.label ?? "")}
                  </p>
                  <p className="text-xs text-slate-500 mt-1 break-all">
                    {selectedNode.id}
                  </p>
                </div>

                {selectedNode.data.nodeType === "http" && (
                  <>
                    {renderInput(
                      "Request URL",
                      "url",
                      String(selectedNode.data.url ?? ""),
                    )}

                    <div className="space-y-2">
                      <label className="text-xs text-slate-400">
                        HTTP Method
                      </label>

                      <select
                        value={String(selectedNode.data.method ?? "GET")}
                        disabled={isReadOnly || saving || deleting}
                        onChange={(e) =>
                          updateNodeData("method", e.target.value)
                        }
                        className="w-full min-w-0 bg-slate-950 border border-slate-700 rounded-lg px-3 py-2.5 text-sm text-white outline-none disabled:opacity-50"
                      >
                        <option>GET</option>
                        <option>POST</option>
                        <option>PUT</option>
                        <option>DELETE</option>
                        <option>PATCH</option>
                      </select>
                    </div>
                  </>
                )}

                {selectedNode.data.nodeType === "delay" &&
                  renderInput(
                    "Delay (seconds)",
                    "delaySeconds",
                    Number(
                      selectedNode.data.durationSeconds ??
                        selectedNode.data.delaySeconds ??
                        5,
                    ),
                    "number",
                  )}

                {selectedNode.data.nodeType === "email" && (
                  <>
                    {renderInput(
                      "Recipient Email",
                      "to",
                      String(selectedNode.data.to ?? ""),
                    )}

                    {renderInput(
                      "Subject",
                      "subject",
                      String(selectedNode.data.subject ?? ""),
                    )}

                    <div className="space-y-2 min-w-0">
                      <label className="text-xs text-slate-400">
                        Message
                      </label>

                      <textarea
                        value={String(selectedNode.data.body ?? "")}
                        disabled={isReadOnly || saving || deleting}
                        onChange={(e) => updateNodeData("body", e.target.value)}
                        rows={4}
                        className="w-full min-w-0 bg-slate-950 border border-slate-700 rounded-lg px-3 py-2 text-sm text-white outline-none focus:border-blue-500 disabled:opacity-50"
                      />
                    </div>
                  </>
                )}

                {selectedNode.data.nodeType === "start" && (
                  <p className="text-sm text-slate-400">
                    This is the starting point of your workflow. It cannot be
                    deleted.
                  </p>
                )}

                {selectedNode.data.nodeType !== "start" && !isReadOnly && (
                  <button
                    onClick={handleDeleteNode}
                    disabled={deleting || saving || updatingStatus}
                    className="w-full flex items-center justify-center gap-2 px-3 py-3 rounded-lg bg-red-500/10 border border-red-500/30 text-red-400 text-sm hover:bg-red-500/20 disabled:opacity-50"
                  >
                    <Trash2 size={16} />
                    {deleting ? "Deleting..." : "Delete Node"}
                  </button>
                )}
              </div>
            )}
          </aside>
        </div>
      )}

      <p className="text-xs text-slate-500 leading-relaxed">
        Select a node to configure it. Select a connection to inspect it.
        Connect nodes by dragging between their handles when editing is enabled.
      </p>
    </div>
  );
}
